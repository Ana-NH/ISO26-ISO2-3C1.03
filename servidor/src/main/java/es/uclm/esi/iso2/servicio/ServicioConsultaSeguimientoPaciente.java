package es.uclm.esi.iso2.servicio;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.EstadoSolicitudSeguimientoDto;
import es.uclm.esi.iso2.contratos.OcurrenciaSeguimientoDto;
import es.uclm.esi.iso2.contratos.PaginaOcurrenciasSeguimientoDto;
import es.uclm.esi.iso2.contratos.SeguimientoPacienteDto;
import es.uclm.esi.iso2.contratos.SolicitudSeguimientoDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;

/** Consulta de los planes y las ocurrencias de un paciente ya autenticado. */
public final class ServicioConsultaSeguimientoPaciente {

    private static final Logger LOGGER = System.getLogger(ServicioConsultaSeguimientoPaciente.class.getName());

    private final RepositorioPrescripcionesSeguimiento prescripciones;
    private final OperacionesCitas operaciones;
    private final RepositorioPruebasRealizadas realizaciones;
    private final int maxOcurrenciasPorPagina;

    public ServicioConsultaSeguimientoPaciente(RepositorioPrescripcionesSeguimiento prescripciones,
            OperacionesCitas operaciones, RepositorioPruebasRealizadas realizaciones, int maxOcurrenciasPorPagina) {
        this.prescripciones = Objects.requireNonNull(prescripciones);
        this.operaciones = Objects.requireNonNull(operaciones);
        this.realizaciones = Objects.requireNonNull(realizaciones);
        if (maxOcurrenciasPorPagina <= 0) {
            throw new IllegalArgumentException("El máximo de ocurrencias por página debe ser positivo.");
        }
        this.maxOcurrenciasPorPagina = maxOcurrenciasPorPagina;
    }

    public List<SeguimientoPacienteDto> consultarSeguimientos(String dniAutenticado) {
        return prescripciones.consultarPorPaciente(dniAutenticado).stream()
                .sorted(Comparator.comparing(PrescripcionSeguimiento::getFechaInicio)
                        .thenComparing(PrescripcionSeguimiento::getIdPrescripcion))
                .map(plan -> new SeguimientoPacienteDto(plan.getIdPrescripcion(), plan.getCodigoTipoPrueba(),
                        plan.getFechaInicio(), plan.getIntervalo(), UnidadPeriodicidadDto.valueOf(plan.getUnidad().name()),
                        plan.getNumeroPruebas()))
                .toList();
    }

