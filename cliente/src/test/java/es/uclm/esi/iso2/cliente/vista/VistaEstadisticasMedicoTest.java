package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.componentes;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto;
import es.uclm.esi.iso2.contratos.DetalleUsoRecursoMedicoDto;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VistaEstadisticasMedicoTest {

    private static final ModalidadPruebaDto MODALIDAD = ModalidadPruebaDto.values()[0];
    private static final PrioridadDto PRIORIDAD = PrioridadDto.values()[0];
    private static final EstadisticasSolicitudesMedicoDto RESULTADO =
            new EstadisticasSolicitudesMedicoDto(
                    "MED-11",
                    10,
                    7,
                    5,
                    3,
                    2,
                    1.25,
                    2.75,
                    List.of(new DetalleTiempoEsperaMedicoDto(PRIORIDAD, 10, 7, 5, 1.25, 2.75, 8)),
                    List.of(new DetalleUsoRecursoMedicoDto(MODALIDAD, "Sala Norte", 8, 5, 120, 42.5)),
                    5,
                    4,
                    80.0);

    @Test
    @DisplayName("CP-VI-01 · estado inicial de filtros, indicadores y tablas")
    void estadoInicial() throws Exception {
        enEdt(() -> {
            VistaEstadisticasMedico vista = new VistaEstadisticasMedico();

            assertAll(
                    () -> assertEquals("", campo(vista, "campoFechaDesde").getText()),
                    () -> assertEquals("", campo(vista, "campoFechaHasta").getText()),
                    () -> assertEquals("Todas", combo(vista, "selectorModalidad").getSelectedItem()),
                    () -> assertEquals("Todas", combo(vista, "selectorPrioridad").getSelectedItem()),
                    () -> assertEquals("—", etiqueta(vista, "valorTotalSolicitudes").getText()),
                    () -> assertEquals(0, tabla(vista, "tablaTiemposPorPrioridad").getRowCount()),
                    () -> assertEquals(0, tabla(vista, "tablaUsoRecursos").getRowCount()),
                    () -> assertEquals("etiquetaEstado", etiqueta(vista, "etiquetaEstado").getName()));
        });
    }

    @Test
    @DisplayName("CP-VI-02 · lectura y limpieza de filtros y resultados")
    void leeYLimpiaFiltros() throws Exception {
        enEdt(() -> {
            VistaEstadisticasMedico vista = new VistaEstadisticasMedico();
            campo(vista, "campoFechaDesde").setText("2026-03-01");
            campo(vista, "campoFechaHasta").setText("2026-03-31");
            combo(vista, "selectorModalidad").setSelectedItem(MODALIDAD.name());
            combo(vista, "selectorPrioridad").setSelectedItem(PRIORIDAD.name());

            assertAll(
                    () -> assertEquals("2026-03-01", vista.leerFechaDesde()),
                    () -> assertEquals("2026-03-31", vista.leerFechaHasta()),
                    () -> assertEquals(MODALIDAD, vista.modalidadSeleccionada()),
                    () -> assertEquals(PRIORIDAD, vista.prioridadSeleccionada()));

            vista.renderizar(RESULTADO, "Cargadas.");
            vista.limpiarFiltros();
            vista.limpiarResultados();

            assertAll(
                    () -> assertEquals("", vista.leerFechaDesde()),
                    () -> assertEquals("", vista.leerFechaHasta()),
                    () -> assertNull(vista.modalidadSeleccionada()),
                    () -> assertNull(vista.prioridadSeleccionada()),
                    () -> assertEquals("—", etiqueta(vista, "valorTotalSolicitudes").getText()),
                    () -> assertEquals(0, tabla(vista, "tablaTiemposPorPrioridad").getRowCount()),
                    () -> assertEquals(0, tabla(vista, "tablaUsoRecursos").getRowCount()));
        });
    }

    @Test
    @DisplayName("CP-VI-03 · renderizado completo y tablas no editables")
    void renderizaResumenYDesgloses() throws Exception {
        enEdt(() -> {
            VistaEstadisticasMedico vista = new VistaEstadisticasMedico();
            vista.renderizar(RESULTADO, "Estadísticas actualizadas correctamente.");

            assertAll(
                    () -> assertEquals("10", etiqueta(vista, "valorTotalSolicitudes").getText()),
                    () -> assertEquals("7", etiqueta(vista, "valorSolicitudesCitadas").getText()),
                    () -> assertEquals("5", etiqueta(vista, "valorSolicitudesRealizadas").getText()),
                    () -> assertEquals("3", etiqueta(vista, "valorSolicitudesPendientes").getText()),
                    () -> assertEquals("2", etiqueta(vista, "valorSolicitudesCanceladas").getText()),
                    () -> assertEquals("1,25", etiqueta(vista, "valorMediaDiasHastaCita").getText()),
                    () -> assertEquals("2,75", etiqueta(vista, "valorMediaDiasHastaRealizacion").getText()),
                    () -> assertEquals("5", etiqueta(vista, "valorTotalPrescripcionesSeguimiento").getText()),
                    () -> assertEquals("4", etiqueta(vista, "valorSeguimientosCumplidos").getText()),
                    () -> assertEquals("80,00 %", etiqueta(vista, "valorPorcentajeAdherenciaSeguimiento").getText()),
                    () -> assertEquals("Estadísticas actualizadas correctamente.",
                            etiqueta(vista, "etiquetaEstado").getText()));

            JTable tiempos = tabla(vista, "tablaTiemposPorPrioridad");
            JTable recursos = tabla(vista, "tablaUsoRecursos");
            assertEquals(1, tiempos.getRowCount());
            assertEquals(PRIORIDAD.name(), tiempos.getValueAt(0, 0));
            assertEquals(10, tiempos.getValueAt(0, 1));
            assertEquals("1,25", tiempos.getValueAt(0, 4));
            assertEquals(8L, tiempos.getValueAt(0, 6));
            assertEquals(1, recursos.getRowCount());
            assertEquals(MODALIDAD.name().replace('_', ' '), recursos.getValueAt(0, 0));
            assertEquals("Sala Norte", recursos.getValueAt(0, 1));
            assertEquals("42,50 %", recursos.getValueAt(0, 5));

            for (JTable tabla : List.of(tiempos, recursos)) {
                for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                    for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
                        assertFalse(tabla.isCellEditable(fila, columna));
                    }
                }
            }
        });
    }

    @Test
    @DisplayName("CP-VI-04 · mensajes, carga y callbacks de acciones")
    void diferenciaMensajesYCarga() throws Exception {
        enEdt(() -> {
            VistaEstadisticasMedico vista = new VistaEstadisticasMedico();
            AtomicInteger consultas = new AtomicInteger();
            AtomicInteger limpiezas = new AtomicInteger();
            vista.alConsultar(consultas::incrementAndGet);
            vista.alLimpiar(limpiezas::incrementAndGet);

            vista.pulsarConsultar();
            vista.pulsarLimpiar();
            assertEquals(1, consultas.get());
            assertEquals(1, limpiezas.get());

            JLabel estado = etiqueta(vista, "etiquetaEstado");
            vista.mostrarMensajeInformacion("Información.");
            var colorInformacion = estado.getForeground();
            vista.mostrarMensajeExito("Correcto.");
            var colorExito = estado.getForeground();
            vista.mostrarMensajeError("Error.");
            var colorError = estado.getForeground();

            assertAll(
                    () -> assertEquals("Error.", estado.getText()),
                    () -> assertNotEquals(colorInformacion, colorExito),
                    () -> assertNotEquals(colorInformacion, colorError),
                    () -> assertNotEquals(colorExito, colorError));

            vista.establecerCargando(true);
            assertAll(
                    () -> assertFalse(campo(vista, "campoFechaDesde").isEnabled()),
                    () -> assertFalse(combo(vista, "selectorModalidad").isEnabled()),
                    () -> assertFalse(boton(vista, "botonConsultar").isEnabled()),
                    () -> assertFalse(boton(vista, "botonLimpiar").isEnabled()),
                    () -> assertEquals("Consultando estadísticas...", estado.getText()));

            vista.establecerCargando(false);
            assertAll(
                    () -> assertTrue(campo(vista, "campoFechaDesde").isEnabled()),
                    () -> assertTrue(combo(vista, "selectorPrioridad").isEnabled()),
                    () -> assertTrue(boton(vista, "botonConsultar").isEnabled()),
                    () -> assertTrue(boton(vista, "botonLimpiar").isEnabled()));
        });
    }

    private static void enEdt(Runnable accion) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            accion.run();
        } else {
            SwingUtilities.invokeAndWait(accion);
        }
    }

    private static JTextField campo(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JTextField.class).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static JComboBox<?> combo(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JComboBox.class).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static JButton boton(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JButton.class).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static JTable tabla(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JTable.class).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static JLabel etiqueta(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JLabel.class).stream()
                .filter(componente -> nombre.equals(componente.getName()))
                .findFirst()
                .orElseThrow();
    }

}
