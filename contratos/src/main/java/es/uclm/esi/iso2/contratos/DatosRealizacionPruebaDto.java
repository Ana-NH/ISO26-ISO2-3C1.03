package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

public record DatosRealizacionPruebaDto(String idCita, String idHuecoObservado,
        LocalDateTime fechaProgramadaObservada, String descripcionIncidencias) {
}
