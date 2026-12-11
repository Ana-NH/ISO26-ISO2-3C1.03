package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public record ResultadoRolUsuarioDto(
        EstadoModificacion estado, UsuarioAutenticableDto usuario) {
    public ResultadoRolUsuarioDto {
        Objects.requireNonNull(estado);
        Objects.requireNonNull(usuario);
    }
}
