package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public record ResultadoPermisosRolDto(
        EstadoModificacion estado, PermisosRolDto perfil) {
    public ResultadoPermisosRolDto {
        Objects.requireNonNull(estado);
        Objects.requireNonNull(perfil);
    }
}
