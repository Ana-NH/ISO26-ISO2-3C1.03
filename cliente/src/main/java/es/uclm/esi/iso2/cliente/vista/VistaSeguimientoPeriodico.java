package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico.TipoMensaje;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;

public final class VistaSeguimientoPeriodico extends JPanel {

    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final JTextField dniPaciente = new JTextField(22);
    private final JTextField codigoTipoPrueba = new JTextField(22);
    private final JTextArea indicacionClinica = new JTextArea(3, 22);
    private final JTextArea justificacion = new JTextArea(3, 22);
    private final ButtonGroup prioridad = new ButtonGroup();
    private final Map<PrioridadDto, JRadioButton> opcionesPrioridad = new EnumMap<>(PrioridadDto.class);
    private final JTextField fechaInicio = new JTextField(10);
    private final JTextField intervalo = new JTextField(10);
    private final JComboBox<UnidadPeriodicidadDto> unidad = new JComboBox<>(UnidadPeriodicidadDto.values());
    private final JTextField numeroPruebas = new JTextField(10);
    private final JButton registrar = new JButton("Registrar prescripción");
    private final JButton limpiar = new JButton("Limpiar");
    private final JTextArea mensaje = new JTextArea(2, 22);

    public VistaSeguimientoPeriodico() {
        super(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titulo = new JLabel("Prescribir pruebas de seguimiento periódico", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);
        add(titulo, BorderLayout.NORTH);

        JPanel formulario = new JPanel();
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
        formulario.setBackground(Color.WHITE);
        formulario.add(crearDatosPrueba());
        formulario.add(crearPlanSeguimiento());
        JScrollPane desplazamiento = new JScrollPane(formulario);
        desplazamiento.setBorder(null);
        add(desplazamiento, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        acciones.setOpaque(false);
        registrar.setBackground(COLOR_PRINCIPAL);
        registrar.setForeground(Color.WHITE);
        acciones.add(registrar);
        acciones.add(limpiar);

        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.getAccessibleContext().setAccessibleName("Mensaje de la prescripción");
        JScrollPane mensajes = conDesplazamiento(mensaje);
        mensajes.setBorder(null);
        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(mensajes, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        unidad.setSelectedIndex(-1);
        actualizarControles(false, false);
    }

    private JPanel crearDatosPrueba() {
        JPanel seccion = crearSeccion("Datos de la prueba");
        agregarCampo(seccion, 0, "DNI del paciente", dniPaciente, dniPaciente);
        agregarCampo(seccion, 1, "Código del tipo de prueba", codigoTipoPrueba, codigoTipoPrueba);
        agregarCampo(seccion, 2, "Indicación clínica", conDesplazamiento(indicacionClinica), indicacionClinica);
        agregarCampo(seccion, 3, "Justificación", conDesplazamiento(justificacion), justificacion);
        JPanel opciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        opciones.setOpaque(false);
        for (PrioridadDto valor : PrioridadDto.values()) {
            JRadioButton opcion = new JRadioButton(valor.name());
            opcion.setActionCommand(valor.name());
            opcion.setOpaque(false);
            prioridad.add(opcion);
            opcionesPrioridad.put(valor, opcion);
            opciones.add(opcion);
        }
        agregarCampo(seccion, 4, "Prioridad", opciones, opcionesPrioridad.get(PrioridadDto.URGENTE));
        return seccion;
    }

    private JPanel crearPlanSeguimiento() {
        JPanel seccion = crearSeccion("Plan de seguimiento");
        agregarCampo(seccion, 0, "Fecha inicial (AAAA-MM-DD)", fechaInicio, fechaInicio);
        agregarCampo(seccion, 1, "Intervalo", intervalo, intervalo);
        agregarCampo(seccion, 2, "Unidad", unidad, unidad);
        agregarCampo(seccion, 3, "Número total de pruebas", numeroPruebas, numeroPruebas);
        return seccion;
    }

    private static JPanel crearSeccion(String titulo) {
        JPanel seccion = new JPanel(new GridBagLayout());
        seccion.setBackground(Color.WHITE);
        seccion.setBorder(BorderFactory.createTitledBorder(titulo));
        return seccion;
    }

    private static void agregarCampo(JPanel panel, int fila, String texto, JComponent contenido, JComponent entrada) {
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
        panel.add(contenido, restricciones);
    }

    private static JScrollPane conDesplazamiento(JTextArea area) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    public EntradaFormulario leerFormulario() {
        var seleccion = prioridad.getSelection();
        PrioridadDto prioridadSeleccionada = seleccion == null ? null : PrioridadDto.valueOf(seleccion.getActionCommand());
        return new EntradaFormulario(dniPaciente.getText(), codigoTipoPrueba.getText(),
                indicacionClinica.getText(), justificacion.getText(), prioridadSeleccionada,
                fechaInicio.getText(), intervalo.getText(), (UnidadPeriodicidadDto) unidad.getSelectedItem(),
                numeroPruebas.getText());
    }

    public void alRegistrar(Runnable accion) {
        Objects.requireNonNull(accion);
        registrar.addActionListener(evento -> accion.run());
    }

    public void alLimpiar(Runnable accion) {
        Objects.requireNonNull(accion);
        limpiar.addActionListener(evento -> accion.run());
    }

    public void limpiarFormulario() {
        dniPaciente.setText("");
        codigoTipoPrueba.setText("");
        indicacionClinica.setText("");
        justificacion.setText("");
        prioridad.clearSelection();
        fechaInicio.setText("");
        intervalo.setText("");
        unidad.setSelectedIndex(-1);
        numeroPruebas.setText("");
    }

    public void mostrarMensaje(String texto, TipoMensaje tipo) {
        mensaje.setForeground(switch (tipo) {
            case INFORMACION, CONFIRMACION -> COLOR_PRINCIPAL;
            case VALIDACION, ERROR, RESULTADO_INCIERTO -> COLOR_ERROR;
        });
        mensaje.setText(texto);
        mensaje.setCaretPosition(0);
    }

    public void limpiarMensaje() {
        mensaje.setText("");
    }

    public void actualizarControles(boolean acceso, boolean registroEnCurso) {
        boolean habilitado = acceso && !registroEnCurso;
        dniPaciente.setEnabled(habilitado);
        codigoTipoPrueba.setEnabled(habilitado);
        indicacionClinica.setEnabled(habilitado);
        justificacion.setEnabled(habilitado);
        opcionesPrioridad.values().forEach(opcion -> opcion.setEnabled(habilitado));
        fechaInicio.setEnabled(habilitado);
        intervalo.setEnabled(habilitado);
        unidad.setEnabled(habilitado);
        numeroPruebas.setEnabled(habilitado);
        registrar.setEnabled(habilitado);
        limpiar.setEnabled(habilitado);
        registrar.setText(registroEnCurso ? "Registrando..." : "Registrar prescripción");
    }

    public record EntradaFormulario(String dniPaciente, String codigoTipoPrueba, String indicacionClinica,
            String justificacion, PrioridadDto prioridad, String fechaInicio, String intervalo,
            UnidadPeriodicidadDto unidad, String numeroPruebas) {
    }
}
