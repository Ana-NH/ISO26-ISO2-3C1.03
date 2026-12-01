package es.uclm.esi.iso2.servicio;

import java.util.List;

import es.uclm.esi.iso2.modelo.ParametroSistema;

/**
 * Interfaz que define los contratos de operaciones para la configuración
 * de parámetros del sistema por parte del Administrador (RF17).
 */
public interface IGestionParametrosSistema {

    /**
     * Establece o actualiza un parámetro de configuración en el sistema.
     *
     * @param clave Identificador único del parámetro (ej. "POLITICA_CITACION_MAX_DIAS").
     * @param valor Valor configurado para el parámetro.
     * @param descripcion Breve explicación de la utilidad del parámetro.
     * @param categoria Categoría a la que pertenece (ej. "CITACION", "PRIORIDAD").
     * @return true si se ha guardado o actualizado con éxito, false en caso contrario.
     */
    boolean establecerParametro(String clave, String valor, String descripcion, String categoria);

    /**
     * Consulta un parámetro específico del sistema a partir de su clave.
     *
     * @param clave Identificador único del parámetro.
     * @return El objeto ParametroSistema correspondiente, o null si no se encuentra.
     */
    ParametroSistema obtenerParametro(String clave);

    /**
     * Obtiene el listado completo de todos los parámetros configurados en el sistema.
     *
     * @return Lista de parámetros del sistema.
     */
    List<ParametroSistema> obtenerTodosLosParametros();

    /**
     * Elimina un parámetro de configuración del sistema.
     *
     * @param clave Identificador único del parámetro a eliminar.
     * @return true si se ha eliminado correctamente, false si no existía.
     */
    boolean eliminarParametro(String clave);
}