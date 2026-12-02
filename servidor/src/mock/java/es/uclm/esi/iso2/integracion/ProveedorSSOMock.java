package es.uclm.esi.iso2.integracion;

import java.util.HashMap;
import java.util.Map;

import es.uclm.esi.iso2.contratos.Rol;

public class ProveedorSSOMock implements ProveedorSSO {

    private final Map<String, Credencial> credenciales;

    public ProveedorSSOMock() {
        credenciales = new HashMap<>();
        credenciales.put("12345678A", new Credencial("paciente123", Rol.PACIENTE));
        credenciales.put("87654321B", new Credencial("medico123", Rol.MEDICO));
        credenciales.put("11223344C", new Credencial("administrativo123", Rol.ADMINISTRATIVO));
        credenciales.put("44332211D", new Credencial("administrador123", Rol.ADMINISTRADOR));
    }

    @Override
    public Rol autenticar(String dni, String contrasena) {
        Credencial credencial = credenciales.get(dni);
        if (credencial != null && credencial.contrasena().equals(contrasena)) {
            return credencial.rol();
        }
        return null;
    }

    private record Credencial(String contrasena, Rol rol) {
    }
}
