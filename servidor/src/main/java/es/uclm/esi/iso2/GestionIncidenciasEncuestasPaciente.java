package es.uclm.esi.iso2;

import java.util.List;

public interface GestionIncidenciasEncuestasPaciente {

    /**
     * Registra una nueva incidencia comunicada por un paciente.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @param descripcion Descripción del problema o incidencia (no nula ni en blanco).
     * @return La Incidencia creada con estado inicial ABIERTA.
     * @throws IllegalArgumentException si dniPaciente o descripcion son nulos o están en blanco.
     */
    Incidencia registrarIncidencia(String dniPaciente, String descripcion);

    /**
     * Consulta todas las incidencias registradas por un paciente.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de incidencias del paciente (vacía si no tiene ninguna).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<Incidencia> consultarIncidencias(String dniPaciente);

    /**
     * Registra una encuesta de satisfacción completada por un paciente.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @param puntuacion Valoración numérica entre 1 y 5 (ambos inclusive).
     * @param comentario Comentario adicional (puede estar vacío, pero no ser nulo).
     * @return La EncuestaSatisfaccion registrada.
     * @throws IllegalArgumentException si dniPaciente es nulo/blanco, puntuacion está fuera de [1, 5] o comentario es nulo.
     */
    EncuestaSatisfaccion registrarEncuesta(String dniPaciente, int puntuacion, String comentario);

    /**
     * Consulta todas las encuestas de satisfacción enviadas por un paciente.
     *
     * @param dniPaciente DNI del paciente (no nulo ni en blanco).
     * @return Lista de encuestas del paciente (vacía si no ha completado ninguna).
     * @throws IllegalArgumentException si dniPaciente es nulo o está en blanco.
     */
    List<EncuestaSatisfaccion> consultarEncuestas(String dniPaciente);
}