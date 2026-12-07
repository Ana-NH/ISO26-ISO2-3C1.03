package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/** Datos de una solicitud pendiente necesarios para la citación administrativa. */
public record SolicitudPendienteDto(
        String idSolicitud,
        String dniPaciente,
        String idMedicoSolicitante,
        String codigoTipoPrueba,
        PrioridadDto prioridad,
        LocalDateTime fechaSolicitud) {
}
