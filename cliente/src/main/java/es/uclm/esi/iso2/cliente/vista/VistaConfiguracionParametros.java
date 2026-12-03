package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.ParametroSistemaDto;

/**
 * Vista Swing para la configuración de parámetros del sistema (CU17 / RF17).
 * Solo gestiona presentación, captura de entradas y mensajes de estado.
 */
public class VistaConfiguracionParametros extends JPanel {

    private static final Color COLOR_EXITO = new Color(27, 94, 32);
    private static final Color COLOR_ERROR = new Color(183, 28, 28);
    private static final Color COLOR_INFO = new Color(31, 78, 95);

    private final JTextField campoClave;
    private final JTextField campoValor;
    private final JTextField campoDescripcion;
    private final JTextField campoCategoria;
    private final DefaultTableModel modeloTabla;
    private final JTable tablaParametros;
    private final JButton botonGuardar;
    private final JButton botonConsultar;
    private final JButton botonEliminar;
    private final JButton botonRefrescar;
    private final JButton botonLimpiar;
    private final JLabel etiquetaEstado;

    public VistaConfiguracionParametros() {
        super(new BorderLayout(10, 10));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        campoClave = new JTextField(20);
        campoClave.setName("campoClave");
        campoValor = new JTextField(20);
        campoValor.setName("campoValor");
        campoDescripcion = new JTextField(20);
        campoDescripcion.setName("campoDescripcion");
        campoCategoria = new JTextField(20);
        campoCategoria.setName("campoCategoria");

        botonGuardar = new JButton("Guardar");
        botonGuardar.setName("botonGuardar");
        botonConsultar = new JButton("Consultar");
        botonConsultar.setName("botonConsultar");
        botonEliminar = new JButton("Eliminar");
        botonEliminar.setName("botonEliminar");
        botonRefrescar = new JButton("Refrescar");
        botonRefrescar.setName("botonRefrescar");
        botonLimpiar = new JButton("Limpiar");
        botonLimpiar.setName("botonLimpiar");

        etiquetaEstado = new JLabel(" ");
        etiquetaEstado.setName("etiquetaEstado");
        etiquetaEstado.setForeground(COLOR_INFO);

        modeloTabla = new DefaultTableModel(
                new Object[] {"Clave", "Valor", "Categoría", "Descripción"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaParametros = new JTable(modeloTabla);
        tablaParametros.setName("tablaParametros");
        tablaParametros.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaParametros.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                cargarFilaSeleccionada();
            }
        });

        add(crearPanelFormulario(), BorderLayout.NORTH);
        add(new JScrollPane(tablaParametros), BorderLayout.CENTER);
        add(crearPanelInferior(), BorderLayout.SOUTH);
    }

    private JPanel crearPanelFormulario() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        agregarFila(formulario, gbc, 0, "Clave:", campoClave);
        agregarFila(formulario, gbc, 1, "Valor:", campoValor);
        agregarFila(formulario, gbc, 2, "Categoría:", campoCategoria);
        agregarFila(formulario, gbc, 3, "Descripción:", campoDescripcion);

        return formulario;
    }

    private void agregarFila(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, JTextField campo) {
        gbc.gridx = 0;
        gbc.gridy = fila;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(etiqueta), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, gbc);
    }

    private JPanel crearPanelInferior() {
        JPanel inferior = new JPanel(new BorderLayout(6, 6));
        inferior.setOpaque(false);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        botones.add(botonGuardar);
        botones.add(botonConsultar);
        botones.add(botonEliminar);
        botones.add(botonRefrescar);
        botones.add(botonLimpiar);

        inferior.add(botones, BorderLayout.NORTH);
        inferior.add(etiquetaEstado, BorderLayout.SOUTH);
        return inferior;
    }

    private void cargarFilaSeleccionada() {
        int fila = tablaParametros.getSelectedRow();
        if (fila >= 0) {
            campoClave.setText(valorCelda(fila, 0));
            campoValor.setText(valorCelda(fila, 1));
            campoCategoria.setText(valorCelda(fila, 2));
            campoDescripcion.setText(valorCelda(fila, 3));
        }
    }

    private String valorCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    public String getClave() {
        return campoClave.getText();
    }

    public void setClave(String clave) {
        campoClave.setText(clave == null ? "" : clave);
    }

    public String getValor() {
        return campoValor.getText();
    }

    public void setValor(String valor) {
        campoValor.setText(valor == null ? "" : valor);
    }

    public String getDescripcion() {
        return campoDescripcion.getText();
    }

    public void setDescripcion(String descripcion) {
        campoDescripcion.setText(descripcion == null ? "" : descripcion);
    }

    public String getCategoria() {
        return campoCategoria.getText();
    }

    public void setCategoria(String categoria) {
        campoCategoria.setText(categoria == null ? "" : categoria);
    }

    public String getMensajeEstado() {
        return etiquetaEstado.getText();
    }

    public int getNumeroFilasTabla() {
        return modeloTabla.getRowCount();
    }

    public boolean estanAccionesHabilitadas() {
        return botonGuardar.isEnabled();
    }

    public void mostrarParametroEnFormulario(ParametroSistemaDto dto) {
        Objects.requireNonNull(dto, "dto no puede ser nulo");
        setClave(dto.clave());
        setValor(dto.valor());
        setCategoria(dto.categoria());
        setDescripcion(dto.descripcion());
    }

    public void mostrarParametros(List<ParametroSistemaDto> parametros) {
        modeloTabla.setRowCount(0);
        if (parametros != null) {
            for (ParametroSistemaDto dto : parametros) {
                modeloTabla.addRow(new Object[] {
                    dto.clave(),
                    dto.valor(),
                    dto.categoria(),
                    dto.descripcion() == null ? "" : dto.descripcion()
                });
            }
        }
    }

    public void limpiarFormulario() {
        campoClave.setText("");
        campoValor.setText("");
        campoCategoria.setText("");
        campoDescripcion.setText("");
        tablaParametros.clearSelection();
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
        campoClave.setEnabled(habilitado);
        campoValor.setEnabled(habilitado);
        campoCategoria.setEnabled(habilitado);
        campoDescripcion.setEnabled(habilitado);
        botonGuardar.setEnabled(habilitado);
        botonConsultar.setEnabled(habilitado);
        botonEliminar.setEnabled(habilitado);
        botonRefrescar.setEnabled(habilitado);
        botonLimpiar.setEnabled(habilitado);
        if (cargando) {
            etiquetaEstado.setForeground(COLOR_INFO);
            etiquetaEstado.setText("Procesando solicitud...");
        }
    }

    public void alGuardar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonGuardar.addActionListener(e -> accion.run());
    }

    public void alConsultar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonConsultar.addActionListener(e -> accion.run());
    }

    public void alEliminar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonEliminar.addActionListener(e -> accion.run());
    }

    public void alRefrescar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonRefrescar.addActionListener(e -> accion.run());
    }

    public void alLimpiar(Runnable accion) {
        Objects.requireNonNull(accion, "accion no puede ser nula");
        botonLimpiar.addActionListener(e -> accion.run());
    }

    public void pulsarGuardar() {
        botonGuardar.doClick();
    }

    public void pulsarConsultar() {
        botonConsultar.doClick();
    }

    public void pulsarEliminar() {
        botonEliminar.doClick();
    }

    public void pulsarRefrescar() {
        botonRefrescar.doClick();
    }

    public void pulsarLimpiar() {
        botonLimpiar.doClick();
    }
}