package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.integracion.cu18.DemoGestionRolesPermisosCu18.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaRolesPermisos;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;

class Cu18RolesPermisosSwingIntegracionTest {
    private static final String MENU = "Gestionar roles y permisos";
    private static final String ACTUALIZAR = "Actualizar";
    private static final String CAMBIAR = "Cambiar rol";
    private static final String CONCEDER = "Conceder permiso";
    private static final String RETIRAR = "Retirar permiso";
    private static final PermisoFuncional C = CU01_CONSULTAR_CITAS;
    private static final PermisoFuncional G = CU01_GESTIONAR_CITAS;

    @Test
    @DisplayName("CON-01")
    void catalogoYPerfilesReales() throws Exception {
        try (var m = new Montaje()) {
            List<PermisoDto> catalogo = m.observador.consultarCatalogoPermisos();
            assertEquals(26, catalogo.size());
            assertEquals(Set.of(C, G, CU18_CONSULTAR, CU18_GESTIONAR), catalogo.stream()
                    .filter(PermisoDto::aplicado).map(PermisoDto::permiso)
                    .collect(java.util.stream.Collectors.toSet()));
            for (Rol rol : Rol.values()) {
                var perfil = m.observador.consultarPermisosRol(rol);
                m.permisos(rol);
                edt(() -> {
                    assertEquals(4, m.combo().getItemCount());
                    assertEquals(26, m.tabla().getRowCount());
                    for (int i = 0; i < catalogo.size(); i++) {
                        PermisoDto permiso = catalogo.get(i);
                        assertEquals(VistaRolesPermisos.nombrePermiso(permiso.permiso()), m.tabla().getValueAt(i, 0));
                        assertEquals(perfil.permisos().contains(permiso.permiso()) ? "Concedido" : "Sin conceder",
                                m.tabla().getValueAt(i, 1));
                        assertEquals(permiso.aplicado() ? "Aplicado" : "Pendiente", m.tabla().getValueAt(i, 2));
                        assertEquals(permiso.rolesElegibles().contains(rol) ? "Compatible" : "Incompatible",
                                m.tabla().getValueAt(i, 3));
                        assertEquals(permiso.esencial() ? "Sí" : "No", m.tabla().getValueAt(i, 4));
                    }
                });
            }
        }
    }

    @Test
    @DisplayName("ROL-01")
    void cambiarSoloElHomonimoElegido() throws Exception {
        try (var m = new Montaje()) {
            var uno = m.servidor.citasPaciente(m.abrir("p01").referencia());
            var dos = m.servidor.citasPaciente(m.abrir("p02").referencia());
            edt(() -> m.tabla().getRowSorter().toggleSortOrder(1));
            m.usuario(id(12), MEDICO);
            m.click(CAMBIAR);
            m.esperarMensaje("Rol actualizado");
            assertEquals(MEDICO, m.usuario(12).rol());
            assertEquals(1, m.usuario(12).revision());
            assertEquals(0, m.usuario(11).revision());
            assertEquals(PACIENTE, m.usuario(11).rol());
            edt(() -> assertTrue(m.confirmaciones.getFirst().contains(id(12))
                    && !m.confirmaciones.getFirst().contains(id(11))));
            assertEquals(CodigoErrorAccesoCitas.SESION_INVALIDA,
                    assertThrows(ErrorAccesoCitas.class, dos::consultarCitas).codigo());
            assertEquals(List.of("C01", "C03"), idsCitas(uno));
            assertEquals(MEDICO, m.abrir("p02").rol());
        }
    }

