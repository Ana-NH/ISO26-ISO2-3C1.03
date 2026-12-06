
package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Pruebas unitarias de la vista Swing del CU08.
 *
 * Verifica la presentación de los resultados, los mensajes,
 * los eventos y la habilitación de los controles.
 *
 * Casos V01-V23 documentados en:
 * docs/pruebas/CU08-casos-prueba-cliente.md.
 */
class VistaConsultaSolicitudesAgendasTest {

    private static final LocalDate FECHA_1 =
            LocalDate.of(2026, 12, 6);

    private static final LocalDate FECHA_2 =
            LocalDate.of(2026, 12, 7);

    private static final SolicitudPruebaDto SOLICITUD_1 =
            new SolicitudPruebaDto("SOL001", "PENDIENTE");

    private static final SolicitudPruebaDto SOLICITUD_2 =
            new SolicitudPruebaDto("SOL002", "CITADA");

    private static final HuecoAgendaDto HUECO_1 =
            new HuecoAgendaDto(
                    "H001",
                    "AGE001",
                    FECHA_1,
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private static final HuecoAgendaDto HUECO_2 =
            new HuecoAgendaDto(
                    "H002",
                    "AGE001",
                    FECHA_1,
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private VistaConsultaSolicitudesAgendas vista;

    private EstadoConsultaSolicitudesAgendas estado;

    @BeforeEach
    void preparar() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            vista = new VistaConsultaSolicitudesAgendas();

            estado = new EstadoConsultaSolicitudesAgendas();
        });
    }

    @Test
    @DisplayName("V01 - La vista contiene las dos pestañas de CU08")
    void construirVista() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Comprobar
            JTabbedPane pestanas = obtenerPestanas();

            assertAll(
                    () -> assertEquals(
                            2, pestanas.getTabCount()),
                    () -> assertEquals(
                            "Solicitudes",
                            pestanas.getTitleAt(0)),
                    () -> assertEquals(
                            "Agendas disponibles",
                            pestanas.getTitleAt(1)));
        });
    }

    @Test
    @DisplayName("V02 - Los controles comienzan deshabilitados")
    void controlesInicialmenteDeshabilitados()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Comprobar
            comprobarControles(false);

            assertEquals(
                    0, tablaSolicitudes().getRowCount());

            assertEquals(
                    0, tablaAgenda().getRowCount());
        });
    }

    @Test
    @DisplayName("V03 - Activar el modelo habilita los controles")
    void activarVista() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            comprobarControles(true);

            assertEquals(
                    FECHA_1.toString(), vista.leerFecha());
        });
    }

    @Test
    @DisplayName("V04 - Mostrar identificadores y estados de solicitudes")
    void visualizarSolicitudes() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarSolicitudes(
                    List.of(SOLICITUD_1, SOLICITUD_2));

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            JTable tabla = tablaSolicitudes();

            assertAll(
                    () -> assertEquals(
                            2, tabla.getRowCount()),
                    () -> assertEquals(
                            2, tabla.getColumnCount()),
                    () -> assertEquals(
                            "Identificador",
                            tabla.getColumnName(0)),
                    () -> assertEquals(
                            "Estado",
                            tabla.getColumnName(1)),
                    () -> assertEquals(
                            "SOL001", tabla.getValueAt(0, 0)),
                    () -> assertEquals(
                            "PENDIENTE", tabla.getValueAt(0, 1)),
                    () -> assertEquals(
                            "SOL002", tabla.getValueAt(1, 0)),
                    () -> assertEquals(
                            "CITADA", tabla.getValueAt(1, 1)));
        });
    }

    @Test
    @DisplayName("V05 - Mostrar identificador, fecha y horas de los huecos")
    void visualizarHuecos() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarAgenda(
                    FECHA_1,
                    List.of(HUECO_1, HUECO_2));

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            JTable tabla = tablaAgenda();

            assertAll(
                    () -> assertEquals(
                            2, tabla.getRowCount()),
                    () -> assertEquals(
                            4, tabla.getColumnCount()),
                    () -> assertEquals(
                            "Hueco", tabla.getColumnName(0)),
                    () -> assertEquals(
                            "Fecha", tabla.getColumnName(1)),
                    () -> assertEquals(
                            "Hora de inicio",
                            tabla.getColumnName(2)),
                    () -> assertEquals(
                            "Hora de fin",
                            tabla.getColumnName(3)),
                    () -> assertEquals(
                            "H001", tabla.getValueAt(0, 0)),
                    () -> assertEquals(
                            FECHA_1, tabla.getValueAt(0, 1)),
                    () -> assertEquals(
                            LocalTime.of(9, 0),
                            tabla.getValueAt(0, 2)),
                    () -> assertEquals(
                            LocalTime.of(9, 30),
                            tabla.getValueAt(0, 3)),
                    () -> assertEquals(
                            "H002", tabla.getValueAt(1, 0)),
                    () -> assertEquals(
                            FECHA_1, tabla.getValueAt(1, 1)),
                    () -> assertEquals(
                            LocalTime.of(10, 0),
                            tabla.getValueAt(1, 2)),
                    () -> assertEquals(
                            LocalTime.of(10, 30),
                            tabla.getValueAt(1, 3)));
        });
    }

    @Test
    @DisplayName("V06 - La tabla de solicitudes es de solo lectura")
    void solicitudesSoloLectura() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarSolicitudes(
                    List.of(SOLICITUD_1));

            vista.renderizar(estado);

            JTable tabla = tablaSolicitudes();

            // Ejecutar y comprobar
            for (int columna = 0;
                    columna < tabla.getColumnCount();
                    columna++) {

                assertFalse(
                        tabla.isCellEditable(0, columna));

                assertFalse(
                        tabla.editCellAt(0, columna));
            }
        });
    }

    @Test
    @DisplayName("V07 - La tabla de agenda es de solo lectura")
    void agendaSoloLectura() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarAgenda(
                    FECHA_1, List.of(HUECO_1));

            vista.renderizar(estado);

            JTable tabla = tablaAgenda();

            // Ejecutar y comprobar
            for (int columna = 0;
                    columna < tabla.getColumnCount();
                    columna++) {

                assertFalse(
                        tabla.isCellEditable(0, columna));

                assertFalse(
                        tabla.editCellAt(0, columna));
            }
        });
    }

    @Test
    @DisplayName("V08 - Una consulta pendiente deshabilita los controles")
    void consultaPendiente() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.iniciarConsultaSolicitudes();

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            comprobarControles(false);

            assertTrue(
                    contieneMensaje(
                            "Consultando solicitudes..."));

            // Preparar segunda operación
            estado.instalarSolicitudes(List.of());

            estado.iniciarConsultaAgenda();

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            comprobarControles(false);

            assertTrue(
                    contieneMensaje("Consultando agenda..."));
        });
    }

    @Test
    @DisplayName("V09 - Finalizar una consulta habilita los controles")
    void finalizarConsulta() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.iniciarConsultaSolicitudes();

            vista.renderizar(estado);

            comprobarControles(false);

            // Ejecutar
            estado.instalarSolicitudes(
                    List.of(SOLICITUD_1));

            vista.renderizar(estado);

            // Comprobar
            comprobarControles(true);

            assertEquals(
                    1, tablaSolicitudes().getRowCount());
        });
    }

    @Test
    @DisplayName("V10 - El botón de solicitudes ejecuta la acción registrada")
    void eventoConsultarSolicitudes() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            AtomicInteger llamadas = new AtomicInteger();

            vista.alConsultarSolicitudes(
                    llamadas::incrementAndGet);

            // Ejecutar
            botonSolicitudes().doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V11 - El botón de agenda ejecuta la acción registrada")
    void eventoConsultarAgenda() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            AtomicInteger llamadas = new AtomicInteger();

            vista.alConsultarAgenda(
                    llamadas::incrementAndGet);

            // Ejecutar
            botonAgenda().doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V12 - Modificar la fecha notifica el cambio")
    void eventoCambiarFecha() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            AtomicInteger llamadas = new AtomicInteger();

            vista.alCambiarFecha(
                    llamadas::incrementAndGet);

            // Ejecutar
            campoFecha().setText(FECHA_2.toString());

            // Comprobar
            assertTrue(llamadas.get() > 0);

            assertEquals(
                    FECHA_2.toString(), vista.leerFecha());
        });
    }

    @Test
    @DisplayName("V13 - Leer la fecha introducida en la vista")
    void leerFechaIntroducida() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            // Ejecutar
            campoFecha().setText(FECHA_2.toString());

            // Comprobar
            assertEquals(
                    FECHA_2.toString(), vista.leerFecha());
        });
    }

    @Test
    @DisplayName("V14 - Mostrar los mensajes de solicitudes")
    void mostrarMensajeSolicitudes() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarSolicitudes(List.of());

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            assertTrue(
                    contieneMensaje(
                            "No se han encontrado solicitudes."));

            // Preparar un error
            estado.errorSolicitudes("Error de solicitudes");

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            assertTrue(
                    contieneMensaje("Error de solicitudes"));

            assertFalse(
                    contieneMensaje(
                            "No se han encontrado solicitudes."));
        });
    }

    @Test
    @DisplayName("V15 - Mostrar los mensajes de agenda")
    void mostrarMensajeAgenda() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarAgenda(FECHA_1, List.of());

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            assertTrue(
                    contieneMensaje(
                            "No hay huecos disponibles para la fecha indicada."));

            // Preparar un error
            estado.errorAgenda("Error de agenda");

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            assertTrue(
                    contieneMensaje("Error de agenda"));

            assertFalse(
                    contieneMensaje(
                            "No hay huecos disponibles para la fecha indicada."));
        });
    }

    @Test
    @DisplayName("V16 - Limpiar el modelo elimina los resultados de la vista")
    void limpiarResultados() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarSolicitudes(
                    List.of(SOLICITUD_1));

            estado.instalarAgenda(
                    FECHA_1, List.of(HUECO_1));

            vista.renderizar(estado);

            assertEquals(
                    1, tablaSolicitudes().getRowCount());

            assertEquals(
                    1, tablaAgenda().getRowCount());

            // Ejecutar
            estado.limpiar();

            vista.renderizar(estado);

            // Comprobar
            assertAll(
                    () -> assertEquals(
                            0, tablaSolicitudes().getRowCount()),
                    () -> assertEquals(
                            0, tablaAgenda().getRowCount()),
                    () -> assertEquals(
                            "", vista.leerFecha()));

            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("V17 - Renderizar una fecha no genera eventos recursivos")
    void renderizarSinEventosRecursivos()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            AtomicInteger llamadas = new AtomicInteger();

            vista.alCambiarFecha(
                    llamadas::incrementAndGet);

            estado.cambiarFecha(FECHA_2.toString());

            // Ejecutar
            vista.renderizar(estado);

            // Comprobar
            assertEquals(0, llamadas.get());

            assertEquals(
                    FECHA_2.toString(), vista.leerFecha());
        });
    }

    @Test
    @DisplayName("V18 - Desactivar la vista restaura la primera pestaña")
    void restaurarPestanaInicial() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            vista.renderizar(estado);

            obtenerPestanas().setSelectedIndex(1);

            assertEquals(
                    1, obtenerPestanas().getSelectedIndex());

            // Ejecutar
            estado.limpiar();

            vista.renderizar(estado);

            // Comprobar
            assertEquals(
                    0, obtenerPestanas().getSelectedIndex());
        });
    }

    @Test
    @DisplayName("V19 - Rechazar la renderización de un modelo nulo")
    void renderizarModeloNulo() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Ejecutar y comprobar
            assertThrows(
                    NullPointerException.class,
                    () -> vista.renderizar(null));
        });
    }

    @Test
    @DisplayName("V20 - Sustituir resultados sin duplicar filas")
    void sustituirResultados() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Preparar
            estado.iniciar(FECHA_1);

            estado.instalarSolicitudes(
                    List.of(SOLICITUD_1, SOLICITUD_2));

            estado.instalarAgenda(
                    FECHA_1,
                    List.of(HUECO_1, HUECO_2));

            vista.renderizar(estado);

            assertEquals(
                    2, tablaSolicitudes().getRowCount());

            assertEquals(
                    2, tablaAgenda().getRowCount());

            // Ejecutar
            estado.instalarSolicitudes(
                    List.of(SOLICITUD_2));

            estado.instalarAgenda(
                    FECHA_1, List.of(HUECO_2));

            vista.renderizar(estado);

            // Comprobar
            assertAll(
                    () -> assertEquals(
                            1, tablaSolicitudes().getRowCount()),
                    () -> assertEquals(
                            "SOL002",
                            tablaSolicitudes().getValueAt(0, 0)),
                    () -> assertEquals(
                            1, tablaAgenda().getRowCount()),
                    () -> assertEquals(
                            "H002",
                            tablaAgenda().getValueAt(0, 0)));
        });
    }

    @Test
    @DisplayName("V21 - Rechazar una acción de solicitudes nula")
    void accionSolicitudesNula() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Ejecutar y comprobar
            assertThrows(
                    NullPointerException.class,
                    () -> vista.alConsultarSolicitudes(null));
        });
    }

    @Test
    @DisplayName("V22 - Rechazar una acción de agenda nula")
    void accionAgendaNula() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Ejecutar y comprobar
            assertThrows(
                    NullPointerException.class,
                    () -> vista.alConsultarAgenda(null));
        });
    }

    @Test
    @DisplayName("V23 - Rechazar una acción de cambio de fecha nula")
    void accionCambiarFechaNula() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            // Ejecutar y comprobar
            assertThrows(
                    NullPointerException.class,
                    () -> vista.alCambiarFecha(null));
        });
    }

    /**
     * Comprueba el estado de los controles de consulta.
     */
    private void comprobarControles(boolean habilitados) {

        assertAll(
                () -> assertEquals(
                        habilitados,
                        botonSolicitudes().isEnabled()),
                () -> assertEquals(
                        habilitados,
                        botonAgenda().isEnabled()),
                () -> assertEquals(
                        habilitados,
                        campoFecha().isEnabled()));
    }

    /**
     * Localiza el botón de consulta de solicitudes.
     */
    private JButton botonSolicitudes() {

        return buscarBoton("Consultar solicitudes");
    }

    /**
     * Localiza el botón de consulta de agenda.
     */
    private JButton botonAgenda() {

        return buscarBoton("Consultar agenda");
    }

    /**
     * Localiza un botón por su texto.
     */
    private JButton buscarBoton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra el botón: " + texto));
    }

    /**
     * Localiza el campo de fecha.
     */
    private JTextField campoFecha() {

        return buscarComponentes(vista, JTextField.class)
                .stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra el campo de fecha"));
    }

    /**
     * Localiza el componente de pestañas.
     */
    private JTabbedPane obtenerPestanas() {

        return buscarComponentes(vista, JTabbedPane.class)
                .stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentran las pestañas"));
    }

    /**
     * Localiza la tabla de solicitudes.
     */
    private JTable tablaSolicitudes() {

        return buscarTabla("Identificador");
    }

    /**
     * Localiza la tabla de agenda.
     */
    private JTable tablaAgenda() {

        return buscarTabla("Hueco");
    }

    /**
     * Localiza una tabla mediante su primera columna.
     */
    private JTable buscarTabla(String primeraColumna) {

        return buscarComponentes(vista, JTable.class)
                .stream()
                .filter(tabla -> tabla.getColumnCount() > 0)
                .filter(tabla -> primeraColumna.equals(
                        tabla.getColumnName(0)))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra la tabla: "
                        + primeraColumna));
    }

    /**
     * Comprueba si la vista contiene un mensaje determinado.
     */
    private boolean contieneMensaje(String mensaje) {

        return buscarComponentes(vista, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        mensaje.equals(etiqueta.getText()));
    }

    /**
     * Busca componentes Swing sin acceder a atributos privados.
     */
    private static <T extends Component>
            List<T> buscarComponentes(
                    Component componente,
                    Class<T> tipo) {

        List<T> encontrados = new ArrayList<>();

        if (tipo.isInstance(componente)) {

            encontrados.add(tipo.cast(componente));
        }

        if (componente instanceof Container contenedor) {

            for (Component hijo : contenedor.getComponents()) {

                encontrados.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return encontrados;
    }
}
