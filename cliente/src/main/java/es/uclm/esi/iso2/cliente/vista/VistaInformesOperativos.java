package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import es.uclm.esi.iso2.cliente.modelo.ModeloTablaCancelaciones;
import es.uclm.esi.iso2.cliente.modelo.ModeloTablaDisponibilidadEspera;
import es.uclm.esi.iso2.cliente.modelo.ModeloTablaOcupacionAgendas;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;

/** Panel de informes operativos. Sus métodos de presentación se invocan en el EDT. */
public final class VistaInformesOperativos extends JPanel {
    private static final Color COLOR_PRINCIPAL = new Color(31, 78, 95);
    private static final Color COLOR_ERROR = new Color(169, 50, 50);

    private final ModeloTablaOcupacionAgendas ocupacion = new ModeloTablaOcupacionAgendas();
    private final ModeloTablaDisponibilidadEspera espera = new ModeloTablaDisponibilidadEspera();
    private final ModeloTablaCancelaciones cancelaciones = new ModeloTablaCancelaciones();
    private final JLabel ocupacionVacia = new JLabel("No hay datos de ocupación");
    private final JLabel esperaVacia = new JLabel("No hay datos de disponibilidad de fechas");
    private final JLabel cancelacionesVacias = new JLabel("No hay cancelaciones registradas");
    private final JLabel estado = new JLabel(" ");
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton volver = new JButton("Volver");
    private final JButton cerrarSesion = new JButton("Cerrar sesión");
    private Runnable accionActualizar = () -> { };
    private Runnable accionVolver = () -> { };
    private Runnable accionCerrarSesion = () -> { };

    public VistaInformesOperativos() {
        super(new BorderLayout(0, 10));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        var titulo = new JLabel("Informes operativos");
        titulo.setForeground(COLOR_PRINCIPAL);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        var acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        actualizar.setBackground(COLOR_PRINCIPAL);
        actualizar.setForeground(Color.WHITE);
        actualizar.addActionListener(evento -> accionActualizar.run());
        volver.addActionListener(evento -> accionVolver.run());
        cerrarSesion.addActionListener(evento -> accionCerrarSesion.run());
        acciones.add(volver);
        acciones.add(cerrarSesion);
        acciones.add(actualizar);
        var cabecera = new JPanel(new BorderLayout(8, 0));
        cabecera.setOpaque(false);
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(acciones, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        var resultados = new JPanel(new GridLayout(3, 1, 0, 8));
        resultados.setOpaque(false);
        resultados.add(seccion("Ocupación de agendas", ocupacion, ocupacionVacia, 130, 130, 130, 140));
        resultados.add(seccion("Disponibilidad de fechas para medir esperas", espera, esperaVacia,
                105, 85, 145, 145, 155));
        resultados.add(seccion("Cancelaciones", cancelaciones, cancelacionesVacias, 280, 150));
        add(resultados, BorderLayout.CENTER);

        estado.getAccessibleContext().setAccessibleName("Estado de los informes operativos");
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
        mostrarSinResultado("Consultando informes operativos…", COLOR_PRINCIPAL, false);
    }

    public void mostrarInforme(InformeOperativoDto informe) {
        ocupacion.reemplazar(informe.ocupacion().porMedico());
        espera.reemplazar(informe.tiemposEspera().porPrioridad());
        cancelaciones.reemplazar(informe.cancelaciones().porTipoPrueba());
        ocupacionVacia.setVisible(ocupacion.getRowCount() == 0);
        esperaVacia.setVisible(espera.getRowCount() == 0);
        cancelacionesVacias.setVisible(cancelaciones.getRowCount() == 0);
        mostrarEstado(" ", COLOR_PRINCIPAL, true);
    }

    public void mostrarError() {
        mostrarSinResultado("No se han podido consultar los informes operativos", COLOR_ERROR, true);
    }

    public void mostrarAccesoDenegado() {
        mostrarSinResultado("No tienes acceso a los informes operativos", COLOR_ERROR, false);
    }

    public void limpiar() {
        mostrarSinResultado(" ", COLOR_PRINCIPAL, false);
    }

    private void mostrarSinResultado(String mensaje, Color color, boolean permitirActualizar) {
        ocupacion.reemplazar(List.of());
        espera.reemplazar(List.of());
        cancelaciones.reemplazar(List.of());
        ocupacionVacia.setVisible(false);
        esperaVacia.setVisible(false);
        cancelacionesVacias.setVisible(false);
        mostrarEstado(mensaje, color, permitirActualizar);
    }

    private void mostrarEstado(String mensaje, Color color, boolean permitirActualizar) {
        estado.setText(mensaje);
        estado.setForeground(color);
        actualizar.setEnabled(permitirActualizar);
    }

    private static JPanel seccion(String nombre, AbstractTableModel modelo, JLabel aviso, int... anchos) {
        var tabla = new JTable(modelo);
        tabla.setPreferredScrollableViewportSize(new Dimension(485, 54));
        tabla.setFillsViewportHeight(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getAccessibleContext().setAccessibleName(nombre);
        var textoPlano = new DefaultTableCellRenderer();
        textoPlano.putClientProperty("html.disable", Boolean.TRUE);
        tabla.setDefaultRenderer(String.class, textoPlano);
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        var panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder(nombre));
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(aviso, BorderLayout.SOUTH);
        return panel;
    }
}
