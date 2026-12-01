package es.uclm.esi.iso2.servicio;

import java.util.Objects;

import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.modelo.Rol;

public class AutenticacionSSOService implements AutenticacionSSO {

    private final ProveedorSSO proveedorSSO;

    public AutenticacionSSOService(ProveedorSSO proveedorSSO) {
        this.proveedorSSO = Objects.requireNonNull(proveedorSSO, "proveedorSSO no puede ser nulo");
    }

    @Override
    public Rol autenticar(String dni, String contrasena) {
        if (dni == null || dni.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException("El dni y la contraseña no pueden ser nulos ni estar en blanco");
        }

        return proveedorSSO.autenticar(dni, contrasena);
    }
}
