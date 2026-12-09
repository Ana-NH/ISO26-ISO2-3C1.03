package es.uclm.esi.iso2.modelo;

import java.time.LocalDateTime;
import java.util.Objects;

public class Notificacion {
    private final String idNotificacion;
    private final String dniPaciente;
    private final TipoNotificacion tipo;
    private final String mensaje;
    private final LocalDateTime fechaEnvio;
    private boolean leida;

    public Notificacion(String idNotificacion, String dniPaciente, TipoNotificacion tipo,
                        String mensaje, LocalDateTime fechaEnvio) {
        if (idNotificacion == null || idNotificacion.isBlank()) {
            throw new IllegalArgumentException("El idNotificacion no puede ser nulo ni estar en blanco");
        }
        if (dniPaciente == null || dniPaciente.isBlank()) {
            throw new IllegalArgumentException("El dniPaciente no puede ser nulo ni estar en blanco");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de notificación no puede ser nulo");
        }
        if (mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException("El mensaje no puede ser nulo ni estar en blanco");
        }
        if (fechaEnvio == null) {
            throw new IllegalArgumentException("La fechaEnvio no puede ser nula");
        }
        this.idNotificacion = idNotificacion;
        this.dniPaciente = dniPaciente;
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.fechaEnvio = fechaEnvio;
        this.leida = false;
    }

    public String getIdNotificacion() { return idNotificacion; }
    public String getDniPaciente() { return dniPaciente; }
    public TipoNotificacion getTipo() { return tipo; }
    public String getMensaje() { return mensaje; }
    public LocalDateTime getFechaEnvio() { return fechaEnvio; }
    public boolean isLeida() { return leida; }

    public void marcarComoLeida() {
        this.leida = true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Notificacion)) return false;
        Notificacion that = (Notificacion) o;
        return Objects.equals(idNotificacion, that.idNotificacion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idNotificacion);
    }
}
