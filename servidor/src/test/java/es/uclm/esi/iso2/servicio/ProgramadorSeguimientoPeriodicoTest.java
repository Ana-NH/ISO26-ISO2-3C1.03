package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.integracion.cu07.EntornoServicioCu07;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

class ProgramadorSeguimientoPeriodicoTest {
    private static final Duration FRECUENCIA = Duration.ofMillis(20);
    private static final Duration FRECUENCIA_LARGA = Duration.ofDays(1);
    private final EntornoServicioCu07 entorno = new EntornoServicioCu07();
    private final CountDownLatch escritura = new CountDownLatch(1);
    private final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(entorno.pacientes, TIPO::equals) {
                @Override
                public synchronized SolicitudPrueba guardar(SolicitudPrueba solicitud) {
                    var guardada = super.guardar(solicitud);
                    escritura.countDown();
                    return guardada;
                }
            };

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4})
    void cp52_constructorInvalido(int escenario) {
        switch (escenario) {
            case 0 -> assertThrows(NullPointerException.class,
                    () -> new ProgramadorSeguimientoPeriodico(null, FRECUENCIA));
            case 1 -> assertThrows(NullPointerException.class,
                    () -> new ProgramadorSeguimientoPeriodico(entorno.servicio, null));
            case 2 -> comprobarFrecuenciaInvalida(Duration.ZERO);
            case 3 -> comprobarFrecuenciaInvalida(Duration.ofSeconds(-1));
            case 4 -> comprobarFrecuenciaInvalida(Duration.ofSeconds(Long.MAX_VALUE));
            default -> throw new AssertionError(escenario);
        }
    }

    @Test
    void cp53_emiteEnPrimeraRevision() throws InterruptedException {
        var servicio = servicio(entorno.reloj);
        var plan = EntornoServicioCu07.registrar(servicio, MANANA);
        assertTrue(solicitudes.consultarPendientes().isEmpty());
        entorno.reloj.fijar(MANANA);
        try (var programador = new ProgramadorSeguimientoPeriodico(servicio, FRECUENCIA_LARGA)) {
            programador.iniciar();
            comprobarEmision(plan.getIdPrescripcion());
        }
    }

    @Test
    void cp54_emiteEnRevisionPosterior() throws InterruptedException {
        var habilitarSegunda = new CountDownLatch(1);
        var reloj = new RelojObservado(habilitarSegunda);
        var servicio = servicio(reloj);
        var plan = EntornoServicioCu07.registrar(servicio, MANANA);
        reloj.observar.set(true);
        try (var programador = new ProgramadorSeguimientoPeriodico(servicio, FRECUENCIA)) {
            try {
                programador.iniciar();
                // La demora fija asegura que, al entrar aquí, la primera pasada ya terminó.
                assertTrue(reloj.segunda.await(5, TimeUnit.SECONDS));
                assertTrue(solicitudes.consultarPendientes().isEmpty());
                reloj.fijar(MANANA);
            } finally {
                habilitarSegunda.countDown();
            }
            comprobarEmision(plan.getIdPrescripcion());
            assertTrue(reloj.lecturas.get() >= 2);
        }
    }

    @Test
    void cp55_inicioRepetido() throws InterruptedException {
        var reloj = new RelojObservado();
        var servicio = servicio(reloj);
        var plan = EntornoServicioCu07.registrar(servicio, MANANA);
        reloj.fijar(MANANA);
        reloj.observar.set(true);
        try (var programador = new ProgramadorSeguimientoPeriodico(servicio, FRECUENCIA_LARGA)) {
            programador.iniciar();
            assertTrue(reloj.primera.await(5, TimeUnit.SECONDS));
            assertDoesNotThrow(programador::iniciar);
            comprobarEmision(plan.getIdPrescripcion());
            // La API pública carece de un índice de tareas. Una segunda pasada
            // indebida se detecta si llega a leer el reloj dentro de esta ventana.
            assertFalse(reloj.segunda.await(250, TimeUnit.MILLISECONDS));
            programador.close();
            comprobarTerminacion(reloj);
            assertEquals(1, reloj.lecturas.get());
            assertEquals(1, solicitudes.consultarPendientes().size());
            assertThrows(IllegalStateException.class, programador::iniciar);
        }
    }

    @Test
    void cp56_continuaDespuesDeFalloDeRevision() throws InterruptedException {
        var reloj = new RelojObservado();
        var servicio = servicio(reloj);
        var plan = EntornoServicioCu07.registrar(servicio, MANANA);
        reloj.fijar(MANANA);
        reloj.fallarPrimera.set(true);
        reloj.observar.set(true);
        try (var programador = new ProgramadorSeguimientoPeriodico(servicio, FRECUENCIA)) {
            programador.iniciar();
            assertTrue(reloj.primera.await(5, TimeUnit.SECONDS));
            comprobarEmision(plan.getIdPrescripcion());
            assertTrue(reloj.lecturas.get() >= 2);
        }
    }

    @Test
    void cp57_cierreRepetidoCancelaSiguientesRevisiones() throws InterruptedException {
        var reloj = new RelojObservado();
        var servicio = servicio(reloj);
        EntornoServicioCu07.registrar(servicio, MANANA);
        reloj.observar.set(true);
        try (var programador = new ProgramadorSeguimientoPeriodico(servicio, FRECUENCIA)) {
            programador.iniciar();
            assertTrue(reloj.primera.await(5, TimeUnit.SECONDS));
            programador.close();
            comprobarTerminacion(reloj);
            assertDoesNotThrow(programador::close);
            reloj.fijar(MANANA);
            assertThrows(IllegalStateException.class, programador::iniciar);
            assertEquals(1, escritura.getCount(), "No debe producirse ninguna escritura");
            assertTrue(solicitudes.consultarPendientes().isEmpty());
        }
    }

    @Test
    void cp58_cierraAntesDeIniciar() {
        try (var programador = new ProgramadorSeguimientoPeriodico(entorno.servicio, FRECUENCIA)) {
            programador.close();
            assertThrows(IllegalStateException.class, programador::iniciar);
        }
    }

    private ServicioSeguimientoPeriodico servicio(RelojCu07 reloj) {
        return new ServicioSeguimientoPeriodico(entorno.planes, solicitudes, reloj, new ServicioSolicitudesMedico(solicitudes));
    }

    private void comprobarFrecuenciaInvalida(Duration frecuencia) {
        assertThrows(IllegalArgumentException.class,
                () -> new ProgramadorSeguimientoPeriodico(entorno.servicio, frecuencia));
    }

    private void comprobarEmision(String idPlan) throws InterruptedException {
        assertTrue(escritura.await(5, TimeUnit.SECONDS));
        var pendientes = solicitudes.consultarPendientes();
        assertEquals(1, pendientes.size());
        assertEquals(idSolicitud(idPlan, 1), pendientes.getFirst().getIdSolicitud());
    }

    private static void comprobarTerminacion(RelojObservado reloj) throws InterruptedException {
        Thread trabajador = reloj.trabajador;
        assertNotNull(trabajador);
        trabajador.join(Duration.ofSeconds(2));
        assertFalse(trabajador.isAlive(), "El hilo de revisión debe haber terminado");
    }

    private static final class RelojObservado extends RelojCu07 {
        private final AtomicBoolean observar = new AtomicBoolean();
        private final AtomicBoolean fallarPrimera = new AtomicBoolean();
        private final AtomicInteger lecturas = new AtomicInteger();
        private final CountDownLatch primera = new CountDownLatch(1);
        private final CountDownLatch segunda = new CountDownLatch(1);
        private final CountDownLatch habilitarSegunda;
        private volatile Thread trabajador;

        private RelojObservado() {
            this(new CountDownLatch(0));
        }

        private RelojObservado(CountDownLatch habilitarSegunda) {
            this.habilitarSegunda = habilitarSegunda;
        }

        @Override
        public Instant instant() {
            if (observar.get()) {
                int numero = lecturas.incrementAndGet();
                if (numero == 1) {
                    trabajador = Thread.currentThread();
                    primera.countDown();
                    if (fallarPrimera.get()) {
                        throw new IllegalStateException("Fallo de reloj controlado");
                    }
                } else if (numero == 2) {
                    segunda.countDown();
                    try {
                        assertTrue(habilitarSegunda.await(5, TimeUnit.SECONDS),
                                "La prueba debe habilitar la lectura de la segunda pasada");
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError("Lectura de la segunda pasada interrumpida", ex);
                    }
                }
            }
            return super.instant();
        }
    }
}
