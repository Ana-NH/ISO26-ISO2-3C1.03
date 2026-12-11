package es.uclm.esi.iso2.integracion.cu19;

import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.integracion.cu19.EntornoAuditoriaClienteCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaAuditoria;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;

class Cu19AuditoriaSwingIntegracionTest {
    private static final String ABRIR = "Auditar actividades y accesos";
    private static final String VOLVER = "Volver al área de administrador";
    private static final String CERRAR = "Cerrar sesión";
    private static final String DENEGADO = "No tienes acceso al registro de auditoría.";
    private static final String REGISTRO = "No se ha podido completar la consulta de auditoría. Inténtalo de nuevo.";

    @BeforeEach
    void identificarCaso(TestInfo info) {
        System.out.println("CU19 " + info.getDisplayName());
    }

    @Test @DisplayName("IN-01")
    void consultaYActualizaInstantaneaReal() throws Exception {
        try (var e = new EntornoAuditoriaClienteCu19()) {
            String ref = e.abrirObservador();
            e.servidor.rolesPermisos(ref).consultarRoles();
            var ui = montar(e);
            ui.iniciar();
            var esperado = new ArrayList<>(List.of(apertura(1, OBSERVADOR),
                    evento(2, CU18_CONSULTAR_ROLES, OBSERVADOR, TipoObjetoAuditoria.ROLES,
                            CertezaEfectoAuditoria.NO_APLICA), apertura(3, ADMIN)));
            var observador = e.servidor.auditoria(ref);
            assertEquals(esperado, observador.consultarEventos());

            for (int i = 0; i < 3; i++) {
                esperado.add(consulta(4 + i, i == 0 ? OBSERVADOR : ADMIN));
                ui.consulta(i == 0 ? ABRIR : "Actualizar", " ");
                assertEquals(esperado.stream().map(Cu19AuditoriaSwingIntegracionTest::valores).toList(), ui.filas());
            }
            esperado.add(consulta(7, ADMIN));
            assertEquals(esperado, observador.consultarEventos());
            assertEquals(3, e.consultasCliente.get());
            ui.cerrar();
            e.servidor.sesiones().cerrarSesion(ref);
        }
    }

    @Test @DisplayName("IN-02")
    void revocacionLimpiaYReentradaConsulta() throws Exception {
        try (var e = new EntornoAuditoriaClienteCu19()) {
            String refObservador = e.abrirObservador();
            var ui = montar(e);
            ui.iniciar();
            var sesion = edt(() -> ui.auth.getSesionActual().orElseThrow());
            ui.consulta(ABRIR, " ");
            assertFalse(ui.filas().isEmpty());
            String ref = e.referenciaAuditoria.get();
            e.servidor.sesiones().cerrarSesion(ref);
            ui.consulta("Actualizar", DENEGADO);
            ui.comprobarDenegacion();
            assertSame(sesion, edt(() -> ui.auth.getSesionActual().orElseThrow()));
            edt(() -> ui.pulsar(VOLVER));
            ui.consulta(ABRIR, DENEGADO);
            ui.comprobarDenegacion();
            assertEquals(3, e.consultasCliente.get());

            var observador = e.servidor.auditoria(refObservador);
            var denegados = observador.consultarEventos().stream().filter(f ->
                    f.operacion() == CU19_CONSULTAR_EVENTOS && f.resultado() == ResultadoAuditoria.RECHAZO).toList();
            assertEquals(2, denegados.size());
            for (var fila : denegados) {
                assertEquals(OrigenAuditoria.DESCONOCIDO, fila.origen());
                assertNull(fila.idActor());
                assertNull(fila.rolActor());
                assertEquals(MotivoAuditoria.ACCESO_DENEGADO, fila.motivo());
            }
            assertEquals(ref, ui.cerrar());
            assertTrue(edt(() -> ui.auth.getSesionActual().isEmpty()));
            e.servidor.sesiones().cerrarSesion(refObservador);
        }
    }