    @Test
    @DisplayName("ROL-02")
    void autoproteccionYVinculoDeDestino() throws Exception {
        try (var m = new Montaje()) {
            m.usuario("Administradora principal", MEDICO);
            m.click(CAMBIAR);
            m.esperarMensaje("no permite");
            assertEquals(ADMINISTRADOR, m.usuario(1).rol());
            m.usuario("Paciente sin vínculo profesional", MEDICO);
            m.click(CAMBIAR);
            esperar(() -> m.confirmaciones.size() == 2 && m.mensaje("no permite") && boton(m.raiz, ACTUALIZAR).isEnabled());
            assertEquals(PACIENTE, m.usuario(13).rol());
            m.usuario("Cuenta deshabilitada", MEDICO);
            edt(() -> assertFalse(boton(m.raiz, CAMBIAR).isEnabled()));
            assertEquals(0, m.usuario(1).revision());
            assertEquals(0, m.usuario(13).revision());
            assertEquals(0, m.usuario(14).revision());
        }
    }

    @Test
    @DisplayName("ROL-03")
    void ultimoAdministradorEnLaRutaPublica() throws Exception {
        // La ruta pública rechaza primero el cambio propio. La guarda del repositorio
        // se aísla en CambiosRolCu18Test, variante R-18 1, de la suite del servidor.
        try (var m = new Montaje(false)) {
            m.usuario("Administradora principal", MEDICO);
            m.click(CAMBIAR);
            m.esperarMensaje("no permite");
            assertEquals(ADMINISTRADOR, m.usuario(1).rol());
            assertEquals(0, m.usuario(1).revision());
            assertEquals(1L, m.observador.consultarUsuarios().stream()
                    .filter(u -> u.rol() == ADMINISTRADOR && u.habilitado()).count());
        }
    }

    @Test
    @DisplayName("ROL-04")
    void noRevocarPorSegundaVezTrasCambioExterno() throws Exception {
        try (var m = new Montaje()) {
            m.usuario(id(12), ADMINISTRADOR);
            assertEquals(CAMBIO_APLICADO, m.observador.cambiarRolUsuario(id(12), ADMINISTRADOR, 0).estado());
            var posterior = m.servidor.rolesPermisos(m.abrir("p02").referencia());
            m.click(CAMBIAR);
            m.esperarMensaje("No se han revocado sesiones");
            assertEquals(1, m.usuario(12).revision());
            assertFalse(posterior.consultarUsuarios().isEmpty());
        }
    }

    @Test
    @DisplayName("PER-01")
    void losPendientesYElPerfilFijoNoSeEditan() throws Exception {
        try (var m = new Montaje()) {
            var catalogo = m.observador.consultarCatalogoPermisos();
            assertEquals(22, catalogo.stream().filter(p -> !p.aplicado()).count());
            for (Rol rol : Rol.values()) {
                m.permisos(rol);
                for (int i = 0; i < catalogo.size(); i++) {
                    if (!catalogo.get(i).aplicado() || rol == ADMINISTRADOR) {
                        int fila = i;
                        edt(() -> {
                            m.tabla().setRowSelectionInterval(fila, fila);
                            assertFalse(boton(m.raiz, CONCEDER).isEnabled());
                            assertFalse(boton(m.raiz, RETIRAR).isEnabled());
                        });
                    }
                }
            }
            assertTrue(m.confirmaciones.isEmpty());
            assertEquals(2L, catalogo.stream().filter(PermisoDto::esencial).count());
        }
    }

    @Test
    @DisplayName("PER-02")
    void retirarYRestituirGestionDeCitasPropias() throws Exception {
        try (var m = new Montaje()) {
            var anterior = m.servidor.citasPaciente(m.abrir("p01").referencia());
            m.permisos(PACIENTE);
            m.permiso(G);
            m.click(RETIRAR);
            m.esperarAsignacion(G, "Sin conceder");
            assertEquals(1, m.perfilPaciente().revision());
            assertEquals(CodigoErrorAccesoCitas.SESION_INVALIDA,
                    assertThrows(ErrorAccesoCitas.class, anterior::consultarCitas).codigo());
            var lectura = m.servidor.citasPaciente(m.abrir("p01").referencia());
            assertEquals(List.of("C01", "C03"), idsCitas(lectura));
            assertEquals(CodigoErrorAccesoCitas.ACCESO_DENEGADO,
                    assertThrows(ErrorAccesoCitas.class, () -> lectura.confirmarCita("C01")).codigo());
            m.click(CONCEDER);
            m.esperarAsignacion(G, "Concedido");
            assertEquals(2, m.perfilPaciente().revision());
            var recuperada = m.servidor.citasPaciente(m.abrir("p01").referencia());
            assertFalse(recuperada.confirmarCita("C02"));
            assertTrue(recuperada.confirmarCita("C01"));
        }
    }

