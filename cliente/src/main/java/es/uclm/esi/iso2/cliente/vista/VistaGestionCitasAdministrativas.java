package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Objects;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.AgendaConsultada;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.PacienteConsultado;
import es.uclm.esi.iso2.contratos.CitaDto;

/** Panel administrativo de citación. Las actualizaciones se realizan en el EDT. */
public final class VistaGestionCitasAdministrativas extends JPanel {

    private final JTextField dni = new JTextField(12);
    private final JTextField medico = new JTextField(12);
    private final JTextField fecha = new JTextField(10);
    private final JButton buscarPaciente = new JButton("Buscar por DNI");
    private final JButton buscarHuecos = new JButton("Buscar huecos");
    private final JButton asignar = new JButton("Asignar cita");
    private final JButton reprogramar = new JButton("Reprogramar cita");
    private final JButton cancelar = new JButton("Cancelar cita");
    private final JLabel mensaje = new JLabel(" ");
    private final JTable solicitudes = tabla("Solicitud", "Prueba", "Prioridad", "Médico solicitante", "Fecha");
    private final JTable citas = tabla("Cita", "Solicitud", "Prueba", "Fecha", "Estado");
    private final JTable huecos = tabla("Hueco", "Médico", "Fecha", "Inicio", "Fin");
    private final Predicate<CitaDto> confirmacion;

    public VistaGestionCitasAdministrativas() {
        this(cita -> JOptionPane.showConfirmDialog(null,
                "¿Cancelar la cita " + cita.idCita() + " del " + cita.fecha() + "?",
                "Confirmar cancelación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION);
    }

    public VistaGestionCitasAdministrativas(Predicate<CitaDto> confirmacion) {
        super(new BorderLayout(0, 12));
        this.confirmacion = Objects.requireNonNull(confirmacion);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titulo = new JLabel("Gestionar citas");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(fila(new JLabel("DNI"), dni, buscarPaciente), BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        JPanel resultados = new JPanel(new GridLayout(3, 1, 0, 8));
        resultados.add(seccion("Solicitudes pendientes", solicitudes, null));
        resultados.add(seccion("Citas del paciente e histórico", citas, null));
        resultados.add(seccion("Huecos disponibles", huecos, fila(
                new JLabel("ID de médico"), medico, new JLabel("Fecha (AAAA-MM-DD)"), fecha, buscarHuecos)));
        add(resultados, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        pie.add(fila(asignar, reprogramar, cancelar), BorderLayout.NORTH);
        pie.add(mensaje, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);
        actualizarControles(false, false, false, false, false);
    }

    public String leerDni() { return dni.getText().strip(); }
    public String leerIdMedico() { return medico.getText().strip(); }
    public String leerFecha() { return fecha.getText().strip(); }
    public int solicitudSeleccionada() { return solicitudes.getSelectedRow(); }
    public int citaSeleccionada() { return citas.getSelectedRow(); }
    public int huecoSeleccionado() { return huecos.getSelectedRow(); }

    public void alBuscarPaciente(Runnable accion) {
        buscarPaciente.addActionListener(evento -> accion.run());
        dni.addActionListener(evento -> accion.run());
    }

    public void alBuscarHuecos(Runnable accion) {
        buscarHuecos.addActionListener(evento -> accion.run());
        fecha.addActionListener(evento -> accion.run());
    }

    public void alAsignar(Runnable accion) { asignar.addActionListener(evento -> accion.run()); }
    public void alReprogramar(Runnable accion) { reprogramar.addActionListener(evento -> accion.run()); }
    public void alCancelar(Runnable accion) { cancelar.addActionListener(evento -> accion.run()); }

    public void alCambiarSeleccion(Runnable accion) {
        for (JTable tabla : new JTable[] {solicitudes, citas, huecos}) {
            tabla.getSelectionModel().addListSelectionListener(evento -> {
                if (!evento.getValueIsAdjusting()) {
                    accion.run();
                }
            });
        }
    }

    public void alCambiarDni(Runnable accion) {
        observar(dni, accion);
    }

    public void alCambiarAgenda(Runnable accion) {
        observar(medico, accion);
        observar(fecha, accion);
    }

    public void mostrarPaciente(PacienteConsultado resultado) {
        var modeloSolicitudes = modelo(solicitudes);
        var modeloCitas = modelo(citas);
        solicitudes.clearSelection();
        citas.clearSelection();
        modeloSolicitudes.setRowCount(0);
        modeloCitas.setRowCount(0);
        if (resultado != null) {
            resultado.solicitudes().forEach(s -> modeloSolicitudes.addRow(new Object[] {
                    s.idSolicitud(), s.codigoTipoPrueba(), s.prioridad(), s.idMedicoSolicitante(),
                    s.fechaSolicitud()}));
            resultado.citas().forEach(c -> modeloCitas.addRow(new Object[] {
                    c.idCita(), c.idSolicitud(), c.tipoPrueba(), c.fecha(), c.estado()}));
        }
    }

    public void mostrarAgenda(AgendaConsultada resultado) {
        var modeloHuecos = modelo(huecos);
        huecos.clearSelection();
        modeloHuecos.setRowCount(0);
        if (resultado != null) {
            resultado.huecos().forEach(h -> modeloHuecos.addRow(new Object[] {
                    h.idHueco(), h.idMedico(), h.fecha(), h.horaInicio(), h.horaFin()}));
        }
    }

    public void limpiar() {
        dni.setText("");
        medico.setText("");
        fecha.setText("");
        mostrarPaciente(null);
        mostrarAgenda(null);
        mostrarMensaje(" ", false);
    }

    public void actualizarControles(boolean consultas, boolean seleccion, boolean puedeAsignar,
            boolean puedeReprogramar, boolean puedeCancelar) {
        dni.setEnabled(consultas);
        medico.setEnabled(consultas);
        fecha.setEnabled(consultas);
        buscarPaciente.setEnabled(consultas);
        buscarHuecos.setEnabled(consultas);
        solicitudes.setEnabled(seleccion);
        citas.setEnabled(seleccion);
        huecos.setEnabled(seleccion);
        asignar.setEnabled(puedeAsignar);
        reprogramar.setEnabled(puedeReprogramar);
        cancelar.setEnabled(puedeCancelar);
    }

    public boolean confirmarCancelacion(CitaDto cita) {
        return confirmacion.test(cita);
    }

    public void mostrarMensaje(String texto, boolean error) {
        mensaje.setForeground(error ? new Color(153, 27, 27) : getForeground());
        mensaje.setText(texto);
    }

    private static void observar(JTextField campo, Runnable accion) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent evento) { accion.run(); }
            @Override public void removeUpdate(DocumentEvent evento) { accion.run(); }
            @Override public void changedUpdate(DocumentEvent evento) { accion.run(); }
        });
    }

    private static JPanel fila(Component... componentes) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (Component componente : componentes) {
            panel.add(componente);
        }
        return panel;
    }

    private static JPanel seccion(String titulo, JTable tabla, JPanel filtros) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        if (filtros != null) {
            panel.add(filtros, BorderLayout.NORTH);
        }
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        return panel;
    }

    private static JTable tabla(String... columnas) {
        JTable tabla = new JTable(new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        });
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        return tabla;
    }

    private static DefaultTableModel modelo(JTable tabla) {
        return (DefaultTableModel) tabla.getModel();
    }
}
