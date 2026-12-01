package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.modelo.ParametroSistema;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;

class GestionParametrosSistemaTest {

    private RepositorioParametrosSistema repositorio;
    private IGestionParametrosSistema servicio;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioParametrosSistema();
        servicio = new GestionParametrosSistemaImpl(repositorio);
    }

    @Test
    @DisplayName("CP-07: Constructor rechaza repositorio nulo")
    void rechazarRepositorioNuloEnConstructor() {
        assertThrows(NullPointerException.class, () -> new GestionParametrosSistemaImpl(null));
    }

    @Test
    @DisplayName("CP-08: Establecer parámetro nuevo lo guarda en el repositorio")
    void establecerParametroNuevoCorrectamente() {
        // Ejecutar
        boolean resultado = servicio.establecerParametro(
                "POLITICA_CITACION_MAX_DIAS",
                "30",
                "Antelación máxima en días",
                "POLITICA_CITACION");

        // Comprobar
        ParametroSistema guardado = servicio.obtenerParametro("POLITICA_CITACION_MAX_DIAS");
        assertAll(
                () -> assertTrue(resultado),
                () -> assertNotNull(guardado),
                () -> assertEquals("30", guardado.getValor()),
                () -> assertEquals("Antelación máxima en días", guardado.getDescripcion()),
                () -> assertEquals("POLITICA_CITACION", guardado.getCategoria()));
    }

    @Test
    @DisplayName("CP-09: Actualizar parámetro existente normaliza clave y evita duplicados")
    void actualizarParametroExistenteNormalizandoClave() {
        // Preparar
        servicio.establecerParametro(
                "POLITICA_CITACION_MAX_DIAS",
                "30",
                "Plazo inicial",
                "POLITICA_CITACION");

        // Ejecutar
        boolean actualizado = servicio.establecerParametro(
                "  POLITICA_CITACION_MAX_DIAS  ",
                "45",
                "Nuevo plazo",
                "CITACION");

        // Comprobar
        ParametroSistema recuperado = servicio.obtenerParametro("POLITICA_CITACION_MAX_DIAS");
        assertAll(
                () -> assertTrue(actualizado),
                () -> assertEquals(1, servicio.obtenerTodosLosParametros().size()),
                () -> assertEquals("45", recuperado.getValor()),
                () -> assertEquals("Nuevo plazo", recuperado.getDescripcion()),
                () -> assertEquals("CITACION", recuperado.getCategoria()));
    }

    @ParameterizedTest(name = "Entrada inválida: clave={0}, valor={1}, categoria={2}")
    @CsvSource(nullValues = "NULL", value = {
        "NULL, 30, Desc, POLITICA_CITACION",
        "'', 30, Desc, POLITICA_CITACION",
        "'   ', 30, Desc, POLITICA_CITACION",
        "CLAVE_VALIDA, NULL, Desc, POLITICA_CITACION",
        "CLAVE_VALIDA, 30, Desc, NULL",
        "CLAVE_VALIDA, 30, Desc, ''",
        "CLAVE_VALIDA, 30, Desc, '   '"
    })
    @DisplayName("CP-10: Rechazar establecimiento de parámetro con datos obligatorios nulos o vacíos")
    void rechazarEstablecerParametroConDatosInvalidos(
            String clave,
            String valor,
            String descripcion,
            String categoria) {
        // Ejecutar
        boolean resultado = servicio.establecerParametro(clave, valor, descripcion, categoria);

        // Comprobar
        assertFalse(resultado);
        assertTrue(servicio.obtenerTodosLosParametros().isEmpty());
    }

    @Test
    @DisplayName("CP-11: Consultar parámetro existente, inexistente o con clave inválida")
    void obtenerParametroExistenteInexistenteOInvalido() {
        // Preparar
        servicio.establecerParametro("HORARIO_APERTURA", "08:00", "Hora apertura", "HORARIO");

        // Comprobar
        assertAll(
                () -> assertNotNull(servicio.obtenerParametro("  HORARIO_APERTURA  ")),
                () -> assertEquals("08:00", servicio.obtenerParametro("HORARIO_APERTURA").getValor()),
                () -> assertNull(servicio.obtenerParametro("CLAVE_INEXISTENTE")),
                () -> assertNull(servicio.obtenerParametro(null)),
                () -> assertNull(servicio.obtenerParametro("   ")));
    }

    @Test
    @DisplayName("CP-12: Obtener listado completo de parámetros en vacío y con múltiples elementos")
    void obtenerTodosLosParametros() {
        // Comprobar vacío
        assertTrue(servicio.obtenerTodosLosParametros().isEmpty());

        // Preparar
        servicio.establecerParametro("PARAM_1", "V1", "D1", "CAT1");
        servicio.establecerParametro("PARAM_2", "V2", "D2", "CAT2");

        // Ejecutar
        List<ParametroSistema> lista = servicio.obtenerTodosLosParametros();

        // Comprobar
        assertEquals(2, lista.size());
    }

    @Test
    @DisplayName("CP-13: Eliminar parámetro existente, repetido, inexistente o inválido")
    void eliminarParametroExistenteInexistenteOInvalido() {
        // Preparar
        servicio.establecerParametro("PARAM_BORRAR", "1", "Desc", "CAT");
        servicio.establecerParametro("PARAM_CONSERVAR", "2", "Desc", "CAT");

        // Ejecutar y Comprobar
        assertAll(
                () -> assertTrue(servicio.eliminarParametro("  PARAM_BORRAR  ")),
                () -> assertFalse(servicio.eliminarParametro("PARAM_BORRAR")),
                () -> assertFalse(servicio.eliminarParametro("NO_EXISTE")),
                () -> assertFalse(servicio.eliminarParametro(null)),
                () -> assertFalse(servicio.eliminarParametro("   ")),
                () -> assertEquals(1, servicio.obtenerTodosLosParametros().size()),
                () -> assertNotNull(servicio.obtenerParametro("PARAM_CONSERVAR")));
    }
}