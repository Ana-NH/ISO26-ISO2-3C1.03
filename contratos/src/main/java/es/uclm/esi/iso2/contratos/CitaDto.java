package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/** Instantánea de una cita, incluido su vínculo histórico al hueco si fue cancelada. */
public record CitaDto(
        String idCita,
        String dniPaciente,
        String idSolicitud,
        String idHueco,
        LocalDateTime fecha,
        String tipoPrueba,
        EstadoCitaDto estado) {
}
