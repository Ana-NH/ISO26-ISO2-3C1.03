package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import es.uclm.esi.iso2.contratos.PrioridadDto;

public final class VistaSolicitudPruebaDiagnostica extends JPanel {

    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final JTextField campoDniPaciente = new JTextField(22);
    private final JTextField campoCodigoTipoPrueba = new JTextField(22);
    private final JTextArea areaIndicacionClinica = new JTextArea(3, 22);
    private final JTextArea areaJustificacion = new JTextArea(3, 22);
    private final ButtonGroup grupoPrioridad = new ButtonGroup();
    private final Map<PrioridadDto, JRadioButton> opcionesPrioridad = new EnumMap<>(PrioridadDto.class);
    private final JButton botonRegistrar = new JButton("Registrar solicitud");
    private final JButton botonLimpiar = new JButton("Limpiar");
    private final JTextArea mensajeEstado = new JTextArea(2, 22);

    public VistaSolicitudPruebaDiagnostica() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Solicitar prueba diagnóstica", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);
        add(titulo, BorderLayout.NORTH);

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        agregarCampo(formulario, 0, "DNI del paciente", campoDniPaciente, campoDniPaciente);
        agregarCampo(formulario, 1, "Código del tipo de prueba", campoCodigoTipoPrueba, campoCodigoTipoPrueba);
        agregarCampo(formulario, 2, "Indicación clínica", conDesplazamiento(areaIndicacionClinica), areaIndicacionClinica);
        agregarCampo(formulario, 3, "Justificación", conDesplazamiento(areaJustificacion), areaJustificacion);
        JPanel prioridades = crearOpcionesPrioridad();
        agregarCampo(formulario, 4, "Prioridad", prioridades, opcionesPrioridad.get(PrioridadDto.URGENTE));
        JScrollPane desplazamiento = new JScrollPane(formulario);
        desplazamiento.setBorder(null);
        add(desplazamiento, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        acciones.setOpaque(false);
        botonRegistrar.setBackground(COLOR_PRINCIPAL);
        botonRegistrar.setForeground(Color.WHITE);
        acciones.add(botonRegistrar);
        acciones.add(botonLimpiar);
        pie.add(acciones, BorderLayout.NORTH);

        mensajeEstado.setEditable(false);
        mensajeEstado.setFocusable(false);
        JScrollPane mensajes = conDesplazamiento(mensajeEstado);
        mensajes.setBorder(null);
        pie.add(mensajes, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
    }

    private JPanel crearOpcionesPrioridad() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        panel.setOpaque(false);
        for (PrioridadDto prioridad : PrioridadDto.values()) {
            JRadioButton opcion = new JRadioButton(prioridad.name());
            opcion.setActionCommand(prioridad.name());
            opcion.setOpaque(false);
            grupoPrioridad.add(opcion);
            opcionesPrioridad.put(prioridad, opcion);
            panel.add(opcion);
        }
        return panel;
    }

    private static JScrollPane conDesplazamiento(JTextArea area) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    private static void agregarCampo(JPanel panel, int fila, String texto, Component campo, JComponent entrada) {
        var restricciones = new GridBagConstraints();
        restricciones.gridy = fila;
        restricciones.anchor = GridBagConstraints.FIRST_LINE_START;
        restricciones.insets = new Insets(3, 6, 3, 6);
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(entrada);
        restricciones.gridx = 0;
        panel.add(etiqueta, restricciones);
        restricciones.gridx = 1;
        restricciones.weightx = 1;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, restricciones);
    }

    public String getDniPacienteIntroducido() {
        return campoDniPaciente.getText();
    }

    public String getCodigoTipoPruebaIntroducido() {
        return campoCodigoTipoPrueba.getText();
    }

    public String getIndicacionClinicaIntroducida() {
        return areaIndicacionClinica.getText();
    }

    public String getJustificacionIntroducida() {
        return areaJustificacion.getText();
    }

    /** Devuelve la prioridad elegida o null si todavía no se ha seleccionado. */
    public PrioridadDto getPrioridadSeleccionada() {
        var seleccion = grupoPrioridad.getSelection();
        return seleccion == null ? null : PrioridadDto.valueOf(seleccion.getActionCommand());
    }

    public void agregarListenerRegistrar(ActionListener listener) {
        botonRegistrar.addActionListener(listener);
    }

    public void agregarListenerLimpiar(ActionListener listener) {
        botonLimpiar.addActionListener(listener);
    }

    public void limpiarFormulario() {
        campoDniPaciente.setText("");
        campoCodigoTipoPrueba.setText("");
        areaIndicacionClinica.setText("");
        areaJustificacion.setText("");
        grupoPrioridad.clearSelection();
        limpiarMensaje();
    }

    public void establecerOperacionEnCurso(boolean enCurso) {
        boolean disponible = !enCurso;
        campoDniPaciente.setEnabled(disponible);
        campoCodigoTipoPrueba.setEnabled(disponible);
        areaIndicacionClinica.setEnabled(disponible);
        areaJustificacion.setEnabled(disponible);
        opcionesPrioridad.values().forEach(opcion -> opcion.setEnabled(disponible));
        botonRegistrar.setEnabled(disponible);
        botonRegistrar.setText(enCurso ? "Registrando..." : "Registrar solicitud");
        botonLimpiar.setEnabled(disponible);
    }

    public void mostrarErrorValidacion(String mensaje) {
        mostrarError(mensaje);
    }

    public void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, COLOR_ERROR);
    }

    public void mostrarConfirmacion(String idSolicitud, String estado) {
        mostrarMensaje("Solicitud registrada: " + idSolicitud + "\nEstado: " + estado, COLOR_PRINCIPAL);
    }

    public void limpiarMensaje() {
        mostrarMensaje("", COLOR_PRINCIPAL);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        mensajeEstado.setForeground(color);
        mensajeEstado.setText(mensaje);
        mensajeEstado.setCaretPosition(0);
    }
}
