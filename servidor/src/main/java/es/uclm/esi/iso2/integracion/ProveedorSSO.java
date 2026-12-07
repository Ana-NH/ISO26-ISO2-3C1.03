package es.uclm.esi.iso2.integracion;

import es.uclm.esi.iso2.contratos.Rol;

public interface ProveedorSSO {

    Rol autenticar(String dni, String contrasena);
}
