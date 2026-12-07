package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCitasPaciente.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteServiceTest.Accion;

class ConcurrenciaCitasPacienteTest {

    private static final long LIMITE_SEGUNDOS = 5;

    static Stream<Arguments> ordenes() {
        return Stream.of(Accion.values()).flatMap(accion ->
                Stream.of(false, true).map(pacientePrimero -> Arguments.of(accion, pacientePrimero)));
    }

    @ParameterizedTest
    @MethodSource("ordenes")
    void serializaReprogramacionConCadaMutacionDelPaciente(Accion accion, boolean pacientePrimero) throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        Callable<Boolean> paciente = () -> accion.ejecutar(entorno.paciente, P, id, MOTIVO);
        Callable<Boolean> reprogramar = () -> {
            if (accion == Accion.CANCELAR && pacientePrimero) {
                assertThrows(IllegalArgumentException.class, () -> entorno.administrativo.reprogramarCita(id, D));
            } else {
                entorno.administrativo.reprogramarCita(id, D);
            }
            return true;
        };
        Object monitor = accion == Accion.CANCELAR ? entorno.agendas : entorno.citas;
        ejecutarSolapadas(entorno, monitor, pacientePrimero ? paciente : reprogramar,
                pacientePrimero ? reprogramar : paciente, true);