    @Test @DisplayName("IN-03")
    void cu18ComparteAutoridadYCierre() throws Exception {
        try (var e = new EntornoAuditoriaClienteCu19()) {
            var ui = montar(e);
            ui.iniciar();
            String ref = e.referenciaAuditoria.get();
            assertEquals(ref, e.referenciaRoles.get());
            assertEquals(1, e.aperturasCliente.get());

            var rolesPublicados = new CountDownLatch(1);
            var selector = edt(() -> componentes(ui.panel, JComboBox.class).stream()
                    .filter(c -> "Rol de destino".equals(c.getAccessibleContext().getAccessibleName()))
                    .findFirst().orElseThrow());
            java.beans.PropertyChangeListener escucha = cambio -> rolesPublicados.countDown();
            try {
                edt(() -> {
                    assertEquals(0, selector.getItemCount());
                    selector.addPropertyChangeListener("model", escucha);
                    ui.pulsar("Gestionar roles y permisos");
                });
                esperar(rolesPublicados);
                edt(() -> {
                    assertTrue(visible(selector));
                    var roles = new ArrayList<>();
                    for (int i = 0; i < selector.getItemCount(); i++) {
                        roles.add(selector.getItemAt(i));
                    }
                    assertEquals(List.of(Rol.values()), roles);
                    ui.pulsar(VOLVER);
                });
            } finally {
                edt(() -> selector.removePropertyChangeListener("model", escucha));
            }
            ui.consulta(ABRIR, " ");
            assertEquals(1, e.consultasCliente.get());
            var consultasRoles = ui.filas().stream().filter(f -> f.get(2) == CU18_CONSULTAR_ROLES).toList();
            assertEquals(1, consultasRoles.size());
            var consultaRoles = consultasRoles.getFirst();
            assertEquals(valores(evento((long) consultaRoles.getFirst(), CU18_CONSULTAR_ROLES, ADMIN,
                    TipoObjetoAuditoria.ROLES, CertezaEfectoAuditoria.NO_APLICA)), consultaRoles);
            assertEquals(ref, ui.cerrar());
            assertTrue(ui.filas().isEmpty());
            assertEquals(CodigoErrorAuditoria.ACCESO_DENEGADO, assertThrows(ErrorAuditoria.class,
                    e.servidor.auditoria(ref)::consultarEventos).codigo());
        }
    }

    @Test @DisplayName("IN-04")
    void cierreAplicacionConConsultaEnCurso() throws Exception {
        try (var e = new EntornoAuditoriaClienteCu19(); var retencion = new Retencion()) {
            var ui = montar(e);
            ui.iniciar();
            e.retenerSiguiente.set(retencion);
            edt(() -> ui.pulsar(ABRIR));
            esperar(retencion.retenida);
            assertEquals("Cargando el registro de auditoría…", edt(ui.estado::getText));
            var salidas = new AtomicInteger();
            var salida = new CountDownLatch(1);
            edt(() -> ui.auth.cerrarAplicacion(() -> {
                salidas.incrementAndGet();
                salida.countDown();
            }));
            esperar(salida);
            String ref = e.referenciaAuditoria.get();
            assertEquals(ref, e.cierresCliente.poll(5, TimeUnit.SECONDS));
            assertEquals(1, retencion.finFisico.getCount());
            retencion.close();
            esperar(retencion.finFisico);
            assertTrue(ui.filas().isEmpty());
            assertTrue(edt(() -> ui.auth.getSesionActual().isEmpty()));
            assertFalse(edt(() -> ui.actualizar.isEnabled()));
            assertFalse(edt(() -> visible(ui.tabla)));
            assertEquals(" ", edt(ui.estado::getText));
            assertEquals(1, salidas.get());
            assertEquals(CodigoErrorAuditoria.ACCESO_DENEGADO, assertThrows(ErrorAuditoria.class,
                    e.servidor.auditoria(ref)::consultarEventos).codigo());
        }
    }

    @Test @DisplayName("IN-05")
    void falloDeRegistroReal() throws Exception {
        try (var e = new EntornoAuditoriaClienteCu19()) {
            String observador = e.abrirObservador();
            var ui = montar(e);
            ui.iniciar();
            ui.consulta(ABRIR, " ");
            assertFalse(ui.filas().isEmpty());
            e.fallarReloj.set(true);
            ui.consulta("Actualizar", REGISTRO);
            assertEquals(CodigoErrorAuditoria.REGISTRO_NO_DISPONIBLE, e.ultimoError.get());
            assertTrue(ui.filas().isEmpty());
            assertTrue(edt(() -> ui.actualizar.isEnabled()));
            ui.consulta("Actualizar", " ");
            assertFalse(ui.filas().isEmpty());
            var consultas = e.servidor.auditoria(observador).consultarEventos().stream()
                    .filter(f -> f.operacion() == CU19_CONSULTAR_EVENTOS && ADMIN.equals(f.idActor())).toList();
            assertEquals(List.of(consulta(3, ADMIN), consulta(4, ADMIN)), consultas);
            assertEquals(3, e.consultasCliente.get());
            ui.cerrar();
            e.servidor.sesiones().cerrarSesion(observador);
        }
    }

    private static EventoAuditoriaDto apertura(long secuencia, String id) {
        return evento(secuencia, CU00_ABRIR_SESION, id, TipoObjetoAuditoria.SESION, CertezaEfectoAuditoria.CONFIRMADO);
    }

    private static EventoAuditoriaDto consulta(long secuencia, String id) {
        return evento(secuencia, CU19_CONSULTAR_EVENTOS, id, TipoObjetoAuditoria.REGISTRO_AUDITORIA,
                CertezaEfectoAuditoria.NO_APLICA);
    }

    private static EventoAuditoriaDto evento(long secuencia, OperacionAuditoria operacion, String id,
            TipoObjetoAuditoria tipo, CertezaEfectoAuditoria certeza) {
        return new EventoAuditoriaDto(secuencia, INSTANTE, operacion, OrigenAuditoria.USUARIO, id,
                Rol.ADMINISTRADOR, tipo, null, null, ResultadoAuditoria.EXITO, certeza, null);
    }

