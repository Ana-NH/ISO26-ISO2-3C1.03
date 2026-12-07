package es.uclm.esi.iso2.integracion.cu02;

import static es.uclm.esi.iso2.integracion.cu02.EntornoNotificacionesCu02.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelListener;
import javax.swing.text.Document;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.configuracion.PanelClienteCu07Prueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;

class NotificacionesPacienteClienteCu02IntegracionTest {

    private static final String ACTUALIZAR = "Actualizar";
    private static final String MARCAR = "Marcar como leída";
    private static final String INICIAR_SESION = "Iniciar sesión";
    private static final String NOTIFICACIONES = "Notificaciones";
    private static final String CONFIRMACION = "Notificación marcada como leída.";
    private static final String SESION_FINALIZADA = "La sesión ha finalizado. Vuelva a iniciar sesión.";
    private static final long LIMITE_SEGUNDOS = 5;

    private final List<String> referencias = new CopyOnWriteArrayList<>();
    private JPanel raiz;

    @Test
    @DisplayName("INT01")
    void consultaYPresentaLosAvisosPropios() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);

        enEdt(() -> {
            assertFalse(vista.soloPendientes());
            assertEquals(List.of(
                    List.of("Recordatorio de cita", A1.dto().mensaje(), "14/04/2026 09:00", "Pendiente"),
                    List.of("Preparación previa", M2, "13/04/2026 18:30", "Pendiente"),
                    List.of("Informe disponible", A3.dto().mensaje(), "12/04/2026 12:15", "Leída")), filas(vista));
        });

        elegirModo(vista, 1);
        esperarFilas(vista, 2);
        enEdt(() -> {
            assertTrue(vista.soloPendientes());
            assertEquals(List.of(A1.dto().mensaje(), M2), mensajesTabla(vista));
            tabla(vista).setRowSelectionInterval(1, 1);
            assertEquals(Optional.of(A2.dto().idNotificacion()), vista.idSeleccionado());
            assertEquals(M2, detalle(vista).getText());
        });
        assertEquals(1, referencias.size());
        assertEquals(List.of(A, A), entorno.consultas());
        assertTrue(entorno.actualizaciones().isEmpty());
    }

    @Test
    @DisplayName("INT02")
    void confirmaMarcadoYRefrescaElModoActivo() throws Exception {
        var entorno = new EntornoNotificacionesCu02(List.of(A1, A3, B1));
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 2);
        elegirModo(vista, 1);
        esperarFilas(vista, 1);

        enEdt(() -> {
            assertEquals(List.of(A1.dto().mensaje()), mensajesTabla(vista));
            marcarPrimeraFila(vista);
        });
        esperarMensaje(vista, CONFIRMACION);
        enEdt(() -> {
            assertTrue(vista.soloPendientes());
            assertTrue(filas(vista).isEmpty());
            assertEquals(Optional.empty(), vista.idSeleccionado());
            assertFalse(boton(vista, MARCAR).isEnabled());
        });

        elegirModo(vista, 0);
        esperarFilas(vista, 2);
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(0, 0);
            assertEquals(Optional.of(A1.dto().idNotificacion()), vista.idSeleccionado());
            assertEquals("Leída", tabla(vista).getValueAt(0, 3));
            assertFalse(boton(vista, MARCAR).isEnabled());
            boton(vista, MARCAR).doClick(0);
        });
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A, A, A, A), entorno.consultas());
        assertEquals(List.of(A1.leido(), A3, B1), entorno.estado());
    }

    @Test
    @DisplayName("INT10")
    void muestraListasVaciasDelTitular() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(C);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarMensaje(vista, "No hay notificaciones.");
        enEdt(() -> comprobarListadoVacio(vista, false));

        elegirModo(vista, 1);
        esperarMensaje(vista, "No hay notificaciones pendientes.");
        enEdt(() -> comprobarListadoVacio(vista, true));

        assertEquals(List.of(C, C), entorno.consultas());
        assertTrue(entorno.actualizaciones().isEmpty());
    }

    @Test
    @DisplayName("INT11")
    void cierraAccesoAlRevocarLaSesion() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);
        enEdt(() -> tabla(vista).setRowSelectionInterval(0, 0));

        entorno.sesiones.cerrarSesion(referencias.getFirst());
        enEdt(() -> boton(vista, ACTUALIZAR).doClick(0));

        esperarFinDeSesion(SESION_FINALIZADA);
        enEdt(() -> comprobarTarjetaLimpia(vista));
        assertEquals(List.of(A), entorno.consultas());
        assertTrue(entorno.actualizaciones().isEmpty());
    }

    @Test
    @DisplayName("INT12")
    void respetaElLimiteDeExpiracion() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);

        entorno.nanos.addAndGet(INACTIVIDAD.toNanos() - 1);
        enEdt(() -> boton(vista, ACTUALIZAR).doClick(0));
        esperar(() -> entorno.consultas().size() == 2 && disponible(vista));
        enEdt(() -> {
            assertSame(vista, componente(tarjetaVisible(), VistaNotificacionesPaciente.class));
            assertEquals(List.of(A1.dto().mensaje(), M2, A3.dto().mensaje()), mensajesTabla(vista));
        });

        entorno.nanos.addAndGet(INACTIVIDAD.toNanos());
        enEdt(() -> boton(vista, ACTUALIZAR).doClick(0));
        esperarFinDeSesion(SESION_FINALIZADA);
        enEdt(() -> comprobarTarjetaLimpia(vista));

        assertEquals(List.of(A, A), entorno.consultas());
        assertTrue(entorno.actualizaciones().isEmpty());
    }

    @Test
    @DisplayName("INT13")
    void informaDelMarcadoConfirmadoAunqueSeRevoqueLaSesion() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno, (referencia, real) -> new ContratoObservado(real, avisos -> { }, marcada -> {
            assertTrue(marcada);
            entorno.sesiones.cerrarSesion(referencia);
        }));
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);

        enEdt(() -> marcarPrimeraFila(vista));

        esperarFinDeSesion("La operación se completó. Vuelva a iniciar sesión para consultar el resultado.");
        enEdt(() -> comprobarTarjetaLimpia(vista));
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A), entorno.consultas());
        assertEquals(List.of(A1.leido(), A2, A3, B1), entorno.estado());
    }

    @Test
    @DisplayName("INT14")
    void descartaRespuestaAlCambiarDePaciente() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        var retenerReferencia = new AtomicReference<String>();
        var respuestaRetenida = new CompletableFuture<List<NotificacionDto>>();
        var liberar = new CountDownLatch(1);
        var entregada = new CountDownLatch(1);

        montar(entorno, (referencia, real) -> new ContratoObservado(real, avisos -> {
            if (retenerReferencia.compareAndSet(referencia, null)) {
                respuestaRetenida.complete(avisos);
                try {
                    assertTrue(liberar.await(15, TimeUnit.SECONDS), "No se liberó la respuesta de A");
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError("Se interrumpió la consulta retenida", fallo);
                } finally {
                    entregada.countDown();
                }
            }
        }, marcada -> { }));

        try {
            iniciarSesion(A);
            VistaNotificacionesPaciente vista = abrirNotificaciones();
            esperarFilas(vista, 3);
            String referenciaA = referencias.getFirst();
            retenerReferencia.set(referenciaA);
            enEdt(() -> {
                tabla(vista).setRowSelectionInterval(0, 0);
                boton(vista, ACTUALIZAR).doClick(0);
            });
            assertEquals(List.of(A1.dto(), A2.dto(), A3.dto()),
                    respuestaRetenida.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));

            enEdt(() -> {
                boton(tarjetaVisible(), "Cerrar sesión").doClick(0);
                assertInstanceOf(VistaInicioSesion.class, tarjetaVisible());
                comprobarTarjetaLimpia(vista);
            });
            esperarFinDeSesion("");
            assertTrue(entorno.sesiones.admitirPaciente(referenciaA).isEmpty());

            iniciarSesion(B);
            assertSame(vista, abrirNotificaciones());
            esperarFilas(vista, 1);
            String referenciaB = referencias.get(1);
            assertNotEquals(referenciaA, referenciaB);
            enEdt(() -> {
                assertEquals(List.of(B1.dto().mensaje()), mensajesTabla(vista));
                tabla(vista).setRowSelectionInterval(0, 0);
            });
            assertEquals(1L, entregada.getCount(), "B debe terminar mientras A sigue retenida");

            try (Observacion observacion = enEdt(() -> new Observacion(vista))) {
                liberar.countDown();
                assertTrue(entregada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
                observarRespuestaTardia();
                enEdt(() -> {
                    assertTrue(observacion.cambios.isEmpty(), observacion.cambios::toString);
                    assertSame(vista, componente(tarjetaVisible(), VistaNotificacionesPaciente.class));
                    assertEquals(List.of(B1.dto().mensaje()), mensajesTabla(vista));
                    assertEquals(Optional.of(B1.dto().idNotificacion()), vista.idSeleccionado());
                    assertEquals(B1.dto().mensaje(), detalle(vista).getText());
                    assertEquals("", estado(vista).getText());
                    assertTrue(disponible(vista));
                });
            }

            assertEquals(B, entorno.sesiones.admitirPaciente(referenciaB).orElseThrow().dni());
            assertEquals(List.of(A, A, B), entorno.consultas());
            assertTrue(entorno.actualizaciones().isEmpty());
        } finally {
            liberar.countDown();
        }
    }

    @Test
    @DisplayName("INT15")
    void informaDelFalloDeEscrituraSinRefrescar() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);
        entorno.almacen.fallarEscrituraCon(new IllegalStateException("Fallo de escritura de prueba"));

        enEdt(() -> marcarPrimeraFila(vista));

        esperarMensaje(vista, "No se pudo confirmar el marcado. Pulse Actualizar.");
        enEdt(() -> {
            assertEquals("Pendiente", tabla(vista).getValueAt(0, 3));
            assertFalse(boton(vista, MARCAR).isEnabled());
        });
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A), entorno.consultas());
        assertEquals(AVISOS_BASE, entorno.estado());
    }

    @Test
    @DisplayName("INT16")
    void recuperaElListadoSinRepetirElMarcado() throws Exception {
        var entorno = new EntornoNotificacionesCu02();
        montar(entorno);
        iniciarSesion(A);
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        esperarFilas(vista, 3);
        enEdt(() -> tabla(vista).setRowSelectionInterval(0, 0));
        entorno.almacen.fallarLecturaCon(new IllegalStateException("Fallo de lectura de prueba"));

        enEdt(() -> boton(vista, MARCAR).doClick(0));

        esperarMensaje(vista, CONFIRMACION + " No se pudo actualizar el listado. Pulse Actualizar.");
        enEdt(() -> {
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertFalse(boton(vista, MARCAR).isEnabled());
            assertEquals("Pendiente", tabla(vista).getValueAt(0, 3));
        });
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        assertEquals(List.of(A, A), entorno.consultas());
        assertEquals(List.of(A1.leido(), A2, A3, B1), entorno.estado());

        entorno.almacen.fallarLecturaCon(null);
        enEdt(() -> boton(vista, ACTUALIZAR).doClick(0));
        esperar(() -> disponible(vista) && "Leída".equals(tabla(vista).getValueAt(0, 3)));

        assertEquals(List.of(A, A, A), entorno.consultas());
        assertEquals(List.of(A1.clave()), entorno.actualizaciones());
        enEdt(() -> assertEquals("", estado(vista).getText()));
    }

    private void montar(EntornoNotificacionesCu02 entorno) throws Exception {
        montar(entorno, (referencia, real) -> real);
    }

    private void montar(EntornoNotificacionesCu02 entorno,
            BiFunction<String, NotificacionesPaciente, NotificacionesPaciente> decorar) throws Exception {
        var aplicacion = AplicacionCliente.conNotificacionesPaciente(entorno.sesiones, referencia -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            referencias.add(referencia);
            return decorar.apply(referencia, entorno.enlazar(referencia));
        });
        raiz = enEdt(() -> PanelClienteCu07Prueba.montar(aplicacion));
    }

    private void iniciarSesion(String dni) throws Exception {
        enEdt(() -> {
            var inicio = assertInstanceOf(VistaInicioSesion.class, tarjetaVisible());
            descendientes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText(dni);
            componente(inicio, JPasswordField.class).setText(CLAVE_PACIENTE);
            boton(inicio, INICIAR_SESION).doClick(0);
        });
        esperar(() -> botonVisible(tarjetaVisible(), NOTIFICACIONES).isPresent());
    }

    private VistaNotificacionesPaciente abrirNotificaciones() throws Exception {
        return enEdt(() -> {
            boton(tarjetaVisible(), NOTIFICACIONES).doClick(0);
            return componente(tarjetaVisible(), VistaNotificacionesPaciente.class);
        });
    }

    private void esperarFinDeSesion(String texto) throws Exception {
        esperar(() -> tarjetaVisible() instanceof VistaInicioSesion inicio
                && boton(inicio, INICIAR_SESION).isEnabled()
                && componente(inicio, JTextArea.class).getText().equals(texto));
    }

    private static void elegirModo(VistaNotificacionesPaciente vista, int indice) throws Exception {
        enEdt(() -> componente(vista, JComboBox.class).setSelectedIndex(indice));
    }

    private static void esperarFilas(VistaNotificacionesPaciente vista, int numero) throws Exception {
        esperar(() -> tabla(vista).getRowCount() == numero && disponible(vista));
    }

    private static void esperarMensaje(VistaNotificacionesPaciente vista, String mensaje) throws Exception {
        esperar(() -> estado(vista).getText().equals(mensaje) && disponible(vista));
    }

    private static boolean disponible(VistaNotificacionesPaciente vista) {
        return boton(vista, ACTUALIZAR).isEnabled();
    }

    private static void marcarPrimeraFila(VistaNotificacionesPaciente vista) {
        tabla(vista).setRowSelectionInterval(0, 0);
        assertEquals(Optional.of(A1.dto().idNotificacion()), vista.idSeleccionado());
        JButton marcar = boton(vista, MARCAR);
        assertTrue(marcar.isEnabled());
        marcar.doClick(0);
    }

    private static void comprobarListadoVacio(VistaNotificacionesPaciente vista, boolean pendientes) {
        assertEquals(pendientes, vista.soloPendientes());
        assertTrue(filas(vista).isEmpty());
        assertEquals(Optional.empty(), vista.idSeleccionado());
        assertFalse(boton(vista, MARCAR).isEnabled());
    }

    private static void comprobarTarjetaLimpia(VistaNotificacionesPaciente vista) {
        comprobarListadoVacio(vista, false);
        assertEquals("", detalle(vista).getText());
        assertEquals("", estado(vista).getText());
        assertFalse(disponible(vista));
    }

    private Container tarjetaVisible() {
        return Arrays.stream(raiz.getComponents()).filter(Component::isVisible)
                .map(Container.class::cast).findFirst().orElseThrow();
    }

    private static JTable tabla(VistaNotificacionesPaciente vista) {
        return componente(vista, JTable.class);
    }

    private static JTextArea detalle(VistaNotificacionesPaciente vista) {
        return descendientes(vista).filter(JScrollPane.class::isInstance).map(JScrollPane.class::cast)
                .filter(pane -> pane.getBorder() instanceof TitledBorder borde
                        && "Mensaje seleccionado".equals(borde.getTitle()))
                .map(pane -> (JTextArea) pane.getViewport().getView()).findFirst().orElseThrow();
    }

    private static JTextArea estado(VistaNotificacionesPaciente vista) {
        JTextArea detalle = detalle(vista);
        return descendientes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .filter(area -> area != detalle).findFirst().orElseThrow();
    }

    private static List<List<String>> filas(VistaNotificacionesPaciente vista) {
        JTable tabla = tabla(vista);
        return IntStream.range(0, tabla.getRowCount()).mapToObj(fila -> IntStream.range(0, tabla.getColumnCount())
                .mapToObj(columna -> (String) tabla.getValueAt(fila, columna)).toList()).toList();
    }

    private static List<String> mensajesTabla(VistaNotificacionesPaciente vista) {
        return filas(vista).stream().map(fila -> fila.get(1)).toList();
    }

    private static JButton boton(Container panel, String texto) {
        return botonVisible(panel, texto).orElseThrow();
    }

    private static Optional<JButton> botonVisible(Container panel, String texto) {
        return descendientes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> boton.isVisible() && texto.equals(boton.getText())).findFirst();
    }

    private static <T extends Component> T componente(Container panel, Class<T> tipo) {
        return descendientes(panel).filter(tipo::isInstance).map(tipo::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> descendientes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(c -> c instanceof Container hijo
                ? Stream.concat(Stream.of(c), descendientes(hijo)) : Stream.of(c));
    }

    private static void enEdt(Runnable tarea) throws Exception {
        enEdt(() -> {
            tarea.run();
            return null;
        });
    }

    private static <T> T enEdt(Callable<T> tarea) throws Exception {
        var resultado = new FutureTask<>(tarea);
        SwingUtilities.invokeLater(resultado);
        try {
            return resultado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        } catch (ExecutionException fallo) {
            if (fallo.getCause() instanceof AssertionError asercion) {
                throw asercion;
            }
            throw fallo;
        } finally {
            resultado.cancel(false);
        }
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var finalizada = new CompletableFuture<Void>();
        Timer reloj = enEdt(() -> {
            var temporizador = new Timer(10, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        finalizada.complete(null);
                    }
                } catch (RuntimeException | AssertionError fallo) {
                    finalizada.completeExceptionally(fallo);
                }
            });
            temporizador.start();
            return temporizador;
        });
        try {
            finalizada.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        } finally {
            enEdt(reloj::stop);
        }
    }

    private static void observarRespuestaTardia() throws Exception {
        var observada = new CountDownLatch(1);
        Timer reloj = enEdt(() -> {
            var temporizador = new Timer(250, evento -> observada.countDown());
            temporizador.setRepeats(false);
            temporizador.start();
            return temporizador;
        });
        try {
            assertTrue(observada.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        } finally {
            enEdt(reloj::stop);
        }
    }

    private record ContratoObservado(NotificacionesPaciente real, Consumer<List<NotificacionDto>> trasConsultar,
            Consumer<Boolean> trasMarcar) implements NotificacionesPaciente {

        @Override public List<NotificacionDto> consultarNotificaciones() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            var avisos = real.consultarNotificaciones();
            trasConsultar.accept(avisos);
            return avisos;
        }

        @Override public List<NotificacionDto> consultarNotificacionesNoLeidas() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            var avisos = real.consultarNotificacionesNoLeidas();
            trasConsultar.accept(avisos);
            return avisos;
        }

        @Override public boolean marcarComoLeida(String idNotificacion) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            boolean marcada = real.marcarComoLeida(idNotificacion);
            trasMarcar.accept(marcada);
            return marcada;
        }
    }

    private static final class Observacion implements AutoCloseable {
        private final List<String> cambios = new ArrayList<>();
        private final List<Runnable> retirar = new ArrayList<>();

        Observacion(VistaNotificacionesPaciente vista) {
            var modelo = tabla(vista).getModel();
            TableModelListener escucha = evento -> cambios.add("tabla");
            modelo.addTableModelListener(escucha);
            retirar.add(() -> modelo.removeTableModelListener(escucha));
            observar(estado(vista).getDocument(), "estado");
            observar(detalle(vista).getDocument(), "detalle");
        }

        private void observar(Document documento, String origen) {
            DocumentListener escucha = new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent evento) { cambios.add(origen); }
                @Override public void removeUpdate(DocumentEvent evento) { cambios.add(origen); }
                @Override public void changedUpdate(DocumentEvent evento) { cambios.add(origen); }
            };
            documento.addDocumentListener(escucha);
            retirar.add(() -> documento.removeDocumentListener(escucha));
        }

        @Override public void close() throws Exception {
            enEdt(() -> retirar.forEach(Runnable::run));
        }
    }
}
