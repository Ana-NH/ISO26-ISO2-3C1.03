package es.uclm.esi.iso2.integracion;

import java.util.Optional;

import es.uclm.esi.iso2.contratos.Rol;

/**
 * Proporciona la identidad de la llamada desde el contexto de servidor.
 * La infraestructura de sesión debe validar vigencia y revocación en cada llamada.
 * Un proveedor inyectado en pruebas no acredita autenticación real.
 */
@FunctionalInterface
public interface IdentidadPaciente {

    Optional<Principal> identidadActual();

    record Principal(String dni, Rol rol) {
    }
}
