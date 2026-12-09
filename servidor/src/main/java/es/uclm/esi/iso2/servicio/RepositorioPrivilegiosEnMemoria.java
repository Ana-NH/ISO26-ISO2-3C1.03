package es.uclm.esi.iso2.servicio;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import es.uclm.esi.iso2.contratos.Rol;

/** Prepara instantáneas de privilegios. El estado de seguridad realiza la publicación. */
final class RepositorioPrivilegiosEnMemoria {
    InstantaneaPrivilegios inicial(SemillaSeguridad semilla) {
        var usuarios = new HashMap<String, UsuarioAutenticable>();
        var logins = new HashMap<String, String>();
        Set<String> pacientes = new HashSet<>();
        Set<String> profesionales = new HashSet<>();

        for (var identidad : semilla.identidades()) {
            var usuario = new UsuarioAutenticable(identidad.idUsuario(), identidad.etiqueta(),
                    identidad.loginCanonico(), identidad.habilitado(), identidad.vinculoSsoVerificado(),
                    identidad.rol(), identidad.dniPaciente(), identidad.claveProfesional(),
                    identidad.vinculoAdministrativo(), 0);
            if (usuarios.putIfAbsent(usuario.idUsuario(), usuario) != null
                    || logins.putIfAbsent(usuario.loginCanonico(), usuario.idUsuario()) != null
                    || duplicado(pacientes, usuario.dniPaciente())
                    || duplicado(profesionales, usuario.claveProfesional())) {
                throw new IllegalArgumentException("La semilla contiene identidades o vínculos duplicados.");
            }
            if ((usuario.habilitado() && !usuario.admiteRol(usuario.rol()))
                    || (usuario.rol() == Rol.ADMINISTRADOR && !usuario.vinculoSsoVerificado())) {
                throw new IllegalArgumentException("La semilla contiene una asignación inicial incoherente.");
            }
        }

        var perfiles = new EnumMap<Rol, PerfilPermisosRol>(Rol.class);
        for (Rol rol : Rol.values()) {
            perfiles.put(rol, new PerfilPermisosRol(rol, PoliticaAutorizacion.permisosIniciales(rol), 0));
        }
        var inicial = new InstantaneaPrivilegios(usuarios, logins, perfiles);
        if (!tieneAdministradorOperativo(inicial)) {
            throw new IllegalArgumentException("La semilla requiere un administrador operativo.");
        }
        return inicial;
    }

    InstantaneaPrivilegios prepararRol(InstantaneaPrivilegios origen, UsuarioAutenticable usuario) {
        var usuarios = new HashMap<>(origen.porId());
        usuarios.put(usuario.idUsuario(), usuario);
        return new InstantaneaPrivilegios(usuarios, origen.idPorLogin(), origen.perfiles());
    }

    InstantaneaPrivilegios prepararPerfil(InstantaneaPrivilegios origen, PerfilPermisosRol perfil) {
        var perfiles = new EnumMap<>(origen.perfiles());
        perfiles.put(perfil.rol(), perfil);
        return new InstantaneaPrivilegios(origen.porId(), origen.idPorLogin(), perfiles);
    }

    boolean tieneAdministradorOperativo(InstantaneaPrivilegios privilegios) {
        return privilegios.perfil(Rol.ADMINISTRADOR).permisos().containsAll(PoliticaAutorizacion.ESENCIALES)
                && privilegios.porId().values().stream().anyMatch(usuario -> usuario.rol() == Rol.ADMINISTRADOR
                        && usuario.admiteRol(Rol.ADMINISTRADOR));
    }

    private static boolean duplicado(Set<String> claves, String clave) {
        return clave != null && !claves.add(clave);
    }
}
