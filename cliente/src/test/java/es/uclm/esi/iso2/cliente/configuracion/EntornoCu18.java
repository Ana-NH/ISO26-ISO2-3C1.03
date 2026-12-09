package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.contratos.EstadoModificacion.CAMBIO_APLICADO;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_CONSULTAR_CITAS;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_GESTIONAR_CITAS;
import static es.uclm.esi.iso2.contratos.Rol.ADMINISTRADOR;
import static es.uclm.esi.iso2.contratos.Rol.PACIENTE;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.swing.*;
import org.junit.jupiter.params.provider.Arguments;

import es.uclm.esi.iso2.cliente.controlador.ControladorRolesPermisos;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaRolesPermisos;
import es.uclm.esi.iso2.contratos.*;

final class EntornoCu18 implements AutoCloseable {
    static final String ID = "cuenta-1";
    static final String OTRO = "cuenta-2";
    static final PermisoFuncional C = CU01_CONSULTAR_CITAS;
    static final PermisoFuncional G = CU01_GESTIONAR_CITAS;
    final Contrato servicio = new Contrato();
    final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(new SesionUsuario(ADMINISTRADOR));
    final List<String> confirmaciones = new ArrayList<>();
    final VistaRolesPermisos vista;
    final ControladorRolesPermisos controlador;
    BooleanSupplier aceptar = () -> true;

