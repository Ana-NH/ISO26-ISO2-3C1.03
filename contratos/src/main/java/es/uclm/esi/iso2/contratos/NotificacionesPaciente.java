package es.uclm.esi.iso2.contratos;

import java.util.List;

/**
 * Operaciones sobre las notificaciones del paciente autenticado (CU02 / RF02).
 * El servidor determina el titular de cada operación a partir de la sesión.
 * Una sesión sin identidad de paciente válida produce {@link SecurityException}.
 * Un fallo interno produce {@link IllegalStateException}.
 */
public interface NotificacionesPaciente {

    /** Devuelve una lista inmutable con todos los avisos propios, vacía si no hay avisos. */
    List<NotificacionDto> consultarNotificaciones();

    /** Devuelve una lista inmutable con los avisos propios sin leer, vacía si no hay pendientes. */
    List<NotificacionDto> consultarNotificacionesNoLeidas();

    /**
     * Marca como leído un aviso propio. La operación es idempotente.
     *
     * @param idNotificacion identificador del aviso
     * @return {@code true} si el aviso existe y es propio, aunque ya estuviera leído,
     *         o {@code false} si está ausente o pertenece a otro paciente
     * @throws IllegalArgumentException si el identificador es nulo, vacío o en blanco
     */
    boolean marcarComoLeida(String idNotificacion);
}
