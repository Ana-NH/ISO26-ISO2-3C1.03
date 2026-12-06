package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Pruebas de autenticación y vinculación del contrato CU08.
 *
 * Se utilizan los componentes reales del cliente y se simulan
 * exclusivamente los contratos proporcionados por el servidor.
 */
class AutenticacionConsultaSolicitudesAgendasTest {

    private VistaInicioSesion vista;
    private NavegadorAplicacion navegador;
    private ControladorAutenticacion controlador;

    private AtomicReference<Rol> rolEmitido;
    private AtomicReference<String> referenciaVinculada;
    private AtomicReference<String> referenciaRevocada;

    private AtomicInteger aperturas;
    private AtomicInteger vinculaciones;
    private AtomicInteger revocaciones;

    private GestionSesiones sesiones;

    private final ConsultaSolicitudesAgendas contrato =
            new ConsultaSolicitudesAgendas() {

                @Override
                public List<SolicitudPruebaDto> consultarSolicitudes() {
                    return List.of();
                }

                @Override
                public List<HuecoAgendaDto> consultarAgendaDisponible(
                        LocalDate fecha) {
                    return List.of();
                }
            };

    @BeforeEach
    void preparar() throws Exception {

        rolEmitido = new AtomicReference<>(Rol.MEDICO);
        referenciaVinculada = new AtomicReference<>();
        referenciaRevocada = new AtomicReference<>();

        aperturas = new AtomicInteger();
        vinculaciones = new AtomicInteger();
        revocaciones = new AtomicInteger();

        sesiones = new GestionSesiones() {

            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(
                    String dni, String contrasena) {

                int numero = aperturas.incrementAndGet();

                return Optional.of(
                        new SesionAutenticadaDto(
                                "SESION-PRUEBA-" + numero,
                                rolEmitido.get()));
            }

            @Override
            public void cerrarSesion(String referencia) {

                referenciaRevocada.set(referencia);
                revocaciones.incrementAndGet();
            }
        };

        SwingUtilities.invokeAndWait(() -> {
            vista = new VistaInicioSesion();
            navegador = new NavegadorAplicacion(vista);
        });
    }

    private void configurar(
            Function<String, ConsultaSolicitudesAgendas> proveedor)
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            controlador = new ControladorAutenticacion(
                    sesiones,
                    referencia -> {
                        throw new AssertionError(
                                "No se esperaba vincular citas de paciente");
                    },
                    null,
                    null,
                    null,
                    null,
                    proveedor,
                    vista,
                    navegador);

