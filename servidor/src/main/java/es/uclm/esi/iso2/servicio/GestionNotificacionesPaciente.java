package es.uclm.esi.iso2.servicio;

import java.util.List;

import es.uclm.esi.iso2.modelo.Notificacion;

/**
 * Operaciones internas de CU02. El servicio de producción lanza SecurityException
 * si el DNI solicitado no corresponde al paciente autenticado.
 */
public interface GestionNotificacionesPaciente {

    /**
     * Devuelve todas las notificaciones asociadas a un paciente concreto.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de notificaciones del paciente (vacía si no tiene ninguna).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<Notificacion> consultarNotificaciones(String dniPaciente);

    /**
     * Devuelve únicamente las notificaciones pendientes de leer de un paciente.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de notificaciones no leídas (vacía si no tiene pendientes).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<Notificacion> consultarNotificacionesNoLeidas(String dniPaciente);

    /**
     * Marca una notificación como leída si existe y pertenece al paciente.
     *
     * @param dniPaciente DNI del paciente propietario de la notificación.
     * @param idNotificacion Identificador de la notificación.
     * @return true si la notificación existe y pertenece al paciente, incluso si ya estaba leída.
     *         false si no existe o pertenece a otro paciente.
     * @throws IllegalArgumentException si dniPaciente o idNotificacion son nulos o están en blanco.
     */
    boolean marcarComoLeida(String dniPaciente, String idNotificacion);
}
