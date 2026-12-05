package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.CitaPacienteDto;

public final class VistaCitasPaciente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[] {"Identificador", "Fecha y hora", "Tipo de prueba", "Estado"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton confirmar = new JButton("Confirmar cita");
    private final JButton solicitar = new JButton("Solicitar cambio");
    private final JButton cancelar = new JButton("Cancelar cita");
    private final JTextArea mensaje = new JTextArea(2, 1);
    private final Supplier<String> motivo;
    private final Predicate<CitaPacienteDto> confirmacion;
    private JDialog dialogo;

    public VistaCitasPaciente() {
        this(null, null);
    }

    public VistaCitasPaciente(Supplier<String> motivo, Predicate<CitaPacienteDto> confirmacion) {
        super(new BorderLayout(0, 12));
        this.motivo = motivo == null ? this::mostrarDialogoMotivo : motivo;
        this.confirmacion = confirmacion == null ? this::mostrarConfirmacion : confirmacion;
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        var titulo = new JLabel("Mis citas");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        var cabecera = new JPanel(new BorderLayout());
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(actualizar, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        var listado = new JScrollPane(tabla);
        listado.setBorder(BorderFactory.createTitledBorder("Citas e histórico"));
        add(listado, BorderLayout.CENTER);

        var acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        acciones.add(confirmar);
        acciones.add(solicitar);
        acciones.add(cancelar);
        var pie = new JPanel(new BorderLayout());
        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.setOpaque(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(mensaje, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);
        actualizarControles(false, false, false, false);
    }

    public void alActualizar(Runnable accion) { actualizar.addActionListener(evento -> accion.run()); }
    public void alConfirmar(Runnable accion) { confirmar.addActionListener(evento -> accion.run()); }
    public void alSolicitarCambio(Runnable accion) { solicitar.addActionListener(evento -> accion.run()); }
    public void alCancelar(Runnable accion) { cancelar.addActionListener(evento -> accion.run()); }

    public void alCambiarSeleccion(Runnable accion) {
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                accion.run();
            }
        });
    }

    public int filaSeleccionada() {
        return tabla.getSelectedRow();
    }

    public void mostrarCitas(List<CitaPacienteDto> citas, int fila) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        citas.forEach(cita -> modelo.addRow(new Object[] {
                cita.idCita(), FECHA.format(cita.fecha()), cita.tipoPrueba(), cita.estado()
        }));
        if (fila >= 0) {
            tabla.setRowSelectionInterval(fila, fila);
        }
    }

    public void actualizarControles(boolean consultar, boolean confirmarCita, boolean solicitarCambio,
            boolean cancelarCita) {
        actualizar.setEnabled(consultar);
        confirmar.setEnabled(confirmarCita);
        solicitar.setEnabled(solicitarCambio);
        cancelar.setEnabled(cancelarCita);
    }

    public void mostrarMensaje(String texto, boolean error) {
        mensaje.setForeground(error ? new Color(155, 32, 32) : new Color(31, 78, 95));
        mensaje.setText(texto);
    }

    public String pedirMotivo() {
        return motivo.get();
    }

    public boolean confirmarCancelacion(CitaPacienteDto cita) {
        return confirmacion.test(cita);
    }

    public void limpiar() {
        if (dialogo != null) {
            dialogo.dispose();
        }
        mostrarCitas(List.of(), -1);
        mostrarMensaje(" ", false);
    }

    private String mostrarDialogoMotivo() {
        var entrada = new JTextArea(3, 26);
        entrada.setLineWrap(true);
        entrada.setWrapStyleWord(true);
        var opcion = new JOptionPane(new Object[] {"Motivo del cambio", new JScrollPane(entrada)},
                JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        return mostrarDialogo(opcion, "Solicitar cambio", JOptionPane.OK_OPTION) ? entrada.getText() : null;
    }

    private boolean mostrarConfirmacion(CitaPacienteDto cita) {
        var opcion = new JOptionPane("¿Cancelar la cita " + cita.idCita() + " del "
                + FECHA.format(cita.fecha()) + "?", JOptionPane.WARNING_MESSAGE, JOptionPane.YES_NO_OPTION);
        return mostrarDialogo(opcion, "Confirmar cancelación", JOptionPane.YES_OPTION);
    }

    private boolean mostrarDialogo(JOptionPane opcion, String titulo, int valor) {
        JDialog ventana = opcion.createDialog(this, titulo);
        dialogo = ventana;
        try {
            ventana.setVisible(true);
            return Integer.valueOf(valor).equals(opcion.getValue());
        } finally {
            ventana.dispose();
            if (dialogo == ventana) {
                dialogo = null;
            }
        }
    }
}
