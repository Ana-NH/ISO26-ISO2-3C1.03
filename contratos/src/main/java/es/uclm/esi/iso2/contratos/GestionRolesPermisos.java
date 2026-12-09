package es.uclm.esi.iso2.contratos;

import java.util.List;

public interface GestionRolesPermisos {
    List<UsuarioAutenticableDto> consultarUsuarios() throws ErrorRolesPermisos;
    List<Rol> consultarRoles() throws ErrorRolesPermisos;
    List<PermisoDto> consultarCatalogoPermisos() throws ErrorRolesPermisos;
    PermisosRolDto consultarPermisosRol(Rol rol) throws ErrorRolesPermisos;

    ResultadoRolUsuarioDto cambiarRolUsuario(
            String idUsuario, Rol rol, long revisionEsperada) throws ErrorRolesPermisos;
    ResultadoPermisosRolDto concederPermiso(
            Rol rol, PermisoFuncional permiso, long revisionEsperada) throws ErrorRolesPermisos;
    ResultadoPermisosRolDto retirarPermiso(
            Rol rol, PermisoFuncional permiso, long revisionEsperada) throws ErrorRolesPermisos;
}
