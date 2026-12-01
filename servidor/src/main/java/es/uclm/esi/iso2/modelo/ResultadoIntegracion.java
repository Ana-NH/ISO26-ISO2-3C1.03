package es.uclm.esi.iso2.modelo;

import java.util.Objects;

public class ResultadoIntegracion {

    private final boolean exito;
    private final EstadoIntegracion estado;
    private final String mensaje;

    public ResultadoIntegracion(boolean exito, EstadoIntegracion estado, String mensaje) {
        this.exito = exito;
        this.estado = Objects.requireNonNull(estado, "El estado no puede ser nulo");
        this.mensaje = Objects.requireNonNull(mensaje, "El mensaje no puede ser nulo");
    }

    public boolean isExito() {
        return exito;
    }

    public EstadoIntegracion getEstado() {
        return estado;
    }

    public String getMensaje() {
        return mensaje;
    }
}
