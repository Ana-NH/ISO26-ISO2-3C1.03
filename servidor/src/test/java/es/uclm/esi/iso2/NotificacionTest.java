package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;

class NotificacionTest {

    private static final LocalDateTime FECHA_ENVIO = LocalDateTime.of(2026, 4, 14, 9, 0);

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
            CP-N01, V, V, C, V, V, CREADA
            CP-N02, 0, V, C, V, V, ID
            CP-N03, E, V, C, V, V, ID
            CP-N04, B, V, C, V, V, ID
            CP-N05, V, 0, C, V, V, DNI
            CP-N06, V, E, C, V, V, DNI
            CP-N07, V, B, C, V, V, DNI
            CP-N08, V, V, 0, V, V, TIPO
            CP-N09, V, V, C, 0, V, MENSAJE
            CP-N10, V, V, C, E, V, MENSAJE
            CP-N11, V, V, C, B, V, MENSAJE
            CP-N12, V, V, C, V, 0, FECHA
            CP-N13, 0, E, 0, B, 0, ID
            CP-N14, V, V, P, V, V, CREADA
            CP-N15, V, V, I, V, V, CREADA
            CP-N16, E, 0, P, 0, 0, ID
            CP-N17, B, B, I, E, 0, ID
            CP-N18, 0, 0, P, E, V, ID
            CP-N19, 0, E, I, 0, V, ID
            CP-N20, E, 0, I, B, V, ID
            CP-N21, E, E, 0, E, V, ID
            CP-N22, B, 0, 0, 0, V, ID
            CP-N23, B, E, P, B, V, ID
            CP-N24, 0, B, P, 0, V, ID
            CP-N25, E, B, 0, B, V, ID
            """)
    void validaMatrizDelConstructor(String caso, String claseId, String claseDni, String claseTipo,
            String claseMensaje, String claseFecha, ResultadoConstructor esperado) {
        // Preparar
        String id = texto(claseId, "I");
        String dni = texto(claseDni, "D");
        TipoNotificacion tipo = tipo(claseTipo);
        String mensaje = texto(claseMensaje, "M");
        LocalDateTime fechaEnvio = "0".equals(claseFecha) ? null : FECHA_ENVIO;

        if (esperado == ResultadoConstructor.CREADA) {
            // Ejecutar
            var aviso = new Notificacion(id, dni, tipo, mensaje, fechaEnvio);

            // Comprobar
            comprobarCampos(aviso, id, dni, tipo, mensaje, fechaEnvio);
            assertFalse(aviso.isLeida());
        } else {
            // Ejecutar
            var error = assertThrowsExactly(IllegalArgumentException.class,
                    () -> new Notificacion(id, dni, tipo, mensaje, fechaEnvio));

            // Comprobar
            assertEquals(esperado.mensaje, error.getMessage());
        }
    }

    @Test
    @DisplayName("CP-N26")
    void marcarComoLeidaConservaElEstadoYLosOtrosCampos() {
        // Preparar
        var aviso = new Notificacion("I", "D", TipoNotificacion.RECORDATORIO_CITA, "M", FECHA_ENVIO);
        boolean inicial = aviso.isLeida();

        // Ejecutar
        aviso.marcarComoLeida();
        boolean trasPrimerMarcado = aviso.isLeida();
        aviso.marcarComoLeida();
        boolean trasSegundoMarcado = aviso.isLeida();

        // Comprobar
        assertFalse(inicial);
        assertTrue(trasPrimerMarcado);
        assertTrue(trasSegundoMarcado);
        comprobarCampos(aviso, "I", "D", TipoNotificacion.RECORDATORIO_CITA, "M", FECHA_ENVIO);
    }

    private static String texto(String clase, String valido) {
        return switch (clase) {
            case "0" -> null;
            case "E" -> "";
            case "B" -> " ";
            case "V" -> valido;
            default -> throw new AssertionError("Clase de texto desconocida: " + clase);
        };
    }

    private static TipoNotificacion tipo(String clase) {
        return switch (clase) {
            case "0" -> null;
            case "C" -> TipoNotificacion.RECORDATORIO_CITA;
            case "P" -> TipoNotificacion.PREPARACION_PREVIA;
            case "I" -> TipoNotificacion.DISPONIBILIDAD_INFORME;
            default -> throw new AssertionError("Clase de tipo desconocida: " + clase);
        };
    }

    private static void comprobarCampos(Notificacion aviso, String id, String dni, TipoNotificacion tipo,
            String mensaje, LocalDateTime fechaEnvio) {
        assertAll(
                () -> assertEquals(id, aviso.getIdNotificacion()),
                () -> assertEquals(dni, aviso.getDniPaciente()),
                () -> assertEquals(tipo, aviso.getTipo()),
                () -> assertEquals(mensaje, aviso.getMensaje()),
                () -> assertEquals(fechaEnvio, aviso.getFechaEnvio()));
    }

    private enum ResultadoConstructor {
        CREADA(null),
        ID("El idNotificacion no puede ser nulo ni estar en blanco"),
        DNI("El dniPaciente no puede ser nulo ni estar en blanco"),
        TIPO("El tipo de notificación no puede ser nulo"),
        MENSAJE("El mensaje no puede ser nulo ni estar en blanco"),
        FECHA("La fechaEnvio no puede ser nula");

        private final String mensaje;

        ResultadoConstructor(String mensaje) {
            this.mensaje = mensaje;
        }
    }
}
