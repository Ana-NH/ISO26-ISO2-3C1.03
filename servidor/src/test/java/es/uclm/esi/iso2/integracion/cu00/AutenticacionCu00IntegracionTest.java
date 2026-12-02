package es.uclm.esi.iso2.integracion.cu00;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;

class AutenticacionCu00IntegracionTest {

    private static final long LIMITE_SEGUNDOS = 5;

    @ParameterizedTest(name = "{0} - {3}")
    @CsvSource({
        "CPI01, 12345678A, paciente123, PACIENTE",
        "CPI02, 87654321B, medico123, MEDICO",
        "CPI03, 11223344C, administrativo123, ADMINISTRATIVO",
        "CPI04, 44332211D, administrador123, ADMINISTRADOR"
    })
    void autenticaYNavegaAlDestinoDelRol(String caso, String dni, String clave, Rol rol) throws Exception {
        Formulario formulario = enEdt(() -> new Formulario(dni, clave));
        formulario.esperarFin();

        enEdt(() -> {
            assertEquals(rol, formulario.controlador.getSesionActual().orElseThrow().rol(), caso);
            JPanel destino = assertInstanceOf(JPanel.class, formulario.tarjetaVisible());
            BorderLayout layout = assertInstanceOf(BorderLayout.class, destino.getLayout());
            JLabel titulo = assertInstanceOf(JLabel.class, layout.getLayoutComponent(BorderLayout.CENTER));
            assertEquals("Área inicial: " + rol.name(), titulo.getText(), caso);
            assertEquals("", formulario.mensaje.getText(), caso);
            formulario.comprobarDelegacion(dni, clave);
            formulario.comprobarFormularioRestaurado();
        });
    }

    @Test
    void cpi05RechazaCredencialesIncorrectas() throws Exception {
        String dni = "12345678A";
        String clave = "incorrecta";
        Formulario formulario = enEdt(() -> new Formulario(dni, clave));
        formulario.esperarFin();

        enEdt(() -> {
            formulario.comprobarRechazo("No se ha podido iniciar sesión. Compruebe sus credenciales.");
            formulario.comprobarDelegacion(dni, clave);
        });
    }

    @Test
    void cpi06RechazaEntradasInvalidasAntesDeInvocarElServicio() throws Exception {
        enEdt(() -> {
            var formulario = new Formulario("", "paciente123");
            formulario.comprobarRechazo("Introduzca el DNI y la contraseña.");
            assertEquals(0, formulario.transicionesBoton.get());
            assertEquals(0, formulario.llamadasServicio.get());
            assertTrue(formulario.llamadasProveedor.isEmpty());
        });
    }

    private static void enEdt(Runnable tarea) throws Exception {
        enEdt(() -> {
            tarea.run();
            return null;
        });
    }

    private static <T> T enEdt(Callable<T> tarea) throws Exception {
        var resultado = new FutureTask<>(tarea);
        SwingUtilities.invokeLater(resultado);
        try {
            return resultado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        } catch (ExecutionException excepcion) {
            if (excepcion.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }
            throw excepcion;
        } catch (TimeoutException excepcion) {
            resultado.cancel(false);
            throw excepcion;
        }
    }

    private record Credenciales(String dni, String clave) {
    }

    private static final class Formulario {
        private final VistaInicioSesion vista = new VistaInicioSesion();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(vista);
        private final JTextField dni = componente(vista, JTextField.class);
        private final JPasswordField clave = componente(vista, JPasswordField.class);
        private final JButton boton = componente(vista, JButton.class);
        private final JTextArea mensaje = componente(vista, JTextArea.class);
        private final AtomicInteger llamadasServicio = new AtomicInteger();
        private final List<Credenciales> llamadasProveedor = new CopyOnWriteArrayList<>();
        private final AtomicInteger transicionesBoton = new AtomicInteger();
        private final CompletableFuture<Boolean> finalizado = new CompletableFuture<>();
        private final ControladorAutenticacion controlador;

        Formulario(String entradaDni, String entradaClave) {
            var proveedor = new ProveedorSSOMock();
            var servicio = new AutenticacionSSOService((dniRecibido, claveRecibida) -> {
                llamadasProveedor.add(new Credenciales(dniRecibido, claveRecibida));
                return proveedor.autenticar(dniRecibido, claveRecibida);
            });
            controlador = new ControladorAutenticacion((dniRecibido, claveRecibida) -> {
                llamadasServicio.incrementAndGet();
                return servicio.autenticar(dniRecibido, claveRecibida);
            }, vista, navegador);
            controlador.iniciar();
            boton.addPropertyChangeListener("enabled", evento -> {
                transicionesBoton.incrementAndGet();
                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    finalizado.complete(SwingUtilities.isEventDispatchThread());
                }
            });
            dni.setText(entradaDni);
            clave.setText(entradaClave);
            boton.doClick(0);
        }

        void esperarFin() throws Exception {
            assertTrue(finalizado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS),
                    "El formulario debe restaurarse en el EDT");
        }

        void comprobarDelegacion(String dniEnviado, String claveEnviada) {
            assertEquals(1, llamadasServicio.get());
            assertEquals(List.of(new Credenciales(dniEnviado, claveEnviada)), llamadasProveedor);
        }

        void comprobarRechazo(String textoEsperado) {
            assertEquals(textoEsperado, mensaje.getText());
            assertTrue(controlador.getSesionActual().isEmpty());
            assertSame(vista, tarjetaVisible());
            comprobarFormularioRestaurado();
        }

        void comprobarFormularioRestaurado() {
            assertArrayEquals(new char[0], clave.getPassword());
            assertTrue(dni.isEnabled());
            assertTrue(clave.isEnabled());
            assertTrue(boton.isEnabled());
        }

        Component tarjetaVisible() {
            var visibles = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                    .filter(Component::isVisible).toList();
            assertEquals(1, visibles.size());
            return visibles.getFirst();
        }
    }

    private static <T extends Component> T componente(Container panel, Class<T> tipo) {
        return descendientes(panel).filter(c -> c.getClass() == tipo)
                .map(tipo::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> descendientes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(c -> c instanceof Container hijo
                ? Stream.concat(Stream.of(c), descendientes(hijo)) : Stream.of(c));
    }
}
