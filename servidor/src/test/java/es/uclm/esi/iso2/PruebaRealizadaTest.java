package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PruebaRealizadaTest {

    private LocalDateTime fecha;

    @BeforeEach
    void preparar() {
        fecha = LocalDateTime.of(2026, 5, 10, 10, 30);
    }

    @Test
    @DisplayName("Crea una prueba de radiografía válida")
    void creaPruebaRadiografiaValida() {
        // Preparar
        // Ejecutar
        PruebaRealizada prueba = new PruebaRealizada(
                "PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                "Radiografía lumbar", fecha, true);
        // Comprobar
        assertTrue(prueba.isInformeDisponible());
        assertEquals("PRUEBA-004", prueba.getIdPrueba());
        assertEquals(ModalidadPrueba.RADIOGRAFIA, prueba.getModalidad());
    }

    @Test
    @DisplayName("Crea una prueba TAC sin informe disponible")
    void creaPruebaTacSinInforme() {
        // Preparar
        // Ejecutar
        PruebaRealizada prueba = new PruebaRealizada(
                "PRUEBA-004", "12345678A", ModalidadPrueba.TAC,
                "TAC craneal", fecha, false);
        // Comprobar
        assertFalse(prueba.isInformeDisponible());
        assertEquals(ModalidadPrueba.TAC, prueba.getModalidad());
    }

    @Test
    @DisplayName("Rechaza un identificador nulo")
    void rechazaIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada(null, "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza un identificador vacío")
    void rechazaIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza un identificador compuesto por espacios")
    void rechazaIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("   ", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza un DNI nulo")
    void rechazaDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", null, ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza un DNI vacío")
    void rechazaDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza un DNI compuesto por espacios")
    void rechazaDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "   ", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza una modalidad nula")
    void rechazaModalidadNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "12345678A", null,
                        "Radiografía lumbar", fecha, true));
    }

    @Test
    @DisplayName("Rechaza una descripción nula")
    void rechazaDescripcionNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        null, fecha, true));
    }

    @Test
    @DisplayName("Rechaza una descripción vacía")
    void rechazaDescripcionVacia() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "", fecha, true));
    }

    @Test
    @DisplayName("Rechaza una descripción compuesta por espacios")
    void rechazaDescripcionEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "   ", fecha, true));
    }

    @Test
    @DisplayName("Rechaza una fecha nula")
    void rechazaFechaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new PruebaRealizada("PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                        "Radiografía lumbar", null, true));
    }

    @Test
    @DisplayName("Crea una prueba en el límite inferior de fecha")
    void creaPruebaFechaLimiteInferior() {
        // Preparar
        LocalDateTime fechaLimite = LocalDateTime.of(2026, 1, 1, 0, 0);
        // Ejecutar
        PruebaRealizada prueba = new PruebaRealizada(
                "PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                "Radiografía lumbar", fechaLimite, false);
        // Comprobar
        assertEquals(fechaLimite, prueba.getFechaRealizacion());
        assertFalse(prueba.isInformeDisponible());
    }

    @Test
    @DisplayName("Crea una prueba en el límite superior de fecha")
    void creaPruebaFechaLimiteSuperior() {
        // Preparar
        LocalDateTime fechaLimite = LocalDateTime.of(2026, 12, 31, 23, 59);
        // Ejecutar
        PruebaRealizada prueba = new PruebaRealizada(
                "PRUEBA-004", "12345678A", ModalidadPrueba.RADIOGRAFIA,
                "Radiografía lumbar", fechaLimite, true);
        // Comprobar
        assertEquals(fechaLimite, prueba.getFechaRealizacion());
        assertTrue(prueba.isInformeDisponible());
    }
}
