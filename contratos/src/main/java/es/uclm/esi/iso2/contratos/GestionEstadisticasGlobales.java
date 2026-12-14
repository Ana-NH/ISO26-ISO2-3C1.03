package es.uclm.esi.iso2.contratos;

/**
 * Contrato compartido del CU21.
 * Permite al administrador generar estadísticas
 * globales y reportes de uso del sistema.
 */
public interface GestionEstadisticasGlobales {

    EstadisticasGlobalesDto generarEstadisticas();
}