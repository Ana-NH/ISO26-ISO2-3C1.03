package es.uclm.esi.iso2.contratos;

/** Datos aportados por el médico para solicitar una prueba diagnóstica. */
public record DatosSolicitudPruebaDto(
        String dniPaciente,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        PrioridadDto prioridad) {
}
