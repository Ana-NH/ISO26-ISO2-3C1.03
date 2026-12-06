package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSolicitudesAgendas;

/**
 * Vista Swing del caso de uso CU08.
 *
 * Permite consultar el estado de las solicitudes y visualizar
 * los huecos disponibles de la agenda del médico.
 *
 * No contiene lógica de negocio ni accede directamente
 * a los servicios del servidor.
 */
public final class VistaConsultaSolicitudesAgendas extends JPanel {

    private static final Color COLOR_TITULO =
            new Color(31, 78, 95);

    private final JTabbedPane pestanas = new JTabbedPane();

    private final JButton botonConsultarSolicitudes =
            new JButton("Consultar solicitudes");

    private final JButton botonConsultarAgenda =
            new JButton("Consultar agenda");

    private final JTextField campoFecha = new JTextField(10);

    private final JLabel mensajeSolicitudes = new JLabel(" ");
    private final JLabel mensajeAgenda = new JLabel(" ");

    private final DefaultTableModel modeloSolicitudes =
            crearModelo("Identificador", "Estado");

    private final DefaultTableModel modeloAgenda =
            crearModelo("Hueco", "Fecha", "Hora de inicio", "Hora de fin");

    private final JTable tablaSolicitudes =
            new JTable(modeloSolicitudes);

    private final JTable tablaAgenda =
            new JTable(modeloAgenda);

    private boolean renderizando;

    /**
     * Construye la pantalla de consulta de CU08.
     */
    public VistaConsultaSolicitudesAgendas() {

        super(new BorderLayout(10, 10));

        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel(
                "Consultar solicitudes y agendas",
                SwingConstants.CENTER);

        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(COLOR_TITULO);

        add(titulo, BorderLayout.NORTH);

        configurarTabla(tablaSolicitudes);
        configurarTabla(tablaAgenda);

        pestanas.addTab("Solicitudes", crearPanelSolicitudes());
        pestanas.addTab("Agendas disponibles", crearPanelAgenda());

        add(pestanas, BorderLayout.CENTER);

        renderizar(new EstadoConsultaSolicitudesAgendas());
    }

    /**
     * Construye la pestaña de consulta de solicitudes.
     */
    private JPanel crearPanelSolicitudes() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        panel.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel acciones = new JPanel(
                new FlowLayout(FlowLayout.LEADING));

        acciones.add(botonConsultarSolicitudes);

        panel.add(acciones, BorderLayout.NORTH);

        panel.add(
                new JScrollPane(tablaSolicitudes),
                BorderLayout.CENTER);

        panel.add(mensajeSolicitudes, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * Construye la pestaña de consulta de agendas.
     */
    private JPanel crearPanelAgenda() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        panel.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel acciones = new JPanel(
                new FlowLayout(FlowLayout.LEADING));

        JLabel etiquetaFecha = new JLabel("Fecha (AAAA-MM-DD):");

        etiquetaFecha.setLabelFor(campoFecha);

        campoFecha.setToolTipText(
                "Introduzca una fecha con formato AAAA-MM-DD");

        acciones.add(etiquetaFecha);
        acciones.add(campoFecha);
        acciones.add(botonConsultarAgenda);

        panel.add(acciones, BorderLayout.NORTH);

        panel.add(
                new JScrollPane(tablaAgenda),
                BorderLayout.CENTER);

        panel.add(mensajeAgenda, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * Crea un modelo de tabla de solo lectura.
     */
    private static DefaultTableModel crearModelo(String... columnas) {

        return new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    /**
     * Configura las características comunes de las tablas.
     */
    private static void configurarTabla(JTable tabla) {

        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(24);

        tabla.getTableHeader().setReorderingAllowed(false);

        tabla.setAutoCreateRowSorter(true);
    }

    /**
     * Registra la acción de consultar solicitudes.
     *
     * @param accion acción proporcionada por el controlador
     */
    public void alConsultarSolicitudes(Runnable accion) {

        Objects.requireNonNull(accion);

        botonConsultarSolicitudes.addActionListener(
                evento -> accion.run());
    }

    /**
     * Registra la acción de consultar la agenda.
     *
     * @param accion acción proporcionada por el controlador
     */
    public void alConsultarAgenda(Runnable accion) {

        Objects.requireNonNull(accion);

        botonConsultarAgenda.addActionListener(
                evento -> accion.run());
    }

    /**
     * Registra la acción asociada a los cambios de fecha.
     *
     * @param accion acción proporcionada por el controlador
     */
    public void alCambiarFecha(Runnable accion) {

        Objects.requireNonNull(accion);

        campoFecha.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent evento) {
                        notificarCambio();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent evento) {
                        notificarCambio();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent evento) {
                        notificarCambio();
                    }

                    private void notificarCambio() {

                        if (!renderizando) {
                            accion.run();
                        }
                    }
                });
    }

    /**
     * Devuelve la fecha introducida por el usuario.
     *
     * @return fecha en formato de texto
     */
    public String leerFecha() {
        return campoFecha.getText();
    }

    /**
     * Actualiza la interfaz a partir del modelo de presentación.
     *
     * Debe ejecutarse desde el EDT.
     *
     * @param estado estado actual de la presentación
     */
    public void renderizar(EstadoConsultaSolicitudesAgendas estado) {

        Objects.requireNonNull(estado);

        renderizando = true;

        try {

            if (!campoFecha.getText().equals(estado.fechaEntrada())) {
                campoFecha.setText(estado.fechaEntrada());
            }

            modeloSolicitudes.setRowCount(0);

            for (var solicitud : estado.solicitudes()) {

                modeloSolicitudes.addRow(new Object[] {
                        solicitud.idSolicitud(),
                        solicitud.estado()
                });
            }

            modeloAgenda.setRowCount(0);

            for (var hueco : estado.huecos()) {

                modeloAgenda.addRow(new Object[] {
                        hueco.idHueco(),
                        hueco.fecha(),
                        hueco.horaInicio(),
                        hueco.horaFin()
                });
            }

            mensajeSolicitudes.setText(
                    estado.mensajeSolicitudes());

            mensajeAgenda.setText(
                    estado.mensajeAgenda());

            botonConsultarSolicitudes.setEnabled(
                    estado.permiteConsultar());

            botonConsultarAgenda.setEnabled(
                    estado.permiteConsultar());

            campoFecha.setEnabled(
                    estado.permiteConsultar());

            if (!estado.activo()) {
                pestanas.setSelectedIndex(0);
            }

        } finally {
            renderizando = false;
        }
    }
}