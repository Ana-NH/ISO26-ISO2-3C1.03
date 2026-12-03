package es.uclm.esi.iso2.contratos;

/** Estados de integración intercambiados entre cliente y servidor. */
public enum EstadoIntegracionDto {
    PENDIENTE,
    ACTIVA,
    ERROR_CONEXION,
    DESHABILITADA
}
