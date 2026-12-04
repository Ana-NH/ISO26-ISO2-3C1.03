package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/** Instantánea de la cita visible para su paciente, incluido el histórico. */
public record CitaPacienteDto(String idCita, LocalDateTime fecha, String tipoPrueba, EstadoCitaDto estado) {
}
