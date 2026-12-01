package es.uclm.esi.iso2;

import java.util.HashMap;
import java.util.Map;

import es.uclm.esi.iso2.modelo.Rol;
import es.uclm.esi.iso2.servicio.AutenticacionSSO;

public class AutenticacionSSOMock implements AutenticacionSSO {

    private final Map<String, Credencial> credenciales;

    public AutenticacionSSOMock() {
        credenciales = new HashMap<>();
        credenciales.put("12345678A", new Credencial("paciente123", Rol.PACIENTE));
        credenciales.put("87654321B", new Credencial("medico123", Rol.MEDICO));
        credenciales.put("11223344C", new Credencial("administrativo123", Rol.ADMINISTRATIVO));
        credenciales.put("44332211D", new Credencial("administrador123", Rol.ADMINISTRADOR));
    }

    @Override
    public Rol autenticar(String dni, String contrasena) {
        if (dni == null || dni.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException("El dni y la contraseña no pueden ser nulos ni estar en blanco");
        }

        Credencial credencial = credenciales.get(dni);
        if (credencial != null && credencial.contrasena().equals(contrasena)) {
            return credencial.rol();
        }
        return null;
    }

    private record Credencial(String contrasena, Rol rol) {
    }
}
