package es.uclm.esi.iso2.contratos;

import java.util.List;

/** Operaciones de gestión de integraciones hospitalarias disponibles para el cliente. */
public interface GestionIntegraciones {

    /**
     * Registra una integración con estado inicial {@link EstadoIntegracionDto#PENDIENTE}.
     *
     * @return la integración registrada
     * @throws SecurityException si el actor no tiene el rol ADMINISTRADOR
     * @throws IllegalArgumentException si el identificador o el endpoint son inválidos, o el identificador ya existe
     * @throws NullPointerException si la configuración o alguno de sus enumerados es nulo
     */
    IntegracionDto registrarIntegracion(Rol rolActor, ConfiguracionIntegracionDto configuracion);

    /**
     * Verifica la conexión y actualiza el estado según el resultado recibido.
     * Devuelve {@link EstadoIntegracionDto#ACTIVA} si la verificación tiene éxito
     * o {@link EstadoIntegracionDto#ERROR_CONEXION} si falla.
     *
     * @return el resultado de la verificación y el estado actualizado
     * @throws SecurityException si el actor no tiene el rol ADMINISTRADOR
     * @throws IllegalArgumentException si el identificador es nulo, está en blanco o no existe
     * @throws NullPointerException si la integración externa devuelve un resultado nulo
     */
    ResultadoIntegracionDto activarYVerificar(Rol rolActor, String idIntegracion);

    /**
     * Deshabilita la integración indicada.
     *
     * @return el estado actualizado de la integración
     * @throws SecurityException si el actor no tiene el rol ADMINISTRADOR
     * @throws IllegalArgumentException si el identificador es nulo, está en blanco o no existe
     */
    EstadoIntegracionDto deshabilitarIntegracion(Rol rolActor, String idIntegracion);

    /**
     * Consulta una instantánea defensiva e inmutable de las integraciones registradas.
     * Devuelve una lista vacía si no hay integraciones registradas.
     *
     * @return las integraciones registradas
     * @throws SecurityException si el actor no tiene el rol ADMINISTRADOR
     */
    List<IntegracionDto> consultarIntegraciones(Rol rolActor);
}
