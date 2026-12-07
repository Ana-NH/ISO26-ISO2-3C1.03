package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.Objects;

public class Cita {
    private final String idCita;
    private final String dniPaciente;
    private final LocalDateTime fecha;
    private final String tipoPrueba;
    private EstadoCita estado;

    public Cita(String idCita, String dniPaciente, LocalDateTime fecha, String tipoPrueba) {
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
        this.idCita = idCita;
        this.dniPaciente = dniPaciente;
        this.fecha = fecha;
        this.tipoPrueba = tipoPrueba;
        this.estado = EstadoCita.PROGRAMADA;
    }

    public String getIdCita() { return idCita; }
    public String getDniPaciente() { return dniPaciente; }
    public LocalDateTime getFecha() { return fecha; }
    public String getTipoPrueba() { return tipoPrueba; }
    public EstadoCita getEstado() { return estado; }

    public void setEstado(EstadoCita estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo");
        }
        this.estado = estado;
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