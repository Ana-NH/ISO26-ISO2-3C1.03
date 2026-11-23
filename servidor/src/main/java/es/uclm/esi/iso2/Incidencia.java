package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.Objects;

public class Incidencia {
    private final String idIncidencia;
    private final String dniPaciente;
    private final String descripcion;
    private final LocalDateTime fechaRegistro;
    private EstadoIncidencia estado;

    public Incidencia(String idIncidencia, String dniPaciente, String descripcion,
                      LocalDateTime fechaRegistro) {
        if (idIncidencia == null || idIncidencia.isBlank()) {
            throw new IllegalArgumentException("El idIncidencia no puede ser nulo ni estar en blanco");
        }
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripcion no puede ser nula ni estar en blanco");
        }
        if (fechaRegistro == null) {
            throw new IllegalArgumentException("La fechaRegistro no puede ser nula");
        }
        this.idIncidencia = idIncidencia;
        this.dniPaciente = dniPaciente;
        this.descripcion = descripcion;
        this.fechaRegistro = fechaRegistro;
        this.estado = EstadoIncidencia.ABIERTA;
    }

    public String getIdIncidencia() { return idIncidencia; }
    public String getDniPaciente() { return dniPaciente; }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public EstadoIncidencia getEstado() { return estado; }

    public void actualizarEstado(EstadoIncidencia nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo");
        }
        this.estado = nuevoEstado;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Incidencia)) return false;
        Incidencia that = (Incidencia) o;
        return Objects.equals(idIncidencia, that.idIncidencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idIncidencia);
    }
}