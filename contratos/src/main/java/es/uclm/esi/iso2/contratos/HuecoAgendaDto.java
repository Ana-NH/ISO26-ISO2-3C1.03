package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.time.LocalTime;

public record HuecoAgendaDto(
        String idHueco,
        String idMedico,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        EstadoHuecoDto estado
) {
}