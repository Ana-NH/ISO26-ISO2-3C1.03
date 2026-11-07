package es.uclm.esi.iso2;

import java.util.List;

public interface GestionCitasPaciente {
    /**
     * Devuelve la lista de citas programadas para un paciente concreto.
     */
    List<Cita> consultarCitas(String dniPaciente);

    /**
     * Cancela una cita dado su identificador. Devuelve true si se cancela correctamente.
     */
    boolean cancelarCita(String idCita);
}