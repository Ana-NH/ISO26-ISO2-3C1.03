package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.Rol;

/** Provisión explícita por el ensamblador del entorno simulado. No contiene credenciales. */
public record SemillaSeguridad(List<Identidad> identidades) {
    public SemillaSeguridad {
        identidades = List.copyOf(identidades);
    }

    /**
     * Los vínculos son claves canónicas acreditadas en el contexto de la composición.
     * El ensamblador acredita el login SSO contra el proveedor de su entorno.
     */
    public record Identidad(String idUsuario, String etiqueta, String loginCanonico,
            boolean habilitado, boolean vinculoSsoVerificado, Rol rol,
            String dniPaciente, String claveProfesional, boolean vinculoAdministrativo) {
        public Identidad {
            Objects.requireNonNull(rol);
        }
    }
}
