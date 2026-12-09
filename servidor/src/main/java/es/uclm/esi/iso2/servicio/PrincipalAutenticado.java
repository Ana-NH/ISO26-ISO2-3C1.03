package es.uclm.esi.iso2.servicio;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.Rol;

record PrincipalAutenticado(String idUsuario, String loginCanonico, Rol rol) {
    PrincipalAutenticado {
        Objects.requireNonNull(idUsuario);
        Objects.requireNonNull(loginCanonico);
        Objects.requireNonNull(rol);
    }
}
