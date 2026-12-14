package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto;
import es.uclm.esi.iso2.contratos.DetalleUsoRecursoMedicoDto;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

/**
 * Servicio real del servidor para calcular estadisticas de solicitudes,
 * tiempos de espera, uso de recursos y adherencia al seguimiento del medico (CU11 / RF11).
 */
public class ServicioEstadisticasMedico {

    private final RepositorioSolicitudes repositorioSolicitudes;
    private final RepositorioCitas repositorioCitas;
    private final RepositorioPruebasRealizadas repositorioPruebasRealizadas;
    private final RepositorioPrescripcionesSeguimiento repositorioPrescripciones;
    private final CatalogoTiposPrueba catalogoTiposPrueba;

    public ServicioEstadisticasMedico(
            RepositorioSolicitudes repositorioSolicitudes,
            RepositorioCitas repositorioCitas,
            RepositorioPruebasRealizadas repositorioPruebasRealizadas,
            RepositorioPrescripcionesSeguimiento repositorioPrescripciones,
            CatalogoTiposPrueba catalogoTiposPrueba) {
        this.repositorioSolicitudes = Objects.requireNonNull(
                repositorioSolicitudes, "El repositorio de solicitudes es obligatorio.");
        this.repositorioCitas = Objects.requireNonNull(
                repositorioCitas, "El repositorio de citas es obligatorio.");
        this.repositorioPruebasRealizadas = Objects.requireNonNull(
                repositorioPruebasRealizadas, "El repositorio de pruebas realizadas es obligatorio.");
        this.repositorioPrescripciones = Objects.requireNonNull(
                repositorioPrescripciones, "El repositorio de prescripciones es obligatorio.");
        this.catalogoTiposPrueba = Objects.requireNonNull(
                catalogoTiposPrueba, "El catalogo de tipos de prueba es obligatorio.");
    }

    public EstadisticasSolicitudesMedicoDto calcularEstadisticas(FiltroEstadisticasMedicoDto filtro) {
        if (filtro == null) {
            throw new IllegalArgumentException("El filtro de consulta es obligatorio.");
        }
        if (filtro.idMedico() == null || filtro.idMedico().isBlank()) {
            throw new IllegalArgumentException("El identificador del medico es obligatorio.");
        }
        if (filtro.fechaDesde() != null && filtro.fechaHasta() != null
                && filtro.fechaDesde().isAfter(filtro.fechaHasta())) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        }

        String idMedico = filtro.idMedico().strip();
        List<SolicitudPrueba> solicitudesMedico = repositorioSolicitudes.consultarPorMedico(idMedico);
        List<Cita> todasLasCitas = repositorioCitas.listarCitas();
        List<PruebaRealizada> todasLasRealizaciones = repositorioPruebasRealizadas.listarRealizaciones();

        Map<String, List<Cita>> citasPorSolicitud = agruparCitasPorSolicitud(todasLasCitas);
        Map<String, PruebaRealizada> realizacionPorSolicitud = indexarRealizacionPorSolicitud(todasLasRealizaciones);

        List<SolicitudEvaluada> evaluadas = new ArrayList<>();
        for (SolicitudPrueba solicitud : solicitudesMedico) {
            if (!cumpleFiltroFecha(solicitud.getFechaSolicitud().toLocalDate(), filtro.fechaDesde(), filtro.fechaHasta())) {
                continue;
            }
            ModalidadPrueba modalidad = resolverModalidad(solicitud);
            if (filtro.modalidad() != null && !filtro.modalidad().name().equals(modalidad.name())) {
                continue;
            }
            if (filtro.prioridad() != null && !filtro.prioridad().name().equals(solicitud.getPrioridad().name())) {
                continue;
            }

            List<Cita> citasSolicitud = citasPorSolicitud.getOrDefault(solicitud.getIdSolicitud(), List.of());
            Optional<Cita> citaActiva = seleccionarCitaActiva(citasSolicitud);
            boolean soloCanceladas = !citasSolicitud.isEmpty() && citaActiva.isEmpty();
            PruebaRealizada realizacion = realizacionPorSolicitud.get(solicitud.getIdSolicitud());

            evaluadas.add(new SolicitudEvaluada(solicitud, modalidad, citaActiva.orElse(null), soloCanceladas, realizacion));
        }

