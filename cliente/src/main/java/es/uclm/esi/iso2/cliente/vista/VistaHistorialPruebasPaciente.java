package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PruebaRealizadaDto;

/**
 * Vista Swing para la consulta del historial de pruebas diagnósticas realizadas (CU03 / RF03).
 * Solo gestiona presentación, selección de filtros y mensajes de estado.
 */
public class VistaHistorialPruebasPaciente extends JPanel {

    private static final String OPCION_TODAS = "Todas";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color COLOR_EXITO = new Color(27, 94, 32);
    private static final Color COLOR_ERROR = new Color(183, 28, 28);
    private static final Color COLOR_INFO = new Color(31, 78, 95);

    private final JComboBox<String> selectorModalidad;
    private final DefaultTableModel modeloTabla;
    private final JTable tablaPruebas;
    private final JTextArea areaDetalle;
    private final JButton botonRefrescar;
    private final JButton botonFiltrar;
    private final JButton botonVerDetalle;
    private final JButton botonLimpiar;
    private final JLabel etiquetaEstado;

    public VistaHistorialPruebasPaciente() {
        super(new BorderLayout(10, 10));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        selectorModalidad = new JComboBox<>();
        selectorModalidad.setName("selectorModalidad");
        selectorModalidad.addItem(OPCION_TODAS);
        for (ModalidadPruebaDto modalidad : ModalidadPruebaDto.values()) {
            selectorModalidad.addItem(modalidad.name());
        }

        botonRefrescar = new JButton("Refrescar");
        botonRefrescar.setName("botonRefrescar");
        botonFiltrar = new JButton("Filtrar");
        botonFiltrar.setName("botonFiltrar");
        botonVerDetalle = new JButton("Ver detalle");
        botonVerDetalle.setName("botonVerDetalle");
        botonLimpiar = new JButton("Limpiar");
        botonLimpiar.setName("botonLimpiar");

        etiquetaEstado = new JLabel(" ");
        etiquetaEstado.setName("etiquetaEstado");
        etiquetaEstado.setForeground(COLOR_INFO);

        modeloTabla = new DefaultTableModel(
                new Object[] {"ID Prueba", "Fecha", "Modalidad", "Descripción", "Informe"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaPruebas = new JTable(modeloTabla);
        tablaPruebas.setName("tablaPruebas");
        tablaPruebas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        areaDetalle = new JTextArea(5, 40);
        areaDetalle.setName("areaDetalle");
        areaDetalle.setEditable(false);
        areaDetalle.setLineWrap(true);
        areaDetalle.setWrapStyleWord(true);
        areaDetalle.setBorder(BorderFactory.createTitledBorder("Detalle de la prueba seleccionada"));

        add(crearPanelFiltros(), BorderLayout.NORTH);
        add(new JScrollPane(tablaPruebas), BorderLayout.CENTER);
        add(crearPanelInferior(), BorderLayout.SOUTH);
    }

    private JPanel crearPanelFiltros() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        panel.add(new JLabel("Modalidad:"));
        panel.add(selectorModalidad);
        panel.add(botonFiltrar);
        panel.add(botonRefrescar);
        panel.add(botonVerDetalle);
        panel.add(botonLimpiar);
        return panel;
    }

    private JPanel crearPanelInferior() {
        JPanel inferior = new JPanel(new BorderLayout(6, 6));
        inferior.setOpaque(false);
        inferior.add(new JScrollPane(areaDetalle), BorderLayout.CENTER);
        inferior.add(etiquetaEstado, BorderLayout.SOUTH);
        return inferior;
    }

    public Optional<ModalidadPruebaDto> getModalidadSeleccionada() {
        Object seleccionado = selectorModalidad.getSelectedItem();
        if (seleccionado == null || OPCION_TODAS.equals(seleccionado.toString())) {
            return Optional.empty();
        }
        return Optional.of(ModalidadPruebaDto.valueOf(seleccionado.toString()));
    }

    public void seleccionarModalidad(ModalidadPruebaDto modalidad) {
        if (modalidad == null) {
            selectorModalidad.setSelectedItem(OPCION_TODAS);
        } else {
            selectorModalidad.setSelectedItem(modalidad.name());
        }
    }

    public Optional<String> getIdPruebaSeleccionada() {
        int fila = tablaPruebas.getSelectedRow();
        if (fila < 0) {
            return Optional.empty();
        }
        Object valor = modeloTabla.getValueAt(fila, 0);
        return valor == null ? Optional.empty() : Optional.of(valor.toString());
    }

    public void seleccionarFila(int indice) {
        if (indice >= 0 && indice < modeloTabla.getRowCount()) {
            tablaPruebas.setRowSelectionInterval(indice, indice);
        } else {
            tablaPruebas.clearSelection();
        }
    }

    public int getNumeroFilasTabla() {
        return modeloTabla.getRowCount();
    }

    public String getTextoDetalle() {
        return areaDetalle.getText();
    }

    public String getMensajeEstado() {
        return etiquetaEstado.getText();
    }

    public boolean estanAccionesHabilitadas() {
        return botonRefrescar.isEnabled();
    }

    public void mostrarPruebas(List<PruebaRealizadaDto> pruebas) {
        modeloTabla.setRowCount(0);
        if (pruebas != null) {
            for (PruebaRealizadaDto dto : pruebas) {
                modeloTabla.addRow(new Object[] {
                    dto.idPrueba(),
                    dto.fechaRealizacion() == null ? "" : dto.fechaRealizacion().format(FORMATO_FECHA),
                    dto.modalidad() == null ? "" : dto.modalidad().name(),
                    dto.descripcion() == null ? "" : dto.descripcion(),
                    dto.informeDisponible() ? "Disponible" : "Pendiente"
                });
            }
        }
    }

    public void mostrarDetalle(PruebaRealizadaDto dto) {
        Objects.requireNonNull(dto, "dto no puede ser nulo");
        String fecha = dto.fechaRealizacion() == null ? "" : dto.fechaRealizacion().format(FORMATO_FECHA);
        String informe = dto.informeDisponible() ? "Disponible" : "Pendiente";
        areaDetalle.setText(
                "ID Prueba: " + dto.idPrueba() + "\n"
                + "Modalidad: " + dto.modalidad() + "\n"
                + "Fecha de realización: " + fecha + "\n"
                + "Informe: " + informe + "\n"
                + "Descripción: " + dto.descripcion());
    }

    public void limpiarDetalle() {
        areaDetalle.setText("");
    }

    public void limpiarVista() {
        selectorModalidad.setSelectedItem(OPCION_TODAS);
        modeloTabla.setRowCount(0);
        tablaPruebas.clearSelection();
        areaDetalle.setText("");
        etiquetaEstado.setForeground(COLOR_INFO);
        etiquetaEstado.setText(" ");
    }

    public void mostrarMensajeExito(String mensaje) {
        etiquetaEstado.setForeground(COLOR_EXITO);
        etiquetaEstado.setText(mensaje);
    }

    public void mostrarMensajeError(String mensaje) {
        etiquetaEstado.setForeground(COLOR_ERROR);
        etiquetaEstado.setText(mensaje);
    }

    public void establecerCargando(boolean cargando) {
        boolean habilitado = !cargando;
        selectorModalidad.setEnabled(habilitado);
        botonRefrescar.setEnabled(habilitado);
        botonFiltrar.setEnabled(habilitado);
        botonVerDetalle.setEnabled(habilitado);
        botonLimpiar.setEnabled(habilitado);
        if (cargando) {
            etiquetaEstado.setForeground(COLOR_INFO);
            etiquetaEstado.setText("Cargando historial de pruebas...");
        }
    }

    public void alRefrescar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonRefrescar.addActionListener(e -> accion.run());
    }

    public void alFiltrar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonFiltrar.addActionListener(e -> accion.run());
    }

    public void alVerDetalle(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonVerDetalle.addActionListener(e -> accion.run());
    }

    public void alLimpiar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonLimpiar.addActionListener(e -> accion.run());
    }

    public void pulsarRefrescar() {
        botonRefrescar.doClick();
    }

    public void pulsarFiltrar() {
        botonFiltrar.doClick();
    }

    public void pulsarVerDetalle() {
        botonVerDetalle.doClick();
    }

    public void pulsarLimpiar() {
        botonLimpiar.doClick();
    }
}