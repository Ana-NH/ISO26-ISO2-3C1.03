package es.uclm.esi.iso2.servicio;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudes;

public final class ServicioSeguimientoPeriodico {

    private static final Logger LOGGER = System.getLogger(ServicioSeguimientoPeriodico.class.getName());

    private final RepositorioPrescripcionesSeguimiento prescripciones;
    private final RepositorioSolicitudes solicitudes;
    private final Clock reloj;
    private final ServicioSolicitudesMedico servicioSolicitudes;
    private final RegistradorAuditoria auditoria;
    private final Clock relojAuditoria;

    /** El servicio de solicitudes debe usar la misma instancia del repositorio de solicitudes. */
    public ServicioSeguimientoPeriodico(RepositorioPrescripcionesSeguimiento prescripciones,
            RepositorioSolicitudes solicitudes, Clock reloj, ServicioSolicitudesMedico servicioSolicitudes) {
        this(prescripciones, solicitudes, reloj, servicioSolicitudes, null, null);
    }

    public ServicioSeguimientoPeriodico(RepositorioPrescripcionesSeguimiento prescripciones,
            RepositorioSolicitudes solicitudes, Clock relojClinico, ServicioSolicitudesMedico servicioSolicitudes,
            RegistradorAuditoria auditoria, Clock relojAuditoria) {
        this.prescripciones = Objects.requireNonNull(prescripciones, "El repositorio de prescripciones es obligatorio.");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio.");
        this.reloj = Objects.requireNonNull(relojClinico, "El reloj es obligatorio.");
        this.servicioSolicitudes = Objects.requireNonNull(servicioSolicitudes, "El servicio de solicitudes es obligatorio.");
        this.auditoria = auditoria;
        this.relojAuditoria = auditoria == null ? null : Objects.requireNonNull(relojAuditoria);
    }

    /** Registra el plan con la identidad médica ya verificada y devuelve la prescripción registrada. */
    public PrescripcionSeguimiento registrarPrescripcion(String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas) {
        return registrarPrescripcion(dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica, justificacion,
                prioridad, fechaInicio, intervalo, unidad, numeroPruebas, null);
    }

    public enum FaseRegistro {
        VALIDACION_RECHAZADA, ESCRITURA_INICIADA
    }

    /** El observador interno solo retiene la fase acreditada de esta invocación. */
    public PrescripcionSeguimiento registrarPrescripcion(String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas, Consumer<FaseRegistro> observar) {
        LocalDate hoy = LocalDate.now(reloj);
        PrescripcionSeguimiento prescripcion;
        synchronized (prescripciones) {
            prescripcion = prepararPrescripcion(dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica,
                    justificacion, prioridad, fechaInicio, intervalo, unidad, numeroPruebas, hoy, observar);
            if (observar != null) {
                observar.accept(FaseRegistro.ESCRITURA_INICIADA);
            }
            prescripciones.guardar(prescripcion);
        }
        if (prescripcion.getFechaInicio().equals(hoy)) {
            intentarEmitirOcurrencia(prescripcion, 1);
        }
        return prescripcion;
    }

    void procesarOcurrenciasPendientes() {
        LocalDate hoy = LocalDate.now(reloj);
        for (PrescripcionSeguimiento prescripcion : prescripciones.consultarTodas()) {
            for (long numero = 1; numero <= prescripcion.getNumeroPruebas(); numero++) {
                int ocurrencia = (int) numero;
                if (prescripcion.calcularFechaOcurrencia(ocurrencia).isAfter(hoy)) {
                    break;
                }
                intentarEmitirOcurrencia(prescripcion, ocurrencia);
            }
        }
    }

    /** Prepara una prescripción con la identidad médica ya verificada, sin persistirla. */
    private PrescripcionSeguimiento prepararPrescripcion(String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas, LocalDate hoy, Consumer<FaseRegistro> observar) {
        String id = generarIdPrescripcion();
        PrescripcionSeguimiento prescripcion;
        try {
            prescripcion = new PrescripcionSeguimiento(id, dniPaciente, idMedico, codigoTipoPrueba,
                    indicacionClinica, justificacion, prioridad, fechaInicio, intervalo, unidad, numeroPruebas);
        } catch (IllegalArgumentException rechazo) {
            throw rechazar(observar, rechazo);
        }

        if (prescripcion.getFechaInicio().isBefore(hoy)) {
            throw rechazar(observar, new IllegalArgumentException("La fecha de inicio no puede ser anterior a la fecha actual."));
        }
        if (!solicitudes.existePaciente(prescripcion.getDniPaciente())) {
            throw rechazar(observar, new IllegalArgumentException("El paciente no existe en el sistema."));
        }
        if (!solicitudes.existeTipoPrueba(prescripcion.getCodigoTipoPrueba())) {
            throw rechazar(observar, new IllegalArgumentException("El tipo de prueba no existe en el sistema."));
        }
        return prescripcion;
    }