        int totalSolicitudes = evaluadas.size();
        int totalCitadas = 0;
        int totalRealizadas = 0;
        int totalPendientes = 0;
        int totalCanceladas = 0;

        long sumaDiasCita = 0L;
        int contadorDiasCita = 0;
        long sumaDiasRealizacion = 0L;
        int contadorDiasRealizacion = 0;

        for (SolicitudEvaluada item : evaluadas) {
            LocalDate fechaSol = item.solicitud().getFechaSolicitud().toLocalDate();

            if (item.realizacion() != null || SolicitudPrueba.REALIZADA.equals(item.solicitud().getEstado())) {
                totalRealizadas++;
                totalCitadas++;
            } else if (item.citaActiva() != null || SolicitudPrueba.CITADA.equals(item.solicitud().getEstado())) {
                totalCitadas++;
            } else if (item.soloCanceladas()) {
                totalCanceladas++;
            } else {
                totalPendientes++;
            }

            if (item.citaActiva() != null) {
                long dias = Math.max(0L, ChronoUnit.DAYS.between(fechaSol, item.citaActiva().getFecha().toLocalDate()));
                sumaDiasCita += dias;
                contadorDiasCita++;
            }

            if (item.realizacion() != null) {
                long dias = Math.max(0L, ChronoUnit.DAYS.between(fechaSol, item.realizacion().getFechaRealizacion().toLocalDate()));
                sumaDiasRealizacion += dias;
                contadorDiasRealizacion++;
            }
        }

        double mediaGlobalDiasCita = calcularMedia(sumaDiasCita, contadorDiasCita);
        double mediaGlobalDiasRealizacion = calcularMedia(sumaDiasRealizacion, contadorDiasRealizacion);

        List<DetalleTiempoEsperaMedicoDto> desglosePrioridad = construirDesglosePrioridad(evaluadas);
        List<DetalleUsoRecursoMedicoDto> desgloseRecursos = construirDesgloseUsoRecursos(evaluadas);

        ResultadoAdherencia adherencia = calcularAdherenciaSeguimiento(idMedico, filtro, todasLasRealizaciones);

