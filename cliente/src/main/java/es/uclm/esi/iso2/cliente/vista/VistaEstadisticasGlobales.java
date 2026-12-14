package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;

/**
 * Panel de estadísticas globales y reportes de uso del CU21.
 * Sus métodos de presentación se invocan en el EDT.
 */
public final class VistaEstadisticasGlobales extends JPanel {

    private static final Color COLOR_PRINCIPAL =
            new Color(31, 78, 95);

    private static final Color COLOR_ERROR =
            new Color(169, 50, 50);

    private final DefaultTableModel resumen =
            crearModelo("Indicador", "Valor");

    private final DefaultTableModel prioridades =
            crearModelo("Prioridad", "Solicitudes");

    private final DefaultTableModel tiposPrueba =
            crearModelo("Tipo de prueba", "Pruebas realizadas");

    private final JLabel resumenVacio =
            new JLabel("No hay datos registrados");

    private final JLabel prioridadesVacias =
            new JLabel("No hay solicitudes registradas");

    private final JLabel tiposVacios =
            new JLabel("No hay pruebas realizadas");

    private final JLabel estado = new JLabel(" ");

    private final JButton actualizar =
            new JButton("Actualizar");

    private final JButton volver =
            new JButton("Volver");

    private final JButton cerrarSesion =
            new JButton("Cerrar sesión");

    private Runnable accionActualizar = () -> { };
    private Runnable accionVolver = () -> { };
    private Runnable accionCerrarSesion = () -> { };

    public VistaEstadisticasGlobales() {

        super(new BorderLayout(0, 10));

        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(
                12, 16, 12, 16));

        var titulo = new JLabel("Estadísticas globales");

        titulo.setForeground(COLOR_PRINCIPAL);
        titulo.setFont(titulo.getFont()
                .deriveFont(Font.BOLD, 22f));

