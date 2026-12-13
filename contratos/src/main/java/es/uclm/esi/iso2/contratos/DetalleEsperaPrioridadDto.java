package es.uclm.esi.iso2.contratos;

/**
 * Cada contador de fechas cuenta solicitudes distintas de la prioridad indicada.
 * Puede haber una fecha programada sin realización. La realización usa la fecha de registro de CU10.
 */
public record DetalleEsperaPrioridadDto(PrioridadDto prioridad, long solicitudes,
        long conFechaSolicitud, long conFechaProgramada, long conFechaRealizacion) {
}
