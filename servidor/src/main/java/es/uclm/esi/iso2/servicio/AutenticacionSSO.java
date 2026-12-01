package es.uclm.esi.iso2.servicio;

import es.uclm.esi.iso2.modelo.Rol;

public interface AutenticacionSSO {

    /**
     * Autentica a un usuario contra el SSO corporativo del hospital.
     *
     * @param dni DNI del usuario (no nulo ni en blanco).
     * @param contrasena Contraseña del usuario (no nula ni en blanco).
     * @return El {@link Rol} del usuario si las credenciales son válidas, o {@code null} si son incorrectas.
     * @throws IllegalArgumentException si el dni o la contraseña son nulos o están en blanco.
     */
    Rol autenticar(String dni, String contrasena);
}
