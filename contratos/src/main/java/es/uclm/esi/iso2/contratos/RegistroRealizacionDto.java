package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/** La fecha corresponde al momento del registro en el servidor. */
public record RegistroRealizacionDto(String idPrueba, LocalDateTime fechaRealizacion) {
}
