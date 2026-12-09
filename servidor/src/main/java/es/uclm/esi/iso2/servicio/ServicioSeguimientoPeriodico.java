package es.uclm.esi.iso2.servicio;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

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

    /** El servicio de solicitudes debe usar la misma instancia del repositorio de solicitudes. */
    public ServicioSeguimientoPeriodico(RepositorioPrescripcionesSeguimiento prescripciones,
            RepositorioSolicitudes solicitudes, Clock reloj, ServicioSolicitudesMedico servicioSolicitudes) {
        this.prescripciones = Objects.requireNonNull(prescripciones, "El repositorio de prescripciones es obligatorio.");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio.");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio.");
        this.servicioSolicitudes = Objects.requireNonNull(servicioSolicitudes, "El servicio de solicitudes es obligatorio.");
    }

    /** Registra el plan con la identidad médica ya verificada y devuelve la prescripción registrada. */
    public PrescripcionSeguimiento registrarPrescripcion(String dniPaciente, String idMedico,
            String codigoTipoPrueba, String indicacionClinica, String justificacion,
            Prioridad prioridad, LocalDate fechaInicio, int intervalo,
            UnidadPeriodicidad unidad, int numeroPruebas) {
        LocalDate hoy = LocalDate.now(reloj);
        PrescripcionSeguimiento prescripcion;
        synchronized (prescripciones) {
            prescripcion = prepararPrescripcion(dniPaciente, idMedico, codigoTipoPrueba, indicacionClinica,
                    justificacion, prioridad, fechaInicio, intervalo, unidad, numeroPruebas, hoy);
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
            UnidadPeriodicidad unidad, int numeroPruebas, LocalDate hoy) {
        var prescripcion = new PrescripcionSeguimiento(
                generarIdPrescripcion(), dniPaciente, idMedico, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad, fechaInicio, intervalo, unidad, numeroPruebas);

        if (prescripcion.getFechaInicio().isBefore(hoy)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser anterior a la fecha actual.");
        }
        if (!solicitudes.existePaciente(prescripcion.getDniPaciente())) {
            throw new IllegalArgumentException("El paciente no existe en el sistema.");
        }
        if (!solicitudes.existeTipoPrueba(prescripcion.getCodigoTipoPrueba())) {
            throw new IllegalArgumentException("El tipo de prueba no existe en el sistema.");
        }
        return prescripcion;
    }

    private void intentarEmitirOcurrencia(PrescripcionSeguimiento prescripcion, int numeroOcurrencia) {
        try {
            emitirOcurrencia(prescripcion, numeroOcurrencia);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING,
                    "No se pudo emitir la ocurrencia " + numeroOcurrencia
                            + " de la prescripción " + prescripcion.getIdPrescripcion() + ".", ex);
        }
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
