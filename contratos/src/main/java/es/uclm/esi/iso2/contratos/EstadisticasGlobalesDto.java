package es.uclm.esi.iso2.contratos;

import java.util.Map;

/**
 * Resultado agregado de las estadísticas globales
 * y reportes de uso del sistema (CU21 / RF21).
 */
public record EstadisticasGlobalesDto(
        long totalSolicitudes,
        long solicitudesPendientes,
        long solicitudesCitadas,
        long solicitudesRealizadas,
        long totalCitas,
        long citasCanceladas,
        long totalPruebasRealizadas,
        long huecosDisponibles,
        long huecosOcupados,
        long huecosBloqueados,
        double porcentajeOcupacion,
        double tasaCancelacion,
        Map<String, Long> solicitudesPorPrioridad,
        Map<String, Long> pruebasPorTipo) {

    public EstadisticasGlobalesDto {
        solicitudesPorPrioridad =
                Map.copyOf(solicitudesPorPrioridad);

        pruebasPorTipo =
                Map.copyOf(pruebasPorTipo);
    }
}