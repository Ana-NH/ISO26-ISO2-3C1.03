package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

/** Panel de listas de espera. Sus métodos de presentación se invocan en el EDT. */
public final class VistaGestionListasEspera extends JPanel {

    public enum TipoMensaje {
        INFORMACION("Información", new Color(31, 78, 95)),
        CONFIRMACION("Confirmación", new Color(29, 100, 58)),
        VALIDACION("Validación", new Color(125, 75, 12)),
        ERROR("Error", new Color(153, 27, 27));

        private final String etiqueta;
        private final Color color;

        TipoMensaje(String etiqueta, Color color) {
            this.etiqueta = etiqueta;
            this.color = color;
        }
    }

    private final JTable solicitudes = tabla("Solicitudes pendientes",
            "Solicitud", "DNI", "Prueba", "Prioridad", "Médico solicitante", "Fecha de solicitud");
    private final JTable huecos = tabla("Huecos disponibles", "Hueco", "Médico", "Fecha", "Inicio", "Fin");
    private final JComboBox<PrioridadDto> prioridad = new JComboBox<>(PrioridadDto.values());
    private final JTextField medico = new JTextField(12);
    private final JTextField fecha = new JTextField(10);
    private final JButton actualizar = new JButton("Actualizar lista");
    private final JButton cambiarPrioridad = new JButton("Cambiar prioridad");
    private final JButton consultarHuecos = new JButton("Consultar huecos");
    private final JButton asignar = new JButton("Asignar hueco");
    private final JButton volver = new JButton("Volver al área administrativa");
    private final JTextArea mensaje = new JTextArea(2, 1);
    private final JProgressBar progreso = new JProgressBar();

