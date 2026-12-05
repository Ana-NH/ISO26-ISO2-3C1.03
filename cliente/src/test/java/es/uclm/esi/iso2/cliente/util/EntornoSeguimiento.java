package es.uclm.esi.iso2.cliente.util;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.swing.*;
import javax.swing.text.JTextComponent;

import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico.EntradaFormulario;
import es.uclm.esi.iso2.contratos.*;

import static org.junit.jupiter.api.Assertions.*;

public final class EntornoSeguimiento {
    public static final EntradaFormulario F = new EntradaFormulario("12345678Z", "ECO", "Control ficticio",
            "Seguimiento de prueba", PrioridadDto.ORDINARIO, "2027-01-31", "1", UnidadPeriodicidadDto.MESES, "3");
    public static final EntradaFormulario VACIO = new EntradaFormulario("", "", "", "", null, "", "", null, "");

    private EntornoSeguimiento() { }

    public static <T> T edt(Supplier<T> tarea) {
        assertFalse(SwingUtilities.isEventDispatchThread(), "La espera debe realizarse fuera del EDT");
        FutureTask<T> futuro = new FutureTask<>(tarea::get);
        SwingUtilities.invokeLater(futuro);
        try {
            return futuro.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            futuro.cancel(false);
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof AssertionError error) {
                throw error;
            }
            throw new AssertionError(ex.getCause());
        } catch (TimeoutException ex) {
            futuro.cancel(false);
            throw new AssertionError("El EDT no respondió", ex);
        }
    }

    public static void enEdt(Runnable tarea) {
        edt(() -> {
            tarea.run();
            return null;
        });
    }

    public static void esperar(CountDownLatch senal) {
        assertFalse(SwingUtilities.isEventDispatchThread(), "La espera debe realizarse fuera del EDT");
        try {
            assertTrue(senal.await(5, TimeUnit.SECONDS), "No llegó la señal");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    public static void hasta(BooleanSupplier condicion) {
        assertFalse(SwingUtilities.isEventDispatchThread(), "La espera debe realizarse fuera del EDT");
        var lista = new CompletableFuture<Void>();
        var timer = new AtomicReference<Timer>();
        FutureTask<Void> inicio = new FutureTask<>(() -> {
            try {
                if (!lista.isDone()) {
                    Timer sondeo = new Timer(10, e -> {
                        if (!lista.isDone()) {
                            try {
                                if (condicion.getAsBoolean()) {
                                    lista.complete(null);
                                }
                            } catch (AssertionError | RuntimeException ex) {
                                lista.completeExceptionally(ex);
                            }
                        }
                    });
                    timer.set(sondeo);
                    sondeo.start();
                }
            } catch (AssertionError | RuntimeException ex) {
                lista.completeExceptionally(ex);
            }
            return null;
        });
        SwingUtilities.invokeLater(inicio);
        try {
            lista.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new AssertionError("No se observó el estado esperado", ex);
        } finally {
            lista.cancel(false);
            inicio.cancel(false);
            // La limpieza queda detrás de cualquier creación que ya hubiera comenzado.
            SwingUtilities.invokeLater(() -> {
                Timer sondeo = timer.getAndSet(null);
                if (sondeo != null) {
                    sondeo.stop();
                }
            });
        }
    }

    public static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        List<T> encontrados = new ArrayList<>();
        if (tipo.isInstance(raiz)) {
            encontrados.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                encontrados.addAll(componentes(hijo, tipo));
            }
        }
        return encontrados;
    }

    public static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText()))
                .findFirst().orElseThrow(() -> new AssertionError("Botón ausente: " + texto));
    }

    public static JButton registrar(VistaSeguimientoPeriodico vista) {
        return componentes(vista, JButton.class).stream().filter(b -> b.getText().startsWith("Registr"))
                .findFirst().orElseThrow();
    }

    public static JTextArea areaMensaje(VistaSeguimientoPeriodico vista) {
        return componentes(vista, JTextArea.class).stream().filter(a -> !a.isEditable()).findFirst().orElseThrow();
    }

    public static void evento(JButton boton) {
        var evento = new ActionEvent(boton, ActionEvent.ACTION_PERFORMED, boton.getActionCommand());
        for (var listener : boton.getActionListeners()) {
            listener.actionPerformed(evento);
        }
    }

    public static JTextComponent texto(VistaSeguimientoPeriodico vista, int campo) {
        var textos = componentes(vista, JTextField.class);
        var areas = componentes(vista, JTextArea.class).stream().filter(JTextArea::isEditable).toList();
        return switch (campo) {
            case 0, 1 -> textos.get(campo);
            case 2, 3 -> areas.get(campo - 2);
            case 4, 5, 6 -> textos.get(campo - 2);
            default -> throw new IllegalArgumentException("Campo desconocido");
        };
    }

    public static void rellenar(VistaSeguimientoPeriodico vista, EntradaFormulario datos) {
        vista.limpiarFormulario();
        var valores = List.of(datos.dniPaciente(), datos.codigoTipoPrueba(), datos.indicacionClinica(),
                datos.justificacion(), datos.fechaInicio(), datos.intervalo(), datos.numeroPruebas());
        for (int i = 0; i < valores.size(); i++) {
            texto(vista, i).setText(valores.get(i));
        }
        if (datos.prioridad() != null) {
            componentes(vista, JRadioButton.class).get(datos.prioridad().ordinal()).setSelected(true);
        }
        componentes(vista, JComboBox.class).getFirst().setSelectedItem(datos.unidad());
    }

    public static void disponibilidad(VistaSeguimientoPeriodico vista, boolean habilitado) {
        for (int i = 0; i < 7; i++) {
            assertEquals(habilitado, texto(vista, i).isEnabled(), "Campo " + i);
        }
        componentes(vista, JRadioButton.class).forEach(b -> assertEquals(habilitado, b.isEnabled(), b.getText()));
        assertEquals(habilitado, componentes(vista, JComboBox.class).getFirst().isEnabled());
        assertEquals(habilitado, registrar(vista).isEnabled());
        assertEquals(habilitado, boton(vista, "Limpiar").isEnabled());
    }

    public static final class Retencion implements AutoCloseable {
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch salida = new CountDownLatch(1);
        private final CountDownLatch resultadoNominal = new CountDownLatch(1);
        private final AtomicReference<Throwable> error = new AtomicReference<>();

        public void esperarLiberacion() {
            try {
                if (SwingUtilities.isEventDispatchThread()) {
                    throw new AssertionError("El contrato se ejecutó en el EDT");
                }
                entrada.countDown();
                if (!salida.await(30, TimeUnit.SECONDS)) {
                    throw new AssertionError("El contrato venció antes de su liberación");
                }
                resultadoNominal.countDown();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                error.set(ex);
                throw new AssertionError(ex);
            } catch (AssertionError | RuntimeException ex) {
                error.set(ex);
                throw ex;
            }
        }

        public void esperarEntrada() {
            esperar(entrada);
            comprobarRetenida();
        }

        public void comprobarRetenida() {
            assertNull(error.get(), () -> "Falló la retención: " + error.get());
            assertEquals(1, salida.getCount(), "Se liberó antes de tiempo");
            assertEquals(1, resultadoNominal.getCount(), "El contrato ya alcanzó el resultado");
        }

        public void comprobarResultadoNominal() {
            assertNull(error.get(), () -> "Falló la retención: " + error.get());
            assertEquals(0, resultadoNominal.getCount(), "No se alcanzó el resultado previsto");
        }

        @Override
        public void close() {
            salida.countDown();
        }
    }
}
