package es.uclm.esi.iso2.cliente;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public final class SwingCu12 {

    private SwingCu12() {
    }

    public static void enEdt(Runnable accion) throws Exception {
        enEdt(() -> {
            accion.run();
            return null;
        });
    }

    public static <T> T enEdt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException excepcion) {
            if (excepcion.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }
            throw excepcion;
        } finally {
            tarea.cancel(false);
        }
    }

    public static void esperarEnEdt(BooleanSupplier condicion) throws Exception {
        var completa = new CompletableFuture<Boolean>();
        Timer reloj = enEdt(() -> {
            Timer temporizador = new Timer(10, evento -> {
                if (condicion.getAsBoolean()) {
                    completa.complete(true);
                }
            });
            temporizador.start();
            return temporizador;
        });
        try {
            assertTrue(completa.get(5, TimeUnit.SECONDS));
        } finally {
            enEdt(reloj::stop);
        }
    }

    public static Stream<Component> componentes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(componente -> componente instanceof Container hijo
                ? Stream.concat(Stream.of(componente), componentes(hijo)) : Stream.of(componente));
    }

    public static JButton boton(Container panel, String texto) {
        return componentes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText())).findFirst().orElseThrow();
    }

    public static JTextField campo(Container panel, String texto) {
        return componentes(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText()))
                .map(etiqueta -> (JTextField) etiqueta.getLabelFor()).findFirst().orElseThrow();
    }

    public static JTextArea mensajes(Container panel) {
        return componentes(panel).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .findFirst().orElseThrow();
    }
}
