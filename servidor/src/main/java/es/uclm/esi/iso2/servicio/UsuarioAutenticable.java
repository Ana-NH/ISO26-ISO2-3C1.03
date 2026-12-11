package es.uclm.esi.iso2.servicio;

import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.UsuarioAutenticableDto;

record UsuarioAutenticable(String idUsuario, String etiqueta, String loginCanonico,
        boolean habilitado, boolean vinculoSsoVerificado, Rol rol,
        String dniPaciente, String claveProfesional, boolean vinculoAdministrativo, long revision) {

    UsuarioAutenticable {
        if (!idValido(idUsuario) || !textoCanonico(etiqueta) || !textoCanonico(loginCanonico)
                || (dniPaciente != null && !textoCanonico(dniPaciente))
                || (claveProfesional != null && !textoCanonico(claveProfesional)) || revision < 0) {
            throw new IllegalArgumentException("La identidad provisionada contiene valores inválidos.");
        }
        Objects.requireNonNull(rol);
    }

    static boolean idValido(String id) {
        if (id == null || id.length() != 36) {
            return false;
        }
        try {
            return UUID.fromString(id).toString().equals(id);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean textoCanonico(String texto) {
        return texto != null && !texto.isBlank() && texto.equals(texto.strip());
    }

    boolean admiteRol(Rol destino) {
        return habilitado && switch (destino) {
            case PACIENTE -> dniPaciente != null;
            case MEDICO -> claveProfesional != null;
            case ADMINISTRATIVO -> vinculoAdministrativo;
            case ADMINISTRADOR -> vinculoSsoVerificado;
        };
    }

    UsuarioAutenticable conRol(Rol nuevo) {
        if (rol == nuevo || !admiteRol(nuevo)) {
            throw new IllegalArgumentException("La transición de rol no es válida.");
        }
        return new UsuarioAutenticable(idUsuario, etiqueta, loginCanonico, habilitado,
                vinculoSsoVerificado, nuevo, dniPaciente, claveProfesional, vinculoAdministrativo,
                Math.incrementExact(revision));
    }

    UsuarioAutenticableDto dto() {
        return new UsuarioAutenticableDto(idUsuario, etiqueta, rol, habilitado, revision);
    }
}