        var finalCita = entorno.citas.buscarPorId(id);
        assertTrue(entorno.huecoLibre(H));
        assertEquals(accion == Accion.CANCELAR, entorno.huecoLibre(D));
        if (accion != Accion.CANCELAR || !pacientePrimero) {
            assertEquals(D, finalCita.getIdHueco());
            assertEquals(FECHA.atTime(10, 0), finalCita.getFecha());
        } else {
            assertEquals(H, finalCita.getIdHueco());
        }
        EstadoCita esperado = switch (accion) {
            case CANCELAR -> EstadoCita.CANCELADA;
            case CONFIRMAR -> pacientePrimero ? EstadoCita.PROGRAMADA : EstadoCita.CONFIRMADA;
            case CAMBIAR -> pacientePrimero ? EstadoCita.PROGRAMADA : EstadoCita.CAMBIO_SOLICITADO;
        };
        assertEquals(esperado, finalCita.getEstado());
        assertEquals(esperado == EstadoCita.CAMBIO_SOLICITADO ? MOTIVO : null, finalCita.getMotivoCambioPendiente());
    }

    @Test
    void conservaSoloElMotivoGanadorDeDosPeticionesConcurrentes() throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        ejecutarSolapadas(entorno, entorno.citas, () -> entorno.paciente.solicitarCambioCita(P, id, MOTIVO),
                () -> entorno.paciente.solicitarCambioCita(P, id, "Segundo motivo"), false);
        assertEquals(MOTIVO, entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
        assertEquals(H, entorno.citas.buscarPorId(id).getIdHueco());
    }

    @Test
    void unaSegundaCancelacionPacienteNoEscribe() throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        int antes = entorno.escritura.llamadas;
        ejecutarSolapadas(entorno, entorno.agendas, () -> entorno.paciente.cancelarCita(P, id),
                () -> entorno.paciente.cancelarCita(P, id), false);
        assertEquals(antes + 3, entorno.escritura.llamadas);
        assertTrue(entorno.huecoLibre(H));
    }

    @Test
    void rechazaCancelarComoOtroPacienteTrasUnaReprogramacion() throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        int antes = entorno.escritura.llamadas;
        ejecutarSolapadas(entorno, entorno.agendas, () -> {
            entorno.administrativo.reprogramarCita(id, D);
            return true;
        }, () -> entorno.paciente.cancelarCita(OTRO, id), false);
        assertEquals(antes + 3, entorno.escritura.llamadas);
        assertEquals(D, entorno.citas.buscarPorId(id).getIdHueco());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void serializaCancelacionesDeAmbosActores(boolean pacientePrimero) throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        Callable<Boolean> paciente = () -> entorno.paciente.cancelarCita(P, id);
        Callable<Boolean> admin = () -> {
            if (pacientePrimero) {
                assertThrows(IllegalArgumentException.class, () -> entorno.administrativo.cancelarCita(id));
            } else {
                assertEquals(EstadoCita.CANCELADA, entorno.administrativo.cancelarCita(id).getEstado());
            }
            return true;
        };
        ejecutarSolapadas(entorno, entorno.agendas, pacientePrimero ? paciente : admin,
                pacientePrimero ? admin : paciente, pacientePrimero);
        assertTrue(entorno.huecoLibre(H));
        assertNull(entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void serializaSolicitudDeCambioConCancelacionAdministrativa(boolean pacientePrimero) throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        Callable<Boolean> paciente = () -> entorno.paciente.solicitarCambioCita(P, id, MOTIVO);
        Callable<Boolean> admin = () -> entorno.administrativo.cancelarCita(id).getEstado() == EstadoCita.CANCELADA;
        ejecutarSolapadas(entorno, entorno.citas, pacientePrimero ? paciente : admin,
                pacientePrimero ? admin : paciente, pacientePrimero);
        assertEquals(EstadoCita.CANCELADA, entorno.citas.buscarPorId(id).getEstado());
        assertNull(entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void lasLecturasYElAltaCu06EsperanElResultadoDeLaCancelacion(boolean fallo) throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        var escribiendo = new CountDownLatch(1);
        var continuar = new CountDownLatch(1);
        pausarEscritura(entorno, escribiendo, continuar);
        if (fallo) {
            entorno.escritura.fallar(H, true);
        }
        EstadoCita esperado = fallo ? EstadoCita.CAMBIO_SOLICITADO : EstadoCita.CANCELADA;
        var cu06 = new ServicioSolicitudesMedico(entorno.solicitudes);
        List<Acceso> accesos = List.of(
                new Acceso(entorno.citas, () -> entorno.paciente.consultarCitas(P).getFirst().getEstado() == esperado),
                new Acceso(entorno.citas,
                        () -> entorno.administrativo.consultarCitasPorPaciente(P).getFirst().getEstado() == esperado),
                new Acceso(entorno.agendas, () -> entorno.huecoLibre(H) == !fallo),
                new Acceso(entorno.solicitudes, () -> {
                    var nueva = cu06.solicitarPruebaDiagnostica(P, "M", "RX", "Indicación", "Justificación",
                            Prioridad.ORDINARIO);
                    return cu06.consultarSolicitudesPorMedico("M").stream()
                            .filter(solicitud -> nueva.getIdSolicitud().equals(solicitud.getIdSolicitud())).count() == 1;
                }));
        var ejecutor = crearEjecutor(accesos.size() + 1);
        try {
            var cancelacion = iniciar(ejecutor, () -> {
                if (fallo) {
                    assertThrows(IllegalStateException.class, () -> entorno.paciente.cancelarCita(P, id));
                } else {
                    assertTrue(entorno.paciente.cancelarCita(P, id));
                }
                return true;
            });
            assertTrue(escribiendo.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            var tareas = new ArrayList<Tarea>();
            for (var acceso : accesos) {
                tareas.add(iniciar(ejecutor, acceso.operacion()));
            }
            Thread propietario = cancelacion.hilo().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
            for (int i = 0; i < accesos.size(); i++) {
                esperarContencion(tareas.get(i), propietario, accesos.get(i).monitor());
            }
            continuar.countDown();
            assertTrue(cancelacion.resultado().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            for (var tarea : tareas) {
                assertTrue(tarea.resultado().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            }
        } finally {
            continuar.countDown();
            detener(ejecutor);
        }
        assertEquals(fallo ? MOTIVO : null, entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
    }

    private static void ejecutarSolapadas(EntornoCitasPaciente entorno, Object monitor, Callable<Boolean> primera,
            Callable<Boolean> segunda, boolean segundoResultado) throws Exception {
        var escribiendo = new CountDownLatch(1);
        var continuar = new CountDownLatch(1);
        pausarEscritura(entorno, escribiendo, continuar);
        var ejecutor = crearEjecutor(2);
        try {
            var tareaPrimera = iniciar(ejecutor, primera);
            assertTrue(escribiendo.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            var tareaSegunda = iniciar(ejecutor, segunda);
            esperarContencion(tareaSegunda, tareaPrimera.hilo().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS), monitor);
            continuar.countDown();
            assertTrue(tareaPrimera.resultado().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
            assertEquals(segundoResultado, tareaSegunda.resultado().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        } finally {
            continuar.countDown();
            detener(ejecutor);
        }
    }

    private static ExecutorService crearEjecutor(int hilos) {
        return Executors.newFixedThreadPool(hilos, Thread.ofPlatform().daemon().name("cu01-concurrencia-", 1).factory());
    }

    private static void detener(ExecutorService ejecutor) throws InterruptedException {
        ejecutor.shutdownNow();
        assertTrue(ejecutor.awaitTermination(LIMITE_SEGUNDOS, TimeUnit.SECONDS), "Quedan hilos de prueba activos");
    }

    private static Tarea iniciar(ExecutorService ejecutor, Callable<Boolean> operacion) {
        var hilo = new CompletableFuture<Thread>();
        Future<Boolean> resultado = ejecutor.submit(() -> {
            hilo.complete(Thread.currentThread());
            return operacion.call();
        });
        return new Tarea(hilo, resultado);
    }

    private static void esperarContencion(Tarea tarea, Thread propietario, Object monitor) throws Exception {
        Thread competidor = tarea.hilo().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        var bean = ManagementFactory.getThreadMXBean();
        long fin = System.nanoTime() + TimeUnit.SECONDS.toNanos(LIMITE_SEGUNDOS);
        do {
            var info = bean.getThreadInfo(competidor.threadId());
            if (info != null && info.getThreadState() == Thread.State.BLOCKED
                    && info.getLockOwnerId() == propietario.threadId()
                    && info.getLockInfo() != null
                    && info.getLockInfo().getIdentityHashCode() == System.identityHashCode(monitor)
                    && info.getLockInfo().getClassName().equals(monitor.getClass().getName())) {
                return;
            }
            if (tarea.resultado().isDone()) {
                tarea.resultado().get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
                fail("La operación terminó sin contender por el monitor esperado");
            }
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        } while (System.nanoTime() < fin);
        fail("No se observó contención por " + monitor.getClass().getName());
    }

    private static void pausarEscritura(EntornoCitasPaciente entorno, CountDownLatch escribiendo,
            CountDownLatch continuar) {
        entorno.escritura.pausaEnCita = () -> {
            escribiendo.countDown();
            try {
                assertTrue(continuar.await(60, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        };
    }

    private record Acceso(Object monitor, Callable<Boolean> operacion) {
    }

    private record Tarea(CompletableFuture<Thread> hilo, Future<Boolean> resultado) {
    }
}
