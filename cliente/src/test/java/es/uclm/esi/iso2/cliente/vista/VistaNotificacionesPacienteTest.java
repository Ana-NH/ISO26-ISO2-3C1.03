package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.NotificacionesCu02Prueba.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.boton;
import static es.uclm.esi.iso2.cliente.SwingCu12.enEdt;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VistaNotificacionesPacienteTest {

    @Test
    @DisplayName("VIS01")
    void muestraTipoMensajeFechaYEstado() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            vista.mostrarAvisos(List.of(A1, A2, A3));

            var tabla = tabla(vista);
            assertEquals(List.of("Tipo", "Mensaje", "Fecha de envío", "Estado"),
                    IntStream.range(0, tabla.getColumnCount()).mapToObj(tabla::getColumnName).toList());
            var filas = List.of(
                    List.of("Recordatorio de cita", A1.mensaje(), "14/04/2026 09:00", "Pendiente"),
                    List.of("Preparación previa", MENSAJE_LARGO, "13/04/2026 18:30", "Pendiente"),
                    List.of("Informe disponible", A3.mensaje(), "12/04/2026 12:15", "Leída"));
            assertEquals(filas.size(), tabla.getRowCount());
            for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
                    assertEquals(filas.get(fila).get(columna), tabla.getValueAt(fila, columna));
                    assertFalse(tabla.isCellEditable(fila, columna));
                }
            }
        });
    }

    @Test
    @DisplayName("VIS02")
    void muestraElMensajeCompletoDeLaSeleccion() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            var selecciones = new AtomicInteger();
            vista.alCambiarSeleccion(selecciones::incrementAndGet);
            vista.mostrarAvisos(List.of(A2));

            assertEquals(ListSelectionModel.SINGLE_SELECTION, tabla(vista).getSelectionModel().getSelectionMode());
            tabla(vista).setRowSelectionInterval(0, 0);

            assertEquals(Optional.of("NOTIF-002"), vista.idSeleccionado());
            assertEquals(MENSAJE_LARGO, detalle(vista).getText());
            assertEquals(1, selecciones.get());
        });
    }

    @Test
    @DisplayName("VIS03")
    void limpiaElDetalleAlDeseleccionar() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            vista.mostrarAvisos(List.of(A2));
            tabla(vista).setRowSelectionInterval(0, 0);
            assertEquals(MENSAJE_LARGO, detalle(vista).getText());

            tabla(vista).clearSelection();

            assertEquals(Optional.empty(), vista.idSeleccionado());
            assertEquals("", detalle(vista).getText());
        });
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"VIS04, false, No hay notificaciones.",
            "VIS05, true, No hay notificaciones pendientes."})
    void distingueLasListasVaciasPorModo(String caso, boolean pendientes, String mensaje) throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            selector(vista).setSelectedIndex(pendientes ? 1 : 0);
            vista.mostrarAvisos(List.of(A1));
            tabla(vista).setRowSelectionInterval(0, 0);
            vista.actualizarControles(true, true);

            vista.mostrarAvisos(List.of());

            assertEquals(pendientes, vista.soloPendientes());
            assertEquals(0, tabla(vista).getRowCount());
            assertEquals(Optional.empty(), vista.idSeleccionado());
            assertEquals("", detalle(vista).getText());
            assertFalse(boton(vista, "Marcar como leída").isEnabled());
            assertEquals(mensaje, estado(vista).getText());
        });
    }

    @Test
    @DisplayName("VIS06")
    void emiteLasAccionesDeLaVista() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            var acciones = new ArrayList<String>();
            vista.alActualizar(() -> registrar(acciones, "actualizar"));
            vista.alCambiarModoConsulta(() -> registrar(acciones, "modo"));
            vista.alMarcarComoLeida(() -> registrar(acciones, "marcar"));
            vista.alVolver(() -> registrar(acciones, "volver"));
            vista.actualizarControles(true, true);

            boton(vista, "Actualizar").doClick(0);
            selector(vista).setSelectedIndex(1);
            boton(vista, "Marcar como leída").doClick(0);
            boton(vista, "Volver al área del paciente").doClick(0);

            assertTrue(vista.soloPendientes());
            assertEquals(List.of("actualizar", "modo", "marcar", "volver"), acciones);
        });
    }

    @Test
    @DisplayName("VIS07")
    void presentaCargaControlesYError() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            vista.actualizarControles(true, true);

            vista.mostrarCargando();
            vista.actualizarControles(false, false);

            assertEquals("Cargando notificaciones…", estado(vista).getText());
            assertEquals(new Color(31, 78, 95), estado(vista).getForeground());
            assertFalse(selector(vista).isEnabled());
            assertFalse(boton(vista, "Actualizar").isEnabled());
            assertFalse(boton(vista, "Marcar como leída").isEnabled());
            assertTrue(boton(vista, "Volver al área del paciente").isEnabled());

            vista.mostrarMensaje("Error de prueba", true);
            assertEquals("Error de prueba", estado(vista).getText());
            assertEquals(new Color(155, 32, 32), estado(vista).getForeground());
        });
    }

    @Test
    @DisplayName("VIS08")
    void limpiaSinEmitirAccionesDeUsuario() throws Exception {
        enEdt(() -> {
            var vista = new VistaNotificacionesPaciente();
            var acciones = new ArrayList<String>();
            vista.alCambiarModoConsulta(() -> registrar(acciones, "modo"));
            vista.alCambiarSeleccion(() -> registrar(acciones, "selección"));
            selector(vista).setSelectedIndex(1);
            vista.mostrarAvisos(List.of(A2));
            tabla(vista).setRowSelectionInterval(0, 0);
            vista.actualizarControles(true, true);
            vista.mostrarMensaje("Mensaje anterior", true);
            assertEquals(List.of("modo", "selección"), acciones);
            acciones.clear();

            vista.limpiar();

            assertFalse(vista.soloPendientes());
            assertEquals(0, tabla(vista).getRowCount());
            assertEquals(Optional.empty(), vista.idSeleccionado());
            assertEquals("", detalle(vista).getText());
            assertEquals("", estado(vista).getText());
            assertFalse(boton(vista, "Marcar como leída").isEnabled());
            assertTrue(acciones.isEmpty());
        });
    }

    private static void registrar(List<String> acciones, String accion) {
        assertTrue(SwingUtilities.isEventDispatchThread());
        acciones.add(accion);
    }
}
