package es.uclm.esi.iso2.contratos;

import java.util.Objects;
import java.util.Set;

/**
 * La elegibilidad y la aplicación son condiciones de edición, junto al perfil editable
 * y a las restricciones adicionales que el servidor comprueba en cada modificación.
 */
public record PermisoDto(
        PermisoFuncional permiso, Set<Rol> rolesElegibles, boolean esencial, boolean aplicado) {
    public PermisoDto {
        Objects.requireNonNull(permiso);
        rolesElegibles = Set.copyOf(rolesElegibles);
        if (rolesElegibles.isEmpty()) {
            throw new IllegalArgumentException("El permiso debe tener un rol elegible.");
        }
    }
}
