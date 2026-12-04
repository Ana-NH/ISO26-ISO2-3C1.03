
package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Dimension;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.HuecoAgendaDto;

public final class VistaGestionAgendas extends JPanel {

    private static final Color COLOR_PRINCIPAL =
            new Color(31, 78, 95);

    private static final Color COLOR_ERROR =
            new Color(169, 50, 50);

    private final JTextField campoIdMedico = new JTextField(12);
    private final JTextField campoFecha = new JTextField(10);
    private final JTextField campoHoraInicio = new JTextField(6);
    private final JTextField campoHoraFin = new JTextField(6);
    private final JTextField campoMotivo = new JTextField(20);

    private final JButton botonConsultar =
            new JButton("Consultar agenda");

    private final JButton botonHabilitar =
            new JButton("Habilitar hueco");

    private final JButton botonBloquear =
            new JButton("Bloquear hueco");

    private final JButton botonDesbloquear =
            new JButton("Desbloquear hueco");

    private final JLabel etiquetaEstado = new JLabel(" ");

    private final DefaultTableModel modeloTabla =
            new DefaultTableModel(
                    new String[]{"Hueco", "Inicio", "Fin", "Estado"}, 0) {

                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private final JTable tablaHuecos = new JTable(modeloTabla);

    private boolean cargando;

    public VistaGestionAgendas() {

        super(new BorderLayout(0, 12));

        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setBackground(Color.WHITE);

        JLabel titulo = new JLabel(
                "Gestión de agendas diarias de los médicos",
                SwingConstants.CENTER);

        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);

        JPanel cabecera = new JPanel(new BorderLayout(0, 8));
        cabecera.setOpaque(false);
        cabecera.add(titulo, BorderLayout.NORTH);

        JPanel consulta = new JPanel(new FlowLayout(FlowLayout.LEADING));
        consulta.setOpaque(false);

        JLabel etiquetaMedico = new JLabel("Identificador del médico");
        etiquetaMedico.setLabelFor(campoIdMedico);

        JLabel etiquetaFecha = new JLabel("Fecha (AAAA-MM-DD)");
        etiquetaFecha.setLabelFor(campoFecha);

        consulta.add(etiquetaMedico);
        consulta.add(campoIdMedico);
        consulta.add(etiquetaFecha);
        consulta.add(campoFecha);
        consulta.add(botonConsultar);

        botonConsultar.setBackground(COLOR_PRINCIPAL);
        botonConsultar.setForeground(Color.WHITE);

        cabecera.add(consulta, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        tablaHuecos.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        tablaHuecos.setFillsViewportHeight(true);
        tablaHuecos.setRowHeight(24);
        tablaHuecos.getTableHeader().setReorderingAllowed(false);

        JScrollPane desplazamiento = new JScrollPane(tablaHuecos);
        desplazamiento.setPreferredSize(new Dimension(500, 180));

        add(desplazamiento, BorderLayout.CENTER);

        JPanel pie = new JPanel();
        pie.setLayout(new BoxLayout(pie, BoxLayout.Y_AXIS));
        pie.setOpaque(false);

        JPanel habilitacion =
                new JPanel(new FlowLayout(FlowLayout.LEADING));

        habilitacion.setOpaque(false);
        habilitacion.setBorder(
                BorderFactory.createTitledBorder("Habilitar nuevo hueco"));

        JLabel etiquetaInicio = new JLabel("Inicio (HH:mm)");
        etiquetaInicio.setLabelFor(campoHoraInicio);

        JLabel etiquetaFin = new JLabel("Fin (HH:mm)");
        etiquetaFin.setLabelFor(campoHoraFin);

        habilitacion.add(etiquetaInicio);
        habilitacion.add(campoHoraInicio);
        habilitacion.add(etiquetaFin);
        habilitacion.add(campoHoraFin);
        habilitacion.add(botonHabilitar);

        JPanel gestion =
                new JPanel(new FlowLayout(FlowLayout.LEADING));

        gestion.setOpaque(false);
        gestion.setBorder(
                BorderFactory.createTitledBorder(
                        "Gestionar hueco seleccionado"));

        JLabel etiquetaMotivo = new JLabel("Motivo del bloqueo");
        etiquetaMotivo.setLabelFor(campoMotivo);

        gestion.add(etiquetaMotivo);
        gestion.add(campoMotivo);
        gestion.add(botonBloquear);
        gestion.add(botonDesbloquear);

        JPanel mensajes = new JPanel(new BorderLayout());
        mensajes.setOpaque(false);
        mensajes.add(etiquetaEstado, BorderLayout.CENTER);

        pie.add(habilitacion);
        pie.add(gestion);
        pie.add(mensajes);

        add(pie, BorderLayout.SOUTH);

        tablaHuecos.getSelectionModel().addListSelectionListener(
                evento -> actualizarBotonesSeleccion());

        establecerCargando(false);
    }

    public String getIdMedico() {
        return campoIdMedico.getText();
    }

    public String getFecha() {
        return campoFecha.getText();
    }

    public String getHoraInicio() {
        return campoHoraInicio.getText();
    }

    public String getHoraFin() {
        return campoHoraFin.getText();
    }

    public String getMotivo() {
        return campoMotivo.getText();
    }

    public String getIdHuecoSeleccionado() {

        int fila = tablaHuecos.getSelectedRow();

        if (fila == -1) {
            return null;
        }

        int filaModelo = tablaHuecos.convertRowIndexToModel(fila);

        return (String) modeloTabla.getValueAt(filaModelo, 0);
    }

    public void mostrarHuecos(List<HuecoAgendaDto> lista) {

        tablaHuecos.clearSelection();
        modeloTabla.setRowCount(0);

        for (HuecoAgendaDto hueco : lista) {

            modeloTabla.addRow(new Object[]{
                    hueco.idHueco(),
                    hueco.horaInicio(),
                    hueco.horaFin(),
                    hueco.estado()
            });
        }

        actualizarBotonesSeleccion();
    }

    public void limpiarFormulario() {

        campoIdMedico.setText("");
        campoFecha.setText("");
        campoHoraInicio.setText("");
        campoHoraFin.setText("");
        campoMotivo.setText("");

        tablaHuecos.clearSelection();
        modeloTabla.setRowCount(0);

        etiquetaEstado.setText(" ");

        actualizarBotonesSeleccion();
    }

    public void mostrarMensajeExito(String mensaje) {

        etiquetaEstado.setForeground(COLOR_PRINCIPAL);
        etiquetaEstado.setText(mensaje);
    }

    public void mostrarMensajeError(String mensaje) {

        etiquetaEstado.setForeground(COLOR_ERROR);
        etiquetaEstado.setText(mensaje);
    }

    public void establecerCargando(boolean cargando) {

        this.cargando = cargando;

        campoIdMedico.setEnabled(!cargando);
        campoFecha.setEnabled(!cargando);
        campoHoraInicio.setEnabled(!cargando);
        campoHoraFin.setEnabled(!cargando);
        campoMotivo.setEnabled(!cargando);

        botonConsultar.setEnabled(!cargando);
        botonHabilitar.setEnabled(!cargando);
        tablaHuecos.setEnabled(!cargando);

        actualizarBotonesSeleccion();
    }

    private void actualizarBotonesSeleccion() {

        boolean seleccionado =
                tablaHuecos.getSelectedRow() != -1;

        botonBloquear.setEnabled(!cargando && seleccionado);
        botonDesbloquear.setEnabled(!cargando && seleccionado);
    }

    public void alConsultar(Runnable accion) {

        botonConsultar.addActionListener(evento -> accion.run());
    }

    public void alHabilitar(Runnable accion) {

        botonHabilitar.addActionListener(evento -> accion.run());
    }

    public void alBloquear(Runnable accion) {

        botonBloquear.addActionListener(evento -> accion.run());
    }

    public void alDesbloquear(Runnable accion) {

        botonDesbloquear.addActionListener(evento -> accion.run());
    }
}
