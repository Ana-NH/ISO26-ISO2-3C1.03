package es.uclm.esi.iso2.contratos;

/** Resultado de la verificación de una integración hospitalaria. */
public record ResultadoIntegracionDto(
        boolean exito,
        EstadoIntegracionDto estado,
        String mensaje) {
}
