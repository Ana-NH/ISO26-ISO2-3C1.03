package es.uclm.esi.iso2.contratos;

import java.util.Objects;

public record UsuarioAutenticableDto(
        String idUsuario, String etiqueta, Rol rol, boolean habilitado, long revision) {
    public UsuarioAutenticableDto {
        Objects.requireNonNull(idUsuario);
        Objects.requireNonNull(etiqueta);
        Objects.requireNonNull(rol);
        if (idUsuario.isBlank() || etiqueta.isBlank() || revision < 0) {
            throw new IllegalArgumentException("Usuario o revisión inválidos.");
        }
    }
}
