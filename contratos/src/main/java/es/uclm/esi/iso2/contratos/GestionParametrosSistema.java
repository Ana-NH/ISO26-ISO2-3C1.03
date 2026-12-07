package es.uclm.esi.iso2.contratos;

import java.util.List;
import java.util.Optional;

/**
 * Operaciones de configuración de parámetros del sistema disponibles para el cliente (CU17 / RF17).
 */
public interface GestionParametrosSistema {

    /**
     * Establece o actualiza un parámetro de configuración en el sistema.
     *
     * @param clave Identificador único del parámetro.
     * @param valor Valor configurado para el parámetro.
     * @param descripcion Breve explicación de la utilidad del parámetro.
     * @param categoria Categoría del parámetro.
     * @return true si se ha guardado o actualizado correctamente, false si los datos son inválidos.
     */
    boolean establecerParametro(String clave, String valor, String descripcion, String categoria);

    /**
     * Consulta un parámetro específico a partir de su clave.
     *
     * @param clave Identificador único del parámetro.
     * @return Optional con el parámetro encontrado, o vacío si no existe o la clave es inválida.
     */
    Optional<ParametroSistemaDto> obtenerParametro(String clave);

    /**
     * Obtiene el listado completo de parámetros configurados en el sistema.
     *
     * @return Lista de parámetros del sistema.
     */
    List<ParametroSistemaDto> obtenerTodosLosParametros();

    /**
     * Elimina un parámetro de configuración del sistema.
     *
     * @param clave Identificador único del parámetro a eliminar.
     * @return true si se eliminó correctamente, false si no existía o la clave es inválida.
     */
    boolean eliminarParametro(String clave);
}