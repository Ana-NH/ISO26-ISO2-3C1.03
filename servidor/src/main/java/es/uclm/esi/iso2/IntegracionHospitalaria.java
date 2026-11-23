package es.uclm.esi.iso2;

import java.util.Map;

/**
 * CU20 - Integrar el sistema con otros sistemas hospitalarios.
 *
 * Define las operaciones necesarias para gestionar las
 * integraciones con sistemas externos del hospital.
 *
 * Actor principal: Administrador del Sistema.
 */
public interface IntegracionHospitalaria {

    /**
     * Registra una nueva integración hospitalaria.
     * La integración se crea inicialmente deshabilitada.
     *
     * @param tipo Sistema hospitalario que se desea registrar.
     * @throws IllegalArgumentException si el tipo es nulo
     *         o ya existe una integración registrada.
     */
    void registrarIntegracion(TipoSistemaHospitalario tipo);

    /**
     * Consulta todas las integraciones registradas y sus estados.
     *
     * @return Mapa no modificable que relaciona cada sistema
     *         hospitalario con su estado actual.
     */
    Map<TipoSistemaHospitalario, EstadoIntegracion> listarIntegraciones();

    /**
     * Consulta el estado de una integración hospitalaria.
     *
     * @param tipo Sistema hospitalario que se desea consultar.
     * @return Estado actual de la integración.
     * @throws IllegalArgumentException si el tipo es nulo
     *         o la integración no está registrada.
     */
    EstadoIntegracion consultarEstado(TipoSistemaHospitalario tipo);

    /**
     * Habilita una integración hospitalaria registrada.
     * Si ya está habilitada, mantiene su estado.
     *
     * @param tipo Sistema hospitalario que se desea habilitar.
     * @throws IllegalArgumentException si el tipo es nulo
     *         o la integración no está registrada.
     */
    void habilitarIntegracion(TipoSistemaHospitalario tipo);

    /**
     * Deshabilita una integración hospitalaria registrada.
     * Si ya está deshabilitada, mantiene su estado.
     *
     * @param tipo Sistema hospitalario que se desea deshabilitar.
     * @throws IllegalArgumentException si el tipo es nulo
     *         o la integración no está registrada.
     */
    void deshabilitarIntegracion(TipoSistemaHospitalario tipo);

    /**
     * Comprueba la disponibilidad de una integración.
     *
     * En la implementación Mock, devuelve true si la
     * integración está habilitada y false si está
     * deshabilitada. No realiza conexiones reales.
     *
     * @param tipo Sistema hospitalario que se desea comprobar.
     * @return true si la integración simulada está disponible;
     *         false si está deshabilitada.
     * @throws IllegalArgumentException si el tipo es nulo
     *         o la integración no está registrada.
     */
    boolean probarConexion(TipoSistemaHospitalario tipo);
}