        var acciones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));

        acciones.setOpaque(false);

        actualizar.setBackground(COLOR_PRINCIPAL);
        actualizar.setForeground(Color.WHITE);

        actualizar.addActionListener(
                evento -> accionActualizar.run());

        volver.addActionListener(
                evento -> accionVolver.run());

        cerrarSesion.addActionListener(
                evento -> accionCerrarSesion.run());

        acciones.add(volver);
        acciones.add(cerrarSesion);
        acciones.add(actualizar);

        var cabecera = new JPanel(new BorderLayout(8, 0));

        cabecera.setOpaque(false);
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(acciones, BorderLayout.EAST);

        add(cabecera, BorderLayout.NORTH);

        var agrupaciones = new JPanel(
                new GridLayout(1, 2, 8, 0));

        agrupaciones.setOpaque(false);

        agrupaciones.add(seccion(
                "Solicitudes por prioridad",
                prioridades,
                prioridadesVacias,
                150, 100));

        agrupaciones.add(seccion(
                "Pruebas realizadas por tipo",
                tiposPrueba,
                tiposVacios,
                150, 130));

        var resultados = new JPanel(
                new BorderLayout(0, 8));

        resultados.setOpaque(false);

        resultados.add(seccion(
                "Resumen global",
                resumen,
                resumenVacio,
                300, 150), BorderLayout.CENTER);

        resultados.add(agrupaciones, BorderLayout.SOUTH);

        add(resultados, BorderLayout.CENTER);

        estado.getAccessibleContext().setAccessibleName(
                "Estado de las estadísticas globales");

        add(estado, BorderLayout.SOUTH);

        limpiar();
    }

    public void alActualizar(Runnable accion) {
        accionActualizar = Objects.requireNonNull(accion);
    }

    public void alVolver(Runnable accion) {
        accionVolver = Objects.requireNonNull(accion);
    }

    public void alCerrarSesion(Runnable accion) {
        accionCerrarSesion = Objects.requireNonNull(accion);
    }

    public void mostrarCarga() {
        mostrarSinResultado(
                "Consultando estadísticas globales…",
                COLOR_PRINCIPAL,
                false);
    }

    public void mostrarEstadisticas(
            EstadisticasGlobalesDto estadisticas) {

        Objects.requireNonNull(estadisticas);

        vaciarTablas();

        agregarIndicador(
                "Total de solicitudes",
                estadisticas.totalSolicitudes());

        agregarIndicador(
                "Solicitudes pendientes",
                estadisticas.solicitudesPendientes());

        agregarIndicador(
                "Solicitudes citadas",
                estadisticas.solicitudesCitadas());

        agregarIndicador(
                "Solicitudes realizadas",
                estadisticas.solicitudesRealizadas());

        agregarIndicador(
                "Total de citas",
                estadisticas.totalCitas());

        agregarIndicador(
                "Citas canceladas",
                estadisticas.citasCanceladas());

        agregarIndicador(
                "Total de pruebas realizadas",
                estadisticas.totalPruebasRealizadas());

        agregarIndicador(
                "Huecos disponibles",
                estadisticas.huecosDisponibles());

        agregarIndicador(
                "Huecos ocupados",
                estadisticas.huecosOcupados());

        agregarIndicador(
                "Huecos bloqueados",
                estadisticas.huecosBloqueados());

        agregarIndicador(
                "Porcentaje de ocupación",
                formatearPorcentaje(
                        estadisticas.porcentajeOcupacion()));

        agregarIndicador(
                "Tasa de cancelación",
                formatearPorcentaje(
                        estadisticas.tasaCancelacion()));

        agregarAgrupacion(
                prioridades,
                estadisticas.solicitudesPorPrioridad());

        agregarAgrupacion(
                tiposPrueba,
                estadisticas.pruebasPorTipo());

        resumenVacio.setVisible(
                estadisticas.totalSolicitudes() == 0
                && estadisticas.totalCitas() == 0
                && estadisticas.totalPruebasRealizadas() == 0
                && estadisticas.huecosDisponibles() == 0
                && estadisticas.huecosOcupados() == 0
                && estadisticas.huecosBloqueados() == 0);

        prioridadesVacias.setVisible(
                prioridades.getRowCount() == 0);

        tiposVacios.setVisible(
                tiposPrueba.getRowCount() == 0);

        mostrarEstado(" ", COLOR_PRINCIPAL, true);
    }

    public void mostrarError() {
        mostrarSinResultado(
                "No se han podido consultar las estadísticas globales",
                COLOR_ERROR,
                true);
    }

    public void mostrarAccesoDenegado() {
        mostrarSinResultado(
                "No tienes acceso a las estadísticas globales",
                COLOR_ERROR,
                false);
    }

    public void limpiar() {
        mostrarSinResultado(
                " ",
                COLOR_PRINCIPAL,
                false);
    }

    private void agregarIndicador(
            String indicador, Object valor) {

        resumen.addRow(new Object[] {
                indicador, valor
        });
    }

    private static void agregarAgrupacion(
            DefaultTableModel modelo,
            Map<String, Long> datos) {

        new TreeMap<>(datos).forEach(
                (clave, valor) -> modelo.addRow(
                        new Object[] { clave, valor }));
    }

    private static String formatearPorcentaje(
            double porcentaje) {

        return String.format(
                Locale.forLanguageTag("es-ES"),
                "%.2f %%",
                porcentaje);
    }

    private void vaciarTablas() {
        resumen.setRowCount(0);
        prioridades.setRowCount(0);
        tiposPrueba.setRowCount(0);
    }

    private void mostrarSinResultado(
            String mensaje,
            Color color,
            boolean permitirActualizar) {

        vaciarTablas();

        resumenVacio.setVisible(false);
        prioridadesVacias.setVisible(false);
        tiposVacios.setVisible(false);

        mostrarEstado(
                mensaje,
                color,
                permitirActualizar);
    }

    private void mostrarEstado(
            String mensaje,
            Color color,
            boolean permitirActualizar) {

        estado.setText(mensaje);
        estado.setForeground(color);
        actualizar.setEnabled(permitirActualizar);
    }

    private static DefaultTableModel crearModelo(
            String... columnas) {

        return new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(
                    int fila, int columna) {

                return false;
            }
        };
    }

    private static JPanel seccion(
            String nombre,
            DefaultTableModel modelo,
            JLabel aviso,
            int... anchos) {

        var tabla = new JTable(modelo);

        tabla.setPreferredScrollableViewportSize(
                  new Dimension(300, "Resumen global".equals(nombre) ? 210 : 80));

        tabla.setFillsViewportHeight(true);

        tabla.getTableHeader()
                .setReorderingAllowed(false);

        tabla.getAccessibleContext()
                .setAccessibleName(nombre);

        var textoPlano = new DefaultTableCellRenderer();

        textoPlano.putClientProperty(
                "html.disable", Boolean.TRUE);

        tabla.setDefaultRenderer(
                Object.class, textoPlano);

        for (int i = 0; i < anchos.length; i++) {

            tabla.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(anchos[i]);
        }

        var panel = new JPanel(new BorderLayout(0, 3));

        panel.setOpaque(false);

        panel.setBorder(
                BorderFactory.createTitledBorder(nombre));

        panel.add(
                new JScrollPane(tabla),
                BorderLayout.CENTER);

        panel.add(aviso, BorderLayout.SOUTH);

        return panel;
    }
}