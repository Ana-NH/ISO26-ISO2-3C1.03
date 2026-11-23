package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.Objects;

public class EncuestaSatisfaccion {
    private final String idEncuesta;
    private final String dniPaciente;
    private final int puntuacion;
    private final String comentario;
    private final LocalDateTime fechaEnvio;

    public EncuestaSatisfaccion(String idEncuesta, String dniPaciente, int puntuacion,
                                String comentario, LocalDateTime fechaEnvio) {
        if (idEncuesta == null || idEncuesta.isBlank()) {
            throw new IllegalArgumentException("El idEncuesta no puede ser nulo ni estar en blanco");
        }
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco");
        }
        if (puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException("La puntuacion debe estar entre 1 y 5");
        }
        if (comentario == null) {
            throw new IllegalArgumentException("El comentario no puede ser nulo");
        }
        if (fechaEnvio == null) {
            throw new IllegalArgumentException("La fechaEnvio no puede ser nula");
        }
        this.idEncuesta = idEncuesta;
        this.dniPaciente = dniPaciente;
        this.puntuacion = puntuacion;
        this.comentario = comentario;
        this.fechaEnvio = fechaEnvio;
    }

    public String getIdEncuesta() { return idEncuesta; }
    public String getDniPaciente() { return dniPaciente; }
    public int getPuntuacion() { return puntuacion; }
    public String getComentario() { return comentario; }
    public LocalDateTime getFechaEnvio() { return fechaEnvio; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EncuestaSatisfaccion)) return false;
        EncuestaSatisfaccion that = (EncuestaSatisfaccion) o;
        return Objects.equals(idEncuesta, that.idEncuesta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idEncuesta);
    }
}