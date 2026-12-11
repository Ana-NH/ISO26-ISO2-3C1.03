package es.uclm.esi.iso2.servicio;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.Rol;

record InstantaneaPrivilegios(Map<String, UsuarioAutenticable> porId,
        Map<String, String> idPorLogin, Map<Rol, PerfilPermisosRol> perfiles) {
    InstantaneaPrivilegios {
        porId = Map.copyOf(porId);
        idPorLogin = Map.copyOf(idPorLogin);
        perfiles = Map.copyOf(perfiles);
    }

    Optional<UsuarioAutenticable> usuario(String idUsuario) {
        return Optional.ofNullable(porId.get(idUsuario));
    }

    Optional<UsuarioAutenticable> porLogin(String loginCanonico) {
        return Optional.ofNullable(idPorLogin.get(loginCanonico)).flatMap(this::usuario);
    }

    List<UsuarioAutenticable> usuarios() {
        return porId.values().stream().sorted(Comparator.comparing(UsuarioAutenticable::idUsuario)).toList();
    }

    PerfilPermisosRol perfil(Rol rol) {
        return perfiles.get(rol);
    }
}