    private static IllegalArgumentException rechazar(Consumer<FaseRegistro> observar, IllegalArgumentException rechazo) {
        if (observar != null) {
            observar.accept(FaseRegistro.VALIDACION_RECHAZADA);
        }
        return rechazo;
    }

    private void intentarEmitirOcurrencia(PrescripcionSeguimiento prescripcion, int numeroOcurrencia) {
        var escrituraIniciada = auditoria == null ? null : new AtomicBoolean();
        ServicioSolicitudesMedico.ResultadoEmision emision;
        try {
            if (auditoria == null) {
                emitirOcurrencia(prescripcion, numeroOcurrencia);
                return;
            }
            emision = servicioSolicitudes.registrarORecuperarConResultado(
                    idSolicitudOcurrencia(prescripcion, numeroOcurrencia), prescripcion.getDniPaciente(),
                    prescripcion.getIdMedico(), prescripcion.getCodigoTipoPrueba(), prescripcion.getIndicacionClinica(),
                    prescripcion.getJustificacion(), prescripcion.getPrioridad(), () -> escrituraIniciada.set(true));
        } catch (RuntimeException ex) {
            if (auditoria == null) {
                LOGGER.log(Level.WARNING,
                        "No se pudo emitir la ocurrencia " + numeroOcurrencia
                                + " de la prescripción " + prescripcion.getIdPrescripcion() + ".", ex);
            } else {
                registrarEmision(prescripcion, null, escrituraIniciada.get());
                LOGGER.log(Level.WARNING, "No se pudo emitir una ocurrencia de seguimiento.");
            }
            return;
        }
        if (emision.creada()) {
            registrarEmision(prescripcion, emision.solicitud(), true);
        }
    }

    private void registrarEmision(PrescripcionSeguimiento prescripcion, SolicitudPrueba creada,
            boolean escrituraIniciada) {
        auditoria.registrar(() -> {
            var instante = relojAuditoria.instant();
            String idSolicitud = creada == null ? null : creada.getIdSolicitud();
            String idPrescripcion = prescripcion.getIdPrescripcion();
            return new HechoAuditoria(instante, OperacionAuditoria.CU07_EMITIR_SOLICITUD,
                    OrigenAuditoria.SISTEMA, null, null, TipoObjetoAuditoria.SOLICITUD,
                    HechoAuditoria.esIdentificadorInternoValido(idSolicitud) ? idSolicitud : null,
                    HechoAuditoria.esIdentificadorInternoValido(idPrescripcion) ? idPrescripcion : null,
                    creada == null ? ResultadoAuditoria.FALLO : ResultadoAuditoria.EXITO,
                    creada != null ? CertezaEfectoAuditoria.CONFIRMADO
                            : escrituraIniciada ? CertezaEfectoAuditoria.INCIERTO : CertezaEfectoAuditoria.SIN_EFECTO,
                    creada == null ? MotivoAuditoria.FALLO_TECNICO : null);
        });
    }

    private SolicitudPrueba emitirOcurrencia(PrescripcionSeguimiento prescripcion, int numeroOcurrencia) {
        String idSolicitud = idSolicitudOcurrencia(prescripcion, numeroOcurrencia);
        return servicioSolicitudes.registrarORecuperarSolicitud(idSolicitud,
                prescripcion.getDniPaciente(), prescripcion.getIdMedico(), prescripcion.getCodigoTipoPrueba(),
                prescripcion.getIndicacionClinica(), prescripcion.getJustificacion(), prescripcion.getPrioridad());
    }

    static String idSolicitudOcurrencia(PrescripcionSeguimiento prescripcion, int numeroOcurrencia) {
        return "SOL-SEG-" + prescripcion.getIdPrescripcion() + "-" + numeroOcurrencia;
    }

    private String generarIdPrescripcion() {
        String idPrescripcion;
        do {
            idPrescripcion = UUID.randomUUID().toString();
        } while (prescripciones.existePorId(idPrescripcion));
        return idPrescripcion;
    }
}
