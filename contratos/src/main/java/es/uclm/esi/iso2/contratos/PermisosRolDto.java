package es.uclm.esi.iso2.contratos;

import java.util.Objects;
import java.util.Set;

/**
 * La editabilidad corresponde al perfil. Para modificar un permiso, el cliente también
 * debe comprobar su elegibilidad, su aplicación y las restricciones adicionales del servidor.
 */
public record PermisosRolDto(
        Rol rol, Set<PermisoFuncional> permisos, boolean editable, long revision) {
    public PermisosRolDto {
        Objects.requireNonNull(rol);
        permisos = Set.copyOf(permisos);
        if (revision < 0) {
            throw new IllegalArgumentException("Revisión inválida.");
        }
    }
}