    public Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String dniAutenticado,
            String idPrescripcion, int desdeOcurrencia) {
        if (idPrescripcion == null || idPrescripcion.isBlank() || desdeOcurrencia <= 0) {
            throw new IllegalArgumentException("Se requieren un identificador de prescripción y un ordinal positivo.");
        }
        PrescripcionSeguimiento plan = prescripciones.buscarPorId(idPrescripcion);
        if (plan == null || !plan.getDniPaciente().equals(dniAutenticado)) {
            return Optional.empty();
        }
        if (desdeOcurrencia > plan.getNumeroPruebas()) {
            throw new IllegalArgumentException("El ordinal supera el número de pruebas previstas.");
        }

        long hasta = Math.min((long) desdeOcurrencia + maxOcurrenciasPorPagina - 1, plan.getNumeroPruebas());
        var previstas = new ArrayList<OcurrenciaPrevista>();
        for (long numero = desdeOcurrencia; numero <= hasta; numero++) {
            int ordinal = (int) numero;
            previstas.add(new OcurrenciaPrevista(ordinal, plan.calcularFechaOcurrencia(ordinal),
                    ServicioSeguimientoPeriodico.idSolicitudOcurrencia(plan, ordinal)));
        }

        // La prescripción es inmutable y su repositorio ya ha liberado el monitor.
        CapturaPagina captura = operaciones.coordinarRealizacion(realizaciones, () -> capturar(plan, previstas));
        if (captura.incoherente()) {
            LOGGER.log(Level.WARNING, "Se omitieron relaciones de seguimiento que no se pudieron verificar.");
        }
        List<OcurrenciaSeguimientoDto> ocurrencias = previstas.stream()
                .map(prevista -> proyectar(prevista, captura.relaciones().get(prevista.idSolicitud())))
                .toList();
        OptionalInt siguiente = hasta < plan.getNumeroPruebas()
                ? OptionalInt.of((int) (hasta + 1)) : OptionalInt.empty();
        return Optional.of(new PaginaOcurrenciasSeguimientoDto(ocurrencias, siguiente));
    }

    private CapturaPagina capturar(PrescripcionSeguimiento plan, List<OcurrenciaPrevista> previstas) {
        Map<String, EstadoSolicitudSeguimientoDto> estados = new HashMap<>();
        boolean incoherente = false;
        for (OcurrenciaPrevista prevista : previstas) {
            String idSolicitud = prevista.idSolicitud();
            SolicitudPrueba solicitud = operaciones.solicitudes().buscarPorId(idSolicitud);
            if (solicitud != null) {
                EstadoSolicitudSeguimientoDto estado = estadoVerificado(plan, idSolicitud, solicitud);
                if (estado == null) {
                    incoherente = true;
                } else {
                    estados.put(idSolicitud, estado);
                }
            }
        }

        Map<String, List<Cita>> citasPorSolicitud = estados.isEmpty() ? Map.of()
                : operaciones.citas().consultarNoCanceladasPorSolicitudes(plan.getDniPaciente(), estados.keySet())
                        .stream().collect(Collectors.groupingBy(Cita::getIdSolicitud));

        Map<String, RelacionOperativa> relaciones = new HashMap<>();
        for (var entrada : estados.entrySet()) {
            String idSolicitud = entrada.getKey();
            EstadoSolicitudSeguimientoDto estado = entrada.getValue();
            List<Cita> citas = citasPorSolicitud.getOrDefault(idSolicitud, List.of());
            RelacionOperativa relacion = verificarRelacion(plan, idSolicitud, estado, citas);
            relaciones.put(idSolicitud, relacion);
            incoherente |= relacion.incoherente();
        }
        return new CapturaPagina(relaciones, incoherente);
    }

    private RelacionOperativa verificarRelacion(PrescripcionSeguimiento plan, String idSolicitud,
            EstadoSolicitudSeguimientoDto estado, List<Cita> citas) {
        if (estado == EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION) {
            return new RelacionOperativa(estado, null, null, !citas.isEmpty());
        }
        if (citas.size() != 1) {
            return new RelacionOperativa(estado, null, null, true);
        }
        Cita cita = citas.getFirst();
        if (!plan.getDniPaciente().equals(cita.getDniPaciente()) || !idSolicitud.equals(cita.getIdSolicitud())
                || !plan.getCodigoTipoPrueba().equals(cita.getTipoPrueba())) {
            return new RelacionOperativa(estado, null, null, true);
        }
        if (estado == EstadoSolicitudSeguimientoDto.CITADA && esVigente(cita.getEstado())) {
            return new RelacionOperativa(estado, cita, null, false);
        }
        if (estado == EstadoSolicitudSeguimientoDto.REALIZADA && cita.getEstado() == EstadoCita.REALIZADA) {
            LocalDateTime fecha = realizaciones.buscarPorCita(cita.getIdCita())
                    .filter(prueba -> cita.getIdCita().equals(prueba.getIdCita())
                            && idSolicitud.equals(prueba.getIdSolicitud())
                            && plan.getDniPaciente().equals(prueba.getDniPaciente())
                            && plan.getCodigoTipoPrueba().equals(prueba.getCodigoTipoPrueba()))
                    .map(prueba -> prueba.getFechaRealizacion())
                    .orElse(null);
            return new RelacionOperativa(estado, null, fecha, fecha == null);
        }
        return new RelacionOperativa(estado, null, null, true);
    }

    private static EstadoSolicitudSeguimientoDto estadoVerificado(PrescripcionSeguimiento plan, String idSolicitud,
            SolicitudPrueba solicitud) {
        if (!idSolicitud.equals(solicitud.getIdSolicitud())
                || !plan.getDniPaciente().equals(solicitud.getDniPaciente())
                || !plan.getCodigoTipoPrueba().equals(solicitud.getCodigoTipoPrueba())
                || !plan.getIdMedico().equals(solicitud.getIdMedico())) {
            return null;
        }
        return switch (solicitud.getEstado()) {
            case SolicitudPrueba.PENDIENTE_CITACION -> EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION;
            case SolicitudPrueba.CITADA -> EstadoSolicitudSeguimientoDto.CITADA;
            case SolicitudPrueba.REALIZADA -> EstadoSolicitudSeguimientoDto.REALIZADA;
            case null, default -> null;
        };
    }

    private static boolean esVigente(EstadoCita estado) {
        return estado == EstadoCita.PROGRAMADA || estado == EstadoCita.CONFIRMADA
                || estado == EstadoCita.CAMBIO_SOLICITADO;
    }

    private static OcurrenciaSeguimientoDto proyectar(OcurrenciaPrevista prevista, RelacionOperativa relacion) {
        if (relacion == null) {
            return new OcurrenciaSeguimientoDto(prevista.ordinal(), prevista.fecha(), Optional.empty(),
                    Optional.empty(), Optional.empty());
        }
        var solicitud = new SolicitudSeguimientoDto(prevista.idSolicitud(), relacion.estado());
        Optional<CitaPacienteDto> cita = Optional.ofNullable(relacion.citaVigente())
                .map(vigente -> new CitaPacienteDto(vigente.getIdCita(), vigente.getFecha(), vigente.getTipoPrueba(),
                        EstadoCitaDto.valueOf(vigente.getEstado().name())));
        return new OcurrenciaSeguimientoDto(prevista.ordinal(), prevista.fecha(), Optional.of(solicitud), cita,
                Optional.ofNullable(relacion.fechaRealizacion()));
    }

    private record OcurrenciaPrevista(int ordinal, LocalDate fecha, String idSolicitud) {
    }

    private record RelacionOperativa(EstadoSolicitudSeguimientoDto estado, Cita citaVigente,
            LocalDateTime fechaRealizacion, boolean incoherente) {
    }

    private record CapturaPagina(Map<String, RelacionOperativa> relaciones, boolean incoherente) {
    }
}
