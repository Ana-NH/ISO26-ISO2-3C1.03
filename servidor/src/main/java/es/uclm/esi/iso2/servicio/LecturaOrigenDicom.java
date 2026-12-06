package es.uclm.esi.iso2.servicio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.LongSupplier;

import es.uclm.esi.iso2.contratos.ErrorInformesImagenes;
import es.uclm.esi.iso2.integracion.OrigenImagenesDicom;
import es.uclm.esi.iso2.persistencia.RepositorioImagenesMedicas;

import static es.uclm.esi.iso2.contratos.CodigoErrorInformesImagenes.*;

final class LecturaOrigenDicom {
    private static final long PLAZO = TimeUnit.SECONDS.toNanos(5);

    private final OrigenImagenesDicom origen;
    private final LongSupplier nanos;
    private final Semaphore capacidad = new Semaphore(2);

    LecturaOrigenDicom(OrigenImagenesDicom origen, LongSupplier nanos) {
        this.origen = Objects.requireNonNull(origen);
        this.nanos = Objects.requireNonNull(nanos);
    }

    byte[] leer(String referencia, String proveedorEsperado) {
        long inicio = nanos.getAsLong();
        if (!capacidad.tryAcquire()) {
            throw new ErrorInformesImagenes(LIMITE_SUPERADO);
        }
        var tarea = new FutureTask<>(() -> leerAcotado(referencia, proveedorEsperado, inicio));
        try {
            Thread.startVirtualThread(() -> {
                try {
                    tarea.run();
                } finally {
                    capacidad.release();
                }
            });
        } catch (RuntimeException fallo) {
            capacidad.release();
            throw new ErrorInformesImagenes(ORIGEN_NO_DISPONIBLE);
        }
        try {
            return tarea.get(PLAZO, TimeUnit.NANOSECONDS);
        } catch (InterruptedException fallo) {
            tarea.cancel(true);
            Thread.currentThread().interrupt();
            throw new ErrorInformesImagenes(ORIGEN_NO_DISPONIBLE);
        } catch (TimeoutException fallo) {
            tarea.cancel(true);
            throw new ErrorInformesImagenes(ORIGEN_NO_DISPONIBLE);
        } catch (ExecutionException fallo) {
            if (fallo.getCause() instanceof ErrorInformesImagenes error) {
                throw error;
            }
            throw new ErrorInformesImagenes(ORIGEN_NO_DISPONIBLE);
        }
    }

    private byte[] leerAcotado(String referencia, String proveedorEsperado, long inicio) throws IOException {
        try (var entrada = origen.abrir(referencia)) {
            if (!proveedorEsperado.equals(entrada.proveedor())) {
                throw new ErrorInformesImagenes(ACCESO_DENEGADO);
            }
            int maximo = RepositorioImagenesMedicas.MAX_BYTES_OBJETO;
            var salida = new ByteArrayOutputStream();
            byte[] bloque = new byte[8192];
            while (true) {
                comprobarPlazo(inicio);
                int solicitado = Math.min(bloque.length, maximo - salida.size() + 1);
                int leidos = entrada.contenido().read(bloque, 0, solicitado);
                comprobarPlazo(inicio);
                if (leidos == -1) {
                    return salida.toByteArray();
                }
                if (leidos <= 0 || leidos > solicitado) {
                    throw new IOException("Lectura incompleta del origen.");
                }
                if (leidos > maximo - salida.size()) {
                    throw new ErrorInformesImagenes(LIMITE_SUPERADO);
                }
                salida.write(bloque, 0, leidos);
            }
        }
    }

    private void comprobarPlazo(long inicio) {
        if (nanos.getAsLong() - inicio >= PLAZO) {
            throw new ErrorInformesImagenes(ORIGEN_NO_DISPONIBLE);
        }
    }
}
