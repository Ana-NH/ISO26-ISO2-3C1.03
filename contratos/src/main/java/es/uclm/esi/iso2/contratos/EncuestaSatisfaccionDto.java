
package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Representación inmutable de una encuesta del paciente autenticado.
 *
 * @param idEncuesta identificador de la encuesta
 * @param puntuacion valoración entre 1 y 5, ambos inclusive
 * @param comentario comentario adicional, que puede estar vacío
 * @param fechaEnvio fecha y hora de envío
 */
public record EncuestaSatisfaccionDto(
        String idEncuesta,
        int puntuacion,
        String comentario,
        LocalDateTime fechaEnvio) {

    public EncuestaSatisfaccionDto {
        if (idEncuesta == null || idEncuesta.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador de la encuesta es obligatorio.");
        }

        if (puntuacion < 1 || puntuacion > 5) {
            throw new IllegalArgumentException(
                    "La puntuación debe estar entre 1 y 5.");
        }

        if (comentario == null) {
            throw new IllegalArgumentException(
                    "El comentario no puede ser nulo.");
        }

        Objects.requireNonNull(
                fechaEnvio, "La fecha de envío es obligatoria.");
    }
}