    EntornoCu18() {
        vista = leerEdt(() -> new VistaRolesPermisos((titulo, texto) -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            confirmaciones.add(titulo + "\n" + texto);
            return aceptar.getAsBoolean();
        }));
        controlador = leerEdt(() -> new ControladorRolesPermisos(vista,
                () -> Optional.ofNullable(sesion.get()), usuario -> Optional.of(servicio)));
        edt(() -> {
            for (JTable tabla : componentes(vista, JTable.class, false)) {
                tabla.getModel().addTableModelListener(evento -> assertTrue(SwingUtilities.isEventDispatchThread()));
            }
        });
    }

    static Stream<Arguments> filas(String familia) throws IOException {
        Path matriz = Path.of("docs", "pruebas", "CU18-matrices-cliente", "PW-" + familia + ".csv");
        if (!Files.isRegularFile(matriz)) {
            matriz = Path.of("..").resolve(matriz);
        }
        try (var lineas = Files.lines(matriz)) {
            // Los factores son identificadores sin comas ni comillas. El último campo es el oráculo narrativo.
            return lineas.skip(1).map(linea -> {
                String[] campos = linea.substring(1, linea.length() - 1).split("\",\"", -1);
                return Arguments.of(Arrays.copyOf(campos, campos.length - 1, Object[].class));
            }).toList().stream();
        }
    }

    static UsuarioAutenticableDto usuario(String id, String etiqueta, Rol rol, boolean habilitado, long revision) {
        return new UsuarioAutenticableDto(id, etiqueta, rol, habilitado, revision);
    }

    static PermisoDto permiso(PermisoFuncional permiso, Rol rol, boolean esencial, boolean aplicado) {
        return new PermisoDto(permiso, Set.of(rol), esencial, aplicado);
    }

    static PermisosRolDto perfil(Rol rol, long revision, PermisoFuncional... permisos) {
        return new PermisosRolDto(rol, Set.of(permisos), rol != ADMINISTRADOR, revision);
    }

    void activar() { edt(controlador::activar); }
    void cargar() {
        activar();
        esperar(() -> tabla().getRowCount() == servicio.usuarios.size()
                && boton(vista, "Actualizar").isEnabled() && combo().getItemCount() == servicio.roles.size());
    }

    void pestanaPermisos() { edt(() -> componentes(vista, JTabbedPane.class, true).getFirst().setSelectedIndex(1)); }

    void seleccionarRol(Rol rol) {
        edt(() -> combo().setSelectedItem(rol));
    }

    void cargarPerfil(Rol rol) {
        pestanaPermisos();
        seleccionarRol(rol);
        esperar(() -> tabla().getRowCount() == servicio.catalogo.size()
                && boton(vista, "Actualizar").isEnabled()
                && (tabla().getRowCount() == 0 || !"—".equals(tabla().getValueAt(0, 1))));
    }

    void seleccionarUsuario(Rol destino) {
        edt(() -> {
            tabla().setRowSelectionInterval(0, 0);
            combo().setSelectedItem(destino);
        });
    }

    void seleccionarFila(int fila) { edt(() -> tabla().setRowSelectionInterval(fila, fila)); }
    JTable tabla() { return componentes(vista, JTable.class, true).getFirst(); }
    JComboBox<?> combo() { return componentes(vista, JComboBox.class, true).getFirst(); }
    void click(String nombre) { click(vista, nombre); }
    boolean habilitado(String nombre) { return leerEdt(() -> boton(vista, nombre).isEnabled()); }
    boolean mensaje(String texto) { return mensaje(vista, texto); }

    static boolean mensaje(Container raiz, String texto) {
        return componentes(raiz, JTextArea.class, true).stream().anyMatch(a -> a.getText().contains(texto));
    }

    static void click(Container raiz, String nombre) {
        edt(() -> {
            JButton boton = boton(raiz, nombre);
            assertNotNull(boton, nombre);
            boton.doClick(0);
        });
    }

    static JButton boton(Container raiz, String nombre) {
        return componentes(raiz, JButton.class, true).stream().filter(b -> nombre.equals(b.getText()))
                .findFirst().orElse(null);
    }

    static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo, boolean visibles) {
        var encontrados = new ArrayList<T>();
        buscar(raiz, tipo, visibles, encontrados);
        return encontrados;
    }

    private static <T extends Component> void buscar(Component componente, Class<T> tipo, boolean visibles,
            List<T> encontrados) {
        if (visibles && !componente.isVisible()) {
            return;
        }
        if (tipo.isInstance(componente)) {
            encontrados.add(tipo.cast(componente));
        }
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                buscar(hijo, tipo, visibles, encontrados);
            }
        }
    }

    static void edt(Runnable tarea) {
        leerEdt(() -> {
            tarea.run();
            return null;
        });
    }

    static <T> T leerEdt(Supplier<T> tarea) {
        var future = new FutureTask<>(tarea::get);
        try {
            if (SwingUtilities.isEventDispatchThread()) {
                future.run();
            } else {
                SwingUtilities.invokeAndWait(future);
            }
            return future.get();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        } catch (java.util.concurrent.ExecutionException | InvocationTargetException error) {
            throw new AssertionError(error.getCause());
        }
    }

    static void esperar(BooleanSupplier condicion) {
        var lista = new CountDownLatch(1);
        var fallo = new AtomicReference<Throwable>();
        var timer = new Timer(8, evento -> {
            try {
                if (condicion.getAsBoolean()) {
                    lista.countDown();
                }
            } catch (Throwable error) {
                fallo.set(error);
                lista.countDown();
            }
        });
        edt(timer::start);
        try {
            aguardar(lista);
            assertNull(fallo.get(), () -> String.valueOf(fallo.get()));
        } finally {
            edt(timer::stop);
        }
    }

    static void aguardar(CountDownLatch barrera) {
        try {
            assertTrue(barrera.await(7, TimeUnit.SECONDS), "No se alcanzó el estado esperado");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    static void drenarTrabajadores() {
        var entregado = new CountDownLatch(1);
        edt(() -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { return null; }
            @Override protected void done() { entregado.countDown(); }
        }.execute());
        aguardar(entregado);
        edt(() -> { });
    }

    @Override public void close() { edt(controlador::desactivar); }

    record Cambio(String id, Rol rol, PermisoFuncional permiso, long revision, boolean conceder) { }

    static final class Contrato implements GestionRolesPermisos {
        List<UsuarioAutenticableDto> usuarios = List.of(usuario(ID, "Cuenta de prueba", PACIENTE, true, 0));
        List<Rol> roles = List.of(Rol.values());
        List<PermisoDto> catalogo = List.of(permiso(C, PACIENTE, false, true), permiso(G, PACIENTE, false, true));
        volatile Supplier<List<UsuarioAutenticableDto>> leerUsuarios = () -> usuarios;
        volatile Supplier<List<Rol>> leerRoles = () -> roles;
        volatile Supplier<List<PermisoDto>> leerCatalogo = () -> catalogo;
        volatile Function<Rol, PermisosRolDto> leerPerfil = rol -> perfil(rol, 0, C);
        final List<Cambio> escrituras = new java.util.concurrent.CopyOnWriteArrayList<>();
        volatile Function<Cambio, ResultadoRolUsuarioDto> cambiar = orden -> new ResultadoRolUsuarioDto(
                CAMBIO_APLICADO, usuario(orden.id(), usuarios.getFirst().etiqueta(), orden.rol(), true,
                        orden.revision() + 1));
        volatile Function<Cambio, ResultadoPermisosRolDto> editar = orden -> new ResultadoPermisosRolDto(
                CAMBIO_APLICADO, orden.conceder() ? perfil(orden.rol(), orden.revision() + 1, orden.permiso())
                        : perfil(orden.rol(), orden.revision() + 1));

        @Override public List<UsuarioAutenticableDto> consultarUsuarios() { fueraEdt(); return leerUsuarios.get(); }
        @Override public List<Rol> consultarRoles() { fueraEdt(); return leerRoles.get(); }
        @Override public List<PermisoDto> consultarCatalogoPermisos() { fueraEdt(); return leerCatalogo.get(); }
        @Override public PermisosRolDto consultarPermisosRol(Rol rol) { fueraEdt(); return leerPerfil.apply(rol); }

        @Override public ResultadoRolUsuarioDto cambiarRolUsuario(String id, Rol rol, long revision) {
            fueraEdt();
            var orden = new Cambio(id, rol, null, revision, false);
            escrituras.add(orden);
            return cambiar.apply(orden);
        }

        @Override public ResultadoPermisosRolDto concederPermiso(Rol rol, PermisoFuncional permiso, long revision) {
            return editar(rol, permiso, revision, true);
        }

        @Override public ResultadoPermisosRolDto retirarPermiso(Rol rol, PermisoFuncional permiso, long revision) {
            return editar(rol, permiso, revision, false);
        }

        private ResultadoPermisosRolDto editar(Rol rol, PermisoFuncional permiso, long revision, boolean conceder) {
            fueraEdt();
            var orden = new Cambio(null, rol, permiso, revision, conceder);
            escrituras.add(orden);
            return editar.apply(orden);
        }

        private static void fueraEdt() { assertFalse(SwingUtilities.isEventDispatchThread(), "Contrato en EDT"); }
    }
}
