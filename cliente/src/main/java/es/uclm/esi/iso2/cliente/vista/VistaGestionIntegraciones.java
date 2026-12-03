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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.AbstractTableModel;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionIntegraciones;
import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;

public final class VistaGestionIntegraciones extends JPanel {

    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final JTextField idIntegracion = new JTextField(22);
    private final JComboBox<TipoSistemaHospitalarioDto> tipoSistema =
            new JComboBox<>(TipoSistemaHospitalarioDto.values());
    private final JComboBox<EstandarInteroperabilidadDto> estandar =
            new JComboBox<>(EstandarInteroperabilidadDto.values());
    private final JTextField endpointUrl = new JTextField(22);
    private final ModeloTablaIntegraciones modeloTabla = new ModeloTablaIntegraciones();
    private final JTable tablaIntegraciones = new JTable(modeloTabla);
    private final JButton consultar = new JButton("Consultar");
    private final JButton registrar = new JButton("Registrar");
    private final JButton activarYVerificar = new JButton("Activar / verificar");
    private final JButton deshabilitar = new JButton("Deshabilitar");
    private final JTextArea mensaje = new JTextArea(2, 22);
    private final List<ListSelectionListener> listenersSeleccion = new ArrayList<>();

    public VistaGestionIntegraciones() {
        super(new BorderLayout(0, 12));
        exigirEdt();
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Gestión de integraciones hospitalarias", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        titulo.setForeground(COLOR_PRINCIPAL);
        add(titulo, BorderLayout.NORTH);

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        agregarCampo(formulario, 0, "Identificador", idIntegracion);
        agregarCampo(formulario, 1, "Tipo de sistema", tipoSistema);
        agregarCampo(formulario, 2, "Estándar de interoperabilidad", estandar);
        agregarCampo(formulario, 3, "URL del endpoint", endpointUrl);

        tablaIntegraciones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaIntegraciones.setRowSelectionAllowed(true);
        tablaIntegraciones.setColumnSelectionAllowed(false);
        tablaIntegraciones.setFillsViewportHeight(true);
        tablaIntegraciones.getTableHeader().setReorderingAllowed(false);
        JScrollPane desplazamientoTabla = new JScrollPane(tablaIntegraciones);
        desplazamientoTabla.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 228)));

        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(Color.WHITE);
        contenido.add(formulario, BorderLayout.NORTH);
        contenido.add(desplazamientoTabla, BorderLayout.CENTER);
        add(contenido, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        acciones.setOpaque(false);
        registrar.setBackground(COLOR_PRINCIPAL);
        registrar.setForeground(Color.WHITE);
        registrar.setFocusPainted(false);
        acciones.add(consultar);
        acciones.add(registrar);
        acciones.add(activarYVerificar);
        acciones.add(deshabilitar);
        pie.add(acciones, BorderLayout.NORTH);

        mensaje.setEditable(false);
        mensaje.setFocusable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        JScrollPane panelMensaje = new JScrollPane(mensaje);
        panelMensaje.setBorder(null);
        pie.add(panelMensaje, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        actualizarControles(new EstadoGestionIntegraciones(), false);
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

    public EntradaFormulario leerFormulario() {
        exigirEdt();
        return new EntradaFormulario(
                idIntegracion.getText(),
                elementoSeleccionado(tipoSistema),
                elementoSeleccionado(estandar),
                endpointUrl.getText());
    }

    public IntegracionDto obtenerIntegracionSeleccionada() {
        exigirEdt();
        int filaSeleccionada = tablaIntegraciones.getSelectedRow();
        return filaSeleccionada < 0 ? null : modeloTabla.integracionEn(filaSeleccionada);
    }

    public void agregarListenerConsulta(ActionListener listener) {
        exigirEdt();
        consultar.addActionListener(Objects.requireNonNull(listener));
    }

    public void agregarListenerRegistro(ActionListener listener) {
        exigirEdt();
        registrar.addActionListener(Objects.requireNonNull(listener));
    }

    public void agregarListenerActivarYVerificar(ActionListener listener) {
        exigirEdt();
        activarYVerificar.addActionListener(Objects.requireNonNull(listener));
    }

    public void agregarListenerDeshabilitar(ActionListener listener) {
        exigirEdt();
        deshabilitar.addActionListener(Objects.requireNonNull(listener));
    }

    public void agregarListenerSeleccionIntegracion(ListSelectionListener listener) {
        exigirEdt();
        ListSelectionListener listenerNoNulo = Objects.requireNonNull(listener);
        listenersSeleccion.add(listenerNoNulo);
        tablaIntegraciones.getSelectionModel().addListSelectionListener(listenerNoNulo);
    }

    public void actualizarListado(List<IntegracionDto> integraciones) {
        exigirEdt();
        List<IntegracionDto> nuevoListado = List.copyOf(integraciones);
        IntegracionDto seleccionAnterior = obtenerIntegracionSeleccionada();
        ListSelectionModel modeloSeleccion = tablaIntegraciones.getSelectionModel();
        List<ListSelectionListener> listenersTemporales = List.copyOf(listenersSeleccion);
        listenersTemporales.forEach(modeloSeleccion::removeListSelectionListener);

        try {
            modeloTabla.actualizar(nuevoListado);
            tablaIntegraciones.clearSelection();
            if (seleccionAnterior != null) {
                int fila = modeloTabla.indiceDe(seleccionAnterior.idIntegracion());
                if (fila >= 0) {
                    tablaIntegraciones.setRowSelectionInterval(fila, fila);
                }
            }
        } finally {
            listenersTemporales.forEach(modeloSeleccion::addListSelectionListener);
        }
    }

    public void limpiarControles() {
        exigirEdt();
        idIntegracion.setText("");
        tipoSistema.setSelectedIndex(0);
        estandar.setSelectedIndex(0);
        endpointUrl.setText("");
        mostrarMensaje("");
    }

    public void actualizarControles(EstadoGestionIntegraciones estado, boolean accesoDisponible) {
        exigirEdt();
        Objects.requireNonNull(estado);
        boolean disponible = accesoDisponible && !estado.operacionEnCurso();
        boolean seleccionada = estado.integracionSeleccionada() != null
                && obtenerIntegracionSeleccionada() != null;

        idIntegracion.setEnabled(disponible);
        tipoSistema.setEnabled(disponible);
        estandar.setEnabled(disponible);
        endpointUrl.setEnabled(disponible);
        tablaIntegraciones.setEnabled(disponible);
        consultar.setEnabled(disponible);
        registrar.setEnabled(disponible);
        activarYVerificar.setEnabled(disponible && seleccionada);
        deshabilitar.setEnabled(disponible && seleccionada);
    }

    public void mostrarMensaje(String texto) {
        exigirEdt();
        mensaje.setForeground(COLOR_PRINCIPAL);
        mensaje.setText(texto);
    }

    public void mostrarError(String texto) {
        exigirEdt();
        mensaje.setForeground(COLOR_ERROR);
        mensaje.setText(texto);
    }

    private static <T> T elementoSeleccionado(JComboBox<T> combo) {
        int indice = combo.getSelectedIndex();
        return indice < 0 ? null : combo.getItemAt(indice);
    }

    private static void exigirEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Las operaciones de la vista deben ejecutarse en el EDT");
        }
    }

    public record EntradaFormulario(
            String idIntegracion,
            TipoSistemaHospitalarioDto tipoSistema,
            EstandarInteroperabilidadDto estandar,
            String endpointUrl) {
    }

    private static final class ModeloTablaIntegraciones extends AbstractTableModel {

        private static final String[] COLUMNAS = {
            "Identificador", "Tipo", "Estándar", "Endpoint", "Estado"
        };

        private List<IntegracionDto> integraciones = List.of();

        void actualizar(List<IntegracionDto> integraciones) {
            this.integraciones = integraciones;
            fireTableDataChanged();
        }

        IntegracionDto integracionEn(int fila) {
            return integraciones.get(fila);
        }

        int indiceDe(String idIntegracion) {
            for (int indice = 0; indice < integraciones.size(); indice++) {
                if (Objects.equals(integraciones.get(indice).idIntegracion(), idIntegracion)) {
                    return indice;
                }
            }
            return -1;
        }

        @Override
        public int getRowCount() {
            return integraciones.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNAS.length;
        }

        @Override
        public String getColumnName(int columna) {
            return COLUMNAS[columna];
        }

        @Override
        public Class<?> getColumnClass(int columna) {
            return String.class;
        }

        @Override
        public Object getValueAt(int fila, int columna) {
            IntegracionDto integracion = integraciones.get(fila);
            return switch (columna) {
                case 0 -> integracion.idIntegracion();
                case 1 -> integracion.tipoSistema().name();
                case 2 -> integracion.estandar().name();
                case 3 -> integracion.endpointUrl();
                case 4 -> integracion.estado().name();
                default -> throw new IndexOutOfBoundsException("Columna no válida: " + columna);
            };
        }

        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    }
}
