
package es.uclm.esi.iso2.contratos;

import java.util.List;

/**
 * Gestión de incidencias y encuestas del paciente autenticado.
 *
 * La identidad del paciente se obtiene de la sesión en el servidor.
 * La autorización se comprueba antes de validar los argumentos
 * o acceder a los datos.
 */
public interface IncidenciasEncuestasPaciente {

    /**
     * Registra una incidencia del paciente autenticado.
     *
     * @param descripcion descripción no nula ni en blanco
     * @return incidencia registrada con identificador único,
     *         fecha de registro y estado inicial ABIERTA
     * @throws IllegalArgumentException si la descripción es nula
     *         o está en blanco
     * @throws SecurityException si la sesión es inválida,
     *         ha caducado, se ha revocado o no es de paciente
     */
    IncidenciaDto registrarIncidencia(String descripcion);

    /**
     * Consulta las incidencias del paciente autenticado.
     *
     * @return lista inmutable de incidencias propias,
     *         vacía si no existen registros
     * @throws SecurityException si la sesión es inválida,
     *         ha caducado, se ha revocado o no es de paciente
     */
    List<IncidenciaDto> consultarIncidencias();

    /**
     * Registra una encuesta de satisfacción del paciente autenticado.
     *
     * @param puntuacion valoración entre 1 y 5, ambos inclusive
     * @param comentario comentario adicional no nulo,
     *        que puede estar vacío
     * @return encuesta registrada con identificador único
     *         y fecha de envío
     * @throws IllegalArgumentException si la puntuación está fuera
     *         del intervalo permitido o el comentario es nulo
     * @throws SecurityException si la sesión es inválida,
     *         ha caducado, se ha revocado o no es de paciente
     */
    EncuestaSatisfaccionDto registrarEncuesta(
            int puntuacion, String comentario);

    /**
     * Consulta las encuestas del paciente autenticado.
     *
     * @return lista inmutable de encuestas propias,
     *         vacía si no existen registros
     * @throws SecurityException si la sesión es inválida,
     *         ha caducado, se ha revocado o no es de paciente
     */
    List<EncuestaSatisfaccionDto> consultarEncuestas();
}
