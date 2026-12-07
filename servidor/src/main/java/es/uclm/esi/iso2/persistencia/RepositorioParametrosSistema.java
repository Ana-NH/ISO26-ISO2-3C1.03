package es.uclm.esi.iso2.persistencia;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.modelo.ParametroSistema;

/**
 * Repositorio en memoria para los parámetros de configuración del sistema (CU17).
 * No contiene reglas de negocio ni datos precargados.
 */
public class RepositorioParametrosSistema {

    private final Map<String, ParametroSistema> parametros;

    public RepositorioParametrosSistema() {
        this.parametros = new LinkedHashMap<>();
    }

    public void guardar(ParametroSistema parametro) {
        if (parametro == null) {
            throw new IllegalArgumentException("El parámetro no puede ser nulo.");
        }
        parametros.put(parametro.getClave(), parametro);
    }

    public ParametroSistema buscarPorClave(String clave) {
        if (clave == null) {
            return null;
        }
        return parametros.get(clave);
    }

    public List<ParametroSistema> obtenerTodos() {
        return new ArrayList<>(parametros.values());
    }

    public boolean eliminarPorClave(String clave) {
        if (clave == null) {
            return false;
        }
        return parametros.remove(clave) != null;
    }

    public boolean existePorClave(String clave) {
        if (clave == null) {
            return false;
        }
        return parametros.containsKey(clave);
    }
}