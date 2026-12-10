package es.uclm.esi.iso2.cliente.modelo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import es.uclm.esi.iso2.contratos.PermisoDto;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.PermisosRolDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.UsuarioAutenticableDto;

/** Datos de presentación de una activación de CU18, confinados al EDT. */
public final class EstadoRolesPermisos {
    private List<UsuarioAutenticableDto> usuarios = List.of();
    private List<Rol> roles = List.of();
    private Set<String> etiquetasRepetidas = Set.of();
    private List<PermisoDto> catalogo = List.of();
    private PermisosRolDto perfil;
    private UsuarioAutenticableDto usuario;
    private Rol destino;
    private Rol rol;
    private PermisoDto permiso;

    public List<UsuarioAutenticableDto> usuarios() { return usuarios; }
    public List<Rol> roles() { return roles; }
    public List<PermisoDto> catalogo() { return catalogo; }
    public PermisosRolDto perfil() { return perfil; }
    public UsuarioAutenticableDto usuario() { return usuario; }
    public Rol destino() { return destino; }
    public Rol rol() { return rol; }
    public PermisoDto permiso() { return permiso; }

    public void cargarUsuarios(List<UsuarioAutenticableDto> datos) {
        String id = usuario == null ? null : usuario.idUsuario();
        usuarios = List.copyOf(datos);
        var etiquetas = new HashSet<String>();
        var repetidas = new HashSet<String>();
        for (var fila : usuarios) {
            if (!etiquetas.add(fila.etiqueta())) {
                repetidas.add(fila.etiqueta());
            }
        }
        etiquetasRepetidas = Set.copyOf(repetidas);
        seleccionarUsuario(id);
    }

    public void actualizarUsuario(UsuarioAutenticableDto actualizado) {
        cargarUsuarios(usuarios.stream().map(fila -> fila.idUsuario().equals(actualizado.idUsuario())
                ? actualizado : fila).toList());
        destino = null;
    }

    public void cargarRoles(List<Rol> datos) {
        roles = List.copyOf(datos);
        if (rol != null && !roles.contains(rol)) {
            seleccionarRol(null);
        }
        if (destino != null && !roles.contains(destino)) {
            destino = null;
        }
    }

    public void cargarCatalogo(List<PermisoDto> datos) {
        catalogo = List.copyOf(datos);
        seleccionarPermiso(permiso == null ? null : permiso.permiso());
    }

    public void cargarPerfil(PermisosRolDto datos) {
        perfil = datos;
    }

    public void seleccionarUsuario(String id) {
        usuario = id == null ? null : usuarios.stream().filter(fila -> fila.idUsuario().equals(id))
                .findFirst().orElse(null);
        destino = null;
    }

    public void seleccionarDestino(Rol nuevoDestino) {
        destino = nuevoDestino;
    }

    public void seleccionarRol(Rol nuevoRol) {
        rol = nuevoRol;
        perfil = null;
        permiso = null;
    }

    public void seleccionarPermiso(PermisoFuncional seleccionado) {
        permiso = catalogo.stream().filter(fila -> fila.permiso() == seleccionado).findFirst().orElse(null);
    }

    public String identificadorVisible(UsuarioAutenticableDto fila) {
        return etiquetasRepetidas.contains(fila.etiqueta()) ? fila.idUsuario() : "";
    }

    public boolean puedeCambiarRol() {
        return usuario != null && usuario.habilitado() && destino != usuario.rol() && destino != null && roles.contains(destino)
                && usuarios.stream().filter(fila -> fila.idUsuario().equals(usuario.idUsuario())).count() == 1;
    }

    public boolean puedeEditarPermiso(boolean conceder) {
        return rol != null && perfil != null && perfil.rol() == rol && perfil.editable()
                && permiso != null && permiso.aplicado() && permiso.rolesElegibles().contains(rol)
                && perfil.permisos().contains(permiso.permiso()) != conceder
                && (conceder || !permiso.esencial());
    }
}