    private static List<Object> valores(EventoAuditoriaDto e) {
        return Arrays.asList(e.secuencia(), e.instante(), e.operacion(), e.origen(), e.idActor(), e.rolActor(),
                e.tipoObjeto(), e.idObjeto(), e.idRelacionado(), e.resultado(), e.certeza(), e.motivo());
    }

    private static Ui montar(EntornoAuditoriaClienteCu19 e) throws Exception {
        return edt(() -> {
            var crear = AplicacionCliente.class.getDeclaredMethod("crearInterfaz");
            assertTrue(crear.trySetAccessible());
            var interfaz = crear.invoke(e.aplicar());
            var navegador = interfaz.getClass().getDeclaredMethod("navegador");
            var autenticacion = interfaz.getClass().getDeclaredMethod("autenticacion");
            assertTrue(navegador.trySetAccessible());
            assertTrue(autenticacion.trySetAccessible());
            return new Ui(e, ((NavegadorAplicacion) navegador.invoke(interfaz)).getPanelPrincipal(),
                    (ControladorAutenticacion) autenticacion.invoke(interfaz));
        });
    }

    private static <T> T edt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        return tarea.get(5, TimeUnit.SECONDS);
    }

    private static void edt(Runnable accion) throws Exception {
        edt(Executors.callable(accion));
    }

    private static void esperar(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(5, TimeUnit.SECONDS), "No se alcanzó la fase esperada");
    }

    private static <T extends Component> List<T> componentes(Component nodo, Class<T> tipo) {
        var lista = new ArrayList<T>();
        if (tipo.isInstance(nodo)) {
            lista.add(tipo.cast(nodo));
        }
        if (nodo instanceof Container contenedor) {
            for (var hijo : contenedor.getComponents()) {
                lista.addAll(componentes(hijo, tipo));
            }
        }
        return lista;
    }

    private static boolean visible(Component componente) {
        for (var nodo = componente; nodo != null; nodo = nodo.getParent()) {
            if (!nodo.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText()) && visible(b))
                .findFirst().orElseThrow(() -> new AssertionError("Falta botón visible: " + texto));
    }

    private static final class Ui {
        final EntornoAuditoriaClienteCu19 entorno;
        final JPanel panel;
        final ControladorAutenticacion auth;
        final JTable tabla;
        final JButton actualizar;
        final JLabel estado;

        Ui(EntornoAuditoriaClienteCu19 entorno, JPanel panel, ControladorAutenticacion auth) {
            this.entorno = entorno;
            this.panel = panel;
            this.auth = auth;
            var vista = componentes(panel, VistaAuditoria.class).getFirst();
            tabla = componentes(vista, JTable.class).getFirst();
            actualizar = componentes(vista, JButton.class).getFirst();
            estado = (JLabel) ((BorderLayout) vista.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        }

        void pulsar(String texto) {
            boton(panel, texto).doClick(0);
        }

        void iniciar() throws Exception {
            var fin = new CountDownLatch(1);
            edt(() -> {
                var inicio = componentes(panel, VistaInicioSesion.class).getFirst();
                componentes(inicio, JTextField.class).stream().filter(c -> !(c instanceof JPasswordField))
                        .findFirst().orElseThrow().setText("a01");
                componentes(inicio, JPasswordField.class).getFirst().setText(CLAVE);
                boton(inicio, "Iniciar sesión").addPropertyChangeListener("enabled", evento -> {
                    if (Boolean.TRUE.equals(evento.getNewValue())) {
                        fin.countDown();
                    }
                });
                pulsar("Iniciar sesión");
            });
            esperar(fin);
            assertTrue(edt(() -> auth.getSesionActual().isPresent()));
        }

        void consulta(String accion, String esperado) throws Exception {
            var fin = new CountDownLatch(1);
            java.beans.PropertyChangeListener escucha = evento -> {
                if (esperado.equals(evento.getNewValue())) {
                    fin.countDown();
                }
            };
            try {
                edt(() -> {
                    estado.addPropertyChangeListener("text", escucha);
                    pulsar(accion);
                });
                esperar(fin);
                assertEquals(esperado, edt(estado::getText));
            } finally {
                edt(() -> estado.removePropertyChangeListener("text", escucha));
            }
        }

        List<List<Object>> filas() throws Exception {
            return edt(() -> {
                var filas = new ArrayList<List<Object>>();
                assertEquals(12, tabla.getColumnCount());
                for (int fila = 0; fila < tabla.getRowCount(); fila++) {
                    var valores = new ArrayList<>();
                    for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
                        valores.add(tabla.getValueAt(fila, columna));
                    }
                    filas.add(valores);
                }
                return filas;
            });
        }

        void comprobarDenegacion() throws Exception {
            assertTrue(filas().isEmpty());
            assertFalse(edt(actualizar::isEnabled));
        }

        String cerrar() throws Exception {
            edt(() -> pulsar(CERRAR));
            String ref = entorno.cierresCliente.poll(5, TimeUnit.SECONDS);
            assertNotNull(ref);
            return ref;
        }
    }
}
