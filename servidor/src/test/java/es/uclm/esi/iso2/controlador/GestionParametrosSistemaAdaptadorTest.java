package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.ParametroSistemaDto;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;
import es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl;
import es.uclm.esi.iso2.servicio.IGestionParametrosSistema;

class GestionParametrosSistemaAdaptadorTest {

    private GestionParametrosSistemaAdaptador adaptador;

    @BeforeEach
    void setUp() {
        IGestionParametrosSistema servicio = new GestionParametrosSistemaImpl(new RepositorioParametrosSistema());
        adaptador = new GestionParametrosSistemaAdaptador(servicio);
    }

    @Test
    @DisplayName("CP-AD-01: Constructor rechaza servicio nulo")
    void rechazarServicioNulo() {
        assertThrows(NullPointerException.class, () -> new GestionParametrosSistemaAdaptador(null));
    }

    @Test
    @DisplayName("CP-AD-02: Establecer parámetro delega en el servicio real")
    void establecerParametroDelegaCorrectamente() {
        // Ejecutar
        boolean resultado = adaptador.establecerParametro("POLITICA_MAX_DIAS", "30", "Desc", "CITACION");

        // Comprobar
        assertTrue(resultado);
        assertFalse(adaptador.establecerParametro("", "30", "Desc", "CITACION"));
    }

    @Test
    @DisplayName("CP-AD-03: Consultar parámetro existente devuelve Optional con DTO y vacío si no existe")
    void obtenerParametroMapeaADto() {
        // Preparar
        adaptador.establecerParametro("POLITICA_MAX_DIAS", "30", "Antelación máxima", "CITACION");

        // Ejecutar
        Optional<ParametroSistemaDto> encontrado = adaptador.obtenerParametro("POLITICA_MAX_DIAS");
        Optional<ParametroSistemaDto> inexistente = adaptador.obtenerParametro("INEXISTENTE");

        // Comprobar
        assertAll(
                () -> assertTrue(encontrado.isPresent()),
                () -> assertEquals("POLITICA_MAX_DIAS", encontrado.get().clave()),
                () -> assertEquals("30", encontrado.get().valor()),
                () -> assertEquals("Antelación máxima", encontrado.get().descripcion()),
                () -> assertEquals("CITACION", encontrado.get().categoria()),
                () -> assertTrue(inexistente.isEmpty()));
    }

    @Test
    @DisplayName("CP-AD-04: Listar todos los parámetros y eliminar por clave")
    void obtenerTodosYEliminarParametro() {
        // Preparar
        adaptador.establecerParametro("POLITICA_MAX_DIAS", "30", "Desc 1", "CITACION");
        adaptador.establecerParametro("HORARIO_INICIO", "08:00", "Desc 2", "HORARIO");

        // Ejecutar
        List<ParametroSistemaDto> todos = adaptador.obtenerTodosLosParametros();
        boolean primeraEliminacion = adaptador.eliminarParametro("POLITICA_MAX_DIAS");
        boolean segundaEliminacion = adaptador.eliminarParametro("POLITICA_MAX_DIAS");

        // Comprobar
        assertAll(
                () -> assertEquals(2, todos.size()),
                () -> assertTrue(primeraEliminacion),
                () -> assertFalse(segundaEliminacion),
                () -> assertEquals(1, adaptador.obtenerTodosLosParametros().size()));
    }
}