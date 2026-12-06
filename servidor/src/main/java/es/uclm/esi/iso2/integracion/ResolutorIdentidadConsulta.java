package es.uclm.esi.iso2.integracion;

import java.util.Optional;

/**
 * Frontera de integración con una fuente de confianza
 * para resolver la identidad médica autorizada en CU08.
 */
public interface ResolutorIdentidadConsulta {

    /**
     * Resuelve el identificador profesional autorizado
     * para consultar las solicitudes propias.
     *
     * @param dniAutenticado DNI autenticado por el servidor
     * @return identificador profesional autorizado o
     *         un Optional vacío si no existe autorización
     */
    Optional<String> resolverIdMedicoSolicitudes(
            String dniAutenticado);

    /**
     * Resuelve el identificador de la agenda propia
     * autorizada para su consulta.
     *
     * @param dniAutenticado DNI autenticado por el servidor
     * @return identificador de agenda autorizado o
     *         un Optional vacío si no existe autorización
     */
    Optional<String> resolverIdMedicoAgenda(
            String dniAutenticado);
}