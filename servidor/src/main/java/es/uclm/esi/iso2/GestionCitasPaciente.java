package es.uclm.esi.iso2;

import java.util.List;

public interface GestionCitasPaciente {

    /**
     * Devuelve las citas de un paciente concreto, incluido su histórico.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de citas del paciente (vacía si no tiene citas).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<Cita> consultarCitas(String dniPaciente);

    /**
     * Confirma la asistencia a una cita del paciente.
     *
     * @param dniPaciente DNI del paciente propietario de la cita.
     * @param idCita Identificador de la cita.
     * @return true si la cita existe, pertenece al paciente y pasa a CONFIRMADA; false en caso contrario.
     * @throws IllegalArgumentException si dniPaciente o idCita son nulos o están en blanco.
     */
    boolean confirmarCita(String dniPaciente, String idCita);

    /**
     * Registra una solicitud de cambio de fecha para una cita del paciente.
     *
     * @param dniPaciente DNI del paciente propietario de la cita.
     * @param idCita Identificador de la cita.
     * @param motivo Motivo o preferencia del cambio (no nulo ni en blanco).
     * @return true si la cita existe, pertenece al paciente y pasa a CAMBIO_SOLICITADO; false en caso contrario.
     * @throws IllegalArgumentException si dniPaciente, idCita o motivo son nulos o están en blanco.
     */
    boolean solicitarCambioCita(String dniPaciente, String idCita, String motivo);

    /**
     * Cancela una cita del paciente.
     *
     * @param dniPaciente DNI del paciente propietario de la cita.
     * @param idCita Identificador de la cita.
     * @return true si la cita existe, pertenece al paciente y pasa a CANCELADA; false en caso contrario.
     * @throws IllegalArgumentException si dniPaciente o idCita son nulos o están en blanco.
     */
    boolean cancelarCita(String dniPaciente, String idCita);
}
