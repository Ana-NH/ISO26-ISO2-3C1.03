package es.uclm.esi.iso2.contratos;

/**
 * Desglose de tiempos de espera de las solicitudes del medico agrupado por prioridad.
 */
public record DetalleTiempoEsperaMedicoDto(
        PrioridadDto prioridad,
        int totalSolicitudes,
        int solicitudesCitadas,
        int solicitudesRealizadas,
        double mediaDiasHastaCita,
        double mediaDiasHastaRealizacion,
        long maximoDiasEspera) {
}