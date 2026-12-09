package es.uclm.esi.iso2.servicio;

import java.util.Objects;
import java.util.Set;

import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.PermisosRolDto;
import es.uclm.esi.iso2.contratos.Rol;

record PerfilPermisosRol(Rol rol, Set<PermisoFuncional> permisos, long revision) {
    PerfilPermisosRol {
        Objects.requireNonNull(rol);
        permisos = Set.copyOf(permisos);
        if (revision < 0) {
            throw new IllegalArgumentException("Revisión inválida.");
        }
    }

    boolean editable() {
        return rol != Rol.ADMINISTRADOR;
    }

    PerfilPermisosRol conPermisos(Set<PermisoFuncional> nuevos) {
        if (!editable() || permisos.equals(nuevos)) {
            throw new IllegalArgumentException("El perfil no admite esta modificación.");
        }
        return new PerfilPermisosRol(rol, nuevos, Math.incrementExact(revision));
    }

    PermisosRolDto dto() {
        return new PermisosRolDto(rol, permisos, editable(), revision);
    }
}
