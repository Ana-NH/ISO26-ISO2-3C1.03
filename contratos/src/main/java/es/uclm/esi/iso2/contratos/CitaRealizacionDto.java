package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

public record CitaRealizacionDto(String idCita, String idHueco, String dniPaciente,
        String codigoTipoPrueba, LocalDateTime fechaProgramada, EstadoCitaDto estado) {
}
