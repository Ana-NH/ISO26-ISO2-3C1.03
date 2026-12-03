package es.uclm.esi.iso2.contratos;

/** Datos de configuración de una integración hospitalaria. */
public record ConfiguracionIntegracionDto(
        String idIntegracion,
        TipoSistemaHospitalarioDto tipoSistema,
        EstandarInteroperabilidadDto estandar,
        String endpointUrl) {
}
