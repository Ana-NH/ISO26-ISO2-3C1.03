package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import es.uclm.esi.iso2.cliente.modelo.EstadoRolesPermisos;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.UsuarioAutenticableDto;

/** Presentación y captura de acciones de CU18. */
public final class VistaRolesPermisos extends JPanel {
    private final JTabbedPane pestanas = new JTabbedPane();
    private final JTable usuarios = tabla("Etiqueta pública", "Identificador de cuenta", "Rol actual", "Estado");
    private final JTable permisos = tabla("Permiso", "Asignación", "Aplicación", "Compatibilidad", "Esencial");
    private final JComboBox<Rol> destino = selector("Rol de destino");
    private final JComboBox<Rol> rol = selector("Rol");
    private final JButton cambiar = new JButton("Cambiar rol");
    private final JButton conceder = new JButton("Conceder permiso");
    private final JButton retirar = new JButton("Retirar permiso");
    private final JButton actualizarUsuarios = new JButton("Actualizar");
    private final JButton actualizarPermisos = new JButton("Actualizar");
    private final JTextArea estadoUsuarios = mensaje();
    private final JTextArea estadoPermisos = mensaje();
    private final JTextArea aviso = mensaje();
    private List<Rol> rolesMostrados = List.of();
    private List<Object[]> filasUsuarios = List.of();
    private List<Object[]> filasPermisos = List.of();
    private List<String> ids = List.of();
    private List<PermisoFuncional> clavesPermisos = List.of();
    private boolean presentando;
    private final BiPredicate<String, String> confirmador;

    public VistaRolesPermisos() {
        this(null);
    }

    /** Permite proporcionar la decisión de confirmación en una composición alternativa. */
    public VistaRolesPermisos(BiPredicate<String, String> confirmador) {
        super(new BorderLayout(0, 8));
        this.confirmador = Objects.requireNonNullElse(confirmador, this::abrirConfirmacion);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        add(new JLabel("Gestionar roles y permisos"), BorderLayout.NORTH);
        pestanas.addTab("Usuarios y roles", panel(usuarios, estadoUsuarios,
                etiqueta("Rol de destino", destino), destino, cambiar, actualizarUsuarios));
        pestanas.addTab("Permisos por rol", panel(permisos, estadoPermisos,
                etiqueta("Rol", rol), rol, conceder, retirar, actualizarPermisos));
        add(pestanas, BorderLayout.CENTER);
        add(aviso, BorderLayout.SOUTH);
        usuarios.getColumnModel().getColumn(0).setPreferredWidth(190);
        usuarios.getColumnModel().getColumn(1).setPreferredWidth(275);
        usuarios.getColumnModel().getColumn(2).setPreferredWidth(110);
        usuarios.getColumnModel().getColumn(3).setPreferredWidth(100);
        permisos.getColumnModel().getColumn(0).setPreferredWidth(220);
        ajustarEncabezados(usuarios);
        ajustarEncabezados(permisos);
    }

    private static void ajustarEncabezados(JTable tabla) {
        var cabecera = tabla.getTableHeader();
        for (int i = 0; i < tabla.getColumnCount(); i++) {
            var columna = tabla.getColumnModel().getColumn(i);
            var rotulo = cabecera.getDefaultRenderer().getTableCellRendererComponent(
                    tabla, columna.getHeaderValue(), false, false, -1, i);
            int ancho = rotulo.getPreferredSize().width + 8;
            columna.setMinWidth(ancho);
            columna.setPreferredWidth(Math.max(ancho, columna.getPreferredWidth()));
        }
    }

