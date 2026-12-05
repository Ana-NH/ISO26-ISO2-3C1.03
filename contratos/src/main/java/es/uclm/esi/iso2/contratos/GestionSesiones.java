package es.uclm.esi.iso2.contratos;

import java.util.Optional;

/** Gestión de sesiones independiente del contrato de autenticación de CU00. */
public interface GestionSesiones {

    /** Devuelve una sesión nueva, o vacío si las credenciales se rechazan. */
    Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena);

    /** Revoca la referencia. Cerrar una referencia ausente o ya revocada no tiene efecto. */
    void cerrarSesion(String referencia);
}
