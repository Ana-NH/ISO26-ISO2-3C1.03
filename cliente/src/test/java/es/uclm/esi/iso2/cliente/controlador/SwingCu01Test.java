package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

final class SwingCu01Test {
    private SwingCu01Test() { }

    static void edt(Runnable tarea) throws Exception {
        SwingUtilities.invokeAndWait(tarea);
    }

    static void esperar(BooleanSupplier condicion) throws Exception {
        var lista = new CountDownLatch(1);
        var reloj = new Timer(5, evento -> {
            if (condicion.getAsBoolean()) {
                lista.countDown();
            }
        });
        edt(reloj::start);
        try {
            assertTrue(lista.await(5, TimeUnit.SECONDS), "No se alcanzó el estado esperado en Swing");
        } finally {
            edt(reloj::stop);
        }
    }

    static JButton boton(Component raiz, String texto) {
        return elementos(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText())).findFirst().orElseThrow();
    }

    static <T extends Component> List<T> elementos(Component raiz, Class<T> tipo) {
        List<T> resultado = new ArrayList<>();
        if (tipo.isInstance(raiz)) {
            resultado.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                resultado.addAll(elementos(hijo, tipo));
            }
        }
        return resultado;
    }
}
