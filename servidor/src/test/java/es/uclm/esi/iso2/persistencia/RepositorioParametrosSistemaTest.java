package es.uclm.esi.iso2.persistencia;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.ParametroSistema;

class RepositorioParametrosSistemaTest {

    private RepositorioParametrosSistema repositorio;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioParametrosSistema();
    }

    @Test
    @DisplayName("CP-05: Ciclo de vida CRUD en memoria y gestión de claves nulas o inexistentes")
    void gestionarCicloVidaEnMemoria() {
        // Preparar
        ParametroSistema parametro = new ParametroSistema(
                "POLITICA_CITACION_MAX_DIAS",
                "30",
                "Días máximos",
                "POLITICA_CITACION");

        // Comprobar estado inicial vacío
        assertTrue(repositorio.obtenerTodos().isEmpty());
        assertFalse(repositorio.existePorClave("POLITICA_CITACION_MAX_DIAS"));
        assertNull(repositorio.buscarPorClave("POLITICA_CITACION_MAX_DIAS"));

        // Ejecutar alta
        repositorio.guardar(parametro);

        // Comprobar guardado y consulta
        assertAll(
                () -> assertTrue(repositorio.existePorClave("POLITICA_CITACION_MAX_DIAS")),
                () -> assertEquals(parametro, repositorio.buscarPorClave("POLITICA_CITACION_MAX_DIAS")),
                () -> assertEquals(1, repositorio.obtenerTodos().size()),
                () -> assertNull(repositorio.buscarPorClave(null)),
                () -> assertFalse(repositorio.existePorClave(null)),
                () -> assertFalse(repositorio.eliminarPorClave(null)));

        // Ejecutar borrado
        assertTrue(repositorio.eliminarPorClave("POLITICA_CITACION_MAX_DIAS"));
        assertFalse(repositorio.eliminarPorClave("POLITICA_CITACION_MAX_DIAS"));
        assertNull(repositorio.buscarPorClave("POLITICA_CITACION_MAX_DIAS"));
    }

    @Test
    @DisplayName("CP-06: Guardar parámetro nulo lanza IllegalArgumentException")
    void rechazarParametroNuloAlGuardar() {
        assertThrows(IllegalArgumentException.class, () -> repositorio.guardar(null));
    }
}