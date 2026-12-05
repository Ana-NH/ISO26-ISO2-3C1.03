package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.Objects;

public class PruebaRealizada {
    private final String idPrueba;
    private final String dniPaciente;
    private final ModalidadPrueba modalidad;
    private final String descripcion;
    private final LocalDateTime fechaRealizacion;
    private final boolean informeDisponible;
    private final String idCita;
    private final String idSolicitud;
    private final String idMedico;
    private final String codigoTipoPrueba;
    private final String descripcionIncidencias;

    public PruebaRealizada(String idPrueba, String dniPaciente, ModalidadPrueba modalidad,
                           String descripcion, LocalDateTime fechaRealizacion,
                           boolean informeDisponible) {
        this(idPrueba, dniPaciente, modalidad, descripcion, fechaRealizacion, informeDisponible,
                null, null, null, null, null);
    }

    private PruebaRealizada(String idPrueba, String dniPaciente, ModalidadPrueba modalidad,
            String descripcion, LocalDateTime fechaRealizacion, boolean informeDisponible,
            String idCita, String idSolicitud, String idMedico, String codigoTipoPrueba,
            String descripcionIncidencias) {
        if (idPrueba == null || idPrueba.isBlank()) {
            throw new IllegalArgumentException("El idPrueba no puede ser nulo ni estar en blanco");
        }
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco");
        }
        if (modalidad == null) {
            throw new IllegalArgumentException("La modalidad no puede ser nula");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripcion no puede ser nula ni estar en blanco");
        }
        if (fechaRealizacion == null) {
            throw new IllegalArgumentException("La fechaRealizacion no puede ser nula");
        }
        this.idPrueba = idPrueba;
        this.dniPaciente = dniPaciente;
        this.modalidad = modalidad;
        this.descripcion = descripcion;
        this.fechaRealizacion = fechaRealizacion;
        this.informeDisponible = informeDisponible;
        this.idCita = idCita;
        this.idSolicitud = idSolicitud;
        this.idMedico = idMedico;
        this.codigoTipoPrueba = codigoTipoPrueba;
        this.descripcionIncidencias = descripcionIncidencias;
    }

    /**
     * Factoría para construir las realizaciones que guarda CU10.
     * La fecha de realización corresponde al instante de registro del servidor.
     */
    public static PruebaRealizada registrar(String idPrueba, String dniPaciente, ModalidadPrueba modalidad,
            String descripcion, LocalDateTime fechaRealizacion, String idCita, String idSolicitud,
            String idMedico, String codigoTipoPrueba, String descripcionIncidencias) {
        if (idCita == null || idCita.isBlank() || idSolicitud == null || idSolicitud.isBlank()
                || idMedico == null || idMedico.isBlank() || codigoTipoPrueba == null || codigoTipoPrueba.isBlank()) {
            throw new IllegalArgumentException("La cita, la solicitud, el médico y el tipo de prueba son obligatorios.");
        }
        String incidencias = descripcionIncidencias == null || descripcionIncidencias.isBlank()
                ? null : descripcionIncidencias.strip();
        return new PruebaRealizada(idPrueba, dniPaciente, modalidad, descripcion, fechaRealizacion, false,
                idCita, idSolicitud, idMedico, codigoTipoPrueba, incidencias);
    }

    public String getIdPrueba() { return idPrueba; }
    public String getDniPaciente() { return dniPaciente; }
    public ModalidadPrueba getModalidad() { return modalidad; }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getFechaRealizacion() { return fechaRealizacion; }
    public boolean isInformeDisponible() { return informeDisponible; }
    public String getIdCita() { return idCita; }
    public String getIdSolicitud() { return idSolicitud; }
    public String getIdMedico() { return idMedico; }
    public String getCodigoTipoPrueba() { return codigoTipoPrueba; }
    public String getDescripcionIncidencias() { return descripcionIncidencias; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PruebaRealizada)) return false;
        PruebaRealizada that = (PruebaRealizada) o;
        return Objects.equals(idPrueba, that.idPrueba);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPrueba);
    }
}
