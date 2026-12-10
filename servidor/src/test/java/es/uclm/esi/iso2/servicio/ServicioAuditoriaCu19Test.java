package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.CONFIRMADO;
import static es.uclm.esi.iso2.contratos.CodigoErrorAuditoria.LECTURA_NO_DISPONIBLE;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.CU09_CREAR_INFORME;
import static es.uclm.esi.iso2.contratos.OrigenAuditoria.USUARIO;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.EXITO;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.INFORME;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.ErrorAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.modelo.EventoAuditoria;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoria;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoriaEnMemoria;

class ServicioAuditoriaCu19Test {
    private static final Instant INSTANTE = Instant.parse("2026-03-20T09:00:00Z");
    private static final int SEGUNDOS_POR_PUERTA = 5;

    @Test
    @DisplayName("RS-01 instantaneasIndependientes")
    void instantaneasIndependientes() {
        var almacen = new RepositorioEventosAuditoriaEnMemoria();
        var otro = new RepositorioEventosAuditoriaEnMemoria();
        var servicio = new ServicioAuditoria(almacen);
        var vacia = almacen.instantanea();
        var dtoVacia = servicio.instantanea();

        var a = almacen.anexar(hecho("A"));
        var b = almacen.anexar(hecho("B"));
        var intermedia = almacen.instantanea();
        var dtoIntermedia = servicio.instantanea();
        var c = almacen.anexar(hecho("C"));
        var independiente = otro.anexar(hecho("D"));

        assertEquals(List.of(), vacia);
        assertEquals(List.of(), dtoVacia);
        assertEquals(new EventoAuditoria(1, hecho("A")), a);
        assertEquals(new EventoAuditoria(2, hecho("B")), b);
        assertEquals(new EventoAuditoria(3, hecho("C")), c);
        assertEquals(new EventoAuditoria(1, hecho("D")), independiente);
        assertEquals(List.of(a, b), intermedia);
        assertEquals(List.of(a, b, c), almacen.instantanea());
        assertEquals(List.of(esperado(1, "A"), esperado(2, "B")), dtoIntermedia);
        var dtoFinal = servicio.instantanea();
        assertEquals(List.of(esperado(1, "A"), esperado(2, "B"), esperado(3, "C")), dtoFinal);
        assertEquals(List.of(independiente), otro.instantanea());

        assertThrows(UnsupportedOperationException.class, () -> vacia.add(a));
        assertThrows(UnsupportedOperationException.class, () -> intermedia.removeFirst());
        assertThrows(UnsupportedOperationException.class, () -> almacen.instantanea().set(0, b));
        assertThrows(UnsupportedOperationException.class, () -> dtoVacia.add(esperado(1, "A")));
        assertThrows(UnsupportedOperationException.class, () -> dtoIntermedia.set(0, esperado(1, "X")));
        assertThrows(UnsupportedOperationException.class, dtoFinal::clear);
        assertEquals(new EstadoAuditoria(0, 0), servicio.estado());
    }

    @ParameterizedTest(name = "RS-02 {0}")
    @MethodSource
    void secuenciaDeFalloYDesbordamiento(String variante, boolean desbordamiento) throws IllegalAccessException {
        var almacen = new RepositorioEventosAuditoriaEnMemoria();
        var a = hecho("A");
        var b = hecho("B");
        if (desbordamiento) {
            prepararUltimaSecuencia(almacen);
            var ultimo = almacen.anexar(a);
            assertEquals(new EventoAuditoria(Long.MAX_VALUE, a), ultimo);
            assertThrows(ArithmeticException.class, () -> almacen.anexar(b));
            assertEquals(List.of(ultimo), almacen.instantanea());
            assertThrows(ArithmeticException.class, () -> almacen.anexar(hecho("C")));
            assertEquals(List.of(ultimo), almacen.instantanea());
        } else {
            var primero = almacen.anexar(a);
            assertEquals(new EventoAuditoria(1, a), primero);
            assertThrows(NullPointerException.class, () -> almacen.anexar(null));
            assertEquals(List.of(primero), almacen.instantanea());
            var segundo = almacen.anexar(b);
            assertEquals(new EventoAuditoria(2, b), segundo);
            assertEquals(List.of(primero, segundo), almacen.instantanea());
        }
    }

    private static Stream<Arguments> secuenciaDeFalloYDesbordamiento() {
        return Stream.of(Arguments.of("hecho-nulo", false), Arguments.of("limite-Long.MAX_VALUE", true));
    }

    private static void prepararUltimaSecuencia(RepositorioEventosAuditoriaEnMemoria almacen)
            throws IllegalAccessException {
        try {
            var campo = almacen.getClass().getDeclaredField("ultimaSecuencia");
            assertTrue(campo.trySetAccessible(), "RS-02 requiere acceso a ultimaSecuencia para preparar el límite");
            campo.setLong(almacen, Long.MAX_VALUE - 1);
        } catch (NoSuchFieldException renombrado) {
            fail("RS-02: revisar la costura de reflexión ultimaSecuencia", renombrado);
        }
    }

    @Test
    @DisplayName("RS-03 anexadosConcurrentes")
    void anexadosConcurrentes() {
        assertTimeout(Duration.ofSeconds(15), () -> {
            int escritores = 8;
            var almacen = new RepositorioEventosAuditoriaEnMemoria();
            var arranque = new CyclicBarrier(escritores + 1);
            var primeraEscritura = new AtomicBoolean(true);
            var primeroPublicado = new CountDownLatch(1);
            var continuar = new CountDownLatch(1);
            var ejecutor = Executors.newFixedThreadPool(escritores);
            var futuros = new ArrayList<Future<EventoAuditoria>>();
            var hechos = LongStream.rangeClosed(1, escritores).mapToObj(numero -> hecho("IN-" + numero)).toList();
            try {
                for (var hecho : hechos) {
                    futuros.add(ejecutor.submit(() -> {
                        arranque.await(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS);
                        // Cualquier escritor puede publicar primero. Los demás compiten después de la lectura.
                        if (primeraEscritura.getAndSet(false)) {
                            var evento = almacen.anexar(hecho);
                            primeroPublicado.countDown();
                            return evento;
                        }
                        assertTrue(continuar.await(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS), "lectura intermedia");
                        return almacen.anexar(hecho);
                    }));
                }

                arranque.await(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS);
                assertTrue(primeroPublicado.await(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS), "primera publicación");
                var intermedia = almacen.instantanea();
                continuar.countDown();

                var confirmaciones = new ArrayList<EventoAuditoria>();
                for (int i = 0; i < escritores; i++) {
                    var confirmado = futuros.get(i).get(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS);
                    assertEquals(hechos.get(i), confirmado.hecho());
                    confirmaciones.add(confirmado);
                }
                var finalDelLote = almacen.instantanea();
                assertEquals(LongStream.rangeClosed(1, escritores).boxed().toList(),
                        finalDelLote.stream().map(EventoAuditoria::secuencia).toList());
                assertEquals(finalDelLote, confirmaciones.stream()
                        .sorted(Comparator.comparingLong(EventoAuditoria::secuencia)).toList());
                assertEquals(List.of(finalDelLote.getFirst()), intermedia);
                assertThrows(UnsupportedOperationException.class, intermedia::clear);
            } finally {
                continuar.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(SEGUNDOS_POR_PUERTA, TimeUnit.SECONDS), "cierre de escritores");
            }
        });
    }

    @ParameterizedTest(name = "RS-04 {0}")
    @MethodSource
    void preparacionUnaVez(String variante, Supplier<HechoAuditoria> preparar, boolean confirmado) {
        var puerto = new RepositorioObservado();
        var servicio = new ServicioAuditoria(puerto);
        var evaluaciones = new AtomicInteger();
        assertEquals(new EstadoAuditoria(0, 0), servicio.estado());

        assertEquals(confirmado, servicio.registrar(() -> {
            evaluaciones.incrementAndGet();
            return preparar.get();
        }));

        assertEquals(1, evaluaciones.get());
        assertEquals(confirmado ? 1 : 0, puerto.anexos);
        assertEquals(0, puerto.lecturas);
        assertEquals(confirmado ? List.of(new EventoAuditoria(1, hecho("A"))) : List.of(), puerto.real.instantanea());
        assertEquals(new EstadoAuditoria(confirmado ? 0 : 1, 0), servicio.estado());
    }

    private static Stream<Arguments> preparacionUnaVez() {
        return Stream.of(
                preparacion("proveedor-valido", () -> hecho("A"), true),
                preparacion("proveedor-devuelve-nulo", () -> null, false),
                preparacion("proveedor-lanza", () -> { throw new IllegalStateException("proveedor de prueba"); }, false),
                preparacion("reloj-lanza", () -> hecho(relojAveriado(ZoneOffset.UTC).instant(), "A"), false),
                preparacion("hecho-invalido", () -> hecho("ID inválido"), false));
    }

    private static Arguments preparacion(String variante, Supplier<HechoAuditoria> fn, boolean confirmado) {
        return Arguments.of(variante, fn, confirmado);
    }

    private static Clock relojAveriado(ZoneId zona) {
        return new Clock() {
            @Override public ZoneId getZone() { return zona; }
            @Override public Clock withZone(ZoneId otraZona) { return relojAveriado(otraZona); }
            @Override public Instant instant() { throw new IllegalStateException("reloj de prueba"); }
        };
    }

    @ParameterizedTest(name = "RS-05 {0}")
    @MethodSource
    void confirmacionDelRepositorio(String variante, Function<HechoAuditoria, EventoAuditoria> anexado) {
        var puerto = new RepositorioObservado();
        puerto.anexado = anexado;
        var servicio = new ServicioAuditoria(puerto);
        var evaluaciones = new AtomicInteger();
        assertEquals(new EstadoAuditoria(0, 0), servicio.estado());

        assertFalse(servicio.registrar(() -> {
            evaluaciones.incrementAndGet();
            return hecho("A");
        }));

        assertEquals(1, evaluaciones.get());
        assertEquals(1, puerto.anexos);
        assertEquals(0, puerto.lecturas);
        assertEquals(List.of(), puerto.real.instantanea());
        assertEquals(new EstadoAuditoria(1, 0), servicio.estado());
    }

    private static Stream<Arguments> confirmacionDelRepositorio() {
        return Stream.of(
                anexado("excepcion-de-anexado", hecho -> { throw new IllegalStateException("anexado de prueba"); }),
                anexado("confirmacion-nula", hecho -> null),
                anexado("confirmacion-incoherente", hecho -> new EventoAuditoria(1, hecho("B"))));
    }

    private static Arguments anexado(String variante, Function<HechoAuditoria, EventoAuditoria> fn) {
        return Arguments.of(variante, fn);
    }

    @ParameterizedTest(name = "RS-06 {0}")
    @MethodSource
    void lecturaYProyeccionFallidas(String variante, Supplier<List<EventoAuditoria>> lectura) {
        var puerto = new RepositorioObservado();
        puerto.lectura = lectura;
        var servicio = new ServicioAuditoria(puerto);
        assertEquals(new EstadoAuditoria(0, 0), servicio.estado());

        assertLecturaIndisponible(servicio);

        assertEquals(1, puerto.lecturas);
        assertEquals(0, puerto.anexos);
        assertEquals(List.of(), puerto.real.instantanea());
        assertEquals(new EstadoAuditoria(0, 1), servicio.estado());
    }

    private static Stream<Arguments> lecturaYProyeccionFallidas() {
        return Stream.of(
                lectura("excepcion-de-lectura", () -> { throw new IllegalStateException("lectura de prueba"); }),
                lectura("lista-nula", () -> null),
                lectura("elemento-nulo", () -> {
                    var eventos = new ArrayList<EventoAuditoria>();
                    eventos.add(new EventoAuditoria(1, hecho("A")));
                    eventos.add(null);
                    return eventos;
                }));
    }

    private static Arguments lectura(String variante, Supplier<List<EventoAuditoria>> fn) {
        return Arguments.of(variante, fn);
    }

    private static void assertLecturaIndisponible(ServicioAuditoria servicio) {
        var error = assertThrows(ErrorAuditoria.class, servicio::instantanea);
        assertSame(LECTURA_NO_DISPONIBLE, error.codigo());
        assertEquals("LECTURA_NO_DISPONIBLE", error.getMessage());
        assertNull(error.getCause());
    }

    @ParameterizedTest(name = "RS-07 {0}")
    @MethodSource
    void diagnosticoYLimiteDeCaptura(String variante, boolean probarError) {
        var puerto = new RepositorioObservado();
        var servicio = new ServicioAuditoria(puerto);
        var evaluaciones = new AtomicInteger();
        assertEquals(new EstadoAuditoria(0, 0), servicio.estado());

        if (probarError) {
            var marcador = new AssertionError("marcador sintético");
            assertSame(marcador, assertThrows(AssertionError.class, () -> servicio.registrar(() -> {
                evaluaciones.incrementAndGet();
                throw marcador;
            })));
            assertEquals(1, evaluaciones.get());
            assertEquals(0, puerto.anexos);
            assertEquals(0, puerto.lecturas);
            assertEquals(List.of(), puerto.real.instantanea());
            assertEquals(new EstadoAuditoria(0, 0), servicio.estado());
        } else {
            assertFalse(servicio.registrar(() -> {
                evaluaciones.incrementAndGet();
                return null;
            }));
            assertEquals(new EstadoAuditoria(1, 0), servicio.estado());
            assertEquals(0, puerto.anexos);
            assertEquals(0, puerto.lecturas);
            assertEquals(List.of(), puerto.real.instantanea());

            puerto.lectura = () -> { throw new IllegalStateException("lectura de prueba"); };
            assertLecturaIndisponible(servicio);
            assertEquals(new EstadoAuditoria(1, 1), servicio.estado());
            assertEquals(1, puerto.lecturas);
            assertEquals(0, puerto.anexos);

            assertTrue(servicio.registrar(() -> {
                evaluaciones.incrementAndGet();
                return hecho("A");
            }));
            puerto.lectura = puerto.real::instantanea;
            assertEquals(List.of(esperado(1, "A")), servicio.instantanea());
            assertEquals(List.of(new EventoAuditoria(1, hecho("A"))), puerto.real.instantanea());
            assertEquals(2, evaluaciones.get());
            assertEquals(1, puerto.anexos);
            assertEquals(2, puerto.lecturas);
            assertEquals(new EstadoAuditoria(1, 1), servicio.estado());
        }
    }

    private static Stream<Arguments> diagnosticoYLimiteDeCaptura() {
        return Stream.of(Arguments.of("acumulacion-y-exito-posterior", false),
                Arguments.of("AssertionError-no-capturado", true));
    }

    private static HechoAuditoria hecho(String id) {
        return hecho(INSTANTE, id);
    }

    private static HechoAuditoria hecho(Instant instante, String id) {
        return new HechoAuditoria(instante, CU09_CREAR_INFORME, USUARIO, "M01", Rol.MEDICO,
                INFORME, id, null, EXITO, CONFIRMADO, null);
    }

    private static EventoAuditoriaDto esperado(long secuencia, String id) {
        return new EventoAuditoriaDto(secuencia, INSTANTE, CU09_CREAR_INFORME, USUARIO, "M01", Rol.MEDICO,
                INFORME, id, null, EXITO, CONFIRMADO, null);
    }

    private static final class RepositorioObservado implements RepositorioEventosAuditoria {
        private final RepositorioEventosAuditoriaEnMemoria real = new RepositorioEventosAuditoriaEnMemoria();
        private int anexos;
        private int lecturas;
        private Function<HechoAuditoria, EventoAuditoria> anexado = real::anexar;
        private Supplier<List<EventoAuditoria>> lectura = real::instantanea;

        @Override public EventoAuditoria anexar(HechoAuditoria hecho) {
            anexos++;
            return anexado.apply(hecho);
        }

        @Override public List<EventoAuditoria> instantanea() {
            lecturas++;
            return lectura.get();
        }
    }
}