    @Test
    @DisplayName("PER-03")
    void concesionQueYaFueAplicada() throws Exception {
        try (var m = new Montaje()) {
            m.observador.retirarPermiso(PACIENTE, C, 0);
            m.permisos(PACIENTE);
            m.permiso(C);
            assertEquals(CAMBIO_APLICADO, m.observador.concederPermiso(PACIENTE, C, 1).estado());
            var posterior = m.servidor.citasPaciente(m.abrir("p01").referencia());
            m.click(CONCEDER);
            m.esperarMensaje("No se han revocado sesiones");
            assertEquals(2, m.perfilPaciente().revision());
            assertEquals(List.of("C01", "C03"), idsCitas(posterior));
        }
    }

    @Test
    @DisplayName("PER-04")
    void conflictoObligaADecidirDeNuevo() throws Exception {
        try (var m = new Montaje()) {
            m.permisos(PACIENTE);
            m.permiso(C);
            m.observador.retirarPermiso(PACIENTE, G, 0);
            m.click(RETIRAR);
            m.esperarMensaje("Los datos han cambiado");
            m.esperarAsignacion(G, "Sin conceder");
            assertEquals(1, m.perfilPaciente().revision());
            assertTrue(m.perfilPaciente().permisos().contains(C));
            edt(() -> assertEquals(-1, m.tabla().getSelectedRow()));
            m.permiso(C);
            m.click(RETIRAR);
            m.esperarAsignacion(C, "Sin conceder");
            assertEquals(2, m.perfilPaciente().revision());
            edt(() -> assertEquals(2, m.confirmaciones.size()));
        }
    }

    @Test
    @DisplayName("NAV-01")
    void navegacionYLoginReales() throws Exception {
        try (var m = new Montaje()) {
            var anterior = m.servidor.rolesPermisos(m.referenciaSwing.get());
            m.click("Volver al área de administrador");
            esperar(() -> boton(m.raiz, MENU) != null);
            m.click("Cerrar sesión");
            esperar(() -> boton(m.raiz, "Iniciar sesión") != null);
            assertEquals(ACCESO_DENEGADO,
                    assertThrows(ErrorRolesPermisos.class, anterior::consultarUsuarios).codigo());
            for (String login : List.of("p01", "m01", "t01")) {
                m.login(login);
                edt(() -> assertNull(boton(m.raiz, MENU)));
                m.click("Cerrar sesión");
                esperar(() -> boton(m.raiz, "Iniciar sesión") != null);
            }
            m.login("a01");
            m.entrar();
            edt(() -> assertEquals(-1, m.tabla().getSelectedRow()));
        }
    }

