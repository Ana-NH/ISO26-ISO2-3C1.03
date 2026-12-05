package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComboBox;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera.TipoMensaje;
import es.uclm.esi.iso2.contratos.*;

class VistaGestionListasEsperaTest {

    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);

    @Test
    @DisplayName("VS-01")
    void muestraDtoEnOrdenYReiniciaSelecciones() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionListasEspera();
            var solicitudes = tabla(vista, 0);
            var huecos = tabla(vista, 1);
            vista.mostrarSolicitudes(List.of(solicitud("S02"), solicitud("S01")));
            vista.mostrarHuecos(List.of(hueco("H02"), hueco("H01")));
            assertEquals("S02", solicitudes.getValueAt(0, 0));
            assertEquals("H02", huecos.getValueAt(0, 0));
            assertEquals(FECHA.atStartOfDay(), solicitudes.getValueAt(1, 5));
            assertEquals(LocalTime.NOON, huecos.getValueAt(1, 3));
            for (JTable tabla : List.of(solicitudes, huecos)) {
                assertEquals(ListSelectionModel.SINGLE_SELECTION, tabla.getSelectionModel().getSelectionMode());
                for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                    for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
                        assertFalse(tabla.isCellEditable(fila, columna));
                    }
                }
                tabla.setRowSelectionInterval(1, 1);
            }
            assertEquals("S01", vista.idSolicitudSeleccionada());
            assertEquals("H01", vista.idHuecoSeleccionado());
            vista.mostrarSolicitudes(List.of(solicitud("S03")));
            assertNull(vista.idSolicitudSeleccionada());
            assertEquals("H01", vista.idHuecoSeleccionado());
            vista.mostrarHuecos(List.of(hueco("H03")));
            assertNull(vista.idHuecoSeleccionado());
        });
    }

    @Test
    @DisplayName("VS-02")
    void leeEntradasYNotificaCambios() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionListasEspera();
            vista.actualizarControles(false, true, true, false, false);
            var agenda = new AtomicInteger();
            var seleccion = new AtomicInteger();
            vista.alCambiarAgenda(agenda::incrementAndGet);
            vista.alCambiarSeleccion(seleccion::incrementAndGet);
            campo(vista, "ID de médico").setText(" MED-01 ");
            campo(vista, "Fecha (AAAA-MM-DD)").setText(" 2028-02-29 ");
            assertEquals("MED-01", vista.leerIdMedico());
            assertEquals("2028-02-29", vista.leerFecha());
            assertEquals(2, agenda.get());
            var selector = componentes(vista).filter(JComboBox.class::isInstance)
                    .map(JComboBox.class::cast).findFirst().orElseThrow();
            for (PrioridadDto valor : PrioridadDto.values()) {
                selector.setSelectedItem(valor);
                assertSame(valor, vista.leerPrioridad());
            }
            assertEquals(PrioridadDto.values().length, seleccion.get());
        });
    }

    @Test
    @DisplayName("VS-03")
    void leeCamposNulosComoVaciosYSeleccionesAusentes() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionListasEspera();
            for (String etiqueta : List.of("ID de médico", "Fecha (AAAA-MM-DD)")) {
                var entrada = campo(vista, etiqueta);
                entrada.setText("inicial");
                entrada.setText(null);
            }
            vista.mostrarSolicitudes(List.of(solicitud("S01")));
            vista.mostrarHuecos(List.of(hueco("H01")));
            for (int i = 0; i < 2; i++) {
                tabla(vista, i).setRowSelectionInterval(0, 0);
                tabla(vista, i).clearSelection();
            }
            assertEquals("", vista.leerIdMedico());
            assertEquals("", vista.leerFecha());
            assertNull(vista.idSolicitudSeleccionada());
            assertNull(vista.idHuecoSeleccionado());
            assertNull(vista.leerPrioridad());
        });
    }

    @Test
    @DisplayName("VS-04")
    void presentaLosCuatroTiposDeMensaje() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionListasEspera();
            var tipos = List.of(TipoMensaje.INFORMACION, TipoMensaje.CONFIRMACION, TipoMensaje.VALIDACION,
                    TipoMensaje.ERROR);
            var etiquetas = List.of("Información", "Confirmación", "Validación", "Error");
            for (int i = 0; i < tipos.size(); i++) {
                String mensaje = "Mensaje " + i;
                vista.mostrarMensaje(mensaje, tipos.get(i));
                assertEquals(etiquetas.get(i) + " · " + mensaje, mensajes(vista).getText());
            }
        });
    }

    @Test
    @DisplayName("VS-05")
    void representaCargaPermiteVolverYLimpia() throws Exception {
        enEdt(() -> {
            var vista = new VistaGestionListasEspera();
            var operaciones = new AtomicInteger();
            var vueltas = new AtomicInteger();
            vista.alActualizar(operaciones::incrementAndGet);
            vista.alCambiarPrioridad(operaciones::incrementAndGet);
            vista.alConsultarHuecos(operaciones::incrementAndGet);
            vista.alAsignar(operaciones::incrementAndGet);
            vista.alVolver(vueltas::incrementAndGet);
            vista.actualizarControles(false, true, true, true, true);
            vista.mostrarSolicitudes(List.of(solicitud("S01")));
            campo(vista, "ID de médico").setText("MED-01");
            vista.mostrarMensaje("En curso", TipoMensaje.INFORMACION);
            vista.actualizarControles(true, true, true, true, true);
            var indicador = componentes(vista).filter(JProgressBar.class::isInstance)
                    .map(JProgressBar.class::cast).findFirst().orElseThrow();
            assertTrue(indicador.isVisible() && indicador.isIndeterminate());
            for (String operacion : List.of("Actualizar lista", "Cambiar prioridad", "Consultar huecos", "Asignar hueco")) {
                var accion = boton(vista, operacion);
                assertFalse(accion.isEnabled());
                accion.doClick(0);
            }
            var volver = boton(vista, "Volver al área administrativa");
            assertTrue(volver.isEnabled());
            volver.doClick(0);
            assertEquals(1, vueltas.get());
            assertEquals(0, operaciones.get());
            vista.limpiar();
            assertFalse(indicador.isVisible() || indicador.isIndeterminate());
            assertEquals("", mensajes(vista).getText());
            assertEquals("", vista.leerIdMedico());
            assertEquals(0, tabla(vista, 0).getRowCount());
            assertEquals(0, tabla(vista, 1).getRowCount());
            assertFalse(boton(vista, "Actualizar lista").isEnabled());
        });
    }

    private static JTable tabla(VistaGestionListasEspera vista, int numero) {
        return componentes(vista).filter(JTable.class::isInstance).map(JTable.class::cast)
                .skip(numero).findFirst().orElseThrow();
    }

    private static SolicitudPendienteDto solicitud(String id) {
        return new SolicitudPendienteDto(id, "D01", "MED-01", "RX", PrioridadDto.ORDINARIO, FECHA.atStartOfDay());
    }

    private static HuecoAgendaDto hueco(String id) {
        return new HuecoAgendaDto(id, "MED-01", FECHA, LocalTime.NOON, LocalTime.of(12, 30), EstadoHuecoDto.DISPONIBLE);
    }
}
