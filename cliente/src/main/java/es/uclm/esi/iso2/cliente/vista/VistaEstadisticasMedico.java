package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto;
import es.uclm.esi.iso2.contratos.DetalleUsoRecursoMedicoDto;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;

/**
 * Vista Swing para la consulta de estadísticas del médico (CU11 / RF11).
 * Solo gestiona la presentación, la captura de filtros y los mensajes.
 */
public final class VistaEstadisticasMedico extends JPanel {

    private static final String OPCION_TODAS = "Todas";
    private static final Color COLOR_TITULO = new Color(31, 78, 95);
    private static final Color COLOR_EXITO = new Color(27, 94, 32);
    private static final Color COLOR_ERROR = new Color(183, 28, 28);
    private static final Color COLOR_INFO = new Color(31, 78, 95);
    private static final Locale LOCALE_ESPANOL = Locale.forLanguageTag("es-ES");

    private final JTextField fechaDesde = new JTextField(10);
    private final JTextField fechaHasta = new JTextField(10);
    private final JComboBox<String> modalidad = new JComboBox<>();
    private final JComboBox<String> prioridad = new JComboBox<>();
    private final JButton botonConsultar = new JButton("Consultar");
    private final JButton botonLimpiar = new JButton("Limpiar");
    private final JLabel etiquetaEstado = new JLabel(" ");
    private final Map<String, JLabel> valoresIndicadores = new LinkedHashMap<>();
    private final DefaultTableModel modeloTiempos = new DefaultTableModel(
            new Object[] {
                    "Prioridad",
                    "Solicitudes",
                    "Citadas",
                    "Realizadas",
                    "Media días hasta cita",
                    "Media días hasta realización",
                    "Máximo días de espera"
            },
            0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final DefaultTableModel modeloRecursos = new DefaultTableModel(
            new Object[] {
                    "Modalidad",
                    "Recurso / sala",
                    "Solicitadas",
                    "Realizadas",
                    "Minutos estimados",
                    "Uso (%)"
            },
            0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final JTable tablaTiempos = new JTable(modeloTiempos);
    private final JTable tablaRecursos = new JTable(modeloRecursos);

    public VistaEstadisticasMedico() {
        super(new BorderLayout(10, 10));
        setName("vistaEstadisticasMedico");
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        configurarFiltros();
        configurarTabla(tablaTiempos, "tablaTiemposPorPrioridad");
        configurarTabla(tablaRecursos, "tablaUsoRecursos");

        JPanel cabecera = new JPanel(new BorderLayout(8, 8));
        cabecera.setName("panelCabecera");
        cabecera.setOpaque(false);

        JLabel titulo = new JLabel(
                "Estadísticas de solicitudes del médico",
                SwingConstants.CENTER);
        titulo.setName("etiquetaTitulo");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(COLOR_TITULO);
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(crearPanelFiltros(), BorderLayout.SOUTH);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setName("pestanasDesgloses");

        JScrollPane scrollTiempos = new JScrollPane(tablaTiempos);
        scrollTiempos.setName("scrollTiemposPorPrioridad");
        pestanas.addTab("Tiempos por prioridad", scrollTiempos);

        JScrollPane scrollRecursos = new JScrollPane(tablaRecursos);
        scrollRecursos.setName("scrollUsoRecursos");
        pestanas.addTab("Uso de recursos", scrollRecursos);

        JPanel contenido = new JPanel(new BorderLayout(10, 10));
        contenido.setName("panelContenido");
        contenido.setOpaque(false);
        contenido.add(crearPanelResumen(), BorderLayout.NORTH);
        contenido.add(pestanas, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        pie.setName("panelEstado");
        pie.setOpaque(false);
        etiquetaEstado.setName("etiquetaEstado");
        etiquetaEstado.setForeground(COLOR_INFO);
        pie.add(etiquetaEstado, BorderLayout.CENTER);

        add(cabecera, BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        limpiarResultados();
    }

    private void configurarFiltros() {
        fechaDesde.setName("campoFechaDesde");
        fechaDesde.setToolTipText("Formato AAAA-MM-DD. Filtro opcional.");
        fechaHasta.setName("campoFechaHasta");
        fechaHasta.setToolTipText("Formato AAAA-MM-DD. Filtro opcional.");

        modalidad.setName("selectorModalidad");
        modalidad.addItem(OPCION_TODAS);
        for (ModalidadPruebaDto valor : ModalidadPruebaDto.values()) {
            modalidad.addItem(valor.name());
        }

        prioridad.setName("selectorPrioridad");
        prioridad.addItem(OPCION_TODAS);
        for (PrioridadDto valor : PrioridadDto.values()) {
            prioridad.addItem(valor.name());
        }

        botonConsultar.setName("botonConsultar");
        botonConsultar.setForeground(Color.WHITE);
        botonConsultar.setBackground(COLOR_TITULO);
        botonConsultar.setOpaque(true);

        botonLimpiar.setName("botonLimpiar");
    }

    private JPanel crearPanelFiltros() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        panel.setName("panelFiltros");
        panel.setOpaque(false);

        JLabel etiquetaDesde = new JLabel("Fecha desde (AAAA-MM-DD):");
        etiquetaDesde.setName("etiquetaFechaDesde");
        etiquetaDesde.setLabelFor(fechaDesde);

        JLabel etiquetaHasta = new JLabel("Fecha hasta (AAAA-MM-DD):");
        etiquetaHasta.setName("etiquetaFechaHasta");
        etiquetaHasta.setLabelFor(fechaHasta);

        JLabel etiquetaModalidad = new JLabel("Modalidad:");
        etiquetaModalidad.setName("etiquetaModalidad");
        etiquetaModalidad.setLabelFor(modalidad);

        JLabel etiquetaPrioridad = new JLabel("Prioridad:");
        etiquetaPrioridad.setName("etiquetaPrioridad");
        etiquetaPrioridad.setLabelFor(prioridad);

        panel.add(etiquetaDesde);
        panel.add(fechaDesde);
        panel.add(etiquetaHasta);
        panel.add(fechaHasta);
        panel.add(etiquetaModalidad);
        panel.add(modalidad);
        panel.add(etiquetaPrioridad);
        panel.add(prioridad);
        panel.add(botonConsultar);
        panel.add(botonLimpiar);
        return panel;
    }

    private JPanel crearPanelResumen() {
        JPanel panel = new JPanel(new GridLayout(2, 5, 8, 8));
        panel.setName("panelResumen");
        panel.setOpaque(false);

        panel.add(crearIndicador("TotalSolicitudes", "Total solicitudes"));
        panel.add(crearIndicador("SolicitudesCitadas", "Citadas"));
        panel.add(crearIndicador("SolicitudesRealizadas", "Realizadas"));
        panel.add(crearIndicador("SolicitudesPendientes", "Pendientes"));
        panel.add(crearIndicador("SolicitudesCanceladas", "Canceladas"));
        panel.add(crearIndicador("MediaDiasHastaCita", "Media días hasta cita"));
        panel.add(crearIndicador("MediaDiasHastaRealizacion", "Media días hasta realización"));
        panel.add(crearIndicador("TotalPrescripcionesSeguimiento", "Prescripciones de seguimiento"));
        panel.add(crearIndicador("SeguimientosCumplidos", "Seguimientos cumplidos"));
        panel.add(crearIndicador("PorcentajeAdherenciaSeguimiento", "Adherencia al seguimiento"));
        return panel;
    }

    private JPanel crearIndicador(String identificador, String titulo) {
        JPanel tarjeta = new JPanel(new BorderLayout(4, 4));
        tarjeta.setName("indicador" + identificador);
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 222)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));

        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        etiqueta.setName("etiqueta" + identificador);
        etiqueta.setForeground(COLOR_TITULO);

        JLabel valor = new JLabel("—", SwingConstants.CENTER);
        valor.setName("valor" + identificador);
        valor.setFont(valor.getFont().deriveFont(Font.BOLD, 18f));
        valoresIndicadores.put(identificador, valor);

        tarjeta.add(etiqueta, BorderLayout.NORTH);
        tarjeta.add(valor, BorderLayout.CENTER);
        return tarjeta;
    }

