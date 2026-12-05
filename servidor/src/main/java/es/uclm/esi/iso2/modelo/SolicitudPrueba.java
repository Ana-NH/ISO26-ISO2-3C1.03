package es.uclm.esi.iso2.modelo;

import java.time.LocalDateTime;

public class SolicitudPrueba {

    public static final String PENDIENTE_CITACION = "PENDIENTE_CITACION";
    public static final String CITADA = "CITADA";
    public static final String REALIZADA = "REALIZADA";

    private String idSolicitud;
    private String dniPaciente;
    private String idMedico;
    private String codigoTipoPrueba;
    private String indicacionClinica;
    private String justificacion;
    private Prioridad prioridad;
    private LocalDateTime fechaSolicitud;
    private String estado;

    public SolicitudPrueba(String idSolicitud, String dniPaciente, String idMedico,
                           String codigoTipoPrueba, String indicacionClinica,
                           String justificacion, Prioridad prioridad) {
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El DNI del paciente es obligatorio.");
        }
        if (idMedico == null || idMedico.isBlank()) {
            throw new IllegalArgumentException("El identificador del médico es obligatorio.");
        }
        if (codigoTipoPrueba == null || codigoTipoPrueba.isBlank()) {
            throw new IllegalArgumentException("El tipo de prueba es obligatorio.");
        }
        if (indicacionClinica == null || indicacionClinica.isBlank()) {
            throw new IllegalArgumentException("La indicación clínica es obligatoria.");
        }
        if (justificacion == null || justificacion.isBlank()) {
            throw new IllegalArgumentException("La justificación médica es obligatoria.");
        }
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }

        this.idSolicitud = idSolicitud;
        this.dniPaciente = dniPaciente;
        this.idMedico = idMedico;
        this.codigoTipoPrueba = codigoTipoPrueba;
        this.indicacionClinica = indicacionClinica;
        this.justificacion = justificacion;
        this.prioridad = prioridad;
        this.fechaSolicitud = LocalDateTime.now();
        this.estado = PENDIENTE_CITACION;
    }

    public SolicitudPrueba(SolicitudPrueba original) {
        this.idSolicitud = original.idSolicitud;
        this.dniPaciente = original.dniPaciente;
        this.idMedico = original.idMedico;
        this.codigoTipoPrueba = original.codigoTipoPrueba;
        this.indicacionClinica = original.indicacionClinica;
        this.justificacion = original.justificacion;
        this.prioridad = original.prioridad;
        this.fechaSolicitud = original.fechaSolicitud;
        this.estado = original.estado;
    }

    public String getIdSolicitud() { return idSolicitud; }
    public void setIdSolicitud(String idSolicitud) { this.idSolicitud = idSolicitud; }

    public String getDniPaciente() { return dniPaciente; }
    public String getIdMedico() { return idMedico; }
    public String getCodigoTipoPrueba() { return codigoTipoPrueba; }
    public String getIndicacionClinica() { return indicacionClinica; }
    public String getJustificacion() { return justificacion; }
    public Prioridad getPrioridad() { return prioridad; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }

    public void cambiarPrioridad(Prioridad prioridad) {
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria.");
        }
        this.prioridad = prioridad;
    }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