    public VistaGestionListasEspera() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titulo = new JLabel("Listas de espera");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        JPanel cabecera = new JPanel(new BorderLayout(8, 0));
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(volver, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        prioridad.setSelectedIndex(-1);
        JLabel etiquetaPrioridad = new JLabel("Prioridad");
        etiquetaPrioridad.setLabelFor(prioridad);
        JPanel accionesSolicitudes = fila(etiquetaPrioridad, prioridad, cambiarPrioridad, actualizar);

        JPanel camposAgenda = new JPanel(new GridLayout(1, 2, 8, 0));
        camposAgenda.add(campoEtiquetado("ID de médico", medico));
        camposAgenda.add(campoEtiquetado("Fecha (AAAA-MM-DD)", fecha));
        JPanel criteriosAgenda = new JPanel(new BorderLayout(8, 0));
        criteriosAgenda.add(camposAgenda, BorderLayout.CENTER);
        criteriosAgenda.add(fila(consultarHuecos), BorderLayout.EAST);
        fecha.addActionListener(evento -> consultarHuecos.doClick());

        JPanel resultados = new JPanel(new GridLayout(2, 1, 0, 8));
        resultados.add(seccion("Solicitudes pendientes", solicitudes, accionesSolicitudes));
        resultados.add(seccion("Huecos disponibles", huecos, criteriosAgenda));
        add(resultados, BorderLayout.CENTER);

        progreso.setString("Procesando…");
        progreso.setStringPainted(true);
        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.setOpaque(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        mensaje.getAccessibleContext().setAccessibleName("Mensajes de listas de espera");

        JPanel pie = new JPanel(new BorderLayout());
        pie.add(fila(asignar), BorderLayout.NORTH);
        pie.add(mensaje, BorderLayout.CENTER);
        pie.add(progreso, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);

        actualizarControles(false, false, false, false, false);
    }

    public String leerIdMedico() {
        return medico.getText().strip();
    }

    public String leerFecha() {
        return fecha.getText().strip();
    }

    public PrioridadDto leerPrioridad() {
        return (PrioridadDto) prioridad.getSelectedItem();
    }

    public String idSolicitudSeleccionada() {
        return identificadorSeleccionado(solicitudes);
    }

    public String idHuecoSeleccionado() {
        return identificadorSeleccionado(huecos);
    }

    public void alActualizar(Runnable accion) {
        actualizar.addActionListener(evento -> accion.run());
    }

    public void alCambiarPrioridad(Runnable accion) {
        cambiarPrioridad.addActionListener(evento -> accion.run());
    }

    public void alConsultarHuecos(Runnable accion) {
        consultarHuecos.addActionListener(evento -> accion.run());
    }

    public void alAsignar(Runnable accion) {
        asignar.addActionListener(evento -> accion.run());
    }

    public void alVolver(Runnable accion) {
        volver.addActionListener(evento -> accion.run());
    }

    public void alCambiarSeleccion(Runnable accion) {
        for (JTable tabla : List.of(solicitudes, huecos)) {
            tabla.getSelectionModel().addListSelectionListener(evento -> {
                if (!evento.getValueIsAdjusting()) {
                    accion.run();
                }
            });
        }
        prioridad.addActionListener(evento -> accion.run());
    }

    public void alCambiarAgenda(Runnable accion) {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent evento) {
                accion.run();
            }

            @Override
            public void removeUpdate(DocumentEvent evento) {
                accion.run();
            }

            @Override
            public void changedUpdate(DocumentEvent evento) {
                accion.run();
            }
        };
        medico.getDocument().addDocumentListener(listener);
        fecha.getDocument().addDocumentListener(listener);
    }

    public void mostrarSolicitudes(List<SolicitudPendienteDto> pendientes) {
        solicitudes.clearSelection();
        DefaultTableModel modelo = (DefaultTableModel) solicitudes.getModel();
        modelo.setRowCount(0);
        for (SolicitudPendienteDto solicitud : pendientes) {
            modelo.addRow(new Object[] {
                    solicitud.idSolicitud(), solicitud.dniPaciente(), solicitud.codigoTipoPrueba(),
                    solicitud.prioridad(), solicitud.idMedicoSolicitante(), solicitud.fechaSolicitud()
            });
        }
    }

    public void mostrarHuecos(List<HuecoAgendaDto> disponibles) {
        huecos.clearSelection();
        DefaultTableModel modelo = (DefaultTableModel) huecos.getModel();
        modelo.setRowCount(0);
        for (HuecoAgendaDto hueco : disponibles) {
            modelo.addRow(new Object[] {
                    hueco.idHueco(), hueco.idMedico(), hueco.fecha(), hueco.horaInicio(), hueco.horaFin()
            });
        }
    }

    public void actualizarControles(boolean cargando, boolean consultas, boolean seleccion,
            boolean permiteCambiarPrioridad, boolean permiteAsignar) {
        boolean consultasHabilitadas = consultas && !cargando;
        medico.setEnabled(consultasHabilitadas);
        fecha.setEnabled(consultasHabilitadas);
        actualizar.setEnabled(consultasHabilitadas);
        consultarHuecos.setEnabled(consultasHabilitadas);

        boolean seleccionHabilitada = seleccion && !cargando;
        solicitudes.setEnabled(seleccionHabilitada);
        huecos.setEnabled(seleccionHabilitada);
        prioridad.setEnabled(seleccionHabilitada);
        cambiarPrioridad.setEnabled(permiteCambiarPrioridad && !cargando);
        asignar.setEnabled(permiteAsignar && !cargando);

        progreso.setVisible(cargando);
        progreso.setIndeterminate(cargando);
    }

    public void mostrarMensaje(String texto, TipoMensaje tipo) {
        mensaje.setForeground(tipo.color);
        mensaje.setText(tipo.etiqueta + " · " + texto);
    }

    public void limpiar() {
        medico.setText("");
        fecha.setText("");
        prioridad.setSelectedIndex(-1);
        mostrarSolicitudes(List.of());
        mostrarHuecos(List.of());
        mensaje.setText("");
        actualizarControles(false, false, false, false, false);
    }

    private static String identificadorSeleccionado(JTable tabla) {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : (String) tabla.getModel().getValueAt(tabla.convertRowIndexToModel(fila), 0);
    }

    private static JPanel campoEtiquetado(String texto, JTextField campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(campo, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel fila(Component... componentes) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (Component componente : componentes) {
            panel.add(componente);
        }
        return panel;
    }

    private static JPanel seccion(String titulo, JTable tabla, JPanel acciones) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        panel.add(acciones, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        return panel;
    }

    private static JTable tabla(String nombre, String... columnas) {
        JTable tabla = new JTable(new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        });
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setPreferredScrollableViewportSize(new Dimension(560, 120));
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getAccessibleContext().setAccessibleName(nombre);
        return tabla;
    }
}
