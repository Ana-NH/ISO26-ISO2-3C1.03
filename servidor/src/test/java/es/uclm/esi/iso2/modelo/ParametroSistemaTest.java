package es.uclm.esi.iso2.modelo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ParametroSistemaTest {

    @Test
    @DisplayName("CP-01: Crear parámetro válido guarda todos sus atributos")
    void crearParametroValido() {
        // Preparar y Ejecutar
        ParametroSistema parametro = new ParametroSistema(
                "POLITICA_CITACION_MAX_DIAS",
                "30",
                "Días máximos",
                "POLITICA_CITACION");

        // Comprobar
        assertAll(
                () -> assertEquals("POLITICA_CITACION_MAX_DIAS", parametro.getClave()),
                () -> assertEquals("30", parametro.getValor()),
                () -> assertEquals("Días máximos", parametro.getDescripcion()),
                () -> assertEquals("POLITICA_CITACION", parametro.getCategoria()));
    }

    @Test
    @DisplayName("CP-02: Crear parámetro con valores límite normaliza clave y categoría y admite descripción nula")
    void crearParametroConValoresLimiteYNormalizacion() {
        // Preparar y Ejecutar
        ParametroSistema parametro = new ParametroSistema("  X  ", "", null, "  HORARIO  ");

        // Comprobar
        assertAll(
                () -> assertEquals("X", parametro.getClave()),
                () -> assertEquals("", parametro.getValor()),
                () -> assertNull(parametro.getDescripcion()),
                () -> assertEquals("HORARIO", parametro.getCategoria()));
    }

    @ParameterizedTest(name = "Constructor inválido con clave={0}, valor={1}, categoria={2}")
    @CsvSource(nullValues = "NULL", value = {
        "NULL, 30, Desc, POLITICA_CITACION",
        "'', 30, Desc, POLITICA_CITACION",
        "'   ', 30, Desc, POLITICA_CITACION",
        "CLAVE_OK, NULL, Desc, POLITICA_CITACION",
        "CLAVE_OK, 30, Desc, NULL",
        "CLAVE_OK, 30, Desc, ''",
        "CLAVE_OK, 30, Desc, '   '"
    })
    @DisplayName("CP-03: Constructor rechaza clave, valor o categoría inválidos")
    void rechazarDatosObligatoriosInvalidosEnConstructor(
            String clave,
            String valor,
            String descripcion,
            String categoria) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ParametroSistema(clave, valor, descripcion, categoria));
    }

    @Test
    @DisplayName("CP-04: Actualizar campos válidos, rechazar setters inválidos y verificar identidad por clave")
    void actualizarCamposYVerificarIdentidad() {
        // Preparar
        ParametroSistema p1 = new ParametroSistema("CLAVE_1", "10", "Inicial", "CAT_A");
        ParametroSistema p1Duplicado = new ParametroSistema("CLAVE_1", "99", "Otra desc", "CAT_B");
        ParametroSistema p2 = new ParametroSistema("CLAVE_2", "10", "Inicial", "CAT_A");

        // Ejecutar
        p1.setValor("20");
        p1.setDescripcion("Actualizada");
        p1.setCategoria("  CAT_NUEVA  ");

        // Comprobar
        assertAll(
                () -> assertEquals("20", p1.getValor()),
                () -> assertEquals("Actualizada", p1.getDescripcion()),
                () -> assertEquals("CAT_NUEVA", p1.getCategoria()),
                () -> assertThrows(IllegalArgumentException.class, () -> p1.setValor(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> p1.setCategoria(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> p1.setCategoria("   ")),
                () -> assertEquals(p1, p1),
                () -> assertEquals(p1, p1Duplicado),
                () -> assertEquals(p1.hashCode(), p1Duplicado.hashCode()),
                () -> assertNotEquals(p1, p2),
                () -> assertNotEquals(p1, null),
                () -> assertNotEquals(p1, "CLAVE_1"));
    }
}