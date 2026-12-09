package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;

/**
 * Vista del CU04: comunicar incidencias y completar
 * encuestas de satisfacción.
 *
 * Presenta los formularios y los datos recibidos
 * del controlador, sin incorporar lógica de negocio.
 */
public final class VistaIncidenciasEncuestasPaciente
        extends JPanel {

    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private static final Color COLOR_MENSAJE =
            new Color(31, 78, 95);

    private static final Color COLOR_ERROR =
            new Color(155, 32, 32);

    private final JTextArea descripcion =
            new JTextArea(4, 40);

    private final JComboBox<Integer> puntuacion =
            new JComboBox<>(new Integer[] {1, 2, 3, 4, 5});

    private final JTextArea comentario =
            new JTextArea(4, 40);

    private final JButton registrarIncidencia =
            new JButton("Registrar incidencia");

    private final JButton registrarEncuesta =
            new JButton("Enviar encuesta");

    private final JButton actualizar =
            new JButton("Actualizar");

    private final JButton volver =
            new JButton("Volver al área del paciente");

    private final JLabel estado = new JLabel(" ");

    private final JTabbedPane pestanas = new JTabbedPane();

    private final DefaultTableModel modeloIncidencias =
            modeloLectura(
                    "Código",
                    "Descripción",
                    "Fecha de registro",
                    "Estado");

    private final DefaultTableModel modeloEncuestas =
            modeloLectura(
                    "Código",
                    "Puntuación",
                    "Comentario",
                    "Fecha de envío");

    private final JTable tablaIncidencias =
            tablaLectura(modeloIncidencias);

    private final JTable tablaEncuestas =
            tablaLectura(modeloEncuestas);

    public VistaIncidenciasEncuestasPaciente() {

        super(new BorderLayout(0, 12));

        setBorder(BorderFactory.createEmptyBorder(
                20, 24, 20, 24));

        var titulo = new JLabel("Incidencias y encuestas");

        titulo.setFont(
                titulo.getFont().deriveFont(Font.BOLD, 22f));

        add(titulo, BorderLayout.NORTH);

        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);

        comentario.setLineWrap(true);
        comentario.setWrapStyleWord(true);

        puntuacion.setSelectedIndex(-1);

        configurarTablas();

        pestanas.addTab(
                "Incidencias",
                crearPanelIncidencias());

        pestanas.addTab(
                "Encuestas de satisfacción",
                crearPanelEncuestas());

        add(pestanas, BorderLayout.CENTER);

        add(crearPie(), BorderLayout.SOUTH);

        habilitarControles(false);
    }

    /**
     * Construye la pestaña de incidencias.
     */
    private JPanel crearPanelIncidencias() {

        var panel = new JPanel(new BorderLayout(0, 12));

        panel.setBorder(BorderFactory.createEmptyBorder(
                12, 12, 12, 12));

        var formulario = new JPanel(new BorderLayout(0, 8));

        formulario.setBorder(
                BorderFactory.createTitledBorder(
                        "Comunicar una incidencia"));

        var etiqueta = new JLabel(
                "Descripción de la incidencia:");

        etiqueta.setLabelFor(descripcion);

        formulario.add(etiqueta, BorderLayout.NORTH);

        formulario.add(
                new JScrollPane(descripcion),
                BorderLayout.CENTER);

        var acciones = new JPanel(
                new FlowLayout(FlowLayout.TRAILING));

        acciones.add(registrarIncidencia);

        formulario.add(acciones, BorderLayout.SOUTH);

        var listado = new JScrollPane(tablaIncidencias);

        listado.setBorder(
                BorderFactory.createTitledBorder(
                        "Mis incidencias"));

        panel.add(formulario, BorderLayout.NORTH);
        panel.add(listado, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Construye la pestaña de encuestas.
     */
    private JPanel crearPanelEncuestas() {

        var panel = new JPanel(new BorderLayout(0, 12));

        panel.setBorder(BorderFactory.createEmptyBorder(
                12, 12, 12, 12));

        var formulario = new JPanel(new BorderLayout(0, 8));

        formulario.setBorder(
                BorderFactory.createTitledBorder(
                        "Completar una encuesta"));

        var valoracion = new JPanel(
                new FlowLayout(FlowLayout.LEADING, 8, 0));

        var etiquetaPuntuacion =
                new JLabel("Puntuación (1-5):");

        etiquetaPuntuacion.setLabelFor(puntuacion);

        valoracion.add(etiquetaPuntuacion);
        valoracion.add(puntuacion);

        var panelComentario =
                new JPanel(new BorderLayout(0, 6));

        var etiquetaComentario =
                new JLabel("Comentario (opcional):");

        etiquetaComentario.setLabelFor(comentario);

        panelComentario.add(
                etiquetaComentario,
                BorderLayout.NORTH);

        panelComentario.add(
                new JScrollPane(comentario),
                BorderLayout.CENTER);

        var acciones = new JPanel(
                new FlowLayout(FlowLayout.TRAILING));

        acciones.add(registrarEncuesta);

        formulario.add(valoracion, BorderLayout.NORTH);

        formulario.add(
                panelComentario,
                BorderLayout.CENTER);

        formulario.add(acciones, BorderLayout.SOUTH);

        var listado = new JScrollPane(tablaEncuestas);

        listado.setBorder(
                BorderFactory.createTitledBorder(
                        "Mis encuestas"));

        panel.add(formulario, BorderLayout.NORTH);
        panel.add(listado, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Construye la zona de mensajes y navegación.
     */
    private JPanel crearPie() {

        var acciones = new JPanel(new BorderLayout());

        acciones.add(actualizar, BorderLayout.WEST);
        acciones.add(volver, BorderLayout.EAST);

        var pie = new JPanel(new BorderLayout(0, 8));

        pie.add(estado, BorderLayout.CENTER);
        pie.add(acciones, BorderLayout.SOUTH);

        return pie;
    }

    private void configurarTablas() {

        tablaIncidencias.setPreferredScrollableViewportSize(
                new Dimension(690, 190));

        tablaEncuestas.setPreferredScrollableViewportSize(
                new Dimension(690, 190));

        tablaIncidencias.getColumnModel()
                .getColumn(1).setPreferredWidth(260);

        tablaIncidencias.getColumnModel()
                .getColumn(2).setPreferredWidth(140);

        tablaEncuestas.getColumnModel()
                .getColumn(2).setPreferredWidth(260);

        tablaEncuestas.getColumnModel()
                .getColumn(3).setPreferredWidth(140);
    }

    /**
     * Devuelve la descripción introducida por el usuario.
     */
    public String descripcionIntroducida() {
        return descripcion.getText();
    }

    /**
     * Devuelve la puntuación seleccionada.
     * Devuelve 0 cuando todavía no existe selección.
     */
    public int puntuacionIntroducida() {

        Integer valor = (Integer) puntuacion.getSelectedItem();

        return valor == null ? 0 : valor;
    }

    /**
     * Devuelve el comentario introducido por el usuario.
     */
    public String comentarioIntroducido() {
        return comentario.getText();
    }

    public void alRegistrarIncidencia(Runnable accion) {

        registrarIncidencia.addActionListener(
                evento -> accion.run());
    }

    public void alRegistrarEncuesta(Runnable accion) {

        registrarEncuesta.addActionListener(
                evento -> accion.run());
    }

    public void alActualizar(Runnable accion) {

        actualizar.addActionListener(
                evento -> accion.run());
    }

    public void alVolver(Runnable accion) {

        volver.addActionListener(
                evento -> accion.run());
    }

    /**
     * Presenta las incidencias recibidas del controlador.
     */
    public void presentarIncidencias(
            List<IncidenciaDto> incidencias) {

        modeloIncidencias.setRowCount(0);

        for (var incidencia : incidencias) {

            modeloIncidencias.addRow(new Object[] {
                    incidencia.idIncidencia(),
                    incidencia.descripcion(),
                    FECHA_HORA.format(
                            incidencia.fechaRegistro()),
                    textoEstado(incidencia.estado())
            });
        }
    }

    /**
     * Presenta las encuestas recibidas del controlador.
     */
    public void presentarEncuestas(
            List<EncuestaSatisfaccionDto> encuestas) {

        modeloEncuestas.setRowCount(0);

        for (var encuesta : encuestas) {

            modeloEncuestas.addRow(new Object[] {
                    encuesta.idEncuesta(),
                    encuesta.puntuacion() + "/5",
                    encuesta.comentario(),
                    FECHA_HORA.format(
                            encuesta.fechaEnvio())
            });
        }
    }

    /**
     * Muestra un mensaje informativo o de error.
     */
    public void mostrarEstado(
            String mensaje, boolean error) {

        estado.setText(
                mensaje.isEmpty() ? " " : mensaje);

        estado.setForeground(
                error ? COLOR_ERROR : COLOR_MENSAJE);
    }

    /**
     * Habilita o deshabilita las operaciones de la vista.
     *
     * El botón Volver permanece disponible para permitir
     * abandonar la pantalla durante una operación.
     */
    public void habilitarControles(boolean habilitados) {

    habilitarControles(habilitados, habilitados);
}

public void habilitarControles(
        boolean permitirActualizar,
        boolean permitirRegistrar) {

    descripcion.setEnabled(permitirRegistrar);
    puntuacion.setEnabled(permitirRegistrar);
    comentario.setEnabled(permitirRegistrar);

    registrarIncidencia.setEnabled(permitirRegistrar);
    registrarEncuesta.setEnabled(permitirRegistrar);

    actualizar.setEnabled(permitirActualizar);

    tablaIncidencias.setEnabled(permitirActualizar);
    tablaEncuestas.setEnabled(permitirActualizar);
}
    /**
     * Restablece el formulario de incidencias.
     */
    public void limpiarFormularioIncidencia() {
        descripcion.setText("");
    }

    /**
     * Restablece el formulario de encuestas.
     */
    public void limpiarFormularioEncuesta() {

        puntuacion.setSelectedIndex(-1);
        comentario.setText("");
    }

    /**
     * Elimina los datos de presentación y restablece
     * el estado inicial de la vista.
     */
    public void limpiar() {

        presentarIncidencias(List.of());
        presentarEncuestas(List.of());

        limpiarFormularioIncidencia();
        limpiarFormularioEncuesta();

        pestanas.setSelectedIndex(0);

        mostrarEstado("", false);

        habilitarControles(false);
    }

    /**
     * Crea un modelo de tabla no editable.
     */
    private static DefaultTableModel modeloLectura(
            String... columnas) {

        return new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(
                    int fila, int columna) {

                return false;
            }
        };
    }

    /**
     * Configura una tabla de consulta.
     */
    private static JTable tablaLectura(
            DefaultTableModel modelo) {

        var tabla = new JTable(modelo);

        tabla.getTableHeader()
                .setReorderingAllowed(false);

        tabla.setRowSelectionAllowed(false);
        tabla.setFocusable(false);
        tabla.setFillsViewportHeight(true);

        var renderizador = new DefaultTableCellRenderer();

        renderizador.putClientProperty(
                "html.disable", Boolean.TRUE);

        tabla.setDefaultRenderer(
                Object.class, renderizador);

        return tabla;
    }

    /**
     * Convierte el estado recibido en un texto
     * comprensible para el paciente.
     */
    private static String textoEstado(
            EstadoIncidenciaDto estado) {

        return switch (estado) {

            case ABIERTA -> "Abierta";

            case EN_REVISION -> "En revisión";

            case RESUELTA -> "Resuelta";
        };
    }
}