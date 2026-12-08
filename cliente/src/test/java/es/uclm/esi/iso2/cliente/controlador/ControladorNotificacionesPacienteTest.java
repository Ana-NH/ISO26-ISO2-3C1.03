package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.NotificacionesCu02Prueba.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.boton;
import static es.uclm.esi.iso2.cliente.SwingCu12.enEdt;
import static es.uclm.esi.iso2.cliente.SwingCu12.esperarEnEdt;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelListener;
import javax.swing.text.Document;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorNotificacionesPacienteTest {

    private static final String ACTUALIZAR = "Actualizar";
    private static final String MARCAR = "Marcar como leída";
    private static final String VOLVER = "Volver al área del paciente";
    private static final String CONFIRMACION = "Notificación marcada como leída.";
    private static final String NO_DISPONIBLE = "La notificación ya no está disponible.";
    private static final String ERROR_CONSULTA = "No se pudo consultar el listado. Pulse Actualizar.";
    private static final String ERROR_REFRESCO = " No se pudo actualizar el listado. Pulse Actualizar.";
    private static final Color INFORMATIVO = new Color(31, 78, 95);
    private static final Color ERROR = new Color(155, 32, 32);

    private enum Modo { T, P }
    private enum DesenlaceConsulta { D, F, S }
    private enum ContextoConsulta { V, R, N }
    private enum DesenlaceMarcado { C, R, I, F, S }
    private enum DesenlaceRefresco { D, V, F, S, NA }

    private final SesionUsuario pacienteA = new SesionUsuario(Rol.PACIENTE);
    private final SesionUsuario pacienteB = new SesionUsuario(Rol.PACIENTE);
    private final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(pacienteA);
    private final AtomicInteger enlaces = new AtomicInteger();
    private final Contrato contratoA = new Contrato();
    private final Contrato contratoB = new Contrato();
    private final List<Denegacion> denegaciones = new ArrayList<>();
    private final List<Retenida<?>> retenciones = new ArrayList<>();
    private VistaNotificacionesPaciente vista;
    private ControladorNotificacionesPaciente controlador;
    private boolean vinculado = true;
    private int vueltas;

    @BeforeEach
    void preparar() throws Exception {
        enEdt(() -> {
            vista = new VistaNotificacionesPaciente();
            controlador = new ControladorNotificacionesPaciente(vista, () -> Optional.ofNullable(sesion.get()),
                    usuario -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        enlaces.incrementAndGet();
                        return vinculado ? Optional.of(usuario == pacienteA ? contratoA : contratoB) : Optional.empty();
                    }, (usuario, marcado) -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        denegaciones.add(new Denegacion(usuario, marcado));
                    }, () -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        vueltas++;
                    });
        });
    }

    @AfterEach
    void liberarOperaciones() throws Exception {
        retenciones.forEach(Retenida::liberar);
        enEdt(controlador::desactivar);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"Q01,T,D,V", "Q02,P,D,R", "Q03,T,D,N", "Q04,P,F,V", "Q05,T,F,R",
            "Q06,P,F,N", "Q07,T,S,V", "Q08,P,S,R", "Q09,T,S,N"})
    void consultaAsincronaSegunContexto(String caso, Modo modo, DesenlaceConsulta desenlace,
            ContextoConsulta contexto) throws Exception {
        abrir(List.of(A3));
        Retenida<List<NotificacionDto>> anterior = retener(() -> switch (desenlace) {
            case D -> List.of(A1);
            case F -> throw new IllegalStateException("Lectura antigua");
            case S -> throw new SecurityException("Sesión antigua");
        });
        contratoA.configurarConsulta(modo, anterior);
        enEdt(() -> {
            if (modo == Modo.T) {
                pulsar(ACTUALIZAR);
            } else {
                elegirModo(Modo.P);
            }
            assertEquals("Cargando notificaciones…", estado(vista).getText());
            comprobarControles(false, false);
        });
        anterior.esperarEntrada();

        switch (contexto) {
            case V -> comprobarRespuestaVigente(desenlace, anterior);
            case R -> comprobarReapertura(modo, anterior);
            case N -> comprobarCambioDeSesion(modo, anterior);
        }

        if (contexto != ContextoConsulta.R) {
            contratoA.comprobarLlamadas("T", modo.name());
        }
    }

    private void comprobarRespuestaVigente(DesenlaceConsulta desenlace,
            Retenida<List<NotificacionDto>> anterior) throws Exception {
        anterior.liberar();
        switch (desenlace) {
            case D -> esperarListado(List.of(A1));
            case F -> esperarEnEdt(() -> ERROR_CONSULTA.equals(estado(vista).getText()) && disponible());
            case S -> esperarEnEdt(() -> denegaciones.size() == 1);
        }
        enEdt(() -> {
            if (desenlace == DesenlaceConsulta.S) {
                comprobarVistaLimpia();
                comprobarDenegacion(false);
            } else {
                comprobarControles(true, false);
                assertTrue(denegaciones.isEmpty());
            }
        });
    }

    private void comprobarReapertura(Modo modo, Retenida<List<NotificacionDto>> anterior) throws Exception {
        contratoA.configurarConsulta(Modo.T, () -> List.of(A2));
        enEdt(() -> {
            pulsar(VOLVER);
            comprobarVistaLimpia();
            assertEquals(1, vueltas);
            controlador.activar();
            assertEquals("Esperando a que termine la operación en curso…", estado(vista).getText());
            comprobarControles(false, false);
        });
        contratoA.comprobarLlamadas("T", modo.name());
        try (Observacion observacion = enEdt(Observacion::new)) {
            anterior.liberar();
            esperarListado(List.of(A2));
            enEdt(() -> {
                assertFalse(vista.soloPendientes());
                assertEquals("", estado(vista).getText());
                assertTrue(observacion.tablas.stream().allMatch(filas -> filas.isEmpty()
                        || filas.equals(List.of(A2.mensaje()))), observacion.tablas::toString);
                assertFalse(observacion.mensajes.contains(ERROR_CONSULTA));
                assertTrue(denegaciones.isEmpty());
            });
        }
        contratoA.comprobarLlamadas("T", modo.name(), "T");
    }

    private void comprobarCambioDeSesion(Modo modo, Retenida<List<NotificacionDto>> anterior) throws Exception {
        contratoB.configurarConsulta(Modo.T, () -> List.of(B1));
        enEdt(() -> {
            controlador.desactivar();
            comprobarVistaLimpia();
            assertEquals(pacienteA, pacienteB);
            assertNotSame(pacienteA, pacienteB);
            sesion.set(pacienteB);
            controlador.activar();
        });
        esperarListado(List.of(B1));
        contratoB.comprobarLlamadas("T");
        contratoA.comprobarLlamadas("T", modo.name());
        enEdt(() -> tabla(vista).setRowSelectionInterval(0, 0));
        try (Observacion observacion = enEdt(Observacion::new)) {
            anterior.liberar();
            anterior.esperarEntrega();
            observarEntregaObsoleta();
            enEdt(() -> {
                observacion.comprobarSinCambios();
                assertEquals(List.of(B1.mensaje()), mensajesTabla(vista));
                assertEquals(Optional.of(B1.idNotificacion()), vista.idSeleccionado());
                assertEquals(B1.mensaje(), detalle(vista).getText());
                assertEquals("", estado(vista).getText());
                comprobarControles(true, true);
                assertTrue(denegaciones.isEmpty());
            });
        }
        contratoB.comprobarLlamadas("T");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"M01,T,C,D", "M02,P,C,V", "M03,T,C,F", "M04,P,C,S", "M05,P,R,D",
            "M06,T,R,V", "M07,P,R,F", "M08,T,R,S", "M09,T,I,NA", "M10,P,I,NA",
            "M11,T,F,NA", "M12,P,F,NA", "M13,T,S,NA", "M14,P,S,NA"})
    void marcadoYRefrescoSegunResultado(String caso, Modo modo, DesenlaceMarcado marcado,
            DesenlaceRefresco refresco) throws Exception {
        prepararMarcado(modo);
        List<NotificacionDto> respuesta = refresco == DesenlaceRefresco.D
                ? (marcado == DesenlaceMarcado.C ? List.of(A1_LEIDA, A2) : List.of(A2)) : List.of();
        contratoA.marcar = () -> switch (marcado) {
            case C -> true;
            case R -> false;
            case I -> throw new IllegalArgumentException("Identificador inválido");
            case F -> throw new IllegalStateException("Error técnico de escritura");
            case S -> throw new SecurityException("Acceso denegado al marcar");
        };
        if (refresco != DesenlaceRefresco.NA) {
            contratoA.configurarConsulta(modo, () -> switch (refresco) {
                case D, V -> respuesta;
                case F -> throw new IllegalStateException("Error técnico de lectura");
                case S -> throw new SecurityException("Acceso denegado al refrescar");
                case NA -> throw new AssertionError("El refresco no procede");
            });
        }

        enEdt(() -> pulsar(MARCAR));

        if (marcado == DesenlaceMarcado.S || refresco == DesenlaceRefresco.S) {
            esperarEnEdt(() -> denegaciones.size() == 1);
            enEdt(() -> {
                comprobarVistaLimpia();
                comprobarDenegacion(marcado == DesenlaceMarcado.C);
            });
        } else {
            comprobarResultadoMarcado(marcado, refresco, respuesta);
        }
        if (refresco == DesenlaceRefresco.NA) {
            contratoA.comprobarLlamadas("M:NOTIF-001");
        } else {
            contratoA.comprobarLlamadas("M:NOTIF-001", modo.name());
        }
    }

    private void comprobarResultadoMarcado(DesenlaceMarcado marcado, DesenlaceRefresco refresco,
            List<NotificacionDto> respuesta) throws Exception {
        boolean confirmado = marcado == DesenlaceMarcado.C;
        String mensaje = switch (marcado) {
            case C -> CONFIRMACION;
            case R -> NO_DISPONIBLE;
            case I -> "La notificación seleccionada no es válida. Pulse Actualizar.";
            case F -> "No se pudo confirmar el marcado. Pulse Actualizar.";
            case S -> throw new AssertionError("La denegación usa el callback de CU00");
        };
        String esperado = refresco == DesenlaceRefresco.F ? mensaje + ERROR_REFRESCO : mensaje;
        esperarEnEdt(() -> esperado.equals(estado(vista).getText()) && disponible());
        enEdt(() -> {
            assertEquals(confirmado && refresco != DesenlaceRefresco.F ? INFORMATIVO : ERROR,
                    estado(vista).getForeground());
            comprobarControles(true, false);
            assertTrue(denegaciones.isEmpty());
            if (refresco == DesenlaceRefresco.D || refresco == DesenlaceRefresco.V) {
                assertEquals(respuesta.stream().map(NotificacionDto::mensaje).toList(), mensajesTabla(vista));
                assertEquals(Optional.empty(), vista.idSeleccionado());
                if (confirmado && refresco == DesenlaceRefresco.D) {
                    assertEquals("Leída", tabla(vista).getValueAt(0, 3));
                }
            } else {
                assertEquals(List.of(A1.mensaje()), mensajesTabla(vista));
                assertEquals("Pendiente", tabla(vista).getValueAt(0, 3));
            }
        });
    }

    @Test
    @DisplayName("CTR01")
    void inicializacionIdempotenteYActualizacion() throws Exception {
        contratoA.configurarConsulta(Modo.T, () -> List.of(A1));
        enEdt(() -> {
            controlador.iniciar();
            controlador.iniciar();
            controlador.activar();
        });
        esperarListado(List.of(A1));
        contratoA.comprobarLlamadas("T");
        enEdt(() -> pulsar(ACTUALIZAR));
        esperarListado(List.of(A1));
        contratoA.comprobarLlamadas("T", "T");
        assertEquals(1, enlaces.get());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CTR02,false,0", "CTR03,true,1"})
    void activacionSinAcceso(String caso, boolean haySesion, int enlacesEsperados) throws Exception {
        sesion.set(haySesion ? pacienteA : null);
        vinculado = false;
        enEdt(() -> {
            controlador.iniciar();
            controlador.activar();
            pulsar(ACTUALIZAR);
            comprobarVistaLimpia();
            assertTrue(denegaciones.isEmpty());
        });
        assertEquals(enlacesEsperados, enlaces.get());
        contratoA.comprobarLlamadas();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CTR04,false", "CTR05,true"})
    void soloPermiteMarcarPendientesSeleccionados(String caso, boolean seleccionarLeida) throws Exception {
        abrir(seleccionarLeida ? List.of(A1, A3) : List.of(A1));
        enEdt(() -> {
            if (seleccionarLeida) {
                tabla(vista).setRowSelectionInterval(1, 1);
                assertEquals(Optional.of(A3.idNotificacion()), vista.idSeleccionado());
                assertEquals(A3.mensaje(), detalle(vista).getText());
            } else {
                assertEquals(Optional.empty(), vista.idSeleccionado());
            }
            assertFalse(boton(vista, MARCAR).isEnabled());
            pulsar(MARCAR);
        });
        contratoA.comprobarLlamadas("T");
    }

    @Test
    @DisplayName("CTR06")
    void serializaMarcadoYRefresco() throws Exception {
        prepararMarcado(Modo.P);
        Retenida<Boolean> escritura = retener(() -> true);
        contratoA.marcar = escritura;
        contratoA.configurarConsulta(Modo.P, () -> List.of(A2));

        enEdt(() -> pulsar(MARCAR));
        escritura.esperarEntrada();
        enEdt(() -> {
            assertEquals("Marcando notificación como leída…", estado(vista).getText());
            comprobarControles(false, false);
            pulsar(MARCAR);
            pulsar(ACTUALIZAR);
        });
        contratoA.comprobarLlamadas("M:NOTIF-001");

        escritura.liberar();
        esperarEnEdt(() -> CONFIRMACION.equals(estado(vista).getText()) && disponible());
        enEdt(() -> {
            assertEquals(List.of(A2.mensaje()), mensajesTabla(vista));
            comprobarControles(true, false);
        });
        contratoA.comprobarLlamadas("M:NOTIF-001", "P");
    }

    @Test
    @DisplayName("CTR07")
    void bloqueaNuevoMarcadoDesdeUnaFilaYaLeida() throws Exception {
        prepararMarcado(Modo.T);
        contratoA.marcar = () -> true;
        contratoA.configurarConsulta(Modo.T, () -> List.of(A1_LEIDA));
        enEdt(() -> pulsar(MARCAR));
        esperarEnEdt(() -> CONFIRMACION.equals(estado(vista).getText()) && disponible());
        enEdt(() -> {
            assertEquals("Leída", tabla(vista).getValueAt(0, 3));
            tabla(vista).setRowSelectionInterval(0, 0);
            assertFalse(boton(vista, MARCAR).isEnabled());
            pulsar(MARCAR);
        });
        contratoA.comprobarLlamadas("M:NOTIF-001", "T");
    }

    @Test
    @DisplayName("CTR08")
    void descartaMarcadoAlSalirSinReabrir() throws Exception {
        prepararMarcado(Modo.T);
        Retenida<Boolean> escritura = retener(() -> true);
        Retenida<List<NotificacionDto>> refresco = retener(() -> List.of(A1_LEIDA));
        contratoA.marcar = escritura;
        contratoA.configurarConsulta(Modo.T, refresco);

        enEdt(() -> pulsar(MARCAR));
        escritura.esperarEntrada();
        enEdt(() -> {
            pulsar(VOLVER);
            assertEquals(1, vueltas);
            comprobarVistaLimpia();
        });
        try (Observacion observacion = enEdt(Observacion::new)) {
            escritura.liberar();
            refresco.esperarEntrada();
            refresco.liberar();
            refresco.esperarEntrega();
            observarEntregaObsoleta();
            enEdt(() -> {
                observacion.comprobarSinCambios();
                comprobarVistaLimpia();
                assertEquals(1, vueltas);
                assertTrue(denegaciones.isEmpty());
            });
        }
        contratoA.comprobarLlamadas("M:NOTIF-001", "T");
    }

    @Test
    @DisplayName("CTR09")
    void reintentaLaConsultaEnElModoActivo() throws Exception {
        abrir(List.of(A1, A3));
        Retenida<List<NotificacionDto>> fallo = retener(() -> { throw new IllegalStateException("Lectura fallida"); });
        contratoA.configurarConsulta(Modo.P, fallo);
        enEdt(() -> {
            elegirModo(Modo.P);
            assertEquals(0, tabla(vista).getRowCount());
            assertEquals("Cargando notificaciones…", estado(vista).getText());
            comprobarControles(false, false);
        });
        fallo.esperarEntrada();
        fallo.liberar();
        esperarEnEdt(() -> ERROR_CONSULTA.equals(estado(vista).getText()) && disponible());

        contratoA.configurarConsulta(Modo.P, () -> List.of(A2));
        enEdt(() -> pulsar(ACTUALIZAR));
        esperarListado(List.of(A2));
        enEdt(() -> {
            assertTrue(vista.soloPendientes());
            assertEquals("", estado(vista).getText());
            tabla(vista).setRowSelectionInterval(0, 0);
            comprobarControles(true, true);
        });
        contratoA.comprobarLlamadas("T", "P", "P");
    }

    private void abrir(List<NotificacionDto> avisos) throws Exception {
        contratoA.configurarConsulta(Modo.T, () -> avisos);
        enEdt(() -> {
            controlador.iniciar();
            controlador.activar();
        });
        esperarListado(avisos);
    }

    private void prepararMarcado(Modo modo) throws Exception {
        abrir(List.of(A1));
        if (modo == Modo.P) {
            contratoA.configurarConsulta(Modo.P, () -> List.of(A1));
            enEdt(() -> elegirModo(Modo.P));
            esperarListado(List.of(A1));
            contratoA.comprobarLlamadas("T", "P");
        } else {
            contratoA.comprobarLlamadas("T");
        }
        contratoA.llamadas.clear();
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(0, 0);
            assertEquals(Optional.of(A1.idNotificacion()), vista.idSeleccionado());
            comprobarControles(true, true);
        });
    }

    private void esperarListado(List<NotificacionDto> avisos) throws Exception {
        List<String> mensajes = avisos.stream().map(NotificacionDto::mensaje).toList();
        esperarEnEdt(() -> disponible() && mensajesTabla(vista).equals(mensajes));
    }

    private boolean disponible() {
        return boton(vista, ACTUALIZAR).isEnabled();
    }

    private void elegirModo(Modo modo) {
        selector(vista).setSelectedIndex(modo == Modo.T ? 0 : 1);
    }

    private void pulsar(String texto) {
        boton(vista, texto).doClick(0);
    }

    private void comprobarControles(boolean consulta, boolean marcado) {
        assertEquals(consulta, disponible());
        assertEquals(consulta, selector(vista).isEnabled());
        assertEquals(marcado, boton(vista, MARCAR).isEnabled());
        assertTrue(boton(vista, VOLVER).isEnabled());
    }

    private void comprobarVistaLimpia() {
        assertTrue(mensajesTabla(vista).isEmpty());
        assertEquals(Optional.empty(), vista.idSeleccionado());
        assertEquals("", detalle(vista).getText());
        assertEquals("", estado(vista).getText());
        assertFalse(vista.soloPendientes());
        comprobarControles(false, false);
    }

    private void comprobarDenegacion(boolean marcado) {
        assertEquals(1, denegaciones.size());
        assertSame(pacienteA, denegaciones.getFirst().sesion());
        assertEquals(marcado, denegaciones.getFirst().marcado());
    }

    private <T> Retenida<T> retener(Supplier<T> respuesta) {
        var retenida = new Retenida<>(respuesta);
        retenciones.add(retenida);
        return retenida;
    }

    private static void observarEntregaObsoleta() throws Exception {
        var observada = new CountDownLatch(1);
        Timer reloj = enEdt(() -> {
            var temporizador = new Timer(250, evento -> observada.countDown());
            temporizador.setRepeats(false);
            temporizador.start();
            return temporizador;
        });
        try {
            assertTrue(observada.await(5, TimeUnit.SECONDS), "No terminó la observación en el EDT");
        } finally {
            enEdt(reloj::stop);
        }
    }

    private record Denegacion(SesionUsuario sesion, boolean marcado) { }

    private record Llamada(String operacion, boolean enEdt) { }

    private static final class Contrato implements NotificacionesPaciente {
        private final List<Llamada> llamadas = new CopyOnWriteArrayList<>();
        private volatile Supplier<List<NotificacionDto>> todas = () -> fail("Consulta Todas inesperada");
        private volatile Supplier<List<NotificacionDto>> pendientes = () -> fail("Consulta Pendientes inesperada");
        private volatile Supplier<Boolean> marcar = () -> fail("Marcado inesperado");

        void configurarConsulta(Modo modo, Supplier<List<NotificacionDto>> respuesta) {
            if (modo == Modo.T) {
                todas = respuesta;
            } else {
                pendientes = respuesta;
            }
        }

        @Override public List<NotificacionDto> consultarNotificaciones() {
            llamadas.add(new Llamada("T", SwingUtilities.isEventDispatchThread()));
            return todas.get();
        }

        @Override public List<NotificacionDto> consultarNotificacionesNoLeidas() {
            llamadas.add(new Llamada("P", SwingUtilities.isEventDispatchThread()));
            return pendientes.get();
        }

        @Override public boolean marcarComoLeida(String idNotificacion) {
            llamadas.add(new Llamada("M:" + idNotificacion, SwingUtilities.isEventDispatchThread()));
            return marcar.get();
        }

        void comprobarLlamadas(String... esperadas) {
            List<Llamada> realizadas = List.copyOf(llamadas);
            assertEquals(List.of(esperadas), realizadas.stream().map(Llamada::operacion).toList());
            assertFalse(realizadas.stream().anyMatch(Llamada::enEdt), "Se llamó al contrato en el EDT");
        }
    }

    private static final class Retenida<T> implements Supplier<T> {
        private final Supplier<T> respuesta;
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch permiso = new CountDownLatch(1);
        private final CountDownLatch entrega = new CountDownLatch(1);

        Retenida(Supplier<T> respuesta) {
            this.respuesta = respuesta;
        }

        @Override public T get() {
            entrada.countDown();
            try {
                assertTrue(permiso.await(10, TimeUnit.SECONDS), "No se liberó la operación retenida");
                return respuesta.get();
            } catch (InterruptedException fallo) {
                Thread.currentThread().interrupt();
                throw new AssertionError("Se interrumpió la operación retenida", fallo);
            } finally {
                entrega.countDown();
            }
        }

        void esperarEntrada() throws InterruptedException {
            assertTrue(entrada.await(5, TimeUnit.SECONDS), "El contrato no recibió la operación");
        }

        void esperarEntrega() throws InterruptedException {
            assertTrue(entrega.await(5, TimeUnit.SECONDS), "El contrato no entregó la respuesta");
        }

        void liberar() {
            permiso.countDown();
        }
    }

    private final class Observacion implements AutoCloseable {
        private final List<List<String>> tablas = new ArrayList<>();
        private final List<String> mensajes = new ArrayList<>();
        private final List<String> detalles = new ArrayList<>();
        private final List<String> controles = new ArrayList<>();
        private final List<Runnable> retirar = new ArrayList<>();

        Observacion() {
            var modelo = tabla(vista).getModel();
            TableModelListener tablaCambiada = evento -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                tablas.add(mensajesTabla(vista));
            };
            modelo.addTableModelListener(tablaCambiada);
            retirar.add(() -> modelo.removeTableModelListener(tablaCambiada));
            observarDocumento(estado(vista).getDocument(), () -> mensajes.add(estado(vista).getText()));
            observarDocumento(detalle(vista).getDocument(), () -> detalles.add(detalle(vista).getText()));
            observarControl(selector(vista), "modo");
            observarControl(boton(vista, ACTUALIZAR), "actualizar");
            observarControl(boton(vista, MARCAR), "marcar");
        }

        private void observarDocumento(Document documento, Runnable cambio) {
            DocumentListener escucha = new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent evento) { registrar(); }
                @Override public void removeUpdate(DocumentEvent evento) { registrar(); }
                @Override public void changedUpdate(DocumentEvent evento) { registrar(); }

                private void registrar() {
                    assertTrue(SwingUtilities.isEventDispatchThread());
                    cambio.run();
                }
            };
            documento.addDocumentListener(escucha);
            retirar.add(() -> documento.removeDocumentListener(escucha));
        }

        private void observarControl(JComponent componente, String nombre) {
            PropertyChangeListener escucha = evento -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                controles.add(nombre);
            };
            componente.addPropertyChangeListener("enabled", escucha);
            retirar.add(() -> componente.removePropertyChangeListener("enabled", escucha));
        }

        void comprobarSinCambios() {
            assertAll(() -> assertTrue(tablas.isEmpty(), tablas::toString),
                    () -> assertTrue(mensajes.isEmpty(), mensajes::toString),
                    () -> assertTrue(detalles.isEmpty(), detalles::toString),
                    () -> assertTrue(controles.isEmpty(), controles::toString));
        }

        @Override public void close() throws Exception {
            enEdt(() -> retirar.forEach(Runnable::run));
        }
    }
}
