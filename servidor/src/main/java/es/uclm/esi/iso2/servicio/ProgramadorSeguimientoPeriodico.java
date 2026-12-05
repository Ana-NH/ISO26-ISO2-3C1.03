package es.uclm.esi.iso2.servicio;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** Ejecuta las revisiones de seguimiento durante el ciclo de vida de una composición. */
public final class ProgramadorSeguimientoPeriodico implements AutoCloseable {

    private static final Logger LOGGER = System.getLogger(ProgramadorSeguimientoPeriodico.class.getName());
    private static final long ESPERA_CIERRE_SEGUNDOS = 5;

    private final ServicioSeguimientoPeriodico servicio;
    private final long frecuenciaNanos;
    private final ScheduledExecutorService ejecutor;
    private ScheduledFuture<?> tarea;

    public ProgramadorSeguimientoPeriodico(ServicioSeguimientoPeriodico servicio, Duration frecuencia) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de seguimiento es obligatorio.");
        Objects.requireNonNull(frecuencia, "La frecuencia de revisión es obligatoria.");
        if (frecuencia.isNegative() || frecuencia.isZero()) {
            throw new IllegalArgumentException("La frecuencia de revisión debe ser positiva.");
        }
        try {
            frecuenciaNanos = frecuencia.toNanos();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("La frecuencia de revisión excede el rango en nanosegundos.", ex);
        }
        ejecutor = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().name("cu07-seguimiento-periodico").factory());
    }

    /** Programa una revisión inicial inmediata y las siguientes con demora fija. */
    public synchronized void iniciar() {
        if (ejecutor.isShutdown()) {
            throw new IllegalStateException("El programador de seguimiento está cerrado.");
        }
        if (tarea == null) {
            tarea = ejecutor.scheduleWithFixedDelay(this::revisar, 0, frecuenciaNanos, TimeUnit.NANOSECONDS);
        }
    }

    private void revisar() {
        try {
            servicio.procesarOcurrenciasPendientes();
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Falló la revisión periódica de prescripciones de seguimiento.", ex);
        }
    }

    @Override
    public void close() {
        synchronized (this) {
            if (ejecutor.isShutdown()) {
                return;
            }
            if (tarea != null) {
                tarea.cancel(false);
            }
            ejecutor.shutdown();
        }
        try {
            if (!ejecutor.awaitTermination(ESPERA_CIERRE_SEGUNDOS, TimeUnit.SECONDS)) {
                ejecutor.shutdownNow();
                if (!ejecutor.awaitTermination(ESPERA_CIERRE_SEGUNDOS, TimeUnit.SECONDS)) {
                    LOGGER.log(Level.WARNING, "El programador de seguimiento no terminó dentro del plazo de cierre.");
                }
            }
        } catch (InterruptedException ex) {
            ejecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