    private static void configurarTabla(JTable tabla, String nombre) {
        tabla.setName(nombre);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setFillsViewportHeight(true);
    }

    public String leerFechaDesde() {
        return fechaDesde.getText();
    }

    public String leerFechaHasta() {
        return fechaHasta.getText();
    }

    public ModalidadPruebaDto modalidadSeleccionada() {
        Object seleccion = modalidad.getSelectedItem();
        if (seleccion == null || OPCION_TODAS.equals(seleccion.toString())) {
            return null;
        }
        return ModalidadPruebaDto.valueOf(seleccion.toString());
    }

    public PrioridadDto prioridadSeleccionada() {
        Object seleccion = prioridad.getSelectedItem();
        if (seleccion == null || OPCION_TODAS.equals(seleccion.toString())) {
            return null;
        }
        return PrioridadDto.valueOf(seleccion.toString());
    }

    public void alConsultar(Runnable accion) {
        botonConsultar.addActionListener(evento -> Objects.requireNonNull(accion).run());
    }

    public void alLimpiar(Runnable accion) {
        botonLimpiar.addActionListener(evento -> Objects.requireNonNull(accion).run());
    }

    public void pulsarConsultar() {
        botonConsultar.doClick();
    }

    public void pulsarLimpiar() {
        botonLimpiar.doClick();
    }

