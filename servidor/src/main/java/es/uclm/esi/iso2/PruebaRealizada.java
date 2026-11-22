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

    public PruebaRealizada(String idPrueba, String dniPaciente, ModalidadPrueba modalidad,
                           String descripcion, LocalDateTime fechaRealizacion,
                           boolean informeDisponible) {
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
    }

    public String getIdPrueba() { return idPrueba; }
    public String getDniPaciente() { return dniPaciente; }
    public ModalidadPrueba getModalidad() { return modalidad; }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getFechaRealizacion() { return fechaRealizacion; }
    public boolean isInformeDisponible() { return informeDisponible; }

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