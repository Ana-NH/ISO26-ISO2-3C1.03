
package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU04 - Modelo de encuesta de satisfacción")
class EncuestaSatisfaccionTest {

    private static final String ID = "ENC-001";
    private static final String DNI = "12345678A";
    private static final int PUNTUACION = 3;
    private static final String COMENTARIO = "Buen servicio";

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private EncuestaSatisfaccion encuesta;

    @BeforeEach
    void preparar() {
        encuesta = new EncuestaSatisfaccion(
                ID, DNI, PUNTUACION, COMENTARIO, FECHA);
    }

    @Test
    @DisplayName("MOD-18 - Crear encuesta con datos válidos")
    void crearEncuestaValida() {
        // Ejecutar
        EncuestaSatisfaccion resultado = new EncuestaSatisfaccion(
                ID, DNI, PUNTUACION, COMENTARIO, FECHA);

        // Comprobar
        assertAll(
                () -> assertEquals(ID, resultado.getIdEncuesta()),
                () -> assertEquals(DNI, resultado.getDniPaciente()),
                () -> assertEquals(PUNTUACION, resultado.getPuntuacion()),
                () -> assertEquals(COMENTARIO, resultado.getComentario()),
                () -> assertEquals(FECHA, resultado.getFechaEnvio())
        );
    }

    @Test
    @DisplayName("MOD-19 - Rechazar identificador nulo")
    void rechazarIdNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        null, DNI, PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-20 - Rechazar identificador vacío")
    void rechazarIdVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        "", DNI, PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-21 - Rechazar identificador en blanco")
    void rechazarIdEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        "   ", DNI, PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-22 - Rechazar DNI nulo")
    void rechazarDniNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, null, PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-23 - Rechazar DNI vacío")
    void rechazarDniVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, "", PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-24 - Rechazar DNI en blanco")
    void rechazarDniEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, "   ", PUNTUACION, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-25 - Rechazar puntuación inferior al mínimo")
    void rechazarPuntuacionCero() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, DNI, 0, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-26 - Aceptar puntuación mínima de 1")
    void aceptarPuntuacionMinima() {
        // Ejecutar
        EncuestaSatisfaccion resultado = new EncuestaSatisfaccion(
                ID, DNI, 1, COMENTARIO, FECHA);

        // Comprobar
        assertEquals(1, resultado.getPuntuacion());
    }

    @Test
    @DisplayName("MOD-27 - Aceptar puntuación máxima de 5")
    void aceptarPuntuacionMaxima() {
        // Ejecutar
        EncuestaSatisfaccion resultado = new EncuestaSatisfaccion(
                ID, DNI, 5, COMENTARIO, FECHA);

        // Comprobar
        assertEquals(5, resultado.getPuntuacion());
    }

    @Test
    @DisplayName("MOD-28 - Rechazar puntuación superior al máximo")
    void rechazarPuntuacionSeis() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, DNI, 6, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("MOD-29 - Rechazar comentario nulo")
    void rechazarComentarioNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, DNI, PUNTUACION, null, FECHA));
    }

    @Test
    @DisplayName("MOD-30 - Aceptar comentario vacío")
    void aceptarComentarioVacio() {
        // Ejecutar
        EncuestaSatisfaccion resultado = new EncuestaSatisfaccion(
                ID, DNI, PUNTUACION, "", FECHA);

        // Comprobar
        assertEquals("", resultado.getComentario());
    }

    @Test
    @DisplayName("MOD-31 - Rechazar fecha nula")
    void rechazarFechaNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccion(
                        ID, DNI, PUNTUACION, COMENTARIO, null));
    }

    @Test
    @DisplayName("MOD-32 - Encuestas con el mismo ID son iguales")
    void comprobarIgualdadMismoId() {
        // Preparar
        EncuestaSatisfaccion otra = new EncuestaSatisfaccion(
                ID, "99999999X", 5, "Otro comentario",
                FECHA.plusDays(1));

        // Ejecutar y comprobar
        assertEquals(encuesta, otra);
        assertEquals(otra, encuesta);
        assertEquals(encuesta.hashCode(), otra.hashCode());
    }

    @Test
    @DisplayName("MOD-33 - Encuestas con distinto ID son diferentes")
    void comprobarDesigualdadDistintoId() {
        // Preparar
        EncuestaSatisfaccion otra = new EncuestaSatisfaccion(
                "ENC-002", DNI, PUNTUACION, COMENTARIO, FECHA);

        // Ejecutar y comprobar
        assertNotEquals(encuesta, otra);
    }

    @Test
    @DisplayName("MOD-34 - Una encuesta no es igual a null ni a otro tipo")
    void comprobarDesigualdadOtrosObjetos() {
        assertAll(
                () -> assertFalse(encuesta.equals(null)),
                () -> assertFalse(encuesta.equals(ID))
        );
    }

    @Test
    @DisplayName("MOD-36 - Una encuesta es igual a sí misma")
    void comprobarIgualdadMismaInstancia() {
        assertTrue(encuesta.equals(encuesta));
    }
}
