package es.uclm.esi.iso2.contratos;

import java.util.List;

/**
 * Resultado agregado de estadisticas de solicitudes, uso de recursos,
 * tiempos de espera y adherencia al seguimiento periodico de un medico (CU11 / RF11).
 */
public record EstadisticasSolicitudesMedicoDto(
        String idMedico,
        int totalSolicitudes,
        int totalSolicitudesCitadas,
        int totalSolicitudesRealizadas,
        int totalSolicitudesPendientes,
        int totalSolicitudesCanceladas,
        double mediaGlobalDiasHastaCita,
        double mediaGlobalDiasHastaRealizacion,
        List<DetalleTiempoEsperaMedicoDto> desgloseTiemposPorPrioridad,
        List<DetalleUsoRecursoMedicoDto> desgloseUsoRecursos,
        int totalPrescripcionesSeguimiento,
        int seguimientosCumplidos,
        double porcentajeAdherenciaSeguimiento) {

    public EstadisticasSolicitudesMedicoDto {
        desgloseTiemposPorPrioridad = desgloseTiemposPorPrioridad == null
                ? List.of() : List.copyOf(desgloseTiemposPorPrioridad);
        desgloseUsoRecursos = desgloseUsoRecursos == null
                ? List.of() : List.copyOf(desgloseUsoRecursos);
    }
}