package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** Fecha teórica y datos operativos verificados de una ocurrencia del plan. */
public record OcurrenciaSeguimientoDto(
        int numeroOcurrencia,
        LocalDate fechaTeorica,
        Optional<SolicitudSeguimientoDto> solicitud,
        Optional<CitaPacienteDto> citaVigente,
        Optional<LocalDateTime> fechaRealizacion) {

    public OcurrenciaSeguimientoDto {
        if (numeroOcurrencia <= 0) {
            throw new IllegalArgumentException("El ordinal de la ocurrencia debe ser positivo.");
        }
        Objects.requireNonNull(fechaTeorica, "La fecha teórica es obligatoria.");
        Objects.requireNonNull(solicitud, "El indicador de solicitud es obligatorio.");
        Objects.requireNonNull(citaVigente, "El indicador de cita vigente es obligatorio.");
        Objects.requireNonNull(fechaRealizacion, "El indicador de realización es obligatorio.");

        if (citaVigente.isPresent()) {
            CitaPacienteDto cita = citaVigente.get();
            if (solicitud.map(SolicitudSeguimientoDto::estado).orElse(null) != EstadoSolicitudSeguimientoDto.CITADA
                    || !esEstadoVigente(cita.estado())) {
                throw new IllegalArgumentException("La cita vigente requiere una solicitud citada y un estado vigente.");
            }
            if (cita.idCita() == null || cita.idCita().isBlank()
                    || cita.tipoPrueba() == null || cita.tipoPrueba().isBlank() || cita.fecha() == null) {
                throw new IllegalArgumentException("La cita vigente debe tener identificador, tipo y fecha.");
            }
        }
        if (fechaRealizacion.isPresent()
                && solicitud.map(SolicitudSeguimientoDto::estado).orElse(null)
                        != EstadoSolicitudSeguimientoDto.REALIZADA) {
            throw new IllegalArgumentException("La fecha de realización requiere una solicitud realizada.");
        }
    }

    private static boolean esEstadoVigente(EstadoCitaDto estado) {
        return estado == EstadoCitaDto.PROGRAMADA
                || estado == EstadoCitaDto.CONFIRMADA
                || estado == EstadoCitaDto.CAMBIO_SOLICITADO;
    }
}
