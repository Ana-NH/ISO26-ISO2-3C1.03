
package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;

class VistaGestionAgendasTest {

    private VistaGestionAgendas vista;

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 4);

    private static final HuecoAgendaDto DISPONIBLE =
            new HuecoAgendaDto(
                    "H-001", "MED-101", FECHA,
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private static final HuecoAgendaDto OCUPADO =
            new HuecoAgendaDto(
                    "H-002", "MED-101", FECHA,
                    LocalTime.of(9, 30),
                    LocalTime.of(10, 0),
                    EstadoHuecoDto.OCUPADO);

    private static final HuecoAgendaDto BLOQUEADO =
            new HuecoAgendaDto(
                    "H-003", "MED-101", FECHA,
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 30),
                    EstadoHuecoDto.BLOQUEADO);

    @BeforeEach
    void preparar() throws Exception {
        SwingUtilities.invokeAndWait(() ->
                vista = new VistaGestionAgendas());
    }

    @Test
    void cpv01RecogeDatosIntroducidos() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            rellenarCampos();

            assertEquals("MED-101", vista.getIdMedico());
            assertEquals("2026-12-04", vista.getFecha());
            assertEquals("09:00", vista.getHoraInicio());
            assertEquals("09:30", vista.getHoraFin());
            assertEquals("Mantenimiento", vista.getMotivo());
        });
    }

    @Test
    void cpv02MuestraHuecosEnTabla() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE, OCUPADO));

            JTable tabla = tabla();

            assertEquals(2, tabla.getRowCount());
            assertEquals(4, tabla.getColumnCount());

            assertEquals("Hueco", tabla.getColumnName(0));
            assertEquals("Inicio", tabla.getColumnName(1));
            assertEquals("Fin", tabla.getColumnName(2));
            assertEquals("Estado", tabla.getColumnName(3));

            assertEquals("H-001", tabla.getValueAt(0, 0));
            assertEquals(LocalTime.of(9, 0),
                    tabla.getValueAt(0, 1));
            assertEquals(LocalTime.of(9, 30),
                    tabla.getValueAt(0, 2));
            assertEquals(EstadoHuecoDto.DISPONIBLE,
                    tabla.getValueAt(0, 3));

            assertEquals("H-002", tabla.getValueAt(1, 0));
        });
    }

    @Test
    void cpv03MuestraLosTresEstados() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(
                    List.of(DISPONIBLE, OCUPADO, BLOQUEADO));

            assertEquals(EstadoHuecoDto.DISPONIBLE,
                    tabla().getValueAt(0, 3));

            assertEquals(EstadoHuecoDto.OCUPADO,
                    tabla().getValueAt(1, 3));

            assertEquals(EstadoHuecoDto.BLOQUEADO,
                    tabla().getValueAt(2, 3));
        });
    }

    @Test
    void cpv04ObtieneHuecoSeleccionado() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(
                    List.of(DISPONIBLE, OCUPADO, BLOQUEADO));

            tabla().setRowSelectionInterval(1, 1);

            assertEquals("H-002",
                    vista.getIdHuecoSeleccionado());

            assertTrue(boton("Bloquear hueco").isEnabled());
            assertTrue(boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cpv05SinSeleccionDeshabilitaAcciones() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE));

            tabla().setRowSelectionInterval(0, 0);
            tabla().clearSelection();

            assertNull(vista.getIdHuecoSeleccionado());

            assertFalse(boton("Bloquear hueco").isEnabled());
            assertFalse(boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cpv06LimpiaFormulario() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            rellenarCampos();

            vista.mostrarHuecos(List.of(DISPONIBLE));
            tabla().setRowSelectionInterval(0, 0);

            vista.mostrarMensajeExito("Agenda consultada");

            vista.limpiarFormulario();

            assertEquals("", vista.getIdMedico());
            assertEquals("", vista.getFecha());
            assertEquals("", vista.getHoraInicio());
            assertEquals("", vista.getHoraFin());
            assertEquals("", vista.getMotivo());

            assertEquals(0, tabla().getRowCount());
            assertNull(vista.getIdHuecoSeleccionado());

            assertTrue(etiqueta(" ").getText().isBlank());

            assertFalse(boton("Bloquear hueco").isEnabled());
            assertFalse(boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cpv07MuestraMensajeExito() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String mensaje = "Agenda consultada correctamente.";

            vista.mostrarMensajeExito(mensaje);

            JLabel etiqueta = etiqueta(mensaje);

            assertEquals(mensaje, etiqueta.getText());
            assertEquals(new Color(31, 78, 95),
                    etiqueta.getForeground());
        });
    }

    @Test
    void cpv08MuestraMensajeError() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String mensaje = "No se pudo consultar la agenda.";

            vista.mostrarMensajeError(mensaje);

            JLabel etiqueta = etiqueta(mensaje);

            assertEquals(mensaje, etiqueta.getText());
            assertEquals(new Color(169, 50, 50),
                    etiqueta.getForeground());
        });
    }

    @Test
    void cpv09DeshabilitaControlesDuranteCarga() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE));
            tabla().setRowSelectionInterval(0, 0);

            vista.establecerCargando(true);

            for (JTextField campo : campos()) {
                assertFalse(campo.isEnabled());
            }

            assertFalse(tabla().isEnabled());

            assertFalse(boton("Consultar agenda").isEnabled());
            assertFalse(boton("Habilitar hueco").isEnabled());
            assertFalse(boton("Bloquear hueco").isEnabled());
            assertFalse(boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cpv10RestauraControlesTrasCarga() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE));

            vista.establecerCargando(true);
            vista.establecerCargando(false);

            for (JTextField campo : campos()) {
                assertTrue(campo.isEnabled());
            }

            assertTrue(tabla().isEnabled());

            assertTrue(boton("Consultar agenda").isEnabled());
            assertTrue(boton("Habilitar hueco").isEnabled());

            assertFalse(boton("Bloquear hueco").isEnabled());
            assertFalse(boton("Desbloquear hueco").isEnabled());

            tabla().setRowSelectionInterval(0, 0);

            vista.establecerCargando(true);
            vista.establecerCargando(false);

            assertTrue(boton("Bloquear hueco").isEnabled());
            assertTrue(boton("Desbloquear hueco").isEnabled());
        });
    }

    @Test
    void cpv11EjecutaAccionesRegistradas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger consultas = new AtomicInteger();
            AtomicInteger habilitaciones = new AtomicInteger();
            AtomicInteger bloqueos = new AtomicInteger();
            AtomicInteger desbloqueos = new AtomicInteger();

            vista.alConsultar(consultas::incrementAndGet);
            vista.alHabilitar(habilitaciones::incrementAndGet);
            vista.alBloquear(bloqueos::incrementAndGet);
            vista.alDesbloquear(desbloqueos::incrementAndGet);

            vista.mostrarHuecos(List.of(DISPONIBLE));
            tabla().setRowSelectionInterval(0, 0);

            boton("Consultar agenda").doClick(0);
            boton("Habilitar hueco").doClick(0);
            boton("Bloquear hueco").doClick(0);
            boton("Desbloquear hueco").doClick(0);

            assertEquals(1, consultas.get());
            assertEquals(1, habilitaciones.get());
            assertEquals(1, bloqueos.get());
            assertEquals(1, desbloqueos.get());
        });
    }

    @Test
    void cpv12TablaNoEditable() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE));

            for (int columna = 0;
                    columna < tabla().getColumnCount();
                    columna++) {

                assertFalse(
                        tabla().isCellEditable(0, columna));
            }
        });
    }

    @Test
    void cpv13SustituyeHuecosAnteriores() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarHuecos(List.of(DISPONIBLE, OCUPADO));

            tabla().setRowSelectionInterval(0, 0);

            vista.mostrarHuecos(List.of(BLOQUEADO));

            assertEquals(1, tabla().getRowCount());
            assertEquals("H-003", tabla().getValueAt(0, 0));
            assertNull(vista.getIdHuecoSeleccionado());

            assertFalse(boton("Bloquear hueco").isEnabled());
            assertFalse(boton("Desbloquear hueco").isEnabled());

            vista.mostrarHuecos(List.of());

            assertEquals(0, tabla().getRowCount());
        });
    }

    private void rellenarCampos() {
        List<JTextField> campos = campos();

        assertEquals(5, campos.size());

        campos.get(0).setText("MED-101");
        campos.get(1).setText("2026-12-04");
        campos.get(2).setText("09:00");
        campos.get(3).setText("09:30");
        campos.get(4).setText("Mantenimiento");
    }

    private List<JTextField> campos() {
        return buscarComponentes(vista, JTextField.class);
    }

    private JTable tabla() {
        return buscarComponentes(vista, JTable.class)
                .stream()
                .findFirst()
                .orElseThrow();
    }

    private JButton boton(String texto) {
        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow();
    }

    private JLabel etiqueta(String texto) {
        return buscarComponentes(vista, JLabel.class)
                .stream()
                .filter(etiqueta ->
                        texto.equals(etiqueta.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Container contenedor, Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        for (Component componente : contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {
                resultado.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {
                resultado.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return resultado;
    }
}
