package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.ParametroSistemaDto;

class VistaConfiguracionParametrosTest {

    @Test
    @DisplayName("CP-VI-01: Estado inicial de la vista con campos vacíos, tabla vacía y acciones habilitadas")
    void estadoInicialCorrecto() throws Exception {
        AtomicReference<VistaConfiguracionParametros> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new VistaConfiguracionParametros()));
        VistaConfiguracionParametros vista = ref.get();

        SwingUtilities.invokeAndWait(() -> assertAll(
                () -> assertEquals("", vista.getClave()),
                () -> assertEquals("", vista.getValor()),
                () -> assertEquals("", vista.getCategoria()),
                () -> assertEquals("", vista.getDescripcion()),
                () -> assertEquals(0, vista.getNumeroFilasTabla()),
                () -> assertTrue(vista.estanAccionesHabilitadas())));
    }

    @Test
    @DisplayName("CP-VI-02: Mostrar parámetros en tabla, seleccionar fila carga formulario y limpiar vacía campos")
    void mostrarSeleccionarYLimpiar() throws Exception {
        AtomicReference<VistaConfiguracionParametros> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new VistaConfiguracionParametros()));
        VistaConfiguracionParametros vista = ref.get();

        List<ParametroSistemaDto> datos = List.of(
                new ParametroSistemaDto("CLAVE_1", "30", "Desc 1", "CITACION"),
                new ParametroSistemaDto("CLAVE_2", "08:00", null, "HORARIO"));

        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarParametros(datos);
            assertEquals(2, vista.getNumeroFilasTabla());

            JTable tabla = buscarTabla(vista);
            assertNotNull(tabla);
            assertFalse(tabla.isCellEditable(0, 0));
            tabla.setRowSelectionInterval(0, 0);

            assertAll(
                    () -> assertEquals("CLAVE_1", vista.getClave()),
                    () -> assertEquals("30", vista.getValor()),
                    () -> assertEquals("CITACION", vista.getCategoria()),
                    () -> assertEquals("Desc 1", vista.getDescripcion()));

            vista.limpiarFormulario();
            assertAll(
                    () -> assertEquals("", vista.getClave()),
                    () -> assertEquals("", vista.getValor()),
                    () -> assertEquals("", vista.getCategoria()),
                    () -> assertEquals("", vista.getDescripcion()));
        });
    }

    @Test
    @DisplayName("CP-VI-03: Estado de carga deshabilita y rehabilita controles")
    void transicionEstadoCargando() throws Exception {
        AtomicReference<VistaConfiguracionParametros> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new VistaConfiguracionParametros()));
        VistaConfiguracionParametros vista = ref.get();

        SwingUtilities.invokeAndWait(() -> {
            vista.establecerCargando(true);
            assertFalse(vista.estanAccionesHabilitadas());
            assertEquals("Procesando solicitud...", vista.getMensajeEstado());

            vista.establecerCargando(false);
            assertTrue(vista.estanAccionesHabilitadas());
        });
    }

    @Test
    @DisplayName("CP-VI-04: Mensajes de estado, listeners y validación de nulos")
    void mensajesListenersYValidacionNulos() throws Exception {
        AtomicReference<VistaConfiguracionParametros> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new VistaConfiguracionParametros()));
        VistaConfiguracionParametros vista = ref.get();
        AtomicInteger contador = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            vista.mostrarMensajeExito("Guardado OK");
            assertEquals("Guardado OK", vista.getMensajeEstado());

            vista.mostrarMensajeError("Error detectado");
            assertEquals("Error detectado", vista.getMensajeEstado());

            vista.setClave(null);
            vista.setValor(null);
            vista.setCategoria(null);
            vista.setDescripcion(null);
            vista.mostrarParametros(null);
            assertEquals(0, vista.getNumeroFilasTabla());

            vista.alGuardar(contador::incrementAndGet);
            vista.alConsultar(contador::incrementAndGet);
            vista.alEliminar(contador::incrementAndGet);
            vista.alRefrescar(contador::incrementAndGet);
            vista.alLimpiar(contador::incrementAndGet);

            vista.pulsarGuardar();
            vista.pulsarConsultar();
            vista.pulsarEliminar();
            vista.pulsarRefrescar();
            vista.pulsarLimpiar();
            assertEquals(5, contador.get());

            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> vista.mostrarParametroEnFormulario(null)),
                    () -> assertThrows(NullPointerException.class, () -> vista.alGuardar(null)),
                    () -> assertThrows(NullPointerException.class, () -> vista.alConsultar(null)),
                    () -> assertThrows(NullPointerException.class, () -> vista.alEliminar(null)),
                    () -> assertThrows(NullPointerException.class, () -> vista.alRefrescar(null)),
                    () -> assertThrows(NullPointerException.class, () -> vista.alLimpiar(null)));
        });
    }

    private static JTable buscarTabla(Container contenedor) {
        for (Component comp : contenedor.getComponents()) {
            if (comp instanceof JTable tabla) {
                return tabla;
            }
            if (comp instanceof Container hijo) {
                JTable encontrada = buscarTabla(hijo);
                if (encontrada != null) {
                    return encontrada;
                }
            }
        }
        return null;
    }
}