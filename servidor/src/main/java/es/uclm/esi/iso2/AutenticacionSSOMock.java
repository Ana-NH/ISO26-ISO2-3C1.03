package es.uclm.esi.iso2;

import java.util.Map;

public class AutenticacionSSOMock implements AutenticacionSSO {

    private static final Map<String, UsuarioPrueba> USUARIOS = Map.of(
            "12345678A", new UsuarioPrueba("paciente123", "Paciente"),
            "87654321B", new UsuarioPrueba("medico123", "Medico"),
            "11223344C", new UsuarioPrueba("administrativo123", "Administrativo"),
            "44332211D", new UsuarioPrueba("administrador123", "Administrador"));

    @Override
    public String autenticar(String dni, String contrasena) {
        if (dni == null || contrasena == null) {
            return null;
        }

        UsuarioPrueba usuario = USUARIOS.get(dni);
        if (usuario != null && usuario.contrasena().equals(contrasena)) {
            return usuario.rol();
        }
        return null;
    }

    private record UsuarioPrueba(String contrasena, String rol) {
    }
}
