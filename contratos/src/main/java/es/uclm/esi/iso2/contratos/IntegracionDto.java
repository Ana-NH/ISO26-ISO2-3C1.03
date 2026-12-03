package es.uclm.esi.iso2.contratos;

/** Configuración y estado de una integración en el momento de la respuesta del servidor. */
public record IntegracionDto(
        String idIntegracion,
        TipoSistemaHospitalarioDto tipoSistema,
        EstandarInteroperabilidadDto estandar,
        String endpointUrl,
        EstadoIntegracionDto estado) {
}
