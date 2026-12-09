package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Color;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicHTML;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;

@DisplayName("CU04 - Vista de incidencias y encuestas del paciente")
class VistaIncidenciasEncuestasPacienteTest {

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 30);

    private VistaIncidenciasEncuestasPaciente vista;

    private JTextArea descripcion;
    private JTextArea comentario;

    private JComboBox<?> puntuacion;

    private JTable tablaIncidencias;
    private JTable tablaEncuestas;

    private JButton registrarIncidencia;
    private JButton registrarEncuesta;
    private JButton actualizar;
    private JButton volver;

    private JTabbedPane pestanas;
    private JLabel estado;

    private IncidenciaDto incidencia;
    private EncuestaSatisfaccionDto encuesta;

    @BeforeEach
    void preparar() throws Exception {

        incidencia = new IncidenciaDto(
                "INC-001",
                "Error al consultar una cita",
                FECHA,
                EstadoIncidenciaDto.ABIERTA);

        encuesta = new EncuestaSatisfaccionDto(
                "ENC-001",
                5,
                "Buena atención",
                FECHA);

        enEdt(() -> {

            vista = new VistaIncidenciasEncuestasPaciente();

            pestanas = buscarComponentes(
                    vista, JTabbedPane.class).getFirst();

            Container panelIncidencias =
                    (Container) pestanas.getComponentAt(0);

            Container panelEncuestas =
                    (Container) pestanas.getComponentAt(1);

            descripcion = buscarComponentes(
                    panelIncidencias, JTextArea.class).getFirst();

            comentario = buscarComponentes(
                    panelEncuestas, JTextArea.class).getFirst();

            puntuacion = buscarComponentes(
                    panelEncuestas, JComboBox.class).getFirst();

            tablaIncidencias = buscarComponentes(
                    panelIncidencias, JTable.class).getFirst();

            tablaEncuestas = buscarComponentes(
                    panelEncuestas, JTable.class).getFirst();

            registrarIncidencia =
                    buscarBoton("Registrar incidencia");

            registrarEncuesta =
                    buscarBoton("Enviar encuesta");

            actualizar = buscarBoton("Actualizar");

            volver = buscarBoton(
                    "Volver al área del paciente");

            estado = buscarComponentes(vista, JLabel.class)
                    .stream()
                    .filter(etiqueta ->
                            " ".equals(etiqueta.getText()))
                    .findFirst()
                    .orElseThrow();
        });
    }

    /**
     * Ejecuta las operaciones gráficas en el EDT
     * y propaga los errores de las comprobaciones.
     */
    private static void enEdt(Runnable accion)
            throws Exception {

        if (SwingUtilities.isEventDispatchThread()) {
            accion.run();
            return;
        }

        FutureTask<Void> tarea =
                new FutureTask<>(accion, null);

        SwingUtilities.invokeAndWait(tarea);

        try {
            tarea.get();
        } catch (java.util.concurrent.ExecutionException error) {

            if (error.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }

            if (error.getCause() instanceof RuntimeException fallo) {
                throw fallo;
            }

            throw error;
        }
    }

    /**
     * Localiza componentes mediante la jerarquía gráfica,
     * sin acceder a atributos privados mediante reflexión.
     */
    private static <T extends Component> List<T>
            buscarComponentes(
                    Container contenedor,
                    Class<T> tipo) {

        List<T> encontrados = new ArrayList<>();

        for (Component componente :
                contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {
                encontrados.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {
                encontrados.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return encontrados;
    }

    private JButton buscarBoton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("V01 - La vista contiene los componentes y el estado inicial")
    void componentesIniciales() throws Exception {

        enEdt(() -> {

            // Comprobar
            assertAll(
                    () -> assertEquals(2,
                            pestanas.getTabCount()),

                    () -> assertEquals("Incidencias",
                            pestanas.getTitleAt(0)),

                    () -> assertEquals(
                            "Encuestas de satisfacción",
                            pestanas.getTitleAt(1)),

                    () -> assertEquals("",
                            vista.descripcionIntroducida()),

                    () -> assertEquals("",
                            vista.comentarioIntroducido()),

                    () -> assertEquals(0,
                            vista.puntuacionIntroducida()),

                    () -> assertEquals(0,
                            tablaIncidencias.getRowCount()),

                    () -> assertEquals(0,
                            tablaEncuestas.getRowCount()),

                    () -> assertFalse(
                            registrarIncidencia.isEnabled()),

                    () -> assertFalse(
                            registrarEncuesta.isEnabled()),

                    () -> assertFalse(
                            actualizar.isEnabled()),

                    () -> assertTrue(volver.isEnabled()));
        });
    }

    @Test
    @DisplayName("V02 - Las puntuaciones disponibles son del 1 al 5")
    void puntuacionesDisponibles() throws Exception {

        enEdt(() -> {

            // Comprobar
            assertEquals(5, puntuacion.getItemCount());

            for (int i = 0; i < 5; i++) {
                assertEquals(i + 1,
                        puntuacion.getItemAt(i));
            }

            assertEquals(-1,
                    puntuacion.getSelectedIndex());
        });
    }

    @Test
    @DisplayName("V03 - Leer la descripción introducida")
    void leerDescripcion() throws Exception {

        enEdt(() -> {

            // Preparar
            String texto = "Problema de acceso";

            // Ejecutar
            descripcion.setText(texto);

            // Comprobar
            assertEquals(texto,
                    vista.descripcionIntroducida());
        });
    }

    @ParameterizedTest(name = "V04 - Leer puntuación {0}")
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void leerPuntuacion(int valor) throws Exception {

        enEdt(() -> {

            // Ejecutar
            puntuacion.setSelectedItem(valor);

            // Comprobar
            assertEquals(valor,
                    vista.puntuacionIntroducida());
        });
    }

    @Test
    @DisplayName("V05 - Leer el comentario introducido")
    void leerComentario() throws Exception {

        enEdt(() -> {

            // Preparar
            String texto = "Atención satisfactoria";

            // Ejecutar
            comentario.setText(texto);

            // Comprobar
            assertEquals(texto,
                    vista.comentarioIntroducido());
        });
    }

    @Test
    @DisplayName("V06 - Un comentario vacío no devuelve null")
    void comentarioVacio() throws Exception {

        enEdt(() -> {

            // Ejecutar
            comentario.setText("");

            // Comprobar
            assertNotNull(vista.comentarioIntroducido());

            assertEquals("",
                    vista.comentarioIntroducido());
        });
    }

    @Test
    @DisplayName("V07 - Presentar una lista vacía de incidencias")
    void incidenciasVacias() throws Exception {

        enEdt(() -> {

            // Preparar
            vista.presentarIncidencias(
                    List.of(incidencia));

            // Ejecutar
            vista.presentarIncidencias(List.of());

            // Comprobar
            assertEquals(0,
                    tablaIncidencias.getRowCount());
        });
    }

    @Test
    @DisplayName("V08 - Presentar los datos de una incidencia")
    void presentarIncidencia() throws Exception {

        enEdt(() -> {

            // Ejecutar
            vista.presentarIncidencias(
                    List.of(incidencia));

            // Comprobar
            assertAll(
                    () -> assertEquals(1,
                            tablaIncidencias.getRowCount()),

                    () -> assertEquals(4,
                            tablaIncidencias.getColumnCount()),

                    () -> assertEquals("Código",
                            tablaIncidencias.getColumnName(0)),

                    () -> assertEquals("Descripción",
                            tablaIncidencias.getColumnName(1)),

                    () -> assertEquals("Fecha de registro",
                            tablaIncidencias.getColumnName(2)),

                    () -> assertEquals("Estado",
                            tablaIncidencias.getColumnName(3)),

                    () -> assertEquals("INC-001",
                            tablaIncidencias.getValueAt(0, 0)),

                    () -> assertEquals(
                            "Error al consultar una cita",
                            tablaIncidencias.getValueAt(0, 1)),

                    () -> assertEquals("08/12/2026 10:30",
                            tablaIncidencias.getValueAt(0, 2)),

                    () -> assertEquals("Abierta",
                            tablaIncidencias.getValueAt(0, 3)));
        });
    }

    @Test
    @DisplayName("V09 - Presentar una lista vacía de encuestas")
    void encuestasVacias() throws Exception {

        enEdt(() -> {

            // Preparar
            vista.presentarEncuestas(List.of(encuesta));

            // Ejecutar
            vista.presentarEncuestas(List.of());

            // Comprobar
            assertEquals(0,
                    tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("V10 - Presentar los datos de una encuesta")
    void presentarEncuesta() throws Exception {

        enEdt(() -> {

            // Ejecutar
            vista.presentarEncuestas(List.of(encuesta));

            // Comprobar
            assertAll(
                    () -> assertEquals(1,
                            tablaEncuestas.getRowCount()),

                    () -> assertEquals(4,
                            tablaEncuestas.getColumnCount()),

                    () -> assertEquals("Código",
                            tablaEncuestas.getColumnName(0)),

                    () -> assertEquals("Puntuación",
                            tablaEncuestas.getColumnName(1)),

                    () -> assertEquals("Comentario",
                            tablaEncuestas.getColumnName(2)),

                    () -> assertEquals("Fecha de envío",
                            tablaEncuestas.getColumnName(3)),

                    () -> assertEquals("ENC-001",
                            tablaEncuestas.getValueAt(0, 0)),

                    () -> assertEquals("5/5",
                            tablaEncuestas.getValueAt(0, 1)),

                    () -> assertEquals("Buena atención",
                            tablaEncuestas.getValueAt(0, 2)),

                    () -> assertEquals("08/12/2026 10:30",
                            tablaEncuestas.getValueAt(0, 3)));
        });
    }

    @Test
    @DisplayName("V11 - Presentar los tres estados de incidencia")
    void presentarEstadosIncidencia() throws Exception {

        enEdt(() -> {

            // Preparar
            var abierta = new IncidenciaDto(
                    "INC-001", "Primera", FECHA,
                    EstadoIncidenciaDto.ABIERTA);

            var revision = new IncidenciaDto(
                    "INC-002", "Segunda", FECHA,
                    EstadoIncidenciaDto.EN_REVISION);

            var resuelta = new IncidenciaDto(
                    "INC-003", "Tercera", FECHA,
                    EstadoIncidenciaDto.RESUELTA);

            // Ejecutar
            vista.presentarIncidencias(
                    List.of(abierta, revision, resuelta));

            // Comprobar
            assertAll(
                    () -> assertEquals("Abierta",
                            tablaIncidencias.getValueAt(0, 3)),

                    () -> assertEquals("En revisión",
                            tablaIncidencias.getValueAt(1, 3)),

                    () -> assertEquals("Resuelta",
                            tablaIncidencias.getValueAt(2, 3)));
        });
    }

    @Test
    @DisplayName("V12 - Las fechas se muestran con el formato establecido")
    void formatoFechas() throws Exception {

        enEdt(() -> {

            // Preparar
            LocalDateTime fecha =
                    LocalDateTime.of(2026, 1, 2, 8, 5);

            var nuevaIncidencia = new IncidenciaDto(
                    "INC-002", "Prueba", fecha,
                    EstadoIncidenciaDto.ABIERTA);

            var nuevaEncuesta = new EncuestaSatisfaccionDto(
                    "ENC-002", 3, "", fecha);

            // Ejecutar
            vista.presentarIncidencias(
                    List.of(nuevaIncidencia));

            vista.presentarEncuestas(
                    List.of(nuevaEncuesta));

            // Comprobar
            assertEquals("02/01/2026 08:05",
                    tablaIncidencias.getValueAt(0, 2));

            assertEquals("02/01/2026 08:05",
                    tablaEncuestas.getValueAt(0, 3));
        });
    }

    @Test
    @DisplayName("V13 - La tabla de incidencias no es editable")
    void incidenciasNoEditables() throws Exception {

        enEdt(() -> {

            // Preparar
            vista.presentarIncidencias(
                    List.of(incidencia));

            // Comprobar
            for (int columna = 0;
                    columna < tablaIncidencias.getColumnCount();
                    columna++) {

                assertFalse(tablaIncidencias
                        .isCellEditable(0, columna));
            }

            assertFalse(tablaIncidencias
                    .getTableHeader().getReorderingAllowed());
        });
    }

    @Test
    @DisplayName("V14 - La tabla de encuestas no es editable")
    void encuestasNoEditables() throws Exception {

        enEdt(() -> {

            // Preparar
            vista.presentarEncuestas(List.of(encuesta));

            // Comprobar
            for (int columna = 0;
                    columna < tablaEncuestas.getColumnCount();
                    columna++) {

                assertFalse(tablaEncuestas
                        .isCellEditable(0, columna));
            }

            assertFalse(tablaEncuestas
                    .getTableHeader().getReorderingAllowed());
        });
    }

    @Test
    @DisplayName("V15 - Registrar incidencia ejecuta la acción asociada")
    void accionRegistrarIncidencia() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger llamadas = new AtomicInteger();

            vista.alRegistrarIncidencia(
                    llamadas::incrementAndGet);

            vista.habilitarControles(true);

            // Ejecutar
            registrarIncidencia.doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V16 - Enviar encuesta ejecuta la acción asociada")
    void accionRegistrarEncuesta() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger llamadas = new AtomicInteger();

            vista.alRegistrarEncuesta(
                    llamadas::incrementAndGet);

            vista.habilitarControles(true);

            // Ejecutar
            registrarEncuesta.doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V17 - Actualizar ejecuta la acción asociada")
    void accionActualizar() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger llamadas = new AtomicInteger();

            vista.alActualizar(llamadas::incrementAndGet);

            vista.habilitarControles(true);

            // Ejecutar
            actualizar.doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V18 - Volver ejecuta su acción incluso con controles bloqueados")
    void accionVolver() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger llamadas = new AtomicInteger();

            vista.alVolver(llamadas::incrementAndGet);

            vista.habilitarControles(false);

            // Ejecutar
            volver.doClick(0);

            // Comprobar
            assertEquals(1, llamadas.get());
        });
    }

    @Test
    @DisplayName("V19 - Mostrar un mensaje satisfactorio")
    void mensajeSatisfactorio() throws Exception {

        enEdt(() -> {

            // Ejecutar
            vista.mostrarEstado(
                    "Incidencia registrada correctamente",
                    false);

            // Comprobar
            assertEquals(
                    "Incidencia registrada correctamente",
                    estado.getText());

            assertEquals(new Color(31, 78, 95),
                    estado.getForeground());
        });
    }

    @Test
    @DisplayName("V20 - Mostrar un mensaje de error diferenciado")
    void mensajeError() throws Exception {

        enEdt(() -> {

            // Ejecutar
            vista.mostrarEstado(
                    "La descripción es obligatoria",
                    true);

            // Comprobar
            assertEquals(
                    "La descripción es obligatoria",
                    estado.getText());

            assertEquals(new Color(155, 32, 32),
                    estado.getForeground());
        });
    }

    @Test
    @DisplayName("V21 - Deshabilitar los controles bloquea las operaciones")
    void deshabilitarControles() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger llamadas = new AtomicInteger();

            vista.alRegistrarIncidencia(
                    llamadas::incrementAndGet);

            vista.alRegistrarEncuesta(
                    llamadas::incrementAndGet);

            vista.alActualizar(
                    llamadas::incrementAndGet);

            vista.habilitarControles(true);

            // Ejecutar
            vista.habilitarControles(false);

            registrarIncidencia.doClick(0);
            registrarEncuesta.doClick(0);
            actualizar.doClick(0);

            // Comprobar
            assertAll(
                    () -> assertFalse(descripcion.isEnabled()),
                    () -> assertFalse(comentario.isEnabled()),
                    () -> assertFalse(puntuacion.isEnabled()),

                    () -> assertFalse(
                            registrarIncidencia.isEnabled()),

                    () -> assertFalse(
                            registrarEncuesta.isEnabled()),

                    () -> assertFalse(actualizar.isEnabled()),

                    () -> assertFalse(
                            tablaIncidencias.isEnabled()),

                    () -> assertFalse(
                            tablaEncuestas.isEnabled()),

                    () -> assertTrue(volver.isEnabled()),

                    () -> assertEquals(0, llamadas.get()));
        });
    }

    @Test
    @DisplayName("V22 - Habilitar todos los controles")
    void habilitarControles() throws Exception {

        enEdt(() -> {

            // Ejecutar
            vista.habilitarControles(true);

            // Comprobar
            assertAll(
                    () -> assertTrue(descripcion.isEnabled()),
                    () -> assertTrue(comentario.isEnabled()),
                    () -> assertTrue(puntuacion.isEnabled()),

                    () -> assertTrue(
                            registrarIncidencia.isEnabled()),

                    () -> assertTrue(
                            registrarEncuesta.isEnabled()),

                    () -> assertTrue(actualizar.isEnabled()),

                    () -> assertTrue(
                            tablaIncidencias.isEnabled()),

                    () -> assertTrue(
                            tablaEncuestas.isEnabled()),

                    () -> assertTrue(volver.isEnabled()));
        });
    }

    @Test
    @DisplayName("V23 - Permitir actualizar sin permitir nuevos registros")
    void habilitarSoloActualizacion() throws Exception {

        enEdt(() -> {

            // Preparar
            AtomicInteger registros = new AtomicInteger();
            AtomicInteger consultas = new AtomicInteger();

            vista.alRegistrarIncidencia(
                    registros::incrementAndGet);

            vista.alRegistrarEncuesta(
                    registros::incrementAndGet);

            vista.alActualizar(
                    consultas::incrementAndGet);

            // Ejecutar
            vista.habilitarControles(true, false);

            registrarIncidencia.doClick(0);
            registrarEncuesta.doClick(0);
            actualizar.doClick(0);

            // Comprobar
            assertAll(
                    () -> assertTrue(actualizar.isEnabled()),

                    () -> assertTrue(
                            tablaIncidencias.isEnabled()),

                    () -> assertTrue(
                            tablaEncuestas.isEnabled()),

                    () -> assertFalse(
                            registrarIncidencia.isEnabled()),

                    () -> assertFalse(
                            registrarEncuesta.isEnabled()),

                    () -> assertFalse(descripcion.isEnabled()),
                    () -> assertFalse(comentario.isEnabled()),
                    () -> assertFalse(puntuacion.isEnabled()),

                    () -> assertTrue(volver.isEnabled()),

                    () -> assertEquals(0, registros.get()),

                    () -> assertEquals(1, consultas.get()));
        });
    }

    @Test
    @DisplayName("V24 - Limpiar únicamente el formulario de incidencia")
    void limpiarFormularioIncidencia() throws Exception {

        enEdt(() -> {

            // Preparar
            descripcion.setText("Incidencia pendiente");
            comentario.setText("Comentario pendiente");
            puntuacion.setSelectedItem(4);

            vista.presentarIncidencias(
                    List.of(incidencia));

            // Ejecutar
            vista.limpiarFormularioIncidencia();

            // Comprobar
            assertEquals("",
                    vista.descripcionIntroducida());

            assertEquals("Comentario pendiente",
                    vista.comentarioIntroducido());

            assertEquals(4,
                    vista.puntuacionIntroducida());

            assertEquals(1,
                    tablaIncidencias.getRowCount());
        });
    }

    @Test
    @DisplayName("V25 - Limpiar únicamente el formulario de encuesta")
    void limpiarFormularioEncuesta() throws Exception {

        enEdt(() -> {

            // Preparar
            descripcion.setText("Incidencia pendiente");
            comentario.setText("Comentario pendiente");
            puntuacion.setSelectedItem(5);

            vista.presentarEncuestas(
                    List.of(encuesta));

            // Ejecutar
            vista.limpiarFormularioEncuesta();

            // Comprobar
            assertEquals("",
                    vista.comentarioIntroducido());

            assertEquals(0,
                    vista.puntuacionIntroducida());

            assertEquals(-1,
                    puntuacion.getSelectedIndex());

            assertEquals("Incidencia pendiente",
                    vista.descripcionIntroducida());

            assertEquals(1,
                    tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("V26 - Limpiar la vista elimina los datos de la sesión")
    void limpiarVista() throws Exception {

        enEdt(() -> {

            // Preparar
            descripcion.setText("Datos del paciente");
            comentario.setText("Comentario del paciente");
            puntuacion.setSelectedItem(5);

            vista.presentarIncidencias(
                    List.of(incidencia));

            vista.presentarEncuestas(
                    List.of(encuesta));

            vista.mostrarEstado("Datos cargados", true);

            pestanas.setSelectedIndex(1);

            vista.habilitarControles(true);

            // Ejecutar
            vista.limpiar();

            // Comprobar
            assertAll(
                    () -> assertEquals("",
                            vista.descripcionIntroducida()),

                    () -> assertEquals("",
                            vista.comentarioIntroducido()),

                    () -> assertEquals(0,
                            vista.puntuacionIntroducida()),

                    () -> assertEquals(0,
                            tablaIncidencias.getRowCount()),

                    () -> assertEquals(0,
                            tablaEncuestas.getRowCount()),

                    () -> assertEquals(0,
                            pestanas.getSelectedIndex()),

                    () -> assertEquals(" ", estado.getText()),

                    () -> assertEquals(new Color(31, 78, 95),
                            estado.getForeground()),

                    () -> assertFalse(
                            registrarIncidencia.isEnabled()),

                    () -> assertFalse(
                            registrarEncuesta.isEnabled()),

                    () -> assertFalse(actualizar.isEnabled()),

                    () -> assertTrue(volver.isEnabled()));
        });
    }

    @Test
    @DisplayName("V27 - Los textos HTML se presentan literalmente")
    void mostrarHtmlLiteral() throws Exception {

        enEdt(() -> {

            // Preparar
            String texto = "<html><b>Texto de prueba</b></html>";

            var nuevaIncidencia = new IncidenciaDto(
                    "INC-002", texto, FECHA,
                    EstadoIncidenciaDto.ABIERTA);

            var nuevaEncuesta = new EncuestaSatisfaccionDto(
                    "ENC-002", 3, texto, FECHA);

            // Ejecutar
            vista.presentarIncidencias(
                    List.of(nuevaIncidencia));

            vista.presentarEncuestas(
                    List.of(nuevaEncuesta));

            Component renderIncidencia =
                    tablaIncidencias.prepareRenderer(
                            tablaIncidencias.getCellRenderer(0, 1),
                            0, 1);

            Component renderEncuesta =
                    tablaEncuestas.prepareRenderer(
                            tablaEncuestas.getCellRenderer(0, 2),
                            0, 2);

            // Comprobar
            JLabel etiquetaIncidencia =
                    assertInstanceOf(
                            JLabel.class, renderIncidencia);

            JLabel etiquetaEncuesta =
                    assertInstanceOf(
                            JLabel.class, renderEncuesta);

            assertEquals(texto,
                    etiquetaIncidencia.getText());

            assertEquals(texto,
                    etiquetaEncuesta.getText());

            assertEquals(Boolean.TRUE,
                    ((JComponent) renderIncidencia)
                            .getClientProperty("html.disable"));

            assertEquals(Boolean.TRUE,
                    ((JComponent) renderEncuesta)
                            .getClientProperty("html.disable"));

            assertNull(etiquetaIncidencia
                    .getClientProperty(BasicHTML.propertyKey));

            assertNull(etiquetaEncuesta
                    .getClientProperty(BasicHTML.propertyKey));
        });
    }

    @Test
    @DisplayName("V28 - Actualizar los listados no duplica registros")
    void sustituirListados() throws Exception {

        enEdt(() -> {

            // Preparar
            vista.presentarIncidencias(
                    List.of(incidencia));

            vista.presentarEncuestas(
                    List.of(encuesta));

            var nuevaIncidencia = new IncidenciaDto(
                    "INC-002",
                    "Nueva incidencia",
                    FECHA,
                    EstadoIncidenciaDto.EN_REVISION);

            var nuevaEncuesta = new EncuestaSatisfaccionDto(
                    "ENC-002",
                    2,
                    "",
                    FECHA);

            // Ejecutar
            vista.presentarIncidencias(
                    List.of(nuevaIncidencia));

            vista.presentarEncuestas(
                    List.of(nuevaEncuesta));

            // Comprobar
            assertAll(
                    () -> assertEquals(1,
                            tablaIncidencias.getRowCount()),

                    () -> assertEquals(1,
                            tablaEncuestas.getRowCount()),

                    () -> assertEquals("INC-002",
                            tablaIncidencias.getValueAt(0, 0)),

                    () -> assertEquals("ENC-002",
                            tablaEncuestas.getValueAt(0, 0)),

                    () -> assertEquals("2/5",
                            tablaEncuestas.getValueAt(0, 1)));
        });
    }
}