    private static JLabel etiqueta(String texto, Component control) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(control);
        return etiqueta;
    }

    private static JTextArea mensaje() {
        var mensaje = new JTextArea();
        mensaje.setEditable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        mensaje.setOpaque(false);
        mensaje.setFocusable(false);
        return mensaje;
    }

    private static JPanel panel(JTable tabla, JTextArea estado, Component... controles) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (Component control : controles) {
            if (control instanceof JButton) {
                acciones.add(control);
            } else {
                selector.add(control);
            }
        }
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(estado, BorderLayout.SOUTH);
        panel.add(selector, BorderLayout.NORTH);
        var desplazamiento = new JScrollPane(tabla);
        desplazamiento.setColumnHeaderView(tabla.getTableHeader());
        panel.add(desplazamiento, BorderLayout.CENTER);
        panel.add(pie, BorderLayout.SOUTH);
        return panel;
    }

    private static JTable tabla(String... columnas) {
        var tabla = new JTable(new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        }) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                if (getParent() == null) {
                    return false;
                }
                int anchoPreferido = 0;
                for (int i = 0; i < getColumnCount(); i++) {
                    anchoPreferido += getColumnModel().getColumn(i).getPreferredWidth();
                }
                return getParent().getWidth() >= anchoPreferido;
            }
        };
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                putClientProperty("html.disable", Boolean.TRUE);
                super.setValue(valor);
                setToolTipText(valor == null ? null : "Valor: " + valor);
            }
        });
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        return tabla;
    }

    private static JComboBox<Rol> selector(String nombre) {
        var selector = new JComboBox<Rol>();
        selector.getAccessibleContext().setAccessibleName(nombre);
        var renderer = new DefaultListCellRenderer();
        selector.setRenderer((lista, valor, indice, seleccionado, foco) ->
                renderer.getListCellRendererComponent(
                        lista, nombreRol(valor), indice, seleccionado, foco));
        return selector;
    }

    public void alSeleccionarUsuario(Runnable accion) {
        usuarios.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting() && !presentando) {
                accion.run();
            }
        });
    }

    public void alSeleccionarPermiso(Runnable accion) {
        permisos.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting() && !presentando) {
                accion.run();
            }
        });
    }

    public void alSeleccionarDestino(Runnable accion) {
        destino.addActionListener(evento -> ejecutarEvento(accion));
    }

    public void alSeleccionarRol(Runnable accion) {
        rol.addActionListener(evento -> ejecutarEvento(accion));
    }

    public void alAbrirPestana(Runnable accion) {
        pestanas.addChangeListener(evento -> ejecutarEvento(accion));
    }

    private void ejecutarEvento(Runnable accion) {
        if (!presentando) {
            accion.run();
        }
    }

    public void alCambiarRol(ActionListener accion) { cambiar.addActionListener(accion); }
    public void alConceder(ActionListener accion) { conceder.addActionListener(accion); }
    public void alRetirar(ActionListener accion) { retirar.addActionListener(accion); }
    public void alActualizarUsuarios(ActionListener accion) { actualizarUsuarios.addActionListener(accion); }
    public void alActualizarPermisos(ActionListener accion) { actualizarPermisos.addActionListener(accion); }
    public Rol rolDestino() { return (Rol) destino.getSelectedItem(); }
    public Rol rolSeleccionado() { return (Rol) rol.getSelectedItem(); }
    public boolean muestraPermisos() { return pestanas.getSelectedIndex() == 1; }
    public String usuarioSeleccionado() { return seleccionado(usuarios, ids); }
    public PermisoFuncional permisoSeleccionado() { return seleccionado(permisos, clavesPermisos); }

    private static <T> T seleccionado(JTable tabla, List<T> claves) {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : claves.get(tabla.convertRowIndexToModel(fila));
    }

    public void mostrar(EstadoRolesPermisos estado) {
        presentando = true;
        try {
            if (!rolesMostrados.equals(estado.roles())) {
                rolesMostrados = estado.roles();
                Rol[] valores = rolesMostrados.toArray(Rol[]::new);
                destino.setModel(new DefaultComboBoxModel<>(valores));
                rol.setModel(new DefaultComboBoxModel<>(valores));
            }
            destino.setSelectedItem(estado.destino());
            rol.setSelectedItem(estado.rol());
            mostrarUsuarios(estado);
            mostrarPermisos(estado);
        } finally {
            presentando = false;
        }
    }

    private void mostrarUsuarios(EstadoRolesPermisos estado) {
        var filas = new ArrayList<Object[]>();
        for (var usuario : estado.usuarios()) {
            filas.add(new Object[] { usuario.etiqueta(), estado.identificadorVisible(usuario), nombreRol(usuario.rol()),
                    usuario.habilitado() ? "Habilitada" : "Deshabilitada" });
        }
        filasUsuarios = actualizarTabla(usuarios, filasUsuarios, filas);
        ids = estado.usuarios().stream().map(UsuarioAutenticableDto::idUsuario).toList();
        seleccionar(usuarios, ids.indexOf(estado.usuario() == null ? "" : estado.usuario().idUsuario()));
    }

    private void mostrarPermisos(EstadoRolesPermisos estado) {
        var filas = new ArrayList<Object[]>();
        var claves = new ArrayList<PermisoFuncional>();
        for (var permiso : estado.catalogo()) {
            var perfil = estado.perfil();
            String asignacion = perfil == null ? "—"
                    : perfil.permisos().contains(permiso.permiso()) ? "Concedido" : "Sin conceder";
            String compatibilidad = estado.rol() == null ? "—"
                    : permiso.rolesElegibles().contains(estado.rol()) ? "Compatible" : "Incompatible";
            filas.add(new Object[] { nombrePermiso(permiso.permiso()), asignacion,
                    permiso.aplicado() ? "Aplicado" : "Pendiente", compatibilidad, permiso.esencial() ? "Sí" : "No" });
            claves.add(permiso.permiso());
        }
        filasPermisos = actualizarTabla(permisos, filasPermisos, filas);
        clavesPermisos = claves;
        seleccionar(permisos, estado.permiso() == null ? -1 : claves.indexOf(estado.permiso().permiso()));
    }

    private static List<Object[]> actualizarTabla(JTable tabla, List<Object[]> anteriores, List<Object[]> filas) {
        if (!Arrays.deepEquals(anteriores.toArray(), filas.toArray())) {
            var modelo = (DefaultTableModel) tabla.getModel();
            modelo.setRowCount(0);
            filas.forEach(modelo::addRow);
        }
        return filas;
    }

    private static void seleccionar(JTable tabla, int fila) {
        int visible = fila < 0 ? -1 : tabla.convertRowIndexToView(fila);
        if (visible < 0) {
            tabla.clearSelection();
        } else if (tabla.getSelectedRow() != visible) {
            tabla.setRowSelectionInterval(visible, visible);
        }
    }

    public void actualizarControles(boolean consultarUsuarios, boolean consultarPermisos, boolean seleccionarRol,
            boolean seleccionarUsuario, boolean cambiarRol, boolean concederPermiso, boolean retirarPermiso) {
        actualizarUsuarios.setEnabled(consultarUsuarios);
        actualizarPermisos.setEnabled(consultarPermisos);
        rol.setEnabled(seleccionarRol);
        permisos.setEnabled(seleccionarRol);
        usuarios.setEnabled(seleccionarUsuario);
        destino.setEnabled(seleccionarUsuario);
        cambiar.setEnabled(cambiarRol);
        conceder.setEnabled(concederPermiso);
        retirar.setEnabled(retirarPermiso);
    }

    public void mostrarMensajes(String usuarios, String permisos, String resultado) {
        estadoUsuarios.setText(usuarios);
        estadoPermisos.setText(permisos);
        aviso.setText(resultado);
    }

    public boolean confirmar(String titulo, String contenido) {
        return confirmador.test(titulo, contenido);
    }

    private boolean abrirConfirmacion(String titulo, String contenido) {
        var mensaje = new JTextArea(contenido, 0, 44);
        mensaje.setEditable(false);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        mensaje.setOpaque(false);
        return JOptionPane.showConfirmDialog(this, mensaje, titulo,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static String nombreRol(Rol rol) {
        if (rol == null) {
            return "—";
        }
        return switch (rol) {
            case PACIENTE -> "Paciente";
            case MEDICO -> "Médico";
            case ADMINISTRATIVO -> "Administrativo";
            case ADMINISTRADOR -> "Administrador";
        };
    }

    public static String nombrePermiso(PermisoFuncional permiso) {
        return switch (permiso) {
            case CU01_CONSULTAR_CITAS -> "Consultar citas";
            case CU01_GESTIONAR_CITAS -> "Gestionar citas";
            case CU02_GESTIONAR_NOTIFICACIONES -> "Gestionar notificaciones";
            case CU03_CONSULTAR_HISTORIAL -> "Consultar historial";
            case CU04_GESTIONAR_INCIDENCIAS_ENCUESTAS -> "Gestionar incidencias y encuestas";
            case CU05_CONSULTAR_SEGUIMIENTOS -> "Consultar seguimientos";
            case CU06_SOLICITAR_PRUEBAS -> "Solicitar pruebas";
            case CU07_PRESCRIBIR_SEGUIMIENTO -> "Prescribir seguimiento";
            case CU08_CONSULTAR_SOLICITUDES_AGENDAS -> "Consultar solicitudes y agendas";
            case CU09_CONSULTAR_INFORMES_IMAGENES -> "Consultar informes e imágenes";
            case CU09_CREAR_INFORMES_IMAGENES -> "Crear informes de imágenes";
            case CU10_REGISTRAR_REALIZACION -> "Registrar realización de pruebas";
            case CU12_CONSULTAR_PACIENTES -> "Consultar pacientes";
            case CU12_GESTIONAR_PACIENTES -> "Gestionar pacientes";
            case CU13_CONSULTAR_CITACION -> "Consultar citación";
            case CU13_GESTIONAR_CITACION -> "Gestionar citación";
            case CU14_CONSULTAR_AGENDAS -> "Consultar agendas";
            case CU14_GESTIONAR_AGENDAS -> "Gestionar agendas";
            case CU15_CONSULTAR_LISTA_ESPERA -> "Consultar lista de espera";
            case CU15_GESTIONAR_LISTA_ESPERA -> "Gestionar lista de espera";
            case CU17_CONSULTAR_PARAMETROS -> "Consultar parámetros";
            case CU17_GESTIONAR_PARAMETROS -> "Gestionar parámetros";
            case CU18_CONSULTAR -> "Consultar roles y permisos";
            case CU18_GESTIONAR -> "Gestionar roles y permisos";
            case CU20_CONSULTAR_INTEGRACIONES -> "Consultar integraciones";
            case CU20_GESTIONAR_INTEGRACIONES -> "Gestionar integraciones";
            case CU19_AUDITAR_ACCESOS -> "Auditar actividades y accesos";
            case CU16_GENERAR_INFORMES -> "Generar informes operativos";
            case CU21_GENERAR_ESTADISTICAS_GLOBALES -> "Generar estadísticas globales y reportes de uso";
        };
    }
}
