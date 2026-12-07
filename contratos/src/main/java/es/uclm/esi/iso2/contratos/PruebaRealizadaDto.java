package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/**
 * Objeto de transferencia de datos para una prueba diagnóstica realizada (CU03 / RF03).
 */
public record PruebaRealizadaDto(
        String idPrueba,
        String dniPaciente,
        ModalidadPruebaDto modalidad,
        String descripcion,
        LocalDateTime fechaRealizacion,
        boolean informeDisponible) {
}