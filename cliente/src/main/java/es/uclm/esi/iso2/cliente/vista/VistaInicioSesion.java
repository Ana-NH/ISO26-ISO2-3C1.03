package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class VistaInicioSesion extends JPanel {

    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final JTextField campoDni;
    private final JPasswordField campoContrasena;
    private final JButton botonIniciarSesion;
    private final JTextArea mensajeEstado;

    public VistaInicioSesion() {
        super(new BorderLayout(0, 24));
        setBorder(BorderFactory.createEmptyBorder(36, 48, 36, 48));
        setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Sistema de Radiodiagnóstico", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);
        add(titulo, BorderLayout.NORTH);

        campoDni = new JTextField(22);
        campoContrasena = new JPasswordField(22);
        botonIniciarSesion = new JButton("Iniciar sesión");
        botonIniciarSesion.setBackground(COLOR_PRINCIPAL);
        botonIniciarSesion.setForeground(Color.WHITE);
        botonIniciarSesion.setFocusPainted(false);

        mensajeEstado = new JTextArea(2, 22);
        mensajeEstado.setEditable(false);
        mensajeEstado.setFocusable(false);
        mensajeEstado.setLineWrap(true);
        mensajeEstado.setWrapStyleWord(true);
        mensajeEstado.setOpaque(false);
        mensajeEstado.setForeground(COLOR_ERROR);
        JScrollPane panelMensaje = new JScrollPane(
                mensajeEstado,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        panelMensaje.setBorder(null);
        panelMensaje.setOpaque(false);
        panelMensaje.getViewport().setOpaque(false);
        panelMensaje.setPreferredSize(new Dimension(320, 48));

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridx = 0;
        restricciones.gridy = 0;
        restricciones.anchor = GridBagConstraints.LINE_START;
        restricciones.insets = new Insets(8, 0, 5, 0);

        formulario.add(new JLabel("DNI"), restricciones);
        restricciones.gridy++;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.weightx = 1;
        formulario.add(campoDni, restricciones);

        restricciones.gridy++;
        restricciones.fill = GridBagConstraints.NONE;
        restricciones.weightx = 0;
        formulario.add(new JLabel("Contraseña"), restricciones);
        restricciones.gridy++;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.weightx = 1;
        formulario.add(campoContrasena, restricciones);

        restricciones.gridy++;
        restricciones.fill = GridBagConstraints.NONE;
        restricciones.weightx = 0;
        restricciones.insets = new Insets(18, 0, 5, 0);
        formulario.add(botonIniciarSesion, restricciones);

        restricciones.gridy++;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.insets = new Insets(8, 0, 0, 0);
        formulario.add(panelMensaje, restricciones);

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setBackground(Color.WHITE);
        centro.add(formulario);
        add(centro, BorderLayout.CENTER);
    }

    public String getDniIntroducido() {
        return campoDni.getText();
    }

    public char[] getContrasenaIntroducida() {
        return campoContrasena.getPassword();
    }

    public void agregarListenerInicioSesion(ActionListener listener) {
        botonIniciarSesion.addActionListener(listener);
    }

    public void mostrarErrorValidacion(String mensaje) {
        mostrarMensaje(mensaje);
    }

    public void mostrarErrorAutenticacion(String mensaje) {
        mostrarMensaje(mensaje);
    }

    public void mostrarErrorTecnico(String mensaje) {
        mostrarMensaje(mensaje);
    }

    public void establecerAutenticacionEnCurso(boolean enCurso) {
        habilitarEntrada(!enCurso);
        botonIniciarSesion.setText(enCurso ? "Autenticando..." : "Iniciar sesión");
        if (enCurso) {
            mensajeEstado.setForeground(COLOR_PRINCIPAL);
            mensajeEstado.setText("Validando credenciales...");
        }
    }

    public void habilitarEntrada(boolean habilitada) {
        campoDni.setEnabled(habilitada);
        campoContrasena.setEnabled(habilitada);
        botonIniciarSesion.setEnabled(habilitada);
        if (habilitada) {
            botonIniciarSesion.setText("Iniciar sesión");
        }
    }

    public void limpiarContrasena() {
        campoContrasena.setText("");
    }

    public void limpiarMensaje() {
        mensajeEstado.setForeground(COLOR_ERROR);
        mensajeEstado.setText("");
    }

    private void mostrarMensaje(String mensaje) {
        mensajeEstado.setForeground(COLOR_ERROR);
        mensajeEstado.setText(mensaje);
    }
}
