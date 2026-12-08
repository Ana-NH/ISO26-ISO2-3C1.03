package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.TipoNotificacionDto;

public final class VistaNotificacionesPaciente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private static final Color COLOR_MENSAJE = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(155, 32, 32);
    private static final String TODAS = "Todas";
    private static final String PENDIENTES = "Pendientes";
    private static final int COLUMNA_MENSAJE = 1;
    private static final int COLUMNA_ID = 4;

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[] {"Tipo", "Mensaje", "Fecha de envío", "Estado", "Identificador"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tablaAvisos = new JTable(modeloTabla);
    private final JComboBox<String> selectorConsulta = new JComboBox<>(new String[] {TODAS, PENDIENTES});
    private final JButton botonActualizar = new JButton("Actualizar");
    private final JButton botonMarcar = new JButton("Marcar como leída");
    private final JButton botonVolver = new JButton("Volver al área del paciente");
    private final JTextArea mensajeSeleccionado = new JTextArea(3, 1);
    private final JTextArea mensajeEstado = new JTextArea(2, 1);
    private boolean actualizandoVista;

    public VistaNotificacionesPaciente() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        var titulo = new JLabel("Notificaciones");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        var etiquetaConsulta = new JLabel("Mostrar");
        etiquetaConsulta.setLabelFor(selectorConsulta);
        var consulta = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        consulta.add(etiquetaConsulta);
        consulta.add(selectorConsulta);
        consulta.add(botonActualizar);
        var cabecera = new JPanel(new BorderLayout());
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(consulta, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        tablaAvisos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaAvisos.getTableHeader().setReorderingAllowed(false);
        var renderizador = new DefaultTableCellRenderer();
        renderizador.putClientProperty("html.disable", Boolean.TRUE);
        tablaAvisos.setDefaultRenderer(Object.class, renderizador);
        tablaAvisos.removeColumn(tablaAvisos.getColumnModel().getColumn(COLUMNA_ID));
        tablaAvisos.getColumnModel().getColumn(COLUMNA_MENSAJE).setPreferredWidth(230);
        tablaAvisos.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting() && !actualizandoVista) {
                mostrarMensajeSeleccionado();
            }
        });
        var listado = new JScrollPane(tablaAvisos);
        listado.setBorder(BorderFactory.createTitledBorder("Avisos"));

        mensajeSeleccionado.setEditable(false);
        mensajeSeleccionado.setLineWrap(true);
        mensajeSeleccionado.setWrapStyleWord(true);
        var detalle = new JScrollPane(mensajeSeleccionado);
        detalle.setBorder(BorderFactory.createTitledBorder("Mensaje seleccionado"));
        var contenido = new JPanel(new BorderLayout(0, 8));
        contenido.add(listado, BorderLayout.CENTER);
        contenido.add(detalle, BorderLayout.SOUTH);
        add(contenido, BorderLayout.CENTER);

        var acciones = new JPanel(new BorderLayout());
        acciones.add(botonMarcar, BorderLayout.WEST);
        acciones.add(botonVolver, BorderLayout.EAST);
        mensajeEstado.setEditable(false);
        mensajeEstado.setFocusable(false);
        mensajeEstado.setOpaque(false);
        mensajeEstado.setLineWrap(true);
        mensajeEstado.setWrapStyleWord(true);
        var pie = new JPanel(new BorderLayout(0, 8));
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(mensajeEstado, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);

        actualizarControles(true, false);
    }

    public void alActualizar(Runnable accion) {
        botonActualizar.addActionListener(evento -> accion.run());
    }

    public void alCambiarModoConsulta(Runnable accion) {
        selectorConsulta.addActionListener(evento -> {
            if (!actualizandoVista) {
                accion.run();
            }
        });
    }

    public void alCambiarSeleccion(Runnable accion) {
        tablaAvisos.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting() && !actualizandoVista) {
                accion.run();
            }
        });
    }

    public void alMarcarComoLeida(Runnable accion) {
        botonMarcar.addActionListener(evento -> accion.run());
    }

    public void alVolver(Runnable accion) {
        botonVolver.addActionListener(evento -> accion.run());
    }

    public boolean soloPendientes() {
        return PENDIENTES.equals(selectorConsulta.getSelectedItem());
    }

    public Optional<String> idSeleccionado() {
        int fila = filaSeleccionadaDelModelo();
        return fila < 0 ? Optional.empty() : Optional.of((String) modeloTabla.getValueAt(fila, COLUMNA_ID));
    }

    public void mostrarAvisos(List<NotificacionDto> avisos) {
        reemplazarAvisos(avisos, false);
        if (avisos.isEmpty()) {
            mostrarMensaje(soloPendientes() ? "No hay notificaciones pendientes." : "No hay notificaciones.", false);
        } else {
            mostrarMensaje("", false);
        }
    }

    public void actualizarControles(boolean consultar, boolean marcar) {
        selectorConsulta.setEnabled(consultar);
        botonActualizar.setEnabled(consultar);
        botonMarcar.setEnabled(marcar);
    }

    public void mostrarCargando() {
        mostrarMensaje("Cargando notificaciones…", false);
    }

    public void mostrarMensaje(String texto, boolean error) {
        mensajeEstado.setForeground(error ? COLOR_ERROR : COLOR_MENSAJE);
        mensajeEstado.setText(texto);
    }

    public void limpiar() {
        reemplazarAvisos(List.of(), true);
        mostrarMensaje("", false);
    }

    private void reemplazarAvisos(List<NotificacionDto> avisos, boolean restablecerModo) {
        actualizandoVista = true;
        try {
            if (restablecerModo) {
                selectorConsulta.setSelectedItem(TODAS);
            }
            tablaAvisos.clearSelection();
            mensajeSeleccionado.setText("");
            botonMarcar.setEnabled(false);
            modeloTabla.setRowCount(0);
            for (NotificacionDto aviso : avisos) {
                modeloTabla.addRow(new Object[] {textoTipo(aviso.tipo()), aviso.mensaje(),
                        FECHA.format(aviso.fechaEnvio()), aviso.leida() ? "Leída" : "Pendiente",
                        aviso.idNotificacion()});
            }
        } finally {
            actualizandoVista = false;
        }
    }

    private void mostrarMensajeSeleccionado() {
        int fila = filaSeleccionadaDelModelo();
        mensajeSeleccionado.setText(fila < 0 ? "" : (String) modeloTabla.getValueAt(fila, COLUMNA_MENSAJE));
        mensajeSeleccionado.setCaretPosition(0);
    }

    private int filaSeleccionadaDelModelo() {
        int fila = tablaAvisos.getSelectedRow();
        return fila < 0 ? -1 : tablaAvisos.convertRowIndexToModel(fila);
    }

    private static String textoTipo(TipoNotificacionDto tipo) {
        return switch (tipo) {
            case RECORDATORIO_CITA -> "Recordatorio de cita";
            case PREPARACION_PREVIA -> "Preparación previa";
            case DISPONIBILIDAD_INFORME -> "Informe disponible";
        };
    }
}
