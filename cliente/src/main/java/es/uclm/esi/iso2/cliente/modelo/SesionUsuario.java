package es.uclm.esi.iso2.cliente.modelo;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.Rol;

public record SesionUsuario(Rol rol) {

    public SesionUsuario {
        Objects.requireNonNull(rol, "rol no puede ser nulo");
    }
}
