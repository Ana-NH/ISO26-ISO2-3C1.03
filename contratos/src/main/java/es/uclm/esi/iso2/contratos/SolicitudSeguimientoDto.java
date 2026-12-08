package es.uclm.esi.iso2.contratos;

import java.util.Objects;

/** Identificador y estado registrado de la solicitud vinculada a una ocurrencia. */
public record SolicitudSeguimientoDto(String idSolicitud, EstadoSolicitudSeguimientoDto estado) {

    public SolicitudSeguimientoDto {
        if (idSolicitud == null || idSolicitud.isBlank()) {
            throw new IllegalArgumentException("El identificador de la solicitud es obligatorio.");
        }
        Objects.requireNonNull(estado, "El estado de la solicitud es obligatorio.");
    }
}
