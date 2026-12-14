package es.uclm.esi.iso2.contratos;

/**
 * Contrato compartido de consulta de estadisticas de uso de recursos,
 * tiempos de espera y adherencia al seguimiento para el medico (CU11 / RF11).
 */
public interface GestionEstadisticasMedico {

    /**
     * Consulta las estadisticas agregadas de las solicitudes del medico autenticado.
     *
     * @param referenciaSesion referencia de sesion activa emitida en CU00
     * @param filtro criterios de filtrado de la consulta
     * @return resumen estadistico calculado en el servidor
     */
    EstadisticasSolicitudesMedicoDto consultarEstadisticasMedico(
            String referenciaSesion,
            FiltroEstadisticasMedicoDto filtro);
}