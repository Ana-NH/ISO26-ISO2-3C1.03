package es.uclm.esi.iso2.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;

public final class ServicioRealizacionPruebas {
    private static final ZoneId ZONA_CLINICA = ZoneId.of("Europe/Madrid");

    private final OperacionesCitas operaciones;
    private final RepositorioPruebasRealizadas realizaciones;
    private final CatalogoTiposPrueba catalogo;
    private final Clock relojClinico;

    public ServicioRealizacionPruebas(OperacionesCitas operaciones, RepositorioPruebasRealizadas realizaciones,
            CatalogoTiposPrueba catalogo, Clock relojClinico) {
        this.operaciones = Objects.requireNonNull(operaciones);
        this.realizaciones = Objects.requireNonNull(realizaciones);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.relojClinico = Objects.requireNonNull(relojClinico);
    }

    public List<Cita> consultarCitas(String idMedico, LocalDate fecha) {
        exigirMedico(idMedico);
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria.");
        }
        return operaciones.coordinar(() -> operaciones.agendas().consultarPorMedicoYFecha(idMedico, fecha).stream()
                .filter(hueco -> hueco.getEstado() == EstadoHueco.OCUPADO && hueco.getIdCitaAsociada() != null)
                .map(hueco -> consultarCita(hueco, idMedico))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Cita::getFecha).thenComparing(Cita::getIdCita))
                .toList());
    }

    private Cita consultarCita(HuecoAgenda hueco, String idMedico) {
        Cita cita = operaciones.citas().buscarPorId(hueco.getIdCitaAsociada());
        if (!asignada(cita, hueco, idMedico) || !admiteRealizacion(cita) || !coincideHora(cita, hueco)) {
            return null;
        }
        return solicitudCitada(cita) == null ? null : cita;
    }

    public PruebaRealizada registrarRealizacion(String idMedico, String idCita, String idHuecoObservado,
            LocalDateTime fechaProgramadaObservada, String descripcionIncidencias) {
        exigirMedico(idMedico);
        if (idCita == null || idCita.isBlank() || idHuecoObservado == null || idHuecoObservado.isBlank()
                || fechaProgramadaObservada == null) {
            throw new IllegalArgumentException("La cita, el hueco y la fecha observados son obligatorios.");
        }

        return operaciones.coordinarRealizacion(realizaciones, () -> {
            Cita original = operaciones.citas().buscarPorId(idCita);
            HuecoAgenda hueco = original == null || original.getIdHueco() == null
                    ? null : operaciones.agendas().buscarPorId(original.getIdHueco());
            if (!asignada(original, hueco, idMedico)) {
                throw new SecurityException("La cita no es accesible.");
            }
            if (!idHuecoObservado.equals(original.getIdHueco())
                    || !fechaProgramadaObservada.equals(original.getFecha())) {
                throw new IllegalStateException("La selección ha cambiado.");
            }
            if (!admiteRealizacion(original) || realizaciones.buscarPorCita(idCita).isPresent()) {
                throw new IllegalStateException("La cita no admite el registro de realización.");
            }
            SolicitudPrueba solicitudOriginal = solicitudCitada(original);
            if (solicitudOriginal == null || !coincideHora(original, hueco)) {
                throw new IllegalStateException("La cita, la solicitud y el hueco no son coherentes.");
            }
            LocalDateTime fechaRegistro = fechaRegistroPermitida(original.getFecha());
            TipoPruebaCatalogo tipo = exigirMetadatos(solicitudOriginal.getCodigoTipoPrueba());

            var prueba = PruebaRealizada.registrar(generarIdPrueba(), original.getDniPaciente(), tipo.modalidad(),
                    tipo.descripcion(), fechaRegistro, idCita, solicitudOriginal.getIdSolicitud(), idMedico,
                    solicitudOriginal.getCodigoTipoPrueba(), descripcionIncidencias);
            var realizada = new Cita(original);
            realizada.setEstado(EstadoCita.REALIZADA);
            var solicitudRealizada = new SolicitudPrueba(solicitudOriginal);
            solicitudRealizada.setEstado(SolicitudPrueba.REALIZADA);
            operaciones.guardarRealizacion(original, realizada, solicitudOriginal, solicitudRealizada,
                    prueba, realizaciones);
            return prueba;
        });
    }

    private LocalDateTime fechaRegistroPermitida(LocalDateTime fechaProgramada) {
        var desplazamientos = ZONA_CLINICA.getRules().getValidOffsets(fechaProgramada);
        // Política provisional: la cita guarda una hora local y no identifica un desplazamiento.
        if (desplazamientos.size() != 1) {
            throw new IllegalStateException("La hora programada no identifica un instante único en Europe/Madrid.");
        }
        var instanteRegistro = relojClinico.instant();
        if (instanteRegistro.isBefore(fechaProgramada.toInstant(desplazamientos.getFirst()))) {
            throw new IllegalStateException("La cita aún no ha llegado a su hora programada.");
        }
        return LocalDateTime.ofInstant(instanteRegistro, ZONA_CLINICA);
    }

    private TipoPruebaCatalogo exigirMetadatos(String codigoTipoPrueba) {
        Optional<TipoPruebaCatalogo> metadatos;
        try {
            metadatos = catalogo.buscarPorCodigo(codigoTipoPrueba);
        } catch (RuntimeException fallo) {
            throw new IllegalStateException("No se pudieron obtener metadatos válidos del tipo de prueba.");
        }
        TipoPruebaCatalogo tipo = metadatos == null ? null : metadatos.orElse(null);
        if (tipo == null || tipo.modalidad() == null || tipo.descripcion() == null || tipo.descripcion().isBlank()) {
            throw new IllegalStateException("No se pudieron obtener metadatos válidos del tipo de prueba.");
        }
        return tipo;
    }

    private SolicitudPrueba solicitudCitada(Cita cita) {
        if (cita.getIdSolicitud() == null) {
            return null;
        }
        SolicitudPrueba solicitud = operaciones.solicitudes().buscarPorId(cita.getIdSolicitud());
        if (solicitud == null || !SolicitudPrueba.CITADA.equals(solicitud.getEstado())
                || !cita.getDniPaciente().equals(solicitud.getDniPaciente())
                || !cita.getTipoPrueba().equals(solicitud.getCodigoTipoPrueba())) {
            return null;
        }
        return solicitud;
    }

    private static boolean asignada(Cita cita, HuecoAgenda hueco, String idMedico) {
        return cita != null && hueco != null && hueco.getIdHueco().equals(cita.getIdHueco())
                && hueco.getEstado() == EstadoHueco.OCUPADO && cita.getIdCita().equals(hueco.getIdCitaAsociada())
                && idMedico.equals(hueco.getIdMedico());
    }

    private static boolean admiteRealizacion(Cita cita) {
        return cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.CONFIRMADA;
    }

    private static boolean coincideHora(Cita cita, HuecoAgenda hueco) {
        return cita.getFecha().equals(LocalDateTime.of(hueco.getFecha(), hueco.getHoraInicio()));
    }

    private static void exigirMedico(String idMedico) {
        if (idMedico == null || idMedico.isBlank()) {
            throw new SecurityException("Se requiere una identidad médica autorizada.");
        }
    }

    private String generarIdPrueba() {
        String idPrueba;
        do {
            idPrueba = "PRUEBA-" + UUID.randomUUID();
        } while (realizaciones.buscarPorId(idPrueba).isPresent());
        return idPrueba;
    }
}
