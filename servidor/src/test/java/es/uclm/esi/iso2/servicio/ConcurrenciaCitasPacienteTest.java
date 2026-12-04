package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCitasPaciente.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
        ejecutarSolapadas(entorno, pacientePrimero ? paciente : reprogramar,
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
        ejecutarSolapadas(entorno, () -> entorno.paciente.solicitarCambioCita(P, id, MOTIVO),
                () -> entorno.paciente.solicitarCambioCita(P, id, "Segundo motivo"), false);
        assertEquals(MOTIVO, entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
        assertEquals(H, entorno.citas.buscarPorId(id).getIdHueco());
    }

    @Test
    void unaSegundaCancelacionPacienteNoEscribe() throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        int antes = entorno.escritura.llamadas;
        ejecutarSolapadas(entorno, () -> entorno.paciente.cancelarCita(P, id),
                () -> entorno.paciente.cancelarCita(P, id), false);
        assertEquals(antes + 3, entorno.escritura.llamadas);
        assertTrue(entorno.huecoLibre(H));
    }

    @Test
    void rechazaCancelarComoOtroPacienteTrasUnaReprogramacion() throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        int antes = entorno.escritura.llamadas;
        ejecutarSolapadas(entorno, () -> {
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
        ejecutarSolapadas(entorno, pacientePrimero ? paciente : admin,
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
        ejecutarSolapadas(entorno, pacientePrimero ? paciente : admin,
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
        List<Callable<Boolean>> accesos = List.of(
                () -> entorno.paciente.consultarCitas(P).getFirst().getEstado() == esperado,
                () -> entorno.administrativo.consultarCitasPorPaciente(P).getFirst().getEstado() == esperado,
                () -> entorno.huecoLibre(H) == !fallo,
                () -> {
                    var nueva = cu06.solicitarPruebaDiagnostica(P, "M", "RX", "Indicación", "Justificación",
                            Prioridad.ORDINARIO);
                    return cu06.consultarSolicitudesPorMedico("M").stream()
                            .filter(solicitud -> nueva.getIdSolicitud().equals(solicitud.getIdSolicitud())).count() == 1;
                });
        var iniciados = new CountDownLatch(accesos.size());
        try (var ejecutor = Executors.newFixedThreadPool(accesos.size() + 1)) {
            var cancelacion = ejecutor.submit(() -> {
                if (fallo) {
                    assertThrows(IllegalStateException.class, () -> entorno.paciente.cancelarCita(P, id));
                } else {
                    assertTrue(entorno.paciente.cancelarCita(P, id));
                }
            });
            try {
                assertTrue(escribiendo.await(5, TimeUnit.SECONDS));
                var resultados = new ArrayList<Future<Boolean>>();
                for (var acceso : accesos) {
                    resultados.add(ejecutor.submit(() -> {
                        iniciados.countDown();
                        return acceso.call();
                    }));
                }
                assertTrue(iniciados.await(5, TimeUnit.SECONDS));
                assertTrue(resultados.stream().noneMatch(Future::isDone));
                continuar.countDown();
                cancelacion.get(5, TimeUnit.SECONDS);
                for (var resultado : resultados) {
                    assertTrue(resultado.get(5, TimeUnit.SECONDS));
                }
            } finally {
                continuar.countDown();
            }
        }
        assertEquals(fallo ? MOTIVO : null, entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
    }

    private static void ejecutarSolapadas(EntornoCitasPaciente entorno, Callable<Boolean> primera,
            Callable<Boolean> segunda, boolean segundoResultado) throws Exception {
        var escribiendo = new CountDownLatch(1);
        var continuar = new CountDownLatch(1);
        var segundaIniciada = new CountDownLatch(1);
        pausarEscritura(entorno, escribiendo, continuar);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var resultadoPrimero = ejecutor.submit(primera);
            try {
                assertTrue(escribiendo.await(5, TimeUnit.SECONDS));
                var resultadoSegundo = ejecutor.submit(() -> {
                    segundaIniciada.countDown();
                    return segunda.call();
                });
                assertTrue(segundaIniciada.await(5, TimeUnit.SECONDS));
                assertFalse(resultadoSegundo.isDone());
                continuar.countDown();
                assertTrue(resultadoPrimero.get(5, TimeUnit.SECONDS));
                assertEquals(segundoResultado, resultadoSegundo.get(5, TimeUnit.SECONDS));
            } finally {
                continuar.countDown();
            }
        }
    }

    private static void pausarEscritura(EntornoCitasPaciente entorno, CountDownLatch escribiendo,
            CountDownLatch continuar) {
        entorno.escritura.pausaEnCita = () -> {
            escribiendo.countDown();
            try {
                assertTrue(continuar.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        };
    }
}
