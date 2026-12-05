package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.Objects;

public class Cita {
    private final String idCita;
    private final String dniPaciente;
    private final LocalDateTime fecha;
    private final String tipoPrueba;
    private final String idSolicitud;
    private final String idHueco;
    private EstadoCita estado;
    private String motivoCambioPendiente;

    public Cita(String idCita, String dniPaciente, LocalDateTime fecha, String tipoPrueba) {
        this(idCita, dniPaciente, fecha, tipoPrueba, null, null);
    }

    public Cita(String idCita, String dniPaciente, LocalDateTime fecha, String tipoPrueba,
                String idSolicitud, String idHueco) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("El idCita no puede ser nulo ni estar en blanco");
        }
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula");
        }
        if (tipoPrueba == null || tipoPrueba.isBlank()) {
            throw new IllegalArgumentException("El tipoPrueba no puede ser nulo ni estar en blanco");
        }
        if ((idSolicitud == null) != (idHueco == null)
                || (idSolicitud != null && (idSolicitud.isBlank() || idHueco.isBlank()))) {
            throw new IllegalArgumentException("La solicitud y el hueco deben informarse juntos y sin blancos");
        }
        this.idCita = idCita;
        this.dniPaciente = dniPaciente;
        this.fecha = fecha;
        this.tipoPrueba = tipoPrueba;
        this.idSolicitud = idSolicitud;
        this.idHueco = idHueco;
        this.estado = EstadoCita.PROGRAMADA;
    }

    public Cita(Cita original) {
        this(original.idCita, original.dniPaciente, original.fecha, original.tipoPrueba,
                original.idSolicitud, original.idHueco);
        this.estado = original.estado;
        this.motivoCambioPendiente = original.motivoCambioPendiente;
    }

    public String getIdCita() { return idCita; }
    public String getDniPaciente() { return dniPaciente; }
    public LocalDateTime getFecha() { return fecha; }
    public String getTipoPrueba() { return tipoPrueba; }
    public String getIdSolicitud() { return idSolicitud; }
    public String getIdHueco() { return idHueco; }
    public EstadoCita getEstado() { return estado; }
    public String getMotivoCambioPendiente() { return motivoCambioPendiente; }

    public void registrarSolicitudCambio(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo es obligatorio.");
        }
        setEstado(EstadoCita.CAMBIO_SOLICITADO);
        motivoCambioPendiente = motivo;
    }

    public void setEstado(EstadoCita estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo");
        }
        this.estado = estado;
        if (estado != EstadoCita.CAMBIO_SOLICITADO) {
            motivoCambioPendiente = null;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cita)) return false;
        Cita cita = (Cita) o;
        return Objects.equals(idCita, cita.idCita);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idCita);
    }
}