        return new EstadisticasSolicitudesMedicoDto(
                idMedico,
                totalSolicitudes,
                totalCitadas,
                totalRealizadas,
                totalPendientes,
                totalCanceladas,
                mediaGlobalDiasCita,
                mediaGlobalDiasRealizacion,
                desglosePrioridad,
                desgloseRecursos,
                adherencia.totalPrescripciones(),
                adherencia.cumplidos(),
                adherencia.porcentaje());
    }

    private List<DetalleTiempoEsperaMedicoDto> construirDesglosePrioridad(List<SolicitudEvaluada> evaluadas) {
        Map<Prioridad, List<SolicitudEvaluada>> porPrioridad = new EnumMap<>(Prioridad.class);
        for (Prioridad p : Prioridad.values()) {
            porPrioridad.put(p, new ArrayList<>());
        }
        for (SolicitudEvaluada item : evaluadas) {
            porPrioridad.get(item.solicitud().getPrioridad()).add(item);
        }

        List<DetalleTiempoEsperaMedicoDto> resultado = new ArrayList<>();
        for (Prioridad prioridad : Prioridad.values()) {
            List<SolicitudEvaluada> grupo = porPrioridad.get(prioridad);
            if (grupo.isEmpty()) {
                continue;
            }
            int citadas = 0;
            int realizadas = 0;
            long sumaCita = 0L;
            int nCita = 0;
            long sumaRealizacion = 0L;
            int nRealizacion = 0;
            long maximoEspera = 0L;

            for (SolicitudEvaluada item : grupo) {
                LocalDate fechaSol = item.solicitud().getFechaSolicitud().toLocalDate();
                if (item.realizacion() != null || SolicitudPrueba.REALIZADA.equals(item.solicitud().getEstado())) {
                    realizadas++;
                    citadas++;
                } else if (item.citaActiva() != null || SolicitudPrueba.CITADA.equals(item.solicitud().getEstado())) {
                    citadas++;
                }

                if (item.citaActiva() != null) {
                    long dias = Math.max(0L, ChronoUnit.DAYS.between(fechaSol, item.citaActiva().getFecha().toLocalDate()));
                    sumaCita += dias;
                    nCita++;
                    if (dias > maximoEspera) {
                        maximoEspera = dias;
                    }
                }
                if (item.realizacion() != null) {
                    long dias = Math.max(0L, ChronoUnit.DAYS.between(fechaSol, item.realizacion().getFechaRealizacion().toLocalDate()));
                    sumaRealizacion += dias;
                    nRealizacion++;
                    if (dias > maximoEspera) {
                        maximoEspera = dias;
                    }
                }
            }

            resultado.add(new DetalleTiempoEsperaMedicoDto(
                    PrioridadDto.valueOf(prioridad.name()),
                    grupo.size(),
                    citadas,
                    realizadas,
                    calcularMedia(sumaCita, nCita),
                    calcularMedia(sumaRealizacion, nRealizacion),
                    maximoEspera));
        }
        return resultado;
    }

    private List<DetalleUsoRecursoMedicoDto> construirDesgloseUsoRecursos(List<SolicitudEvaluada> evaluadas) {
        if (evaluadas.isEmpty()) {
            return List.of();
        }
        Map<ModalidadPrueba, List<SolicitudEvaluada>> porModalidad = new EnumMap<>(ModalidadPrueba.class);
        for (SolicitudEvaluada item : evaluadas) {
            porModalidad.computeIfAbsent(item.modalidad(), k -> new ArrayList<>()).add(item);
        }

        int totalGlobal = evaluadas.size();
        List<DetalleUsoRecursoMedicoDto> detalles = new ArrayList<>();
        for (ModalidadPrueba modalidad : ModalidadPrueba.values()) {
            List<SolicitudEvaluada> grupo = porModalidad.get(modalidad);
            if (grupo == null || grupo.isEmpty()) {
                continue;
            }
            int solicitadas = grupo.size();
            int realizadas = (int) grupo.stream()
                    .filter(i -> i.realizacion() != null || SolicitudPrueba.REALIZADA.equals(i.solicitud().getEstado()))
                    .count();
            int minutosPorPrueba = estimarMinutosPorModalidad(modalidad);
            int minutosTotales = (realizadas > 0 ? realizadas : solicitadas) * minutosPorPrueba;
            double porcentajeUso = redondear((solicitadas * 100.0) / totalGlobal);

            detalles.add(new DetalleUsoRecursoMedicoDto(
                    ModalidadPruebaDto.valueOf(modalidad.name()),
                    nombreRecursoSala(modalidad),
                    solicitadas,
                    realizadas,
                    minutosTotales,
                    porcentajeUso));
        }
        return detalles;
    }

    private ResultadoAdherencia calcularAdherenciaSeguimiento(
            String idMedico,
            FiltroEstadisticasMedicoDto filtro,
            List<PruebaRealizada> todasLasRealizaciones) {
        List<PrescripcionSeguimiento> prescripciones = repositorioPrescripciones.consultarTodas().stream()
                .filter(p -> idMedico.equals(p.getIdMedico()))
                .filter(p -> cumpleFiltroFecha(p.getFechaInicio(), filtro.fechaDesde(), filtro.fechaHasta()))
                .filter(p -> filtro.prioridad() == null || filtro.prioridad().name().equals(p.getPrioridad().name()))
                .toList();

        if (prescripciones.isEmpty()) {
            return new ResultadoAdherencia(0, 0, 0.0);
        }

        int totalPrescripciones = prescripciones.size();
        int cumplidos = 0;

        for (PrescripcionSeguimiento p : prescripciones) {
            long realizadasPacienteMismoTipo = todasLasRealizaciones.stream()
                    .filter(r -> p.getDniPaciente().equals(r.getDniPaciente()))
                    .filter(r -> p.getCodigoTipoPrueba().equals(r.getCodigoTipoPrueba()))
                    .filter(r -> !r.getFechaRealizacion().toLocalDate().isBefore(p.getFechaInicio()))
                    .count();
            if (realizadasPacienteMismoTipo >= p.getNumeroPruebas()) {
                cumplidos++;
            }
        }

        double porcentaje = redondear((cumplidos * 100.0) / totalPrescripciones);
        return new ResultadoAdherencia(totalPrescripciones, cumplidos, porcentaje);
    }

    private ModalidadPrueba resolverModalidad(SolicitudPrueba solicitud) {
        return catalogoTiposPrueba.buscarPorCodigo(solicitud.getCodigoTipoPrueba())
                .map(TipoPruebaCatalogo::modalidad)
                .orElseGet(() -> inferirModalidadDesdeCodigo(solicitud.getCodigoTipoPrueba()));
    }

    private static ModalidadPrueba inferirModalidadDesdeCodigo(String codigo) {
        String normalizado = codigo.toUpperCase();
        if (normalizado.startsWith("ECO")) {
            return ModalidadPrueba.ECOGRAFIA;
        }
        if (normalizado.startsWith("MAM")) {
            return ModalidadPrueba.MAMOGRAFIA;
        }
        if (normalizado.startsWith("TAC")) {
            return ModalidadPrueba.TAC;
        }
        if (normalizado.startsWith("RM") || normalizado.contains("RESONANCIA")) {
            return ModalidadPrueba.RESONANCIA_MAGNETICA;
        }
        return ModalidadPrueba.RADIOGRAFIA;
    }

    private static String nombreRecursoSala(ModalidadPrueba modalidad) {
        return switch (modalidad) {
            case RADIOGRAFIA -> "Sala Radiologia Convencional (RX)";
            case ECOGRAFIA -> "Sala Ecografia Diagnostica (ECO)";
            case MAMOGRAFIA -> "Unidad Mamografia Digital (MAM)";
            case TAC -> "Equipo Tomografia Axial Computarizada (TAC)";
            case RESONANCIA_MAGNETICA -> "Equipo Resonancia Magnetica (RM)";
        };
    }

    private static int estimarMinutosPorModalidad(ModalidadPrueba modalidad) {
        return switch (modalidad) {
            case RADIOGRAFIA -> 15;
            case ECOGRAFIA -> 25;
            case MAMOGRAFIA -> 20;
            case TAC -> 30;
            case RESONANCIA_MAGNETICA -> 45;
        };
    }

    private static Map<String, List<Cita>> agruparCitasPorSolicitud(List<Cita> citas) {
        Map<String, List<Cita>> mapa = new HashMap<>();
        for (Cita cita : citas) {
            if (cita.getIdSolicitud() != null) {
                mapa.computeIfAbsent(cita.getIdSolicitud(), k -> new ArrayList<>()).add(cita);
            }
        }
        return mapa;
    }

    private static Map<String, PruebaRealizada> indexarRealizacionPorSolicitud(List<PruebaRealizada> realizaciones) {
        Map<String, PruebaRealizada> mapa = new HashMap<>();
        for (PruebaRealizada prueba : realizaciones) {
            if (prueba.getIdSolicitud() != null) {
                mapa.putIfAbsent(prueba.getIdSolicitud(), prueba);
            }
        }
        return mapa;
    }

    private static Optional<Cita> seleccionarCitaActiva(List<Cita> citas) {
        return citas.stream()
                .filter(c -> c.getEstado() != EstadoCita.CANCELADA)
                .min(Comparator.comparing(Cita::getFecha));
    }

    private static boolean cumpleFiltroFecha(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        if (desde != null && fecha.isBefore(desde)) {
            return false;
        }
        if (hasta != null && fecha.isAfter(hasta)) {
            return false;
        }
        return true;
    }

    private static double calcularMedia(long suma, int cantidad) {
        if (cantidad == 0) {
            return 0.0;
        }
        return redondear((double) suma / cantidad);
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    private record SolicitudEvaluada(
            SolicitudPrueba solicitud,
            ModalidadPrueba modalidad,
            Cita citaActiva,
            boolean soloCanceladas,
            PruebaRealizada realizacion) {
    }

    private record ResultadoAdherencia(
            int totalPrescripciones,
            int cumplidos,
            double porcentaje) {
    }
}