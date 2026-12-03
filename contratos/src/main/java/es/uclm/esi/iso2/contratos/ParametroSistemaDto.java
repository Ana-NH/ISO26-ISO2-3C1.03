package es.uclm.esi.iso2.contratos;

/**
 * Objeto de transferencia de datos para un parámetro de configuración del sistema (CU17 / RF17).
 */
public record ParametroSistemaDto(
        String clave,
        String valor,
        String descripcion,
        String categoria) {
}