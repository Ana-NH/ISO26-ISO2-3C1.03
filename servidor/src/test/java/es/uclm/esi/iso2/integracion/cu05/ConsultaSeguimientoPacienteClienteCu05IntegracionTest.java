package es.uclm.esi.iso2.integracion.cu05;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.*;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;

import javax.swing.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.configuracion.PanelClienteCu07Prueba;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas.ConSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.NotificacionesPacienteAdaptador;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class ConsultaSeguimientoPacienteClienteCu05IntegracionTest {

    private static final String A = "12345678A";
    private static final String B = "87654321B";
    private static final String C = "44332211C";
    private static final String MEDICO = "MEDICO-DEMO";
    private static final String PROPIO = "RX-CU05";
    private static final String AJENO = "ECO-CU05";
    private static final String OTRO_PROPIO = "RM-CU05";
    private static final String SEGUIMIENTOS = "Seguimientos";
    private static final String ACTUALIZAR = "Actualizar";
    private static final String INICIAR = "Iniciar sesión";
    private static final String VOLVER = "Volver al área del paciente";
    private static final LocalDate DIA = LocalDate.of(2026, 3, 7);
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Duration FRECUENCIA = Duration.ofMillis(5);

    private final Reloj reloj = new Reloj();
    private final ServicioSesiones sesiones = new ServicioSesiones((dni, clave) -> {
        if (!"prueba".equals(clave)) {
            return null;
        }
        return switch (dni) {
            case A, B, C -> Rol.PACIENTE;
            case MEDICO -> Rol.MEDICO;
            default -> null;
        };
    });
    private final List<String> enlaces = new CopyOnWriteArrayList<>();
    private JPanel raiz;

    @Test
    @DisplayName("INT01 / NAV03 · referencia real, acceso y contenido propio")
    void accesoYConsultaReal() throws Exception {
        try (var flujo = flujo(2)) {
            alta(flujo, A);
            prescribir(flujo, A, PROPIO, DIA.plusDays(1), 5);
            var real = new SesionesObservadas();
            montar(AplicacionCliente.conConsultaSeguimientoPaciente(real, enlazar(flujo)));
            iniciar(A);
            var vista = abrir(1);
            assertEquals(List.of(real.referencia.get()), enlaces);
            assertEquals(A, sesiones.admitirPaciente(enlaces.getFirst()).orElseThrow().dni());
            enEdt(() -> {
                assertEquals(-1, planes(vista).getSelectedRow());
                assertEquals(PROPIO, planes(vista).getValueAt(0, 0));
                assertEquals("08/03/2026", planes(vista).getValueAt(0, 1));
                assertEquals("Cada día", planes(vista).getValueAt(0, 2));
                assertEquals(5, planes(vista).getValueAt(0, 3));
            });
            seleccionar(vista, 1);
            enEdt(() -> {
                assertEquals("08/03/2026", pagina(vista).getValueAt(0, 1));
                assertEquals("Sin solicitud disponible", pagina(vista).getValueAt(0, 2));
            });
        }
    }

    @Test
    @DisplayName("INT02 · paginación real con páginas de dos ocurrencias")
    void paginacionReal() throws Exception {
        try (var flujo = flujo(2)) {
            alta(flujo, A);
            prescribir(flujo, A, PROPIO, DIA.plusDays(1), 5);
            montarReal(flujo);
            iniciar(A);
            var vista = abrir(1);
            seleccionar(vista, 1);
            enEdt(() -> assertTrue(texto(vista, "Mostradas 1–2 de 5")));
            pulsar(vista, "Siguiente");
            esperarPagina(vista, 3);
            enEdt(() -> assertTrue(texto(vista, "Mostradas 3–4 de 5")));
            pulsar(vista, "Siguiente");
            esperarPagina(vista, 5);
            enEdt(() -> {
                assertTrue(texto(vista, "Mostradas 5–5 de 5"));
                assertFalse(boton(vista, "Siguiente").isEnabled());
            });
            pulsar(vista, "Anterior");
            esperarPagina(vista, 3);
            enEdt(() -> assertTrue(texto(vista, "Mostradas 3–4 de 5")));
        }
    }

    @Test
    @DisplayName("INT03 · emisión CU07, agenda CU13 y realización CU10 observadas desde Swing")
    void evolucionReal() throws Exception {
        try (var flujo = flujo(2)) {
            alta(flujo, A);
            var fecha = DIA.plusDays(1);
            String plan = prescribir(flujo, A, PROPIO, fecha, 3);
            montarReal(flujo);
            iniciar(A);
            var vista = abrir(1);
            seleccionar(vista, 1);
            comprobarFila(vista, "Sin solicitud disponible", "—", "—");

            reloj.fijar(fecha.atTime(8, 0));
            flujo.iniciar();
            esperarBarrera(reloj.pasadas);
            String solicitud = "SOL-SEG-" + plan + "-1";
            assertTrue(flujo.citasConSesiones().administrativa().citas().consultarSolicitudesPendientes(A)
                    .stream().anyMatch(s -> solicitud.equals(s.idSolicitud())));
            actualizar(vista);
            comprobarFila(vista, "Pendiente de citación", "—", "—");

            var administrativa = flujo.citasConSesiones().administrativa();
            var cita = administrativa.citas().asignarCita(solicitud, hueco(flujo, fecha.atTime(10, 0)));
            actualizar(vista);
            comprobarFila(vista, "Citada", "08/03/2026 10:00 · Programada", "—");

            var reprogramada = administrativa.citas().reprogramarCita(cita.idCita(), hueco(flujo, fecha.atTime(11, 0)));
            assertEquals(cita.idCita(), reprogramada.idCita());
            actualizar(vista);
            comprobarFila(vista, "Citada", "08/03/2026 11:00 · Programada", "—");

            reloj.fijar(fecha.atTime(11, 5));
            var operacion = flujo.citasConSesiones().conRealizacionPruebas(dni -> Optional.of(MEDICO),
                    codigo -> Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.TAC, "Prueba sintética")),
                    reloj).realizacionPruebas(referencia(MEDICO));
            var seleccion = operacion.consultarCitas(fecha).getFirst();
            assertEquals(cita.idCita(), seleccion.idCita());
            operacion.registrarRealizacion(new DatosRealizacionPruebaDto(seleccion.idCita(), seleccion.idHueco(),
                    seleccion.fechaProgramada(), null));
            actualizar(vista);
            comprobarFila(vista, "Realizada", "—", "08/03/2026 11:05");
            enEdt(() -> assertEquals("08/03/2026", pagina(vista).getValueAt(0, 1)));
        }
    }

    @Test
    @DisplayName("INT04 · aislamiento con dos pacientes y un listado vacío")
    void pacientesAislados() throws Exception {
        try (var flujo = flujo(2)) {
            prepararPacientes(flujo);
            prescribir(flujo, A, OTRO_PROPIO, DIA.plusDays(2), 3);
            alta(flujo, C);
            montarReal(flujo);
            iniciar(A);
            var vista = abrir(2);
            enEdt(() -> assertEquals(Set.of(PROPIO, OTRO_PROPIO),
                    Set.of(planes(vista).getValueAt(0, 0), planes(vista).getValueAt(1, 0))));
            seleccionar(vista, 1);
            cerrarSesion();
            enEdt(() -> assertEquals(0, pagina(vista).getRowCount()));
            iniciar(B);
            assertSame(vista, abrir(1));
            enEdt(() -> assertEquals(AJENO, planes(vista).getValueAt(0, 0)));
            cerrarSesion();
            iniciar(C);
            abrir(0);
            enEdt(() -> {
                assertTrue(texto(vista, "No tiene seguimientos"));
                assertEquals(0, pagina(vista).getRowCount());
            });
        }
    }

    @Test
    @DisplayName("INT05 · la página real retenida de A no sustituye los datos de B")
    void cambioDeSesion() throws Exception {
        verificarRespuestaTardia(true);
    }

    @Test
    @DisplayName("INT06 · revocación real y retorno al inicio")
    void revocacionReal() throws Exception {
        try (var flujo = flujo(2)) {
            alta(flujo, A);
            prescribir(flujo, A, PROPIO, DIA, 3);
            montarReal(flujo);
            iniciar(A);
            var vista = abrir(1);
            seleccionar(vista, 1);
            sesiones.cerrarSesion(enlaces.getFirst());
            pulsar(vista, ACTUALIZAR);
            esperar(() -> visible() instanceof VistaInicioSesion && boton(visible(), INICIAR).isEnabled());
            enEdt(() -> {
                assertEquals(0, planes(vista).getRowCount());
                assertEquals(0, pagina(vista).getRowCount());
                assertFalse(opcion(visible(), SEGUIMIENTOS));
                assertTrue(texto(visible(), "Vuelva a iniciar sesión."));
            });
            assertTrue(sesiones.admitirPaciente(enlaces.getFirst()).isEmpty());
        }
    }

    @Test
    @DisplayName("INT07 · una respuesta retenida no rellena la tarjeta reabierta")
    void reaperturaReal() throws Exception {
        verificarRespuestaTardia(false);
    }

    @ParameterizedTest(name = "INT08 · factoría {0}")
    @ValueSource(strings = {"anterior", "específica", "ampliada"})
    void composicionesCompatibles(String montaje) throws Exception {
        try (var flujo = flujo(2)) {
            prepararPacientes(flujo);
            var citas = flujo.citasConSesiones();
            AplicacionCliente aplicacion = switch (montaje) {
                case "anterior" -> AplicacionCliente.conCitasPaciente(sesiones, citas::citasPaciente, null, null, null, null);
                case "específica" -> AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, enlazar(flujo));
                case "ampliada" -> {
                    var notificaciones = new AlmacenNotificacionesDoble(List.of());
                    yield AplicacionCliente.conCitasPaciente(sesiones, citas::citasPaciente, null, null, null, null,
                            null, null, null, null, null, null, null,
                            ref -> NotificacionesPacienteAdaptador.paraSesion(sesiones, ref, notificaciones), enlazar(flujo));
                }
                default -> throw new AssertionError(montaje);
            };
            montar(aplicacion);
            iniciar(A);
            enEdt(() -> {
                assertEquals(!montaje.equals("anterior"), opcion(visible(), SEGUIMIENTOS));
                assertEquals(!montaje.equals("específica"), opcion(visible(), "Mis citas"));
                assertEquals(montaje.equals("ampliada"), opcion(visible(), "Notificaciones"));
            });
            if (!montaje.equals("anterior")) {
                seleccionar(abrir(1), 1);
            }
            cerrarSesion();
        }
    }

    @ParameterizedTest(name = "AUT02 · fallo de enlace {0}")
    @ValueSource(strings = {"nulo", "argumento", "técnico"})
    void revocaReferenciaProvisional(String fallo) throws Exception {
        var observada = new SesionesObservadas();
        montar(AplicacionCliente.conConsultaSeguimientoPaciente(observada, referencia -> {
            enlaces.add(referencia);
            return switch (fallo) {
                case "nulo" -> null;
                case "argumento" -> throw new IllegalArgumentException("detalle confidencial");
                case "técnico" -> throw new IllegalStateException("detalle confidencial");
                default -> throw new AssertionError(fallo);
            };
        }));
        pulsarCredenciales(A);
        esperar(() -> observada.revocadas.size() == 1 && visible() instanceof VistaInicioSesion
                && opcion(visible(), INICIAR) && boton(visible(), INICIAR).isEnabled());
        assertEquals(List.of(observada.referencia.get()), enlaces);
        assertEquals(enlaces, observada.revocadas);
        assertTrue(sesiones.admitirPaciente(enlaces.getFirst()).isEmpty());
        enEdt(() -> {
            assertFalse(opcion(visible(), SEGUIMIENTOS));
            assertTrue(texto(visible(), "No se ha podido completar el inicio de sesión."));
            assertFalse(texto(visible(), "detalle confidencial"));
        });
    }

    private void verificarRespuestaTardia(boolean cambiarPaciente) throws Exception {
        var primera = new AtomicBoolean(true);
        var entrada = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var entregada = new CountDownLatch(1);
        try (var flujo = flujo(2)) {
            prepararPacientes(flujo);
            montar(AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, ref -> {
                var real = enlazar(flujo).apply(ref);
                return new ConsultaSeguimientoPaciente() {
                    @Override public List<SeguimientoPacienteDto> consultarSeguimientos() {
                        return real.consultarSeguimientos();
                    }

                    @Override public Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String id, int desde) {
                        var resultado = real.consultarOcurrencias(id, desde);
                        if (primera.compareAndSet(true, false)) {
                            entrada.countDown();
                            try {
                                esperarBarrera(liberar);
                            } finally {
                                entregada.countDown();
                            }
                        }
                        return resultado;
                    }
                };
            }));
            iniciar(A);
            var vista = abrir(1);
            enEdt(() -> planes(vista).setRowSelectionInterval(0, 0));
            esperarBarrera(entrada);
            if (cambiarPaciente) {
                cerrarSesion();
                iniciar(B);
            } else {
                pulsar(vista, VOLVER);
            }
            assertSame(vista, abrir(1));
            enEdt(() -> {
                assertEquals(-1, planes(vista).getSelectedRow());
                assertEquals(0, pagina(vista).getRowCount());
                assertEquals(cambiarPaciente ? AJENO : PROPIO, planes(vista).getValueAt(0, 0));
            });
            liberar.countDown();
            esperarBarrera(entregada);
            actualizar(vista);
            enEdt(() -> {
                assertEquals(-1, planes(vista).getSelectedRow());
                assertEquals(0, pagina(vista).getRowCount());
                assertEquals(cambiarPaciente ? AJENO : PROPIO, planes(vista).getValueAt(0, 0));
            });
            if (cambiarPaciente) {
                assertEquals(2, enlaces.size());
                assertNotEquals(enlaces.getFirst(), enlaces.getLast());
                assertTrue(sesiones.admitirPaciente(enlaces.getFirst()).isEmpty());
            }
        } finally {
            liberar.countDown();
        }
    }

    private ConSeguimientoPeriodico flujo(int maximo) {
        return ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                () -> Optional.of(MEDICO), Set.of(PROPIO, AJENO, OTRO_PROPIO)::contains, sesiones,
                dni -> MEDICO.equals(dni) ? Optional.of(MEDICO) : Optional.empty(), reloj, FRECUENCIA, maximo);
    }

    private void prepararPacientes(ConSeguimientoPeriodico flujo) {
        alta(flujo, A);
        alta(flujo, B);
        prescribir(flujo, A, PROPIO, DIA.plusDays(1), 5);
        prescribir(flujo, B, AJENO, DIA.plusDays(2), 3);
    }

    private static void alta(ConSeguimientoPeriodico flujo, String dni) {
        flujo.citasConSesiones().administrativa().pacientes().darAltaPaciente(dni,
                new DatosPacienteDto("Nombre", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "cu05@example.test"));
    }

    private String prescribir(ConSeguimientoPeriodico flujo, String dni, String tipo, LocalDate inicio, int cantidad) {
        return flujo.seguimientoPeriodico(referencia(MEDICO)).prescribirSeguimientoPeriodico(
                new DatosPrescripcionSeguimientoDto(dni, tipo, "indicación", "justificación", PrioridadDto.ORDINARIO,
                        inicio, 1, UnidadPeriodicidadDto.DIAS, cantidad)).idPrescripcion();
    }

    private String referencia(String dni) {
        return sesiones.abrirSesion(dni, "prueba").orElseThrow().referencia();
    }

    private static String hueco(ConSeguimientoPeriodico flujo, LocalDateTime fecha) {
        return flujo.citasConSesiones().administrativa().agendas().habilitarHuecoAgenda(MEDICO, fecha.toLocalDate(),
                fecha.toLocalTime(), fecha.plusMinutes(15).toLocalTime()).idHueco();
    }

    private Function<String, ConsultaSeguimientoPaciente> enlazar(ConSeguimientoPeriodico flujo) {
        return ref -> {
            enlaces.add(ref);
            return flujo.consultaSeguimientoPaciente(ref);
        };
    }

    private void montarReal(ConSeguimientoPeriodico flujo) throws Exception {
        montar(AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, enlazar(flujo)));
    }

    private void montar(AplicacionCliente aplicacion) throws Exception {
        raiz = enEdt(() -> PanelClienteCu07Prueba.montar(aplicacion));
    }

    private void iniciar(String dni) throws Exception {
        pulsarCredenciales(dni);
        esperar(() -> texto(visible(), "Área inicial: PACIENTE"));
    }

    private void pulsarCredenciales(String dni) throws Exception {
        enEdt(() -> {
            var inicio = assertInstanceOf(VistaInicioSesion.class, visible());
            componentes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText(dni);
            componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText("prueba");
            boton(inicio, INICIAR).doClick(0);
        });
    }

    private void cerrarSesion() throws Exception {
        enEdt(() -> boton(visible(), "Cerrar sesión").doClick(0));
        esperar(() -> visible() instanceof VistaInicioSesion && boton(visible(), INICIAR).isEnabled());
    }

    private VistaConsultaSeguimientoPaciente abrir(int cantidad) throws Exception {
        var vista = enEdt(() -> {
            boton(visible(), SEGUIMIENTOS).doClick(0);
            return componentes(visible()).filter(VistaConsultaSeguimientoPaciente.class::isInstance)
                    .map(VistaConsultaSeguimientoPaciente.class::cast).findFirst().orElseThrow();
        });
        esperar(() -> planes(vista).getRowCount() == cantidad && boton(vista, ACTUALIZAR).isEnabled());
        return vista;
    }

    private void actualizar(VistaConsultaSeguimientoPaciente vista) throws Exception {
        enEdt(() -> boton(vista, ACTUALIZAR).doClick(0));
        esperar(() -> !texto(vista, "Actualizando seguimientos"));
    }

    private static void seleccionar(VistaConsultaSeguimientoPaciente vista, int primero) throws Exception {
        enEdt(() -> planes(vista).setRowSelectionInterval(0, 0));
        esperarPagina(vista, primero);
    }

    private static void esperarPagina(VistaConsultaSeguimientoPaciente vista, int primero) throws Exception {
        esperar(() -> pagina(vista).getRowCount() > 0 && Integer.valueOf(primero).equals(pagina(vista).getValueAt(0, 0))
                && !texto(vista, "Cargando ocurrencias"));
    }

    private static void comprobarFila(VistaConsultaSeguimientoPaciente vista, String solicitud, String cita,
            String realizacion) throws Exception {
        enEdt(() -> {
            assertEquals(solicitud, pagina(vista).getValueAt(0, 2));
            assertEquals(cita, pagina(vista).getValueAt(0, 3));
            assertEquals(realizacion, pagina(vista).getValueAt(0, 4));
        });
    }

    private static JTable planes(Container raiz) {
        return tabla(raiz, "Código del tipo de prueba");
    }

    private static JTable pagina(Container raiz) {
        return tabla(raiz, "N.º de ocurrencia");
    }

    private static JTable tabla(Container raiz, String columna) {
        return componentes(raiz).filter(JTable.class::isInstance).map(JTable.class::cast)
                .filter(tabla -> columna.equals(tabla.getColumnName(0))).findFirst().orElseThrow();
    }

    private Container visible() {
        return (Container) Arrays.stream(raiz.getComponents()).filter(Component::isVisible).findFirst().orElseThrow();
    }

    private static Stream<Component> componentes(Container raiz) {
        return Arrays.stream(raiz.getComponents()).flatMap(c -> c instanceof Container hijo
                ? Stream.concat(Stream.of(c), componentes(hijo)) : Stream.of(c));
    }

    private static JButton boton(Container raiz, String nombre) {
        return componentes(raiz).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(b -> b.isVisible() && nombre.equals(b.getText())).findFirst().orElseThrow();
    }

    private static boolean opcion(Container raiz, String nombre) {
        return componentes(raiz).filter(JButton.class::isInstance).map(JButton.class::cast)
                .anyMatch(b -> b.isVisible() && nombre.equals(b.getText()));
    }

    private static boolean texto(Container raiz, String fragmento) {
        return componentes(raiz).anyMatch(componente -> {
            String contenido = switch (componente) {
                case JLabel etiqueta -> etiqueta.getText();
                case javax.swing.JTextArea area -> area.getText();
                default -> null;
            };
            return contenido != null && contenido.contains(fragmento);
        });
    }

    private static void pulsar(Container raiz, String accion) throws Exception {
        enEdt(() -> boton(raiz, accion).doClick(0));
    }

    private static void enEdt(Runnable accion) throws Exception {
        enEdt(() -> { accion.run(); return null; });
    }

    private static <T> T enEdt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException error) {
            if (error.getCause() instanceof AssertionError asercion) {
                throw asercion;
            }
            throw error;
        } finally {
            tarea.cancel(false);
        }
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        var listo = new CompletableFuture<Void>();
        Timer reloj = enEdt(() -> {
            var timer = new Timer(10, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        listo.complete(null);
                    }
                } catch (RuntimeException | AssertionError error) {
                    listo.completeExceptionally(error);
                }
            });
            timer.start();
            return timer;
        });
        try {
            listo.get(5, TimeUnit.SECONDS);
        } finally {
            enEdt(reloj::stop);
        }
    }

    private static void esperarBarrera(CountDownLatch barrera) {
        try {
            assertTrue(barrera.await(5, TimeUnit.SECONDS), "No se alcanzó la fase esperada");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private final class SesionesObservadas implements GestionSesiones {
        private final AtomicReference<String> referencia = new AtomicReference<>();
        private final List<String> revocadas = new CopyOnWriteArrayList<>();

        @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
            var acceso = sesiones.abrirSesion(dni, clave);
            acceso.ifPresent(sesion -> referencia.set(sesion.referencia()));
            return acceso;
        }

        @Override public void cerrarSesion(String referencia) {
            sesiones.cerrarSesion(referencia);
            revocadas.add(referencia);
        }
    }

    private static final class Reloj extends Clock {
        private final AtomicReference<Instant> instante = new AtomicReference<>(DIA.atStartOfDay(MADRID).toInstant());
        private final CountDownLatch pasadas = new CountDownLatch(2);

        @Override public ZoneId getZone() { return MADRID; }

        @Override public Clock withZone(ZoneId zona) { return Clock.fixed(instante.get(), zona); }

        @Override public Instant instant() {
            if (Thread.currentThread().getName().equals("cu07-seguimiento-periodico")) {
                pasadas.countDown();
            }
            return instante.get();
        }

        private void fijar(LocalDateTime local) { instante.set(local.atZone(MADRID).toInstant()); }
    }
}
