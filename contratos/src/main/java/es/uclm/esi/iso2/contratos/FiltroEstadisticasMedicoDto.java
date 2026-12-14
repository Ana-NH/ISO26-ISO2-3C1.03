package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;

/**
 * Filtro de consulta de estadisticas de solicitudes del medico (CU11 / RF11).
 *
 * @param idMedico identificador profesional del medico solicitado
 * @param fechaDesde fecha inicial opcional (inclusive)
 * @param fechaHasta fecha final opcional (inclusive)
 * @param modalidad modalidad de prueba opcional para filtrar
 * @param prioridad prioridad clinica opcional para filtrar
 */
public record FiltroEstadisticasMedicoDto(
        String idMedico,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        ModalidadPruebaDto modalidad,
        PrioridadDto prioridad) {
}