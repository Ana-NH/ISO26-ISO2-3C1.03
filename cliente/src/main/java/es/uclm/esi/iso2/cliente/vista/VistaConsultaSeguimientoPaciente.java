package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.PaginaOcurrenciasSeguimientoDto;
import es.uclm.esi.iso2.contratos.SeguimientoPacienteDto;
import es.uclm.esi.iso2.contratos.SolicitudSeguimientoDto;

/** Presentación de las prescripciones y las ocurrencias devueltas por el contrato. */
public final class VistaConsultaSeguimientoPaciente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private static final Color COLOR_MENSAJE = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(155, 32, 32);
    private static final String AUSENTE = "—";

    private final DefaultTableModel modeloPrescripciones =
            modeloLectura("Código del tipo de prueba", "Fecha de inicio", "Periodicidad", "Pruebas previstas");
    private final DefaultTableModel modeloOcurrencias =
            modeloLectura("N.º de ocurrencia", "Fecha teórica", "Estado de solicitud", "Cita vigente", "Realización");
    private final JTable tablaPrescripciones = tablaLectura(modeloPrescripciones);
    private final JTable tablaOcurrencias = tablaLectura(modeloOcurrencias);
    private final JButton anterior = new JButton("Anterior");
    private final JButton siguiente = new JButton("Siguiente");
    private final JTextField ordinal = new JTextField(10);
    private final JButton ir = new JButton("Ir");
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton volver = new JButton("Volver al área del paciente");
    private final JLabel rango = new JLabel(" ");
    private final JLabel estado = new JLabel(" ");

    private List<String> idsPrescripciones = List.of();
    private boolean actualizandoSeleccion;

    public VistaConsultaSeguimientoPaciente() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        var titulo = new JLabel("Seguimientos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        tablaPrescripciones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaOcurrencias.setRowSelectionAllowed(false);
        tablaOcurrencias.setFocusable(false);
        tablaPrescripciones.setPreferredScrollableViewportSize(new Dimension(690, 105));
        tablaOcurrencias.setPreferredScrollableViewportSize(new Dimension(690, 190));
        tablaOcurrencias.getColumnModel().getColumn(3).setPreferredWidth(230);

        var navegacion = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        var etiquetaOrdinal = new JLabel("Ir a ocurrencia");
        etiquetaOrdinal.setLabelFor(ordinal);
        navegacion.add(anterior);
        navegacion.add(siguiente);
        navegacion.add(etiquetaOrdinal);
        navegacion.add(ordinal);
        navegacion.add(ir);
        var piePagina = new JPanel(new BorderLayout());
        piePagina.add(rango, BorderLayout.NORTH);
        piePagina.add(navegacion, BorderLayout.CENTER);

        var ocurrencias = new JPanel(new BorderLayout(0, 8));
        ocurrencias.setBorder(BorderFactory.createTitledBorder("Ocurrencias"));
        ocurrencias.add(new JScrollPane(tablaOcurrencias), BorderLayout.CENTER);
        ocurrencias.add(piePagina, BorderLayout.SOUTH);
        var prescripciones = new JScrollPane(tablaPrescripciones);
        prescripciones.setBorder(BorderFactory.createTitledBorder("Prescripciones"));

        var tablas = new JSplitPane(JSplitPane.VERTICAL_SPLIT, prescripciones, ocurrencias);
        tablas.setBorder(null);
        tablas.setResizeWeight(0.35);
        add(tablas, BorderLayout.CENTER);

        var acciones = new JPanel(new BorderLayout());
        acciones.add(actualizar, BorderLayout.WEST);
        acciones.add(volver, BorderLayout.EAST);
        var pie = new JPanel(new BorderLayout(0, 8));
        pie.add(estado, BorderLayout.CENTER);
        pie.add(acciones, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);
        habilitarControles(false, false, false, false, false);
    }

    public void alSeleccionarPrescripcion(Consumer<Optional<String>> accion) {
        tablaPrescripciones.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting() && !actualizandoSeleccion) {
                accion.accept(idSeleccionado());
            }
        });
    }

    public void alAnterior(Runnable accion) {
        anterior.addActionListener(evento -> accion.run());
    }

    public void alSiguiente(Runnable accion) {
        siguiente.addActionListener(evento -> accion.run());
    }

    public void alIr(Runnable accion) {
        ir.addActionListener(evento -> accion.run());
        ordinal.addActionListener(evento -> {
            if (ir.isEnabled()) {
                accion.run();
            }
        });
    }

    public void alActualizar(Runnable accion) {
        actualizar.addActionListener(evento -> accion.run());
    }

    public void alVolver(Runnable accion) {
        volver.addActionListener(evento -> accion.run());
    }

    public String textoOrdinal() {
        return ordinal.getText();
    }

    public void presentarPrescripciones(List<SeguimientoPacienteDto> planes, Optional<String> idSeleccionado) {
        actualizandoSeleccion = true;
        try {
            tablaPrescripciones.clearSelection();
            modeloPrescripciones.setRowCount(0);
            idsPrescripciones = planes.stream().map(SeguimientoPacienteDto::idPrescripcion).toList();
            for (var plan : planes) {
                modeloPrescripciones.addRow(new Object[] {plan.codigoTipoPrueba(), FECHA.format(plan.fechaInicio()),
                        periodicidad(plan), plan.numeroPruebas()});
            }
            int fila = idSeleccionado.map(idsPrescripciones::indexOf).orElse(-1);
            if (fila >= 0) {
                int visible = tablaPrescripciones.convertRowIndexToView(fila);
                tablaPrescripciones.setRowSelectionInterval(visible, visible);
            }
        } finally {
            actualizandoSeleccion = false;
        }
    }

    public void presentarPagina(Optional<PaginaOcurrenciasSeguimientoDto> pagina, OptionalInt total) {
        modeloOcurrencias.setRowCount(0);
        rango.setText(" ");
        pagina.ifPresent(datos -> {
            var filas = datos.ocurrencias();
            for (var ocurrencia : filas) {
                modeloOcurrencias.addRow(new Object[] {ocurrencia.numeroOcurrencia(),
                        FECHA.format(ocurrencia.fechaTeorica()),
                        ocurrencia.solicitud().map(VistaConsultaSeguimientoPaciente::estadoSolicitud)
                                .orElse("Sin solicitud disponible"),
                        ocurrencia.citaVigente().map(VistaConsultaSeguimientoPaciente::textoCita).orElse(AUSENTE),
                        ocurrencia.fechaRealizacion().map(FECHA_HORA::format).orElse(AUSENTE)});
            }
            String cantidad = total.isPresent() ? " de " + total.getAsInt() : "";
            rango.setText("Mostradas " + filas.getFirst().numeroOcurrencia() + "–" + filas.getLast().numeroOcurrencia()
                    + cantidad + " ocurrencias.");
        });
    }

    public void mostrarEstado(String mensaje, boolean error) {
        estado.setText(mensaje.isEmpty() ? " " : mensaje);
        estado.setForeground(error ? COLOR_ERROR : COLOR_MENSAJE);
    }

    public void habilitarControles(boolean seleccion, boolean anterior, boolean siguiente, boolean ir,
            boolean actualizar) {
        tablaPrescripciones.setEnabled(seleccion);
        this.anterior.setEnabled(anterior);
        this.siguiente.setEnabled(siguiente);
        ordinal.setEnabled(ir);
        this.ir.setEnabled(ir);
        this.actualizar.setEnabled(actualizar);
    }

    public void limpiar() {
        presentarPrescripciones(List.of(), Optional.empty());
        presentarPagina(Optional.empty(), OptionalInt.empty());
        ordinal.setText("");
        mostrarEstado("", false);
        habilitarControles(false, false, false, false, false);
    }

    private Optional<String> idSeleccionado() {
        int fila = tablaPrescripciones.getSelectedRow();
        return fila < 0 ? Optional.empty()
                : Optional.of(idsPrescripciones.get(tablaPrescripciones.convertRowIndexToModel(fila)));
    }

    private static DefaultTableModel modeloLectura(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private static JTable tablaLectura(DefaultTableModel modelo) {
        var tabla = new JTable(modelo);
        tabla.getTableHeader().setReorderingAllowed(false);
        var renderizador = new DefaultTableCellRenderer();
        renderizador.putClientProperty("html.disable", Boolean.TRUE);
        tabla.setDefaultRenderer(Object.class, renderizador);
        return tabla;
    }

    private static String periodicidad(SeguimientoPacienteDto plan) {
        int intervalo = plan.intervalo();
        return switch (plan.unidad()) {
            case DIAS -> intervalo == 1 ? "Cada día" : "Cada " + intervalo + " días";
            case SEMANAS -> intervalo == 1 ? "Cada semana" : "Cada " + intervalo + " semanas";
            case MESES -> intervalo == 1 ? "Cada mes" : "Cada " + intervalo + " meses";
        };
    }

    private static String estadoSolicitud(SolicitudSeguimientoDto solicitud) {
        return switch (solicitud.estado()) {
            case PENDIENTE_CITACION -> "Pendiente de citación";
            case CITADA -> "Citada";
            case REALIZADA -> "Realizada";
        };
    }

    private static String textoCita(CitaPacienteDto cita) {
        String estadoCita = switch (cita.estado()) {
            case PROGRAMADA -> "Programada";
            case CONFIRMADA -> "Confirmada";
            case CAMBIO_SOLICITADO -> "Cambio solicitado";
            case CANCELADA, REALIZADA -> throw new IllegalArgumentException("La cita no es vigente.");
        };
        return FECHA_HORA.format(cita.fecha()) + " · " + estadoCita;
    }
}
