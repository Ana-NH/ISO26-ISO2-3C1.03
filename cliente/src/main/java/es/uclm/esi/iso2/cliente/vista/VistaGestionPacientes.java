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
import java.util.Objects;
import java.util.function.ToIntBiFunction;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes.Modo;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.PacienteDto;

public final class VistaGestionPacientes extends JPanel {

    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final JTextField dniBusqueda = new JTextField(16);
    private final JTextField dni = new JTextField(22);
    private final JTextField nombre = new JTextField(22);
    private final JTextField apellidos = new JTextField(22);
    private final JTextField fechaNacimiento = new JTextField(22);
    private final JTextField telefono = new JTextField(22);
    private final JTextField email = new JTextField(22);
    private final JLabel estadoPaciente = new JLabel("—");
    private final JButton consultar = new JButton("Consultar");
    private final JButton prepararAlta = new JButton("Nueva alta");
    private final JButton guardar = new JButton("Guardar");
    private final JButton baja = new JButton("Dar de baja");
    private final JButton limpiar = new JButton("Limpiar");
    private final JTextArea mensaje = new JTextArea(2, 22);
    private final ToIntBiFunction<Component, String> confirmarBaja;

    public VistaGestionPacientes() {
        this((padre, dniPaciente) -> JOptionPane.showConfirmDialog(padre,
                "¿Dar de baja al paciente con DNI " + dniPaciente + "?",
                "Confirmar baja", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE));
    }

    public VistaGestionPacientes(ToIntBiFunction<Component, String> confirmarBaja) {
        super(new BorderLayout(0, 12));
        this.confirmarBaja = Objects.requireNonNull(confirmarBaja);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Gestión de pacientes", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);

        JPanel cabecera = new JPanel(new BorderLayout(0, 8));
        cabecera.setOpaque(false);
        cabecera.add(titulo, BorderLayout.NORTH);
        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        busqueda.setOpaque(false);
        JLabel etiquetaBusqueda = new JLabel("DNI de búsqueda");
        etiquetaBusqueda.setLabelFor(dniBusqueda);
        busqueda.add(etiquetaBusqueda);
        busqueda.add(dniBusqueda);
        busqueda.add(consultar);
        cabecera.add(busqueda, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        agregarCampo(formulario, 0, "DNI", dni);
        agregarCampo(formulario, 1, "Nombre", nombre);
        agregarCampo(formulario, 2, "Apellidos", apellidos);
        agregarCampo(formulario, 3, "Nacimiento (AAAA-MM-DD)", fechaNacimiento);
        agregarCampo(formulario, 4, "Teléfono", telefono);
        agregarCampo(formulario, 5, "Correo electrónico", email);
        agregarCampo(formulario, 6, "Estado", estadoPaciente);
        JScrollPane desplazamiento = new JScrollPane(formulario);
        desplazamiento.setBorder(null);
        add(desplazamiento, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        acciones.setOpaque(false);
        guardar.setBackground(COLOR_PRINCIPAL);
        guardar.setForeground(Color.WHITE);
        acciones.add(prepararAlta);
        acciones.add(guardar);
        acciones.add(baja);
        acciones.add(limpiar);
        pie.add(acciones, BorderLayout.NORTH);

        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        JScrollPane mensajes = new JScrollPane(mensaje);
        mensajes.setBorder(null);
        pie.add(mensajes, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        actualizarControles(new EstadoGestionPacientes(), false);
    }

    private static void agregarCampo(JPanel panel, int fila, String texto, Component campo) {
        var restricciones = new GridBagConstraints();
        restricciones.gridy = fila;
        restricciones.anchor = GridBagConstraints.LINE_START;
        restricciones.insets = new Insets(3, 6, 3, 6);
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        restricciones.gridx = 0;
        panel.add(etiqueta, restricciones);
        restricciones.gridx = 1;
        restricciones.weightx = 1;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, restricciones);
    }

    public String leerDniBusqueda() {
        return dniBusqueda.getText();
    }

    public EntradaFormulario leerFormulario() {
        return new EntradaFormulario(dni.getText(), nombre.getText(), apellidos.getText(),
                fechaNacimiento.getText(), telefono.getText(), email.getText());
    }

    public void agregarListenerConsulta(ActionListener listener) {
        consultar.addActionListener(listener);
        dniBusqueda.addActionListener(listener);
    }

    public void agregarListenerPrepararAlta(ActionListener listener) {
        prepararAlta.addActionListener(listener);
    }

    public void agregarListenerGuardar(ActionListener listener) {
        guardar.addActionListener(listener);
    }

    public void agregarListenerBaja(ActionListener listener) {
        baja.addActionListener(listener);
    }

    public void agregarListenerLimpiar(ActionListener listener) {
        limpiar.addActionListener(listener);
    }

    public void mostrarPaciente(PacienteDto paciente) {
        DatosPacienteDto datos = paciente.datos();
        dni.setText(paciente.dni());
        nombre.setText(datos.nombre());
        apellidos.setText(datos.apellidos());
        fechaNacimiento.setText(datos.fechaNacimiento().toString());
        telefono.setText(datos.telefono());
        email.setText(datos.email());
        estadoPaciente.setText(paciente.activo() ? "Activo" : "Dado de baja");
    }

    public void prepararFormularioAlta(String dniInicial) {
        limpiarFicha();
        dni.setText(dniInicial);
        estadoPaciente.setText("Pendiente de alta");
    }

    public void limpiarFicha() {
        dni.setText("");
        nombre.setText("");
        apellidos.setText("");
        fechaNacimiento.setText("");
        telefono.setText("");
        email.setText("");
        estadoPaciente.setText("—");
    }

    public void limpiarFormulario() {
        dniBusqueda.setText("");
        limpiarFicha();
        mostrarMensaje("");
    }

    public void actualizarControles(EstadoGestionPacientes estado, boolean accesoDisponible) {
        boolean disponible = accesoDisponible && !estado.operacionEnCurso();
        boolean alta = estado.modo() == Modo.ALTA;
        PacienteDto ficha = estado.pacienteSeleccionado();
        boolean fichaActiva = ficha != null && ficha.activo();
        boolean editable = disponible && (alta || fichaActiva);

        dniBusqueda.setEnabled(disponible);
        consultar.setEnabled(disponible);
        prepararAlta.setEnabled(disponible);
        limpiar.setEnabled(disponible);
        dni.setEditable(disponible && alta);
        nombre.setEditable(editable);
        apellidos.setEditable(editable);
        fechaNacimiento.setEditable(editable);
        telefono.setEditable(editable);
        email.setEditable(editable);
        guardar.setText(alta ? "Guardar alta" : "Guardar cambios");
        guardar.setEnabled(editable);
        baja.setEnabled(disponible && fichaActiva);
    }

    public boolean confirmarBaja(String dniPaciente) {
        return confirmarBaja.applyAsInt(this, dniPaciente) == JOptionPane.YES_OPTION;
    }

    public void mostrarMensaje(String texto) {
        mensaje.setForeground(COLOR_PRINCIPAL);
        mensaje.setText(texto);
    }

    public void mostrarError(String texto) {
        mensaje.setForeground(COLOR_ERROR);
        mensaje.setText(texto);
    }

    public record EntradaFormulario(
            String dni, String nombre, String apellidos, String fechaNacimiento, String telefono, String email) {
    }
}
