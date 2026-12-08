
package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Representación inmutable de una incidencia del paciente autenticado.
 *
 * @param idIncidencia identificador de la incidencia
 * @param descripcion descripción de la incidencia
 * @param fechaRegistro fecha y hora de registro
 * @param estado estado actual de la incidencia
 */
public record IncidenciaDto(
        String idIncidencia,
        String descripcion,
        LocalDateTime fechaRegistro,
        EstadoIncidenciaDto estado) {

    public IncidenciaDto {
        if (idIncidencia == null || idIncidencia.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador de la incidencia es obligatorio.");
        }

        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException(
                    "La descripción de la incidencia es obligatoria.");
        }

        Objects.requireNonNull(
                fechaRegistro, "La fecha de registro es obligatoria.");

        Objects.requireNonNull(
                estado, "El estado de la incidencia es obligatorio.");
    }
}
