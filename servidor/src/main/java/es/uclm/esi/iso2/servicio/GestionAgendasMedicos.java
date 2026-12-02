package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import es.uclm.esi.iso2.modelo.HuecoAgenda;

public interface GestionAgendasMedicos {
    /**
     * Consulta la agenda diaria completa de un médico para una fecha determinada.
     *
     * @param idMedico Identificador colegiado o interno del médico (no nulo ni vacío).
     * @param fecha Día concreto a consultar.
     * @return Lista de huecos horarios configurados para ese médico y fecha (vacía si no tiene agenda).
     * @throws IllegalArgumentException si idMedico es nulo/vacío o fecha es nula.
     */
    List<HuecoAgenda> consultarAgendaDiaria(String idMedico, LocalDate fecha);

    /**
     * Crea y habilita una nueva franja horaria disponible en la agenda de un médico.
     *
     * @param idMedico Identificador del médico.
     * @param fecha Día de la consulta.
     * @param horaInicio Hora de comienzo del hueco.
     * @param horaFin Hora de finalización del hueco.
     * @return El objeto HuecoAgenda creado en estado DISPONIBLE.
     * @throws IllegalArgumentException si los parámetros son inválidos o existe solapamiento horario.
     */
    HuecoAgenda habilitarHuecoAgenda(String idMedico, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);

    /**
     * Bloquea un hueco existente en la agenda de un médico (por ausencias, guardias o incidencias).
     *
     * @param idHueco Identificador único del hueco a bloquear.
     * @param motivo Justificación administrativa del bloqueo (no nulo ni vacío).
     * @return true si el hueco pasó a estado BLOQUEADO correctamente.
     * @throws IllegalArgumentException si el hueco no existe, ya está OCUPADO por una cita o el motivo es vacío.
     */
    boolean bloquearHuecoAgenda(String idHueco, String motivo);

    /**
     * Libera un hueco previamente bloqueado para volver a dejarlo disponible para citación.
     *
     * @param idHueco Identificador único del hueco a desbloquear.
     * @return true si el hueco pasó de BLOQUEADO a DISPONIBLE.
     * @throws IllegalArgumentException si el hueco no existe o no se encuentra en estado BLOQUEADO.
     */
    boolean desbloquearHuecoAgenda(String idHueco);
}
