package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;

class NotificacionTest {

    private LocalDateTime fecha;

    @BeforeEach
    void preparar() {
        fecha = LocalDateTime.of(2026, 4, 14, 9, 0);
    }

    @Test
    @DisplayName("Crea una notificación válida no leída")
    void creaNotificacionValida() {
        // Preparar
        // Ejecutar
        Notificacion notificacion = new Notificacion(
                "NOTIF-100", "12345678A", TipoNotificacion.RECORDATORIO_CITA,
                "Recuerde su cita", fecha);
        // Comprobar
        assertAll(
                () -> assertFalse(notificacion.isLeida()),
                () -> assertEquals(TipoNotificacion.RECORDATORIO_CITA, notificacion.getTipo()));
    }

    @Test
    @DisplayName("Rechaza un identificador nulo")
    void rechazaIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(null, "12345678A", TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un identificador vacío")
    void rechazaIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("", "12345678A", TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un identificador compuesto por espacios")
    void rechazaIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("   ", "12345678A", TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un DNI nulo")
    void rechazaDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", null, TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un DNI vacío")
    void rechazaDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "", TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un DNI compuesto por espacios")
    void rechazaDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "   ", TipoNotificacion.RECORDATORIO_CITA,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un tipo nulo")
    void rechazaTipoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "12345678A", null,
                        "Recuerde su cita", fecha));
    }

    @Test
    @DisplayName("Rechaza un mensaje nulo")
    void rechazaMensajeNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "12345678A",
                        TipoNotificacion.PREPARACION_PREVIA, null, fecha));
    }

    @Test
    @DisplayName("Rechaza un mensaje vacío")
    void rechazaMensajeVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "12345678A",
                        TipoNotificacion.DISPONIBILIDAD_INFORME, "", fecha));
    }

    @Test
    @DisplayName("Rechaza un mensaje compuesto por espacios")
    void rechazaMensajeEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "12345678A",
                        TipoNotificacion.RECORDATORIO_CITA, "   ", fecha));
    }

    @Test
    @DisplayName("Rechaza una fecha de envío nula")
    void rechazaFechaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion("NOTIF-100", "12345678A",
                        TipoNotificacion.RECORDATORIO_CITA, "Recuerde su cita", null));
    }

    @Test
    @DisplayName("Rechaza varios parámetros inválidos combinados")
    void rechazaParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(null, "", null, "   ", null));
    }

    @Test
    @DisplayName("Marca una notificación como leída")
    void marcaComoLeida() {
        // Preparar
        Notificacion notificacion = new Notificacion(
                "NOTIF-100", "12345678A", TipoNotificacion.RECORDATORIO_CITA,
                "Recuerde su cita", fecha);
        // Ejecutar
        notificacion.marcarComoLeida();
        // Comprobar
        assertTrue(notificacion.isLeida());
    }
}
