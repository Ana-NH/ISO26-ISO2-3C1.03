package es.uclm.esi.iso2;

import java.util.List;

/**
 * Contrato de servicio para la gestión de solicitudes de pruebas diagnósticas
 * por parte del personal médico (CU06).
 */
public interface GestionSolicitudesMedico {

    /**
     * Registra una nueva solicitud de prueba diagnóstica justificada con un nivel de prioridad.
     *
     * @param dniPaciente       DNI del paciente al que se le prescribe la prueba (no nulo ni vacío).
     * @param idMedico          Identificador o número de colegiado del médico solicitante (no nulo ni vacío).
     * @param codigoTipoPrueba  Código de la prueba del catálogo (no nulo ni vacío).
     * @param indicacionClinica Sospecha o indicación clínica (no nula ni vacía).
     * @param justificacion     Justificación médica de la necesidad de la prueba (no nula ni vacía).
     * @param prioridad         Nivel de prioridad: URGENTE, PREFERENTE u ORDINARIO (no nulo).
     * @return La {@link SolicitudPrueba} creada con su identificador asignado y estado inicial.
     * @throws IllegalArgumentException si algún parámetro obligatorio es nulo, está vacío,
     *                                  o si el paciente o tipo de prueba no existen en el sistema.
     */
    SolicitudPrueba solicitarPruebaDiagnostica(String dniPaciente, String idMedico,
                                               String codigoTipoPrueba, String indicacionClinica,
                                               String justificacion, Prioridad prioridad);

    /**
     * Consulta todas las solicitudes realizadas por un médico concreto.
     *
     * @param idMedico Identificador del médico.
     * @return Lista de solicitudes registradas por dicho médico (lista vacía si no tiene ninguna).
     * @throws IllegalArgumentException si el idMedico es nulo o vacío.
     */
    List<SolicitudPrueba> consultarSolicitudesPorMedico(String idMedico);
}