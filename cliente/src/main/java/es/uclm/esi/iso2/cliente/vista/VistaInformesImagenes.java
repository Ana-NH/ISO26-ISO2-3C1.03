package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import es.uclm.esi.iso2.contratos.DatosInformeMedicoDto;
import es.uclm.esi.iso2.contratos.ImagenMedicaDto;
import es.uclm.esi.iso2.contratos.InformeMedicoDto;
import es.uclm.esi.iso2.contratos.PruebaParaInformeDto;

public final class VistaInformesImagenes extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private final DefaultTableModel pruebas = tabla("Prueba", "Fecha", "Modalidad", "Informe");
    private final DefaultTableModel imagenes = tabla("Imagen", "Fecha", "Bytes", "Origen");
    private final JTable tablaPruebas = crearTabla(pruebas, "Pruebas realizadas");
    private final JTable tablaImagenes = crearTabla(imagenes, "Imágenes asociadas");
    private final JTextArea hallazgos = texto(false);
    private final JTextArea conclusiones = texto(false);
    private final JTextField referencia = new JTextField(15);
    private final JButton crear = new JButton("Crear informe");
    private final JButton incorporar = new JButton("Incorporar");
    private final JButton ver = new JButton("Ver imagen");
    private final JButton actualizar = new JButton("Actualizar");
    private final JLabel estado = new JLabel(" ");
    private final VisorImagenDicom visor = new VisorImagenDicom();
    private JDialog dialogo;
    private boolean cambiando;

    public VistaInformesImagenes() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        var cabecera = new JPanel(new BorderLayout());
        cabecera.add(new JLabel("Informes e imágenes"), BorderLayout.WEST);
        var navegacion = new JPanel();
        navegacion.add(actualizar);
        cabecera.add(navegacion, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        var ficha = new JPanel(new BorderLayout());
        ficha.add(camposInforme(hallazgos, conclusiones), BorderLayout.CENTER);
        ficha.add(crear, BorderLayout.SOUTH);

        var accionesImagen = new JPanel();
        var etiqueta = new JLabel("Referencia de origen");
        etiqueta.setLabelFor(referencia);
        etiqueta.setDisplayedMnemonic(KeyEvent.VK_R);
        actualizar.setMnemonic(KeyEvent.VK_A);
        crear.setMnemonic(KeyEvent.VK_C);
        incorporar.setMnemonic(KeyEvent.VK_N);
        ver.setMnemonic(KeyEvent.VK_V);
        accionesImagen.add(etiqueta);
        accionesImagen.add(referencia);
        accionesImagen.add(incorporar);
        accionesImagen.add(ver);
        var fichaImagen = new JPanel(new BorderLayout());
        fichaImagen.add(accionesImagen, BorderLayout.NORTH);
        fichaImagen.add(dividir(new JScrollPane(tablaImagenes), visor, 0.20), BorderLayout.CENTER);

        var detalle = new JTabbedPane();
        detalle.addTab("Informe", ficha);
        detalle.addTab("Imágenes", fichaImagen);
        detalle.setMnemonicAt(0, KeyEvent.VK_F);
        detalle.setMnemonicAt(1, KeyEvent.VK_M);
        add(dividir(new JScrollPane(tablaPruebas), detalle, 0.25), BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
        habilitar(false, false, false, false);
    }

    private static JSplitPane dividir(java.awt.Component arriba, java.awt.Component abajo, double peso) {
        var division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        division.setResizeWeight(peso);
        division.setContinuousLayout(true);
        return division;
    }

    private static DefaultTableModel tabla(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    private static JTable crearTabla(DefaultTableModel modelo, String nombre) {
        var tabla = new JTable(modelo) {
            @Override public String getToolTipText(MouseEvent evento) {
                int fila = rowAtPoint(evento.getPoint());
                int columna = columnAtPoint(evento.getPoint());
                if (fila >= 0 && columna >= 0 && convertColumnIndexToModel(columna) == 0) {
                    return String.valueOf(getValueAt(fila, columna));
                }
                return super.getToolTipText(evento);
            }
        };
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.getAccessibleContext().setAccessibleName(nombre);
        tabla.setPreferredScrollableViewportSize(new java.awt.Dimension(460, 75));
        int[] anchos = {195, 125, 100, 110};
        var ordenador = (javax.swing.table.TableRowSorter<?>) tabla.getRowSorter();
        ordenador.setComparator(1, java.util.Comparator.naturalOrder());
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tabla.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object valor) {
                if (valor instanceof LocalDateTime fecha) {
                    super.setValue(FECHA.format(fecha));
                } else if (valor instanceof Instant instante) {
                    super.setValue(FECHA.withZone(MADRID).format(instante));
                } else {
                    super.setValue(valor);
                }
            }
        });
        return tabla;
    }

    private static JTextArea texto(boolean editable) {
        var texto = new JTextArea(4, 22);
        texto.setEditable(editable);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, Set.of(KeyStroke.getKeyStroke("TAB")));
        texto.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
                Set.of(KeyStroke.getKeyStroke("shift TAB")));
        return texto;
    }

    private static JPanel camposInforme(JTextArea hallazgos, JTextArea conclusiones) {
        var campos = new JPanel(new GridLayout(2, 1, 0, 4));
        campos.add(campo("Hallazgos", hallazgos));
        campos.add(campo("Conclusiones", conclusiones));
        return campos;
    }

    private static JPanel campo(String titulo, JTextArea area) {
        var panel = new JPanel(new BorderLayout());
        var etiqueta = new JLabel(titulo);
        etiqueta.setLabelFor(area);
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        return panel;
    }

    public void alSeleccionarPrueba(java.util.function.IntConsumer accion) {
        seleccionar(tablaPruebas, accion);
    }

    public void alSeleccionarImagen(java.util.function.IntConsumer accion) {
        seleccionar(tablaImagenes, accion);
    }

    private void seleccionar(JTable tabla, java.util.function.IntConsumer accion) {
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!cambiando && !evento.getValueIsAdjusting()) {
                int fila = tabla.getSelectedRow();
                accion.accept(fila < 0 ? -1 : tabla.convertRowIndexToModel(fila));
            }
        });
    }

    public void mostrarPruebas(List<PruebaParaInformeDto> filas, String seleccion) {
        cambiando = true;
        try {
            pruebas.setRowCount(0);
            for (var fila : filas) {
                pruebas.addRow(new Object[] {fila.idPrueba(), fila.fechaRealizacion(), fila.modalidad(),
                        fila.informeDisponible() ? "Disponible" : "No disponible"});
                if (fila.idPrueba().equals(seleccion)) {
                    int indice = tablaPruebas.convertRowIndexToView(pruebas.getRowCount() - 1);
                    tablaPruebas.setRowSelectionInterval(indice, indice);
                }
            }
        } finally {
            cambiando = false;
        }
    }

    public void mostrarImagenes(List<ImagenMedicaDto> filas) {
        cambiando = true;
        try {
            imagenes.setRowCount(0);
            for (var fila : filas) {
                String origen = fila.origen() == null ? "" : switch (fila.origen()) {
                    case PROVEEDOR_SINTETICO -> "Proveedor sintético";
                };
                imagenes.addRow(new Object[] {fila.idImagen(), fila.fechaIncorporacion(), fila.tamanoBytes(), origen});
            }
        } finally {
            cambiando = false;
        }
    }

    public void mostrarInforme(InformeMedicoDto informe) {
        hallazgos.setText(informe == null ? "" : informe.hallazgos());
        conclusiones.setText(informe == null ? "" : informe.conclusiones());
        hallazgos.setCaretPosition(0);
        conclusiones.setCaretPosition(0);
    }

    public DatosInformeMedicoDto solicitarInforme() {
        var entradaHallazgos = texto(true);
        var entradaConclusiones = texto(true);
        var opcion = new JOptionPane(camposInforme(entradaHallazgos, entradaConclusiones),
                JOptionPane.PLAIN_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        JDialog abierto = opcion.createDialog(this, "Confirmar creación del informe");
        dialogo = abierto;
        try {
            abierto.setVisible(true);
            return Integer.valueOf(JOptionPane.OK_OPTION).equals(opcion.getValue())
                    ? new DatosInformeMedicoDto(entradaHallazgos.getText(), entradaConclusiones.getText()) : null;
        } finally {
            abierto.dispose();
            if (dialogo == abierto) {
                dialogo = null;
            }
        }
    }

    public void cerrarDialogo() {
        if (dialogo != null) {
            dialogo.dispose();
        }
    }

    public void limpiarReferencia() { referencia.setText(""); }
    public String referencia() { return referencia.getText(); }
    public void mostrarRaster(BufferedImage imagen) { visor.mostrar(imagen); }
    public void mostrarEstado(String mensaje) { estado.setText(mensaje.isEmpty() ? " " : mensaje); }

    public void habilitar(boolean altaInforme, boolean altaImagen, boolean abrirImagen, boolean refrescar) {
        crear.setEnabled(altaInforme);
        incorporar.setEnabled(altaImagen);
        referencia.setEnabled(altaImagen);
        ver.setEnabled(abrirImagen);
        actualizar.setEnabled(refrescar);
    }

    public void alCrear(Runnable accion) { crear.addActionListener(evento -> accion.run()); }
    public void alIncorporar(Runnable accion) { incorporar.addActionListener(evento -> accion.run()); }
    public void alVer(Runnable accion) { ver.addActionListener(evento -> accion.run()); }
    public void alActualizar(Runnable accion) { actualizar.addActionListener(evento -> accion.run()); }
}