    public void establecerCargando(boolean cargando) {
        fechaDesde.setEnabled(!cargando);
        fechaHasta.setEnabled(!cargando);
        modalidad.setEnabled(!cargando);
        prioridad.setEnabled(!cargando);
        botonConsultar.setEnabled(!cargando);
        botonLimpiar.setEnabled(!cargando);
        if (cargando) {
            mostrarMensajeInformacion("Consultando estadísticas...");
        }
    }

    public void renderizar(EstadisticasSolicitudesMedicoDto resultado, String mensaje) {
        if (resultado == null) {
            limpiarResultados();
            mostrarMensajeInformacion(mensaje);
            return;
        }

        establecerValor("TotalSolicitudes", Integer.toString(resultado.totalSolicitudes()));
        establecerValor("SolicitudesCitadas", Integer.toString(resultado.totalSolicitudesCitadas()));
        establecerValor("SolicitudesRealizadas", Integer.toString(resultado.totalSolicitudesRealizadas()));
        establecerValor("SolicitudesPendientes", Integer.toString(resultado.totalSolicitudesPendientes()));
        establecerValor("SolicitudesCanceladas", Integer.toString(resultado.totalSolicitudesCanceladas()));
        establecerValor("MediaDiasHastaCita", formatearDecimal(resultado.mediaGlobalDiasHastaCita()));
        establecerValor("MediaDiasHastaRealizacion", formatearDecimal(resultado.mediaGlobalDiasHastaRealizacion()));
        establecerValor(
                "TotalPrescripcionesSeguimiento",
                Integer.toString(resultado.totalPrescripcionesSeguimiento()));
        establecerValor("SeguimientosCumplidos", Integer.toString(resultado.seguimientosCumplidos()));
        establecerValor(
                "PorcentajeAdherenciaSeguimiento",
                formatearDecimal(resultado.porcentajeAdherenciaSeguimiento()) + " %");

        modeloTiempos.setRowCount(0);
        for (DetalleTiempoEsperaMedicoDto detalle : resultado.desgloseTiemposPorPrioridad()) {
            modeloTiempos.addRow(new Object[] {
                    detalle.prioridad() == null ? "" : detalle.prioridad().name(),
                    detalle.totalSolicitudes(),
                    detalle.solicitudesCitadas(),
                    detalle.solicitudesRealizadas(),
                    formatearDecimal(detalle.mediaDiasHastaCita()),
                    formatearDecimal(detalle.mediaDiasHastaRealizacion()),
                    detalle.maximoDiasEspera()
            });
        }

        modeloRecursos.setRowCount(0);
        for (DetalleUsoRecursoMedicoDto detalle : resultado.desgloseUsoRecursos()) {
            modeloRecursos.addRow(new Object[] {
                    detalle.modalidad() == null ? "" : detalle.modalidad().name().replace('_', ' '),
                    detalle.recursoSala(),
                    detalle.totalPruebasSolicitadas(),
                    detalle.totalPruebasRealizadas(),
                    detalle.minutosEstimadosUso(),
                    formatearDecimal(detalle.porcentajeUso()) + " %"
            });
        }

        mostrarMensajeExito(mensaje);
    }

    public void limpiarFiltros() {
        fechaDesde.setText("");
        fechaHasta.setText("");
        modalidad.setSelectedIndex(0);
        prioridad.setSelectedIndex(0);
    }

    public void limpiarResultados() {
        for (JLabel valor : valoresIndicadores.values()) {
            valor.setText("—");
        }
        modeloTiempos.setRowCount(0);
        modeloRecursos.setRowCount(0);
    }

    public void mostrarMensajeInformacion(String mensaje) {
        etiquetaEstado.setForeground(COLOR_INFO);
        etiquetaEstado.setText(textoEstado(mensaje));
    }

    public void mostrarMensajeExito(String mensaje) {
        etiquetaEstado.setForeground(COLOR_EXITO);
        etiquetaEstado.setText(textoEstado(mensaje));
    }

    public void mostrarMensajeError(String mensaje) {
        etiquetaEstado.setForeground(COLOR_ERROR);
        etiquetaEstado.setText(textoEstado(mensaje));
    }

    private void establecerValor(String identificador, String valor) {
        valoresIndicadores.get(identificador).setText(valor);
    }

    private static String formatearDecimal(double valor) {
        return String.format(LOCALE_ESPANOL, "%.2f", valor);
    }

    private static String textoEstado(String mensaje) {
        return mensaje == null || mensaje.isBlank() ? " " : mensaje;
    }
}
