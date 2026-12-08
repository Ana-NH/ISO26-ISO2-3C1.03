package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

/** Instantánea de una notificación visible para su paciente. */
public record NotificacionDto(
        String idNotificacion,
        TipoNotificacionDto tipo,
        String mensaje,
        LocalDateTime fechaEnvio,
        boolean leida) {
}
