package es.uclm.esi.iso2.servicio;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.modelo.ParametroSistema;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;

/**
 * Implementación real del servicio de configuración de parámetros del sistema (CU17 / RF17).
 */
public class GestionParametrosSistemaImpl implements IGestionParametrosSistema {

    private final RepositorioParametrosSistema repositorio;

    /**
     * Construye el servicio inyectando su repositorio de persistencia.
     *
     * @param repositorio Repositorio de parámetros del sistema.
     */
    public GestionParametrosSistemaImpl(RepositorioParametrosSistema repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio no puede ser nulo.");
    }

    @Override
    public boolean establecerParametro(String clave, String valor, String descripcion, String categoria) {
        if (clave == null || clave.trim().isEmpty() || valor == null || categoria == null || categoria.trim().isEmpty()) {
            return false;
        }

        String claveNormalizada = normalizarClave(clave);
        String categoriaNormalizada = categoria.trim();
        ParametroSistema existente = repositorio.buscarPorClave(claveNormalizada);

        if (existente != null) {
            existente.setValor(valor);
            existente.setDescripcion(descripcion);
            existente.setCategoria(categoriaNormalizada);
            repositorio.guardar(existente);
        } else {
            ParametroSistema nuevo = new ParametroSistema(claveNormalizada, valor, descripcion, categoriaNormalizada);
            repositorio.guardar(nuevo);
        }
        return true;
    }

    @Override
    public ParametroSistema obtenerParametro(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return null;
        }
        return repositorio.buscarPorClave(normalizarClave(clave));
    }

    @Override
    public List<ParametroSistema> obtenerTodosLosParametros() {
        return repositorio.obtenerTodos();
    }

    @Override
    public boolean eliminarParametro(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return false;
        }
        return repositorio.eliminarPorClave(normalizarClave(clave));
    }

    private String normalizarClave(String clave) {
        validarObligatorio(clave, "clave");
        return clave.trim();
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El parámetro '" + nombreParametro + "' es obligatorio.");
        }
    }
}