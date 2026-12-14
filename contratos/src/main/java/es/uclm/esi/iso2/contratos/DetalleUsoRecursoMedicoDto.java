package es.uclm.esi.iso2.contratos;

/**
 * Desglose de uso de recursos/salas diagnosticas asociado a las solicitudes del medico.
 */
public record DetalleUsoRecursoMedicoDto(
        ModalidadPruebaDto modalidad,
        String recursoSala,
        int totalPruebasSolicitadas,
        int totalPruebasRealizadas,
        int minutosEstimadosUso,
        double porcentajeUso) {
}