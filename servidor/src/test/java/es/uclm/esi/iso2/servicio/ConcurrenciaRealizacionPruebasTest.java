package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.contratos.DatosRealizacionPruebaDto;
import es.uclm.esi.iso2.contratos.RegistroRealizacionDto;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.EntornoCu10.Punto;

class ConcurrenciaRealizacionPruebasTest {
    private static final long LIMITE_SEGUNDOS = 5;
    private static final LocalDateTime FECHA_DESTINO = FECHA.minusMinutes(15);
    private final EntornoCu10 entorno = new EntornoCu10();

    @Test
    @DisplayName("CP-CON-01 · dos registros sobre la misma selección")
    void serializaRegistrosDuplicados() throws Exception {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var anterior = entorno.estado();
        var resultado = competir(registro("Primera"), registro("Segunda"));
        entorno.comprobarRegistro(anterior, resultado.primero().exito(), FECHA, "Primera");
        resultado.segundo().rechazo(IllegalStateException.class);
    }

    @Test
    @DisplayName("CP-CON-02 · registro antes de cancelación")
    void coordinaCancelacionConRegistroPrimero() throws Exception {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var anterior = entorno.estado();
        var resultado = competir(registro(null), () -> entorno.administrativa.cancelarCita(CITA));
        entorno.comprobarRegistro(anterior, resultado.primero().exito(), FECHA, null);
        resultado.segundo().rechazo(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CP-CON-03 · cancelación antes de registro")
    void coordinaCancelacionConCancelacionPrimero() throws Exception {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        var anterior = entorno.estado();
        var resultado = competir(() -> entorno.administrativa.cancelarCita(CITA), registro(null));
        assertEquals(EstadoCita.CANCELADA, resultado.primero().exito().getEstado());
        resultado.segundo().rechazo(SecurityException.class);
        assertEquals(new EntornoCu10.EstadoNegocio(
                actualizar(anterior.cita(), 6, EstadoCita.CANCELADA),
                actualizar(anterior.solicitud(), 8, SolicitudPrueba.PENDIENTE_CITACION),
                actualizar(actualizar(anterior.hueco(), 5, EstadoHueco.DISPONIBLE), 6, null),
                anterior.paciente(), null), entorno.estado());
    }

    @Test
    @DisplayName("CP-CON-04 · registro antes de reprogramación")
    void coordinaReprogramacionConRegistroPrimero() throws Exception {
        prepararDestino();
        var anterior = entorno.estado();
        var destino = entorno.estado(CITA, SOLICITUD, "H2", PACIENTE).hueco();
        var resultado = competir(registro(null), () -> entorno.administrativa.reprogramarCita(CITA, "H2"));
        entorno.comprobarRegistro(anterior, resultado.primero().exito(), FECHA, null);
        resultado.segundo().rechazo(IllegalArgumentException.class);
        assertEquals(destino, entorno.estado(CITA, SOLICITUD, "H2", PACIENTE).hueco());
    }

    @Test
    @DisplayName("CP-CON-05 · reprogramación antes de registro")
    void coordinaReprogramacionConCambioPrimero() throws Exception {
        prepararDestino();
        var anterior = entorno.estado();
        var destino = entorno.estado(CITA, SOLICITUD, "H2", PACIENTE).hueco();
        var resultado = competir(() -> entorno.administrativa.reprogramarCita(CITA, "H2"), registro(null));
        assertEquals(FECHA_DESTINO, resultado.primero().exito().getFecha());
        resultado.segundo().rechazo(IllegalStateException.class);
        assertEquals(new EntornoCu10.EstadoNegocio(
                actualizar(actualizar(actualizar(anterior.cita(), 2, FECHA_DESTINO), 5, "H2"), 6, EstadoCita.PROGRAMADA),
                anterior.solicitud(), actualizar(actualizar(anterior.hueco(), 5, EstadoHueco.DISPONIBLE), 6, null),
                anterior.paciente(), null), entorno.estado());
        assertEquals(actualizar(actualizar(destino, 5, EstadoHueco.OCUPADO), 6, CITA),
                entorno.estado(CITA, SOLICITUD, "H2", PACIENTE).hueco());
    }

    @Test
    @DisplayName("CP-CON-06 · dos registros independientes")
    void registraCitasIndependientes() throws Exception {
        entorno.base(EstadoCita.PROGRAMADA, FECHA);
        entorno.preparar("C2", "S2", "H2", OTRO_PACIENTE, OTRO_MEDICO, EstadoCita.CONFIRMADA, FECHA);
        var primera = entorno.estado();
        var segunda = entorno.estado("C2", "S2", "H2", OTRO_PACIENTE);
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_OTRO_MEDICO), IDENTIDADES);
        var resultado = competir(registro(null), () -> contrato.registrarRealizacion(
                new DatosRealizacionPruebaDto("C2", "H2", FECHA, "Segunda")));
        var dto1 = resultado.primero().exito();
        var dto2 = resultado.segundo().exito();
        assertNotEquals(dto1.idPrueba(), dto2.idPrueba());
        entorno.comprobarRegistro(primera, dto1, FECHA, null);
        assertEquals(FECHA.plusNanos(1), dto2.fechaRealizacion());
        assertEquals(new EntornoCu10.EstadoNegocio(
                actualizar(segunda.cita(), 6, EstadoCita.REALIZADA),
                actualizar(segunda.solicitud(), 8, SolicitudPrueba.REALIZADA),
                segunda.hueco(), segunda.paciente(), campos(dto2.idPrueba(), OTRO_PACIENTE,
                        METADATOS.modalidad(), DESCRIPCION, FECHA.plusNanos(1), false,
                        "C2", "S2", OTRO_MEDICO, TIPO, "Segunda")),
                entorno.estado("C2", "S2", "H2", OTRO_PACIENTE));
        assertEquals(1, entorno.realizaciones.consultarPorPaciente(OTRO_PACIENTE).size());
    }

    private Callable<RegistroRealizacionDto> registro(String texto) {
        var contrato = entorno.contrato(referencia(entorno.sesiones, DNI_MEDICO), IDENTIDADES);
        return () -> contrato.registrarRealizacion(new DatosRealizacionPruebaDto(CITA, HUECO, FECHA, texto));
    }

    private void prepararDestino() {
        entorno.base(EstadoCita.CONFIRMADA, FECHA);
        entorno.guardarHueco("H2", MEDICO, FECHA_DESTINO, EstadoHueco.DISPONIBLE, null);
    }

    private static java.util.List<Object> actualizar(java.util.List<Object> campos, int indice, Object dato) {
        var copia = new java.util.ArrayList<>(campos);
        copia.set(indice, dato);
        return copia;
    }

    private <A, B> Carrera<A, B> competir(Callable<A> primero, Callable<B> segundo) throws Exception {
        var dentro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var iniciado = new CountDownLatch(1);
        var propietario = new AtomicReference<Thread>();
        var competidor = new AtomicReference<Thread>();
        var pausar = new AtomicBoolean(true);
        entorno.intervencion = (punto, despues) -> {
            if (punto == Punto.CITA && despues && pausar.compareAndSet(true, false)) {
                propietario.set(Thread.currentThread());
                dentro.countDown();
                esperar(liberar);
            }
        };
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            var a = ejecutor.submit(() -> ejecutar(primero));
            esperar(dentro);
            var b = ejecutor.submit(() -> {
                competidor.set(Thread.currentThread());
                iniciado.countDown();
                return ejecutar(segundo);
            });
            esperar(iniciado);
            comprobarBloqueo(competidor.get(), propietario.get());
            liberar.countDown();
            return new Carrera<>(a.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS),
                    b.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        } finally {
            liberar.countDown();
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        }
    }

    private void comprobarBloqueo(Thread competidor, Thread propietario) {
        var monitor = ManagementFactory.getThreadMXBean();
        long inicio = System.nanoTime();
        long limite = Duration.ofSeconds(LIMITE_SEGUNDOS).toNanos();
        while (System.nanoTime() - inicio < limite) {
            var info = monitor.getThreadInfo(competidor.threadId());
            if (info != null && info.getThreadState() == Thread.State.BLOCKED
                    && info.getLockOwnerId() == propietario.threadId()
                    && info.getLockInfo() != null
                    && info.getLockInfo().getClassName().equals(entorno.agendas.getClass().getName())
                    && info.getLockInfo().getIdentityHashCode() == System.identityHashCode(entorno.agendas)) {
                return;
            }
            LockSupport.parkNanos(100_000);
        }
        fail("La segunda operación no esperó el monitor de agendas del primer hilo.");
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertTrue(latch.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS), "Plazo de sincronización agotado.");
        } catch (InterruptedException fallo) {
            Thread.currentThread().interrupt();
            throw new AssertionError(fallo);
        }
    }

    private static <T> Resultado<T> ejecutar(Callable<T> accion) throws Exception {
        try {
            return new Resultado<>(accion.call(), null);
        } catch (RuntimeException error) {
            return new Resultado<>(null, error);
        }
    }

    private record Carrera<A, B>(Resultado<A> primero, Resultado<B> segundo) { }

    private record Resultado<T>(T valor, RuntimeException error) {
        T exito() {
            assertNull(error);
            assertNotNull(valor);
            return valor;
        }

        void rechazo(Class<? extends RuntimeException> tipo) {
            assertNull(valor);
            assertNotNull(error);
            assertEquals(tipo, error.getClass());
        }
    }
}