    @Test
    @DisplayName("INT-01")
    void accesoRevocadoYOtroRolNoAutorizado() throws Exception {
        try (var m = new Montaje()) {
            var paciente = m.servidor.rolesPermisos(m.abrir("p01").referencia());
            var antes = m.observador.consultarUsuarios();
            assertEquals(ACCESO_DENEGADO, assertThrows(ErrorRolesPermisos.class, paciente::consultarUsuarios).codigo());
            assertEquals(ACCESO_DENEGADO, assertThrows(ErrorRolesPermisos.class,
                    () -> paciente.cambiarRolUsuario(id(12), MEDICO, 0)).codigo());
            m.servidor.sesiones().cerrarSesion(m.referenciaSwing.get());
            m.click(ACTUALIZAR);
            m.esperarMensaje("No se puede acceder");
            edt(() -> {
                assertEquals(0, m.tabla().getRowCount());
                assertNotNull(boton(m.raiz, "Cerrar sesión"));
                assertFalse(boton(m.raiz, CAMBIAR).isEnabled());
            });
            assertEquals(antes, m.observador.consultarUsuarios());
            m.click("Cerrar sesión");
            m.login("a01");
            m.entrar();
            try (var lectura = new LecturaRetenida()) {
                m.retenerLectura.set(lectura);
                m.click(ACTUALIZAR);
                assertTrue(lectura.tomada.await(7, TimeUnit.SECONDS));
                m.observador.cambiarRolUsuario(id(12), MEDICO, 0);
                m.click("Cerrar sesión");
                m.login("a02");
                m.entrar();
                m.usuario(id(12), PACIENTE);
                edt(() -> assertEquals("Médico", m.tabla().getValueAt(m.tabla().getSelectedRow(), 2)));
                lectura.close();
                assertTrue(lectura.entregada.await(7, TimeUnit.SECONDS));
                var centinela = new CountDownLatch(1);
                edt(() -> new SwingWorker<Void, Void>() {
                    @Override protected Void doInBackground() { return null; }
                    @Override protected void done() { centinela.countDown(); }
                }.execute());
                assertTrue(centinela.await(7, TimeUnit.SECONDS));
                edt(() -> assertEquals("Médico", m.tabla().getValueAt(m.tabla().getSelectedRow(), 2)));
            }
        }
    }

    @Test
    @DisplayName("INT-02")
    void revocarPorRolYConservarTitularidad() throws Exception {
        try (var m = new Montaje()) {
            var anteriores = List.of(m.servidor.citasPaciente(m.abrir("p01").referencia()),
                    m.servidor.citasPaciente(m.abrir("p02").referencia()));
            m.permisos(PACIENTE);
            m.permiso(C);
            m.click(RETIRAR);
            m.esperarAsignacion(C, "Sin conceder");
            anteriores.forEach(citas -> denegarCitas(citas, CodigoErrorAccesoCitas.SESION_INVALIDA));
            var nueva = m.servidor.citasPaciente(m.abrir("p01").referencia());
            denegarCitas(nueva, CodigoErrorAccesoCitas.ACCESO_DENEGADO);
            assertFalse(m.observador.consultarUsuarios().isEmpty());
            m.click(CONCEDER);
            m.esperarAsignacion(C, "Concedido");
            var recuperada = m.servidor.citasPaciente(m.abrir("p01").referencia());
            assertEquals(List.of("C01", "C03"), idsCitas(recuperada));
            assertFalse(recuperada.cancelarCita("C02"));
        }
    }

    @Test
    @DisplayName("INT-03")
    void lecturaIndependienteDistingueResultadosYRevisiones() throws Exception {
        try (var m = new Montaje()) {
            m.permisos(PACIENTE);
            m.permiso(G);
            m.click(RETIRAR);
            m.esperarAsignacion(G, "Sin conceder");
            var aplicado = m.perfilPaciente();
            assertEquals(1, aplicado.revision());
            var nueva = m.servidor.citasPaciente(m.abrir("p01").referencia());
            assertEquals(SIN_CAMBIO, m.observador.retirarPermiso(PACIENTE, G, aplicado.revision()).estado());
            assertEquals(CONFLICTO, assertThrows(ErrorRolesPermisos.class,
                    () -> m.observador.retirarPermiso(PACIENTE, C, 0)).codigo());
            m.click(ACTUALIZAR);
            m.esperarAsignacion(G, "Sin conceder");
            assertEquals(aplicado, m.perfilPaciente());
            assertEquals(List.of("C01", "C03"), idsCitas(nueva));
        }
    }

    private static void denegarCitas(CitasPaciente citas, CodigoErrorAccesoCitas codigo) {
        for (org.junit.jupiter.api.function.Executable ruta : List.<org.junit.jupiter.api.function.Executable>of(
                citas::consultarCitas, () -> citas.confirmarCita("C01"),
                () -> citas.solicitarCambioCita("C01", "Motivo de prueba"), () -> citas.cancelarCita("C01"))) {
            assertEquals(codigo, assertThrows(ErrorAccesoCitas.class, ruta).codigo());
        }
    }

