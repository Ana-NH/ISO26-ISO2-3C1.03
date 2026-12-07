package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.servicio.GestionNotificacionesPaciente;

class GestionNotificacionesPacienteMockTest {

    private GestionNotificacionesPaciente gestionNotificaciones;

    @BeforeEach
    void prepararGestion() {
        gestionNotificaciones = new GestionNotificacionesPacienteMock();
    }

    @Test
    @DisplayName("Consulta las dos notificaciones del primer paciente")
    void consultaNotificacionesPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificaciones("12345678A");
        // Comprobar
        assertEquals(2, resultado.size());
        assertTrue(resultado.stream()
                .allMatch(notificacion -> "12345678A".equals(notificacion.getDniPaciente())));
    }

    @Test
    @DisplayName("Consulta la notificación del segundo paciente")
    void consultaNotificacionesSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificaciones("99999999X");
        // Comprobar
        assertEquals(1, resultado.size());
        assertTrue(resultado.stream()
                .allMatch(notificacion -> "99999999X".equals(notificacion.getDniPaciente())));
    }

    @Test
    @DisplayName("Devuelve lista vacía para paciente sin notificaciones")
    void consultaNotificacionesPacienteSinDatos() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificaciones("99999999Z");
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar notificaciones con DNI nulo")
    void rechazaConsultarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificaciones(null));
    }

    @Test
    @DisplayName("Rechaza consultar notificaciones con DNI vacío")
    void rechazaConsultarDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificaciones(""));
    }

    @Test
    @DisplayName("Rechaza consultar notificaciones con DNI compuesto por espacios")
    void rechazaConsultarDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificaciones("   "));
    }

    @Test
    @DisplayName("Consulta las dos notificaciones no leídas del primer paciente")
    void consultaNoLeidasPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificacionesNoLeidas("12345678A");
        // Comprobar
        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().noneMatch(Notificacion::isLeida));
    }

    @Test
    @DisplayName("Consulta la notificación no leída del segundo paciente")
    void consultaNoLeidasSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificacionesNoLeidas("99999999X");
        // Comprobar
        assertEquals(1, resultado.size());
        assertTrue(resultado.stream().noneMatch(Notificacion::isLeida));
    }

    @Test
    @DisplayName("Devuelve lista vacía de no leídas para paciente sin notificaciones")
    void consultaNoLeidasPacienteSinDatos() {
        // Preparar
        // Ejecutar
        List<Notificacion> resultado =
                gestionNotificaciones.consultarNotificacionesNoLeidas("99999999Z");
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar no leídas con DNI nulo")
    void rechazaConsultarNoLeidasDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificacionesNoLeidas(null));
    }

    @Test
    @DisplayName("Rechaza consultar no leídas con DNI vacío")
    void rechazaConsultarNoLeidasDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificacionesNoLeidas(""));
    }

    @Test
    @DisplayName("Rechaza consultar no leídas con DNI compuesto por espacios")
    void rechazaConsultarNoLeidasDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.consultarNotificacionesNoLeidas("   "));
    }

    @Test
    @DisplayName("Marca como leída una notificación existente del primer paciente")
    void marcaLeidaPrimerPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado =
                gestionNotificaciones.marcarComoLeida("12345678A", "NOTIF-001");
        // Comprobar
        assertTrue(resultado);
        assertTrue(gestionNotificaciones.consultarNotificaciones("12345678A").stream()
                .filter(notificacion -> "NOTIF-001".equals(notificacion.getIdNotificacion()))
                .allMatch(Notificacion::isLeida));
    }

    @Test
    @DisplayName("Marca como leída una notificación existente del segundo paciente")
    void marcaLeidaSegundoPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado =
                gestionNotificaciones.marcarComoLeida("99999999X", "NOTIF-003");
        // Comprobar
        assertTrue(resultado);
        assertTrue(gestionNotificaciones.consultarNotificaciones("99999999X").stream()
                .filter(notificacion -> "NOTIF-003".equals(notificacion.getIdNotificacion()))
                .allMatch(Notificacion::isLeida));
    }

    @Test
    @DisplayName("No marca como leída una notificación inexistente")
    void marcaLeidaNotificacionInexistente() {
        // Preparar
        // Ejecutar
        boolean resultado =
                gestionNotificaciones.marcarComoLeida("12345678A", "NOTIF-INEXISTENTE");
        // Comprobar
        assertFalse(resultado);
    }

    @Test
    @DisplayName("Impide marcar como leída una notificación de otro paciente")
    void marcaLeidaNotificacionDeOtroPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado =
                gestionNotificaciones.marcarComoLeida("99999999X", "NOTIF-001");
        // Comprobar
        assertFalse(resultado);
        assertTrue(gestionNotificaciones.consultarNotificacionesNoLeidas("12345678A")
                .stream()
                .anyMatch(notificacion -> "NOTIF-001".equals(notificacion.getIdNotificacion())));
    }

    @Test
    @DisplayName("Rechaza marcar como leída con DNI nulo")
    void rechazaMarcarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.marcarComoLeida(null, "NOTIF-001"));
    }

    @Test
    @DisplayName("Rechaza marcar como leída con identificador nulo")
    void rechazaMarcarIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.marcarComoLeida("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza marcar como leída con DNI vacío")
    void rechazaMarcarDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.marcarComoLeida("", "NOTIF-001"));
    }

    @Test
    @DisplayName("Rechaza marcar como leída con identificador compuesto por espacios")
    void rechazaMarcarIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.marcarComoLeida("12345678A", "   "));
    }

    @Test
    @DisplayName("Rechaza marcar como leída con ambos parámetros inválidos")
    void rechazaMarcarParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionNotificaciones.marcarComoLeida(null, ""));
    }

    @Test
    @DisplayName("Reducir las notificaciones no leídas al marcar una como leída")
    void reduceNoLeidasTrasMarcarComoLeida() {
        // Preparar
        List<Notificacion> antes =
                gestionNotificaciones.consultarNotificacionesNoLeidas("12345678A");
        // Ejecutar
        boolean resultado =
                gestionNotificaciones.marcarComoLeida("12345678A", "NOTIF-001");
        List<Notificacion> despues =
                gestionNotificaciones.consultarNotificacionesNoLeidas("12345678A");
        // Comprobar
        assertTrue(resultado);
        assertEquals(2, antes.size());
        assertEquals(1, despues.size());
    }

    @Test
    @DisplayName("Mantiene estable el número de no leídas al repetir la operación")
    void repetirMarcarComoLeida() {
        // Preparar
        // Ejecutar
        boolean primera =
                gestionNotificaciones.marcarComoLeida("12345678A", "NOTIF-001");
        boolean segunda =
                gestionNotificaciones.marcarComoLeida("12345678A", "NOTIF-001");
        int noLeidas =
                gestionNotificaciones.consultarNotificacionesNoLeidas("12345678A").size();
        // Comprobar
        assertTrue(primera);
        assertTrue(segunda);
        assertEquals(1, noLeidas);
    }
}
