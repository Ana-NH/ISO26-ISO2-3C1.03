package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.cliente.modelo.EstadoRealizacionPruebas;
import es.uclm.esi.iso2.contratos.CitaRealizacionDto;

public final class VistaRealizacionPruebas extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter REGISTRO = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");

    private final JTextField fecha = new JTextField(10);
    private final JButton consultar = new JButton("Consultar");
    private final JButton registrar = new JButton("Registrar realización");
    private final JTextArea incidencias = new JTextArea(3, 26);
    private final JTextArea mensaje = new JTextArea(3, 26);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[] {"ID de cita", "DNI del paciente", "Código de prueba", "Fecha", "Hora", "Estado"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final Predicate<CitaRealizacionDto> confirmacion;
    private List<CitaRealizacionDto> filas = List.of();
    private boolean renderizando;
    private JDialog dialogo;

    public VistaRealizacionPruebas() {
        this(null);
    }

    public VistaRealizacionPruebas(Predicate<CitaRealizacionDto> confirmacion) {
        super(new BorderLayout(0, 12));
        this.confirmacion = confirmacion == null ? this::mostrarConfirmacion : confirmacion;
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        var titulo = new JLabel("Registrar realización de pruebas");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        var etiquetaFecha = new JLabel("Fecha (AAAA-MM-DD)");
        etiquetaFecha.setLabelFor(fecha);
        var filtros = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        filtros.add(etiquetaFecha);
        filtros.add(fecha);
        filtros.add(consultar);
        var cabecera = new JPanel(new BorderLayout());
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(filtros, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        var renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", Boolean.TRUE);
        tabla.setDefaultRenderer(Object.class, renderer);
        var listado = new JScrollPane(tabla);
        listado.setBorder(BorderFactory.createTitledBorder("Citas disponibles"));
        add(listado, BorderLayout.CENTER);

        incidencias.setLineWrap(true);
        incidencias.setWrapStyleWord(true);
        var etiquetaIncidencias = new JLabel("Incidencias clínicas (opcional)");
        etiquetaIncidencias.setLabelFor(incidencias);
        var formulario = new JPanel(new BorderLayout(0, 4));
        formulario.add(etiquetaIncidencias, BorderLayout.NORTH);
        formulario.add(new JScrollPane(incidencias), BorderLayout.CENTER);
        var acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        acciones.add(registrar);
        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.setOpaque(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        var resultado = new JPanel(new BorderLayout());
        resultado.add(acciones, BorderLayout.NORTH);
        resultado.add(mensaje, BorderLayout.CENTER);
        var pie = new JPanel(new BorderLayout(0, 4));
        pie.add(formulario, BorderLayout.NORTH);
        pie.add(resultado, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        renderizar(new EstadoRealizacionPruebas());
    }

    public String leerFecha() { return fecha.getText(); }
    public String leerIncidencias() { return incidencias.getText(); }

    public int filaSeleccionada() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? -1 : tabla.convertRowIndexToModel(fila);
    }

    public void alConsultar(Runnable accion) {
        consultar.addActionListener(evento -> accion.run());
    }

    public void alCambiarFecha(Runnable accion) {
        fecha.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent evento) { notificar(); }
            @Override public void removeUpdate(DocumentEvent evento) { notificar(); }
            @Override public void changedUpdate(DocumentEvent evento) { notificar(); }

            private void notificar() {
                if (!renderizando) {
                    accion.run();
                }
            }
        });
    }

    public void alSeleccionar(IntConsumer accion) {
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!renderizando && !evento.getValueIsAdjusting()) {
                accion.accept(filaSeleccionada());
            }
        });
    }

    public void alRegistrar(Runnable accion) {
        registrar.addActionListener(evento -> accion.run());
    }

    public boolean confirmarRegistro(CitaRealizacionDto cita) {
        return confirmacion.test(cita);
    }

    private boolean mostrarConfirmacion(CitaRealizacionDto cita) {
        var pregunta = new JTextArea("¿Registrar la realización de la cita " + cita.idCita()
                + " del " + FECHA.format(cita.fechaProgramada()) + " a las "
                + HORA.format(cita.fechaProgramada()) + "?", 2, 32);
        pregunta.setEditable(false);
        pregunta.setOpaque(false);
        pregunta.setLineWrap(true);
        pregunta.setWrapStyleWord(true);
        var opciones = new JOptionPane(pregunta, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        JDialog actual = opciones.createDialog(this, "Confirmar realización");
        dialogo = actual;
        try {
            actual.setVisible(true);
            return Integer.valueOf(JOptionPane.OK_OPTION).equals(opciones.getValue());
        } finally {
            if (dialogo == actual) {
                dialogo = null;
            }
            actual.dispose();
        }
    }

    public void cerrarConfirmacion() {
        if (dialogo != null) {
            JDialog anterior = dialogo;
            dialogo = null;
            anterior.dispose();
        }
    }

    public void limpiarIncidencias() {
        incidencias.setText("");
    }

    public void renderizar(EstadoRealizacionPruebas estado) {
        renderizando = true;
        try {
            if (!fecha.getText().equals(estado.fechaEntrada())) {
                fecha.setText(estado.fechaEntrada());
            }
            if (filas != estado.citas()) {
                filas = estado.citas();
                modelo.setRowCount(0);
                for (CitaRealizacionDto cita : filas) {
                    modelo.addRow(new Object[] {cita.idCita(), cita.dniPaciente(), cita.codigoTipoPrueba(),
                            FECHA.format(cita.fechaProgramada()), HORA.format(cita.fechaProgramada()), cita.estado()});
                }
            }
            if (estado.seleccion() == null) {
                tabla.clearSelection();
            }
            fecha.setEnabled(estado.permiteConsultar());
            consultar.setEnabled(estado.permiteConsultar());
            tabla.setEnabled(estado.permiteSeleccionar());
            incidencias.setEnabled(estado.permiteRegistrar());
            registrar.setEnabled(estado.permiteRegistrar());
            var confirmacion = estado.confirmacion();
            String texto = estado.mensaje();
            if (confirmacion != null) {
                String registro = "Realización registrada. ID de prueba: " + confirmacion.idPrueba()
                        + ". Fecha de registro: " + REGISTRO.format(confirmacion.fechaRealizacion()) + ".";
                texto = texto.isEmpty() ? registro : registro + "\n" + texto;
            }
            mensaje.setText(texto);
        } finally {
            renderizando = false;
        }
    }
}