    private static List<String> idsCitas(CitasPaciente citas) {
        return citas.consultarCitas().stream().map(CitaPacienteDto::idCita).sorted().toList();
    }

    private static void edt(Runnable tarea) throws Exception { SwingUtilities.invokeAndWait(tarea); }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var listo = new CountDownLatch(1);
        var reloj = new Timer(8, evento -> { if (condicion.getAsBoolean()) { listo.countDown(); } });
        edt(reloj::start);
        try {
            assertTrue(listo.await(7, TimeUnit.SECONDS), "No se alcanzó el estado esperado");
        } finally {
            edt(reloj::stop);
        }
    }

    private static JButton boton(Container panel, String texto) {
        return visibles(panel, JButton.class).stream().filter(b -> texto.equals(b.getText())).findFirst().orElse(null);
    }

    private static <T extends Component> List<T> visibles(Component raiz, Class<T> tipo) {
        var resultado = new ArrayList<T>();
        buscar(raiz, tipo, resultado);
        return resultado;
    }

    private static <T extends Component> void buscar(Component c, Class<T> tipo, List<T> resultado) {
        if (!c.isVisible()) { return; }
        if (tipo.isInstance(c)) { resultado.add(tipo.cast(c)); }
        if (c instanceof Container panel) {
            for (Component hijo : panel.getComponents()) { buscar(hijo, tipo, resultado); }
        }
    }

    private static final class LecturaRetenida implements AutoCloseable {
        final CountDownLatch tomada = new CountDownLatch(1);
        final CountDownLatch entregar = new CountDownLatch(1);
        final CountDownLatch entregada = new CountDownLatch(1);
        @Override public void close() { entregar.countDown(); }
    }

    private static final class Montaje implements AutoCloseable {
        final java.util.concurrent.atomic.AtomicReference<LecturaRetenida> retenerLectura =
                new java.util.concurrent.atomic.AtomicReference<>();
        final ComposicionSeguridad servidor;
        final GestionRolesPermisos observador;
        final List<String> confirmaciones = new ArrayList<>();
        final java.util.concurrent.atomic.AtomicReference<String> referenciaSwing = new java.util.concurrent.atomic.AtomicReference<>();
        JPanel raiz;
        final String referenciaObservador;

        Montaje() throws Exception { this(true); }

        Montaje(boolean segundoAdmin) throws Exception {
            servidor = crearComposicion(segundoAdmin);
            referenciaObservador = abrir(segundoAdmin ? "a02" : "a01").referencia();
            observador = servidor.rolesPermisos(referenciaObservador);
            var app = AplicacionCliente.conRolesPermisos(servidor.sesiones(), ref -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                referenciaSwing.set(ref);
                GestionRolesPermisos real = servidor.rolesPermisos(ref);
                return GestionRolesPermisos.class.cast(java.lang.reflect.Proxy.newProxyInstance(
                        GestionRolesPermisos.class.getClassLoader(), new Class<?>[] { GestionRolesPermisos.class },
                        (proxy, metodo, argumentos) -> {
                            assertFalse(SwingUtilities.isEventDispatchThread());
                            try {
                                Object resultado = metodo.invoke(real, argumentos);
                                if (metodo.getName().equals("consultarUsuarios")) {
                                    LecturaRetenida lectura = retenerLectura.getAndSet(null);
                                    if (lectura != null) {
                                        lectura.tomada.countDown();
                                        assertTrue(lectura.entregar.await(7, TimeUnit.SECONDS));
                                        lectura.entregada.countDown();
                                    }
                                }
                                return resultado;
                            } catch (java.lang.reflect.InvocationTargetException fallo) {
                                throw fallo.getCause();
                            }
                        }));
            });
            edt(() -> raiz = app.crearNavegadorConVistaRoles(() -> new VistaRolesPermisos((titulo, texto) -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                confirmaciones.add(texto);
                return true;
            })).getPanelPrincipal());
            login("a01");
            entrar();
        }

        SesionAutenticadaDto abrir(String login) {
            return servidor.sesiones().abrirSesion(login, CLAVE).orElseThrow();
        }

        void login(String login) throws Exception {
            esperar(() -> boton(raiz, "Iniciar sesión") != null && boton(raiz, "Iniciar sesión").isEnabled());
            edt(() -> {
                visibles(raiz, JTextField.class).getFirst().setText(login);
                visibles(raiz, JPasswordField.class).getFirst().setText(CLAVE);
            });
            click("Iniciar sesión");
            esperar(() -> boton(raiz, "Cerrar sesión") != null);
        }

        void entrar() throws Exception {
            click(MENU);
            esperar(() -> !visibles(raiz, JTable.class).isEmpty()
                    && tabla().getRowCount() >= 7 && combo().getItemCount() == 4);
        }

        void click(String texto) throws Exception {
            edt(() -> {
                assertNotNull(boton(raiz, texto), texto);
                assertTrue(boton(raiz, texto).isEnabled(), texto);
                boton(raiz, texto).doClick(0);
            });
        }

        JTable tabla() { return visibles(raiz, JTable.class).getFirst(); }
        JComboBox<?> combo() { return visibles(raiz, JComboBox.class).getFirst(); }

        void usuario(String etiquetaOId, Rol destino) throws Exception {
            edt(() -> {
                for (int i = 0; i < tabla().getRowCount(); i++) {
                    if (etiquetaOId.equals(tabla().getValueAt(i, 0)) || etiquetaOId.equals(tabla().getValueAt(i, 1))) {
                        tabla().setRowSelectionInterval(i, i);
                        combo().setSelectedItem(destino);
                        return;
                    }
                }
                fail("Cuenta no encontrada: " + etiquetaOId);
            });
        }

        UsuarioAutenticableDto usuario(int numero) {
            return observador.consultarUsuarios().stream().filter(u -> u.idUsuario().equals(id(numero)))
                    .findFirst().orElseThrow();
        }

        void permisos(Rol rol) throws Exception {
            edt(() -> visibles(raiz, JTabbedPane.class).getFirst().setSelectedIndex(1));
            edt(() -> combo().setSelectedItem(rol));
            esperar(() -> tabla().getRowCount() == 26 && boton(raiz, ACTUALIZAR).isEnabled()
                    && !"—".equals(tabla().getValueAt(0, 1)));
        }

        private int filaPermiso(PermisoFuncional permiso) {
            String nombre = VistaRolesPermisos.nombrePermiso(permiso);
            for (int i = 0; i < tabla().getRowCount(); i++) {
                if (nombre.equals(tabla().getValueAt(i, 0))) { return i; }
            }
            return -1;
        }

        void permiso(PermisoFuncional permiso) throws Exception {
            edt(() -> {
                int fila = filaPermiso(permiso);
                assertTrue(fila >= 0);
                tabla().setRowSelectionInterval(fila, fila);
            });
        }

        PermisosRolDto perfilPaciente() { return observador.consultarPermisosRol(PACIENTE); }

        void esperarAsignacion(PermisoFuncional permiso, String estado) throws Exception {
            esperar(() -> filaPermiso(permiso) >= 0 && estado.equals(tabla().getValueAt(filaPermiso(permiso), 1))
                    && boton(raiz, ACTUALIZAR).isEnabled());
        }

        boolean mensaje(String texto) {
            return visibles(raiz, JTextArea.class).stream().anyMatch(a -> a.getText().contains(texto));
        }

        void esperarMensaje(String texto) throws Exception { esperar(() -> mensaje(texto)); }

        @Override public void close() {
            if (referenciaSwing.get() != null) { servidor.sesiones().cerrarSesion(referenciaSwing.get()); }
            servidor.sesiones().cerrarSesion(referenciaObservador);
        }
    }
}