            controlador.iniciar();
        });
    }

    private ConsultaSolicitudesAgendas vincular(String referencia) {

        vinculaciones.incrementAndGet();
        referenciaVinculada.set(referencia);

        return contrato;
    }

    @Test
    @DisplayName("N11 - Vincular CU08 con la referencia emitida por el servidor")
    void vinculaReferenciaEmitidaPorServidor() throws Exception {

        // Preparar.
        configurar(this::vincular);

        // Ejecutar.
        autenticar("MEDICO-001");

        // Comprobar.
        SwingUtilities.invokeAndWait(() -> {

            SesionUsuario sesion =
                    controlador.getSesionActual().orElseThrow();

            assertEquals(Rol.MEDICO, sesion.rol());

            assertSame(
                    contrato,
                    controlador.consultaDe(sesion).orElseThrow());

            assertEquals(
                    "SESION-PRUEBA-1",
                    referenciaVinculada.get());

            assertEquals(1, aperturas.get());
            assertEquals(1, vinculaciones.get());
            assertEquals(0, revocaciones.get());
        });
    }

    @Test
    @DisplayName("N12 - Rechazar autenticación si falla la vinculación")
    void rechazaFalloDeVinculacion() throws Exception {

        // Preparar.
        configurar(referencia -> {

            vinculaciones.incrementAndGet();

            throw new IllegalArgumentException(
                    "Fallo simulado de vinculación");
        });

        // Ejecutar.
        autenticar("MEDICO-001");

        // Comprobar.
        SwingUtilities.invokeAndWait(() -> {

            assertTrue(controlador.getSesionActual().isEmpty());

            assertEquals(1, vinculaciones.get());
            assertEquals(1, revocaciones.get());

            assertEquals(
                    "SESION-PRUEBA-1",
                    referenciaRevocada.get());

            assertTrue(vista.isVisible());

            assertEquals(
                    "No se ha podido completar el inicio de sesión. "
                            + "Inténtelo más tarde.",
                    buscar(vista, JTextArea.class).getText());
        });
    }

    @Test
    @DisplayName("N13 - Rechazar autenticación si el contrato es nulo")
    void rechazaContratoNulo() throws Exception {

        // Preparar.
        configurar(referencia -> {

            vinculaciones.incrementAndGet();

            return null;
        });

        // Ejecutar.
        autenticar("MEDICO-001");

        // Comprobar.
        SwingUtilities.invokeAndWait(() -> {

            assertTrue(controlador.getSesionActual().isEmpty());

            assertEquals(1, vinculaciones.get());
            assertEquals(1, revocaciones.get());

            assertEquals(
                    "SESION-PRUEBA-1",
                    referenciaRevocada.get());

            assertTrue(vista.isVisible());

            assertEquals(
                    "No se ha podido completar el inicio de sesión. "
                            + "Inténtelo más tarde.",
                    buscar(vista, JTextArea.class).getText());
        });
    }

    @Test
    @DisplayName("N14 - Impedir acceso mediante una sesión anterior")
    void rechazaSesionAnterior() throws Exception {

        // Preparar.
        configurar(this::vincular);

        autenticar("MEDICO-001");

        AtomicReference<SesionUsuario> anterior =
                new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {

            anterior.set(
                    controlador.getSesionActual().orElseThrow());

            assertTrue(
                    controlador.consultaDe(anterior.get()).isPresent());
        });

        // Ejecutar.
        cerrarSesionYEsperar();

        autenticar("MEDICO-002");

        // Comprobar.
        SwingUtilities.invokeAndWait(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertNotSame(anterior.get(), actual);

            assertTrue(
                    controlador.consultaDe(anterior.get()).isEmpty());

            assertSame(
                    contrato,
                    controlador.consultaDe(actual).orElseThrow());

            assertEquals(
                    "SESION-PRUEBA-2",
                    referenciaVinculada.get());

            assertEquals(2, aperturas.get());
            assertEquals(2, vinculaciones.get());
            assertEquals(1, revocaciones.get());
        });
    }

    @Test
    @DisplayName("N17 - No vincular CU08 para un administrativo")
    void noVinculaParaAdministrativo() throws Exception {

        comprobarRolSinVinculacion(Rol.ADMINISTRATIVO);
    }

    @Test
    @DisplayName("N17 - No vincular CU08 para un administrador")
    void noVinculaParaAdministrador() throws Exception {

        comprobarRolSinVinculacion(Rol.ADMINISTRADOR);
    }

    @Test
    @DisplayName("N17 - No vincular CU08 para un paciente")
    void noVinculaParaPaciente() throws Exception {

        // Preparar.
        rolEmitido.set(Rol.PACIENTE);

        SwingUtilities.invokeAndWait(() -> {

            controlador = new ControladorAutenticacion(
                    sesiones,
                    referencia -> (es.uclm.esi.iso2.contratos.CitasPaciente)
                            java.lang.reflect.Proxy.newProxyInstance(
                                    es.uclm.esi.iso2.contratos.CitasPaciente
                                            .class.getClassLoader(),
                                    new Class<?>[] {
                                        es.uclm.esi.iso2.contratos.CitasPaciente.class
                                    },
                                    (proxy, metodo, argumentos) -> {
                                        throw new AssertionError(
                                                "No se esperaba consultar citas");
                                    }),
                    null,
                    null,
                    null,
                    null,
                    this::vincular,
                    vista,
                    navegador);

            controlador.iniciar();
        });

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        comprobarAusenciaContrato(Rol.PACIENTE);
    }

    private void comprobarRolSinVinculacion(Rol rol)
            throws Exception {

        // Preparar.
        rolEmitido.set(rol);

        configurar(this::vincular);

        // Ejecutar.
        autenticar("USUARIO-001");

        // Comprobar.
        comprobarAusenciaContrato(rol);
    }

    private void comprobarAusenciaContrato(Rol rol)
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            SesionUsuario sesion =
                    controlador.getSesionActual().orElseThrow();

            assertEquals(rol, sesion.rol());

            assertTrue(controlador.consultaDe(sesion).isEmpty());

            assertEquals(0, vinculaciones.get());
            assertEquals(1, aperturas.get());
            assertEquals(0, revocaciones.get());

            assertNull(referenciaVinculada.get());
        });
    }

    /**
     * Ejecuta la autenticación real desde la vista y espera
     * a que finalice el trabajo asíncrono.
     */
    private void autenticar(String dni) throws Exception {

        CountDownLatch terminado = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {

            JTextField campoDni = buscarCampoDni(vista);

            JPasswordField campoContrasena =
                    buscar(vista, JPasswordField.class);

            JButton boton = buscar(vista, JButton.class);

            boton.addPropertyChangeListener("enabled", evento -> {

                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    terminado.countDown();
                }
            });

            campoDni.setText(dni);
            campoContrasena.setText("clave-sintetica");

            boton.doClick(0);
        });

        assertTrue(
                terminado.await(10, TimeUnit.SECONDS),
                "La autenticación no terminó dentro del plazo");

        SwingUtilities.invokeAndWait(() -> { });
    }

    /**
     * Espera la finalización de la revocación asíncrona.
     */
    private void cerrarSesionYEsperar() throws Exception {

        CountDownLatch terminado = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {

            JButton boton = buscar(vista, JButton.class);

            boton.addPropertyChangeListener("enabled", evento -> {

                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    terminado.countDown();
                }
            });

            controlador.cerrarSesion();
        });

        assertTrue(
                terminado.await(10, TimeUnit.SECONDS),
                "La revocación no terminó dentro del plazo");

        SwingUtilities.invokeAndWait(() -> { });
    }

    private static JTextField buscarCampoDni(Container raiz) {

        for (Component componente : raiz.getComponents()) {

            if (componente instanceof JTextField campo
                    && !(componente instanceof JPasswordField)) {

                return campo;
            }

            if (componente instanceof Container contenedor) {

                JTextField encontrado = buscarCampoDni(contenedor);

                if (encontrado != null) {
                    return encontrado;
                }
            }
        }

        return null;
    }

    private static <T extends Component> T buscar(
            Container raiz, Class<T> tipo) {

        for (Component componente : raiz.getComponents()) {

            if (tipo.isInstance(componente)) {
                return tipo.cast(componente);
            }

            if (componente instanceof Container contenedor) {

                T encontrado = buscar(contenedor, tipo);

                if (encontrado != null) {
                    return encontrado;
                }
            }
        }

        return null;
    }
}