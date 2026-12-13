package es.uclm.esi.iso2.persistencia;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import es.uclm.esi.iso2.modelo.HuecoAgenda;

/** Pausa la consulta después de copiar los huecos, fuera del monitor de la llamada al repositorio. */
public final class RepositorioAgendasConPausaCu16 extends RepositorioAgendasMedicos {
    private final CountDownLatch huecosCapturados = new CountDownLatch(1);
    private final CountDownLatch continuarLectura = new CountDownLatch(1);

    @Override
    public List<HuecoAgenda> listarHuecos() {
        var huecos = super.listarHuecos();
        huecosCapturados.countDown();
        try {
            if (!continuarLectura.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("La prueba no liberó la lectura del informe.");
            }
        } catch (InterruptedException fallo) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Lectura interrumpida por la prueba.", fallo);
        }
        return huecos;
    }

    public boolean esperarHuecosCapturados() throws InterruptedException {
        return huecosCapturados.await(5, TimeUnit.SECONDS);
    }

    public void liberarLectura() {
        continuarLectura.countDown();
    }
}
