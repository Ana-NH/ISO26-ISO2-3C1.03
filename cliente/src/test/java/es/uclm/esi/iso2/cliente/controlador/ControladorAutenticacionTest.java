package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorAutenticacionTest {

    private static final long LIMITE_SEGUNDOS = 5;
    private static final String DNI = "12345678Z";
    private static final String CLAVE = "clave de prueba";
    private static final String VALIDACION = "Introduzca el DNI y la contraseña.";
    private static final String CREDENCIALES = "No se ha podido iniciar sesión. Compruebe sus credenciales.";
    private static final String TECNICO = "No se ha podido completar el inicio de sesión. Inténtelo más tarde.";
    private static final String EN_CURSO = "Validando credenciales...";

    static Stream<Arguments> entradasInvalidas() {
        return Stream.of(
                arguments("CPC01", null, null), arguments("CPC02", null, ""),
                arguments("CPC03", null, "   "), arguments("CPC04", null, CLAVE),
                arguments("CPC05", "", null), arguments("CPC06", "", ""),
                arguments("CPC07", "", "   "), arguments("CPC08", "", CLAVE),
                arguments("CPC09", "   ", null), arguments("CPC10", "   ", ""),
                arguments("CPC11", "   ", "   "), arguments("CPC12", "   ", CLAVE),
                arguments("CPC13", DNI, null), arguments("CPC14", DNI, ""),
                arguments("CPC15", DNI, "   "));
    }

    private static Arguments arguments(String caso, String dni, String clave) {
        return Arguments.of(caso, dni, clave);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entradasInvalidas")
    void rechazaEntradasInvalidasSinDelegar(String caso, String dni, String clave) throws Exception {
        enEdt(() -> {
            var formulario = new Formulario((d, c) -> fail(caso + " delegó al SSO"));
            formulario.enviar(dni, clave);
            formulario.comprobarRechazo(VALIDACION);
            assertEquals(0, formulario.invocaciones.get(), caso);
            assertFalse(formulario.finalizado.isDone(), caso);
        });
    }

    @ParameterizedTest(name = "{0} - {1}")
    @CsvSource({"CPC16,PACIENTE", "CPC17,MEDICO", "CPC18,ADMINISTRATIVO", "CPC19,ADMINISTRADOR"})
    void autenticaYAbreElDestinoDelRol(String caso, Rol rol) throws Exception {
        var recibidas = new AtomicReference<Credenciales>();
        Formulario formulario = iniciar((dni, clave) -> {
            recibidas.set(new Credenciales(dni, clave));
            return rol;
        }, DNI, CLAVE);

        formulario.esperarFin();
        enEdt(() -> {
            formulario.comprobarSesionYDestino(rol);
            assertEquals(new Credenciales(DNI, CLAVE), recibidas.get(), caso);
            assertEquals(1, formulario.invocaciones.get(), caso);
            formulario.comprobarContrasenaLimpia();
        });
    }

    static Stream<Arguments> respuestasDeError() {
        return Stream.of(
                Arguments.of("CPC20", (AutenticacionSSO) (d, c) -> null, CREDENCIALES),
                Arguments.of("CPC21", (AutenticacionSSO) (d, c) -> {
                    throw new IllegalArgumentException("Detalle interno de validación");
                }, VALIDACION),
                Arguments.of("CPC22", (AutenticacionSSO) (d, c) -> {
                    throw new IllegalStateException("Detalle sensible del proveedor");
                }, TECNICO));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("respuestasDeError")
    void restauraElInicioTrasUnError(String caso, AutenticacionSSO respuesta, String mensaje) throws Exception {
        Formulario formulario = iniciar(respuesta, DNI, CLAVE);
        formulario.esperarFin();
        enEdt(() -> {
            formulario.comprobarRechazo(mensaje);
            assertEquals(1, formulario.invocaciones.get(), caso);
        });
    }

    @Test
    void cpc23DelegaSinModificarEspacios() throws Exception {
        var introducidas = new Credenciales(" " + DNI + " ", " " + CLAVE + " ");
        var recibidas = new AtomicReference<Credenciales>();
        Formulario formulario = iniciar((dni, clave) -> {
            recibidas.set(new Credenciales(dni, clave));
            return Rol.PACIENTE;
        }, introducidas.dni(), introducidas.clave());

        formulario.esperarFin();
        assertEquals(introducidas, recibidas.get());
    }

    @Test
    void cpc24AutenticaFueraDelEdtYProcesaElResultadoEnElEdt() throws Exception {
        var respuesta = new RespuestaControlada();
        var resultadoEnEdt = new AtomicReference<Boolean>();
        Formulario formulario;
        try {
            formulario = enEdt(() -> {
                var acceso = new Formulario(respuesta);
                acceso.mensaje.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent evento) {
                        if (CREDENCIALES.equals(acceso.mensaje.getText())) {
                            resultadoEnEdt.set(SwingUtilities.isEventDispatchThread());
                        }
                    }

                    @Override
                    public void removeUpdate(DocumentEvent evento) {
                    }

                    @Override
                    public void changedUpdate(DocumentEvent evento) {
                    }
                });
                acceso.enviar(DNI, CLAVE);
                return acceso;
            });
            esperar(respuesta.iniciada);
            assertFalse(respuesta.enEdt.get());
            enEdt(() -> {
                assertEquals(EN_CURSO, formulario.mensaje.getText());
                assertNull(resultadoEnEdt.get());
            });
        } finally {
            respuesta.liberar.countDown();
        }
        formulario.esperarFin();
        enEdt(() -> formulario.comprobarRechazo(CREDENCIALES));
        assertEquals(Boolean.TRUE, resultadoEnEdt.get());
    }

    @Test
    void cpc25IgnoraUnaSegundaPeticionMientrasLaPrimeraEstaEnCurso() throws Exception {
        var respuesta = new RespuestaControlada();
        Formulario formulario;
        try {
            formulario = iniciar(respuesta, DNI, CLAVE);
            esperar(respuesta.iniciada);
            enEdt(() -> {
                formulario.contrasena.setText("segunda clave");
                // El botón está deshabilitado. Entregamos otro evento al listener registrado.
                var boton = formulario.boton;
                assertEquals(1, boton.getActionListeners().length);
                boton.getActionListeners()[0].actionPerformed(
                        new ActionEvent(boton, ActionEvent.ACTION_PERFORMED, boton.getActionCommand()));
                assertArrayEquals(new char[0], formulario.contrasena.getPassword());
                assertSame(formulario.primerArray, formulario.vista.ultimoArray,
                        "La segunda solicitud no debe volver a leer las credenciales");
            });
        } finally {
            respuesta.liberar.countDown();
        }
        formulario.esperarFin();
        enEdt(() -> formulario.comprobarRechazo(CREDENCIALES));
        assertEquals(1, formulario.invocaciones.get());
    }

    @Test
    void cpc26DeshabilitaYRestauraElFormulario() throws Exception {
        var respuesta = new RespuestaControlada();
        Formulario formulario;
        try {
            formulario = iniciar(respuesta, DNI, CLAVE);
            esperar(respuesta.iniciada);
            enEdt(() -> {
                formulario.comprobarHabilitacion(false);
                assertEquals(EN_CURSO, formulario.mensaje.getText());
                assertArrayEquals(new char[0], formulario.contrasena.getPassword());
                assertFalse(formulario.finalizado.isDone());
            });
        } finally {
            respuesta.liberar.countDown();
        }
        formulario.esperarFin();
        enEdt(() -> formulario.comprobarHabilitacion(true));
    }

    static Stream<Arguments> resultadosParaLimpieza() {
        return Stream.concat(Stream.of(
                Arguments.of("entrada inválida", "", (AutenticacionSSO) (d, c) -> fail("Delegó al SSO")),
                Arguments.of("autenticación correcta", DNI, (AutenticacionSSO) (d, c) -> Rol.PACIENTE)),
                respuestasDeError().map(args -> Arguments.of(args.get()[0], DNI, args.get()[1])));
    }

    @ParameterizedTest(name = "CPC27 - {0}")
    @MethodSource("resultadosParaLimpieza")
    void cpc27BorraCampoYArrayDeTrabajo(String escenario, String dni, AutenticacionSSO respuesta) throws Exception {
        Formulario formulario = iniciar(respuesta, dni, CLAVE);
        if (!dni.isBlank()) {
            formulario.esperarFin();
        }
        enEdt(() -> {
            formulario.comprobarContrasenaLimpia();
            assertNotNull(formulario.primerArray, escenario);
            assertEquals(CLAVE.length(), formulario.primerArray.length, escenario);
            if ("autenticación correcta".equals(escenario)) {
                SesionUsuario sesion = formulario.controlador.getSesionActual().orElseThrow();
                assertTrue(sesion instanceof SesionUsuario(Rol rol) && rol == Rol.PACIENTE);
            } else {
                assertTrue(formulario.controlador.getSesionActual().isEmpty());
            }
        });
    }

    @Test
    void cpc28IniciaUnaSolaVez() throws Exception {
        Formulario formulario = enEdt(() -> {
            var acceso = new Formulario((d, c) -> Rol.PACIENTE);
            acceso.controlador.iniciar();
            assertEquals(1, acceso.boton.getActionListeners().length);
            acceso.enviar(DNI, CLAVE);
            return acceso;
        });
        formulario.esperarFin();
        assertEquals(1, formulario.invocaciones.get());
    }

    @Test
    void cpc29PermiteReintentarTrasUnError() throws Exception {
        var intentos = new AtomicInteger();
        Formulario formulario = iniciar((d, c) -> intentos.incrementAndGet() == 1 ? null : Rol.MEDICO,
                DNI, CLAVE);

        formulario.esperarFin();
        enEdt(() -> {
            formulario.comprobarRechazo(CREDENCIALES);
            formulario.enviar(DNI, "otra clave de prueba");
            assertEquals(EN_CURSO, formulario.mensaje.getText());
        });
        formulario.esperarFin();
        enEdt(() -> {
            formulario.comprobarSesionYDestino(Rol.MEDICO);
            assertFalse(formulario.mensaje.getText().contains(CREDENCIALES));
            assertEquals(2, formulario.invocaciones.get());
        });
    }

    @Test
    void cpc46LimpiaElMensajeTrasAutenticacionCorrecta() throws Exception {
        Rol rol = Rol.PACIENTE;
        Formulario formulario = iniciar((dni, clave) -> rol, DNI, CLAVE);

        formulario.esperarFin();
        enEdt(() -> {
            formulario.comprobarSesionYDestino(rol);
            assertEquals("", formulario.mensaje.getText(),
                    "El formulario debe quedar sin mensaje tras una autenticación correcta");
        });
    }

    private static Formulario iniciar(AutenticacionSSO respuesta, String dni, String clave) throws Exception {
        return enEdt(() -> {
            var formulario = new Formulario(respuesta);
            formulario.enviar(dni, clave);
            return formulario;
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
        return resultado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
    }

    private static void esperar(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(LIMITE_SEGUNDOS, TimeUnit.SECONDS), "No se recibió la señal a tiempo");
    }

    private record Credenciales(String dni, String clave) {
    }

    private static final class RespuestaControlada implements AutenticacionSSO {
        private final CountDownLatch iniciada = new CountDownLatch(1);
        private final CountDownLatch liberar = new CountDownLatch(1);
        private final AtomicBoolean enEdt = new AtomicBoolean();

        @Override
        public Rol autenticar(String dni, String contrasena) {
            enEdt.set(SwingUtilities.isEventDispatchThread());
            iniciada.countDown();
            try {
                esperar(liberar);
                return null;
            } catch (InterruptedException excepcion) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(excepcion);
            }
        }
    }

    private static final class VistaControlada extends VistaInicioSesion {
        private boolean dniNulo;
        private boolean claveNula;
        private char[] ultimoArray;

        @Override
        public String getDniIntroducido() {
            return dniNulo ? null : super.getDniIntroducido();
        }

        @Override
        public char[] getContrasenaIntroducida() {
            ultimoArray = claveNula ? null : super.getContrasenaIntroducida();
            return ultimoArray;
        }
    }

    private static final class Formulario {
        private final VistaControlada vista = new VistaControlada();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(vista);
        private final JTextField dni = componente(vista, JTextField.class);
        private final JPasswordField contrasena = componente(vista, JPasswordField.class);
        private final JButton boton = componente(vista, JButton.class);
        private final JTextArea mensaje = componente(vista, JTextArea.class);
        private final AtomicInteger invocaciones = new AtomicInteger();
        private final ControladorAutenticacion controlador;
        private volatile CompletableFuture<Boolean> finalizado;
        private char[] primerArray;

        Formulario(AutenticacionSSO respuesta) {
            controlador = new ControladorAutenticacion((d, c) -> {
                invocaciones.incrementAndGet();
                return respuesta.autenticar(d, c);
            }, vista, navegador);
            boton.addPropertyChangeListener("enabled", evento -> {
                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    finalizado.complete(SwingUtilities.isEventDispatchThread());
                }
            });
            controlador.iniciar();
        }

        void enviar(String entradaDni, String clave) {
            assertTrue(boton.isEnabled());
            finalizado = new CompletableFuture<>();
            vista.dniNulo = entradaDni == null;
            vista.claveNula = clave == null;
            dni.setText(entradaDni);
            contrasena.setText(clave);
            boton.doClick(0);
            primerArray = vista.ultimoArray;
        }

        void esperarFin() throws Exception {
            assertTrue(finalizado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS),
                    "El formulario debe restaurarse en el EDT");
        }

        void comprobarSesionYDestino(Rol rol) {
            assertEquals(rol, controlador.getSesionActual().orElseThrow().rol());
            JPanel destino = assertInstanceOf(JPanel.class, tarjetaVisible());
            assertNotSame(vista, destino);
            BorderLayout layout = assertInstanceOf(BorderLayout.class, destino.getLayout());
            JLabel titulo = assertInstanceOf(JLabel.class, layout.getLayoutComponent(BorderLayout.CENTER));
            assertEquals("Área inicial: " + rol.name(), titulo.getText());
        }

        void comprobarRechazo(String texto) {
            assertEquals(texto, mensaje.getText());
            assertTrue(controlador.getSesionActual().isEmpty());
            assertSame(vista, tarjetaVisible());
            comprobarContrasenaLimpia();
            comprobarHabilitacion(true);
        }

        void comprobarContrasenaLimpia() {
            assertArrayEquals(new char[0], contrasena.getPassword());
            if (primerArray != null) {
                assertArrayEquals(new char[primerArray.length], primerArray);
            }
        }

        void comprobarHabilitacion(boolean habilitado) {
            assertAll(() -> assertEquals(habilitado, dni.isEnabled()),
                    () -> assertEquals(habilitado, contrasena.isEnabled()),
                    () -> assertEquals(habilitado, boton.isEnabled()));
        }

        private Component tarjetaVisible() {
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
