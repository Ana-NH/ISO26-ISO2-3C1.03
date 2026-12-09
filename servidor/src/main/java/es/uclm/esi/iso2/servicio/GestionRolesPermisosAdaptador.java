package es.uclm.esi.iso2.servicio;

import java.util.List;

import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.PermisoDto;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.PermisosRolDto;
import es.uclm.esi.iso2.contratos.ResultadoPermisosRolDto;
import es.uclm.esi.iso2.contratos.ResultadoRolUsuarioDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.UsuarioAutenticableDto;

final class GestionRolesPermisosAdaptador implements GestionRolesPermisos {
    private final ServicioRolesPermisos servicio;
    private final String referencia;

    GestionRolesPermisosAdaptador(ServicioRolesPermisos servicio, String referencia) {
        this.servicio = servicio;
        this.referencia = referencia;
    }

    @Override
    public List<UsuarioAutenticableDto> consultarUsuarios() {
        return servicio.consultarUsuarios(referencia);
    }

    @Override
    public List<Rol> consultarRoles() {
        return servicio.consultarRoles(referencia);
    }

    @Override
    public List<PermisoDto> consultarCatalogoPermisos() {
        return servicio.consultarCatalogoPermisos(referencia);
    }

    @Override
    public PermisosRolDto consultarPermisosRol(Rol rol) {
        return servicio.consultarPermisosRol(referencia, rol);
    }

    @Override
    public ResultadoRolUsuarioDto cambiarRolUsuario(String idUsuario, Rol rol, long revisionEsperada) {
        return servicio.cambiarRolUsuario(referencia, idUsuario, rol, revisionEsperada);
    }

    @Override
    public ResultadoPermisosRolDto concederPermiso(Rol rol, PermisoFuncional permiso, long revisionEsperada) {
        return servicio.concederPermiso(referencia, rol, permiso, revisionEsperada);
    }

    @Override
    public ResultadoPermisosRolDto retirarPermiso(Rol rol, PermisoFuncional permiso, long revisionEsperada) {
        return servicio.retirarPermiso(referencia, rol, permiso, revisionEsperada);
    }
}
