package es.uclm.esi.iso2.persistencia;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;

/** Permite observar una escritura coordinada tras guardar la cita y antes de liberar el hueco. */
public final class RepositorioCitasConPausaCu16 extends RepositorioCitas {
    private final CountDownLatch citaCanceladaGuardada = new CountDownLatch(1);
    private final CountDownLatch continuarEscritura = new CountDownLatch(1);

    @Override
    public synchronized void guardar(Cita cita) {
        super.guardar(cita);
        if (cita.getEstado() == EstadoCita.CANCELADA) {
            citaCanceladaGuardada.countDown();
            try {
                if (!continuarEscritura.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("La prueba no liberó la escritura coordinada.");
                }
            } catch (InterruptedException fallo) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Escritura interrumpida por la prueba.", fallo);
            }
        }
    }

    public boolean esperarCancelacionGuardada() throws InterruptedException {
        return citaCanceladaGuardada.await(5, TimeUnit.SECONDS);
    }

    public void liberarEscritura() {
        continuarEscritura.countDown();
    }
}
