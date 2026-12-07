package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;

/** Datos aportados por el médico para prescribir pruebas de seguimiento periódico. */
public record DatosPrescripcionSeguimientoDto(
        String dniPaciente,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        PrioridadDto prioridad,
        LocalDate fechaInicio,
        int intervalo,
        UnidadPeriodicidadDto unidad,
        int numeroPruebas) {
}
