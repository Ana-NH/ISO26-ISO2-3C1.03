package es.uclm.esi.iso2.modelo;

import java.time.LocalDateTime;

public class SolicitudPrueba {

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
        this.estado = "PENDIENTE_CITACION";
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

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
