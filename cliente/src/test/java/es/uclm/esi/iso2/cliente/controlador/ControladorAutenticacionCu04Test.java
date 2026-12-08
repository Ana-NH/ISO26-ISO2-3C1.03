package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.controlador.SwingCu01Test.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;

/**
 * Pruebas de autenticación y vinculación del contrato CU04.
 *
 * Se utilizan los componentes reales del cliente y se
 * sustituyen únicamente los contratos del servidor.
 */
@DisplayName("CU04 - Autenticación de incidencias y encuestas")
class ControladorAutenticacionCu04Test {

    private VistaInicioSesion vista;
    private NavegadorAplicacion navegador;
    private ControladorAutenticacion controlador;

    private SesionesPrueba sesiones;

    private List<String> vinculaciones;

    private IncidenciasEncuestasPaciente contrato;

    @BeforeEach
    void preparar() throws Exception {

        sesiones = new SesionesPrueba();

        vinculaciones = new CopyOnWriteArrayList<>();

        contrato = new ContratoSinOperaciones();

        edt(() -> {
            vista = new VistaInicioSesion();
            navegador = new NavegadorAplicacion(vista);
        });
    }

    @Test
    @DisplayName("A01 - Vincular contrato al autenticar un paciente")
    void vinculaContratoPaciente() throws Exception {

        // Preparar.
        configurar(ref -> contrato);

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        edt(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertAll(
                    () -> assertEquals(
                            Rol.PACIENTE, actual.rol()),

                    () -> assertSame(
                            contrato,
                            controlador.incidenciasEncuestasDe(actual)
                                    .orElseThrow()),

                    () -> assertEquals(
                            List.of("SESION-PRUEBA-1"),
                            vinculaciones),

                    () -> assertEquals(
                            1, sesiones.aperturas.get()),

                    () -> assertTrue(
                            sesiones.revocadas.isEmpty()),

                    () -> assertFalse(vista.isVisible()),

                    () -> assertEquals(
                            0,
                            vista.getContrasenaIntroducida().length)
            );
        });
    }

    @Test
    @DisplayName("A02 - No vincular CU04 para un médico")
    void noVinculaMedico() throws Exception {

        comprobarRolNoAutorizado(Rol.MEDICO);
    }

    @Test
    @DisplayName("A03 - No vincular CU04 para un administrativo")
    void noVinculaAdministrativo() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRATIVO);
    }

    @Test
    @DisplayName("A04 - No vincular CU04 para un administrador")
    void noVinculaAdministrador() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRADOR);
    }

    @Test
    @DisplayName("A05 - No proporcionar contrato sin sesión")
    void noProporcionaContratoSinSesion() throws Exception {

        // Preparar.
        configurar(ref -> contrato);

        // Ejecutar y comprobar.
        edt(() -> {

            assertTrue(
                    controlador.getSesionActual().isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(
                            new SesionUsuario(Rol.PACIENTE))
                            .isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(null)
                            .isEmpty());

            assertTrue(vinculaciones.isEmpty());

            assertEquals(0, sesiones.aperturas.get());
        });
    }

    @Test
    @DisplayName("A06 - Proporcionar contrato a la sesión vigente")
    void proporcionaContratoSesionVigente() throws Exception {

        // Preparar.
        configurar(ref -> contrato);

        autenticar("PACIENTE-001");

        // Ejecutar y comprobar.
        edt(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertSame(
                    contrato,
                    controlador.incidenciasEncuestasDe(actual)
                            .orElseThrow());

            assertSame(
                    contrato,
                    controlador.incidenciasEncuestasDe(actual)
                            .orElseThrow());

            assertEquals(1, vinculaciones.size());
        });
    }

    @Test
    @DisplayName("A07 - Rechazar sesiones diferentes y anteriores")
    void rechazaSesionesDiferentes() throws Exception {

        // Preparar.
        IncidenciasEncuestasPaciente segundoContrato =
                new ContratoSinOperaciones();

        configurar(ref ->
                "SESION-PRUEBA-1".equals(ref)
                        ? contrato
                        : segundoContrato);

        autenticar("PACIENTE-001");

        var anterior =
                new java.util.concurrent.atomic.AtomicReference
                        <SesionUsuario>();

        edt(() -> {

            anterior.set(
                    controlador.getSesionActual().orElseThrow());

            assertTrue(
                    controlador.incidenciasEncuestasDe(
                            new SesionUsuario(Rol.PACIENTE))
                            .isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(null)
                            .isEmpty());

            assertSame(
                    contrato,
                    controlador.incidenciasEncuestasDe(
                            anterior.get()).orElseThrow());
        });

        // Ejecutar.
        cerrarSesionYEsperar();

        autenticar("PACIENTE-002");

        // Comprobar.
        edt(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertNotSame(anterior.get(), actual);

            assertTrue(
                    controlador.incidenciasEncuestasDe(
                            anterior.get()).isEmpty());

            assertSame(
                    segundoContrato,
                    controlador.incidenciasEncuestasDe(actual)
                            .orElseThrow());

            // Una denegación antigua no debe cerrar
            // la sesión nueva.
            controlador.accesoAutenticadoTerminado(
                    anterior.get(), false);

            assertSame(
                    actual,
                    controlador.getSesionActual().orElseThrow());

            assertSame(
                    segundoContrato,
                    controlador.incidenciasEncuestasDe(actual)
                            .orElseThrow());

            assertEquals(
                    List.of(
                            "SESION-PRUEBA-1",
                            "SESION-PRUEBA-2"),
                    vinculaciones);

            assertEquals(
                    List.of("SESION-PRUEBA-1"),
                    sesiones.revocadas);
        });
    }

    @Test
    @DisplayName("A08 - Eliminar contrato al cerrar sesión")
    void eliminaContratoAlCerrarSesion() throws Exception {

        // Preparar.
        configurar(ref -> contrato);

        autenticar("PACIENTE-001");

        // Ejecutar.
        edt(() -> {

            SesionUsuario anterior =
                    controlador.getSesionActual().orElseThrow();

            controlador.cerrarSesion();

            // Comprobar eliminación inmediata.
            assertTrue(
                    controlador.getSesionActual().isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(anterior)
                            .isEmpty());

            assertTrue(vista.isVisible());
        });

        esperar(this::inicioDisponible);

        // Comprobar revocación en servidor.
        assertEquals(
                List.of("SESION-PRUEBA-1"),
                sesiones.revocadas);
    }

    @Test
    @DisplayName("A09 - Rechazar vinculación con contrato nulo")
    void rechazaContratoNulo() throws Exception {

        // Preparar.
        configurar(ref -> null);

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        comprobarFalloVinculacion();
    }

    @ParameterizedTest(name = "A10 - Excepción de vinculación: {0}")
    @ValueSource(strings = {"argumento", "estado"})
    void rechazaExcepcionVinculacion(String variante)
            throws Exception {

        // Preparar.
        configurar(ref -> {

            if ("argumento".equals(variante)) {

                throw new IllegalArgumentException(
                        "DETALLE-INTERNO-CU04");
            }

            throw new IllegalStateException(
                    "DETALLE-INTERNO-CU04");
        });

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        comprobarFalloVinculacion();
    }

    @Test
    @DisplayName("A11 - Mantener compatibilidad sin proveedor CU04")
    void mantieneCompatibilidadSinProveedor() throws Exception {

        // Preparar mediante el constructor anterior.
        edt(() -> {

            controlador = new ControladorAutenticacion(
                    sesiones,
                    null, // Citas
                    null, // Listas de espera
                    null, // Seguimiento
                    null, // Realización
                    null, // Informes
                    null, // Consulta de agendas
                    null, // Notificaciones
                    null, // Consulta de seguimiento
                    vista,
                    navegador);

            controlador.iniciar();
        });

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        edt(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertEquals(Rol.PACIENTE, actual.rol());

            assertTrue(
                    controlador.incidenciasEncuestasDe(actual)
                            .isEmpty());

            assertFalse(vista.isVisible());

            assertTrue(vinculaciones.isEmpty());

            assertEquals(1, sesiones.aperturas.get());

            assertTrue(sesiones.revocadas.isEmpty());
        });
    }

    @Test
    @DisplayName("A12 - No vincular contrato con credenciales rechazadas")
    void noVinculaAutenticacionFallida() throws Exception {

        // Preparar.
        sesiones.rechazar = true;

        configurar(ref -> contrato);

        // Ejecutar.
        autenticar("PACIENTE-001");

        // Comprobar.
        edt(() -> {

            assertTrue(
                    controlador.getSesionActual().isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(
                            new SesionUsuario(Rol.PACIENTE))
                            .isEmpty());

            assertTrue(vinculaciones.isEmpty());

            assertTrue(sesiones.revocadas.isEmpty());

            assertEquals(1, sesiones.aperturas.get());

            assertTrue(vista.isVisible());

            assertTrue(
                    mensaje().contains(
                            "Compruebe sus credenciales"));

            assertEquals(
                    0, vista.getContrasenaIntroducida().length);
        });
    }

    // --------------------------------------------------
    // Métodos auxiliares
    // --------------------------------------------------

    private void configurar(
            Function<String, IncidenciasEncuestasPaciente> proveedor)
            throws Exception {

        edt(() -> {

            controlador = new ControladorAutenticacion(
                    sesiones,
                    null, // Citas
                    null, // Listas de espera
                    null, // Seguimiento
                    null, // Realización
                    null, // Informes
                    null, // Consulta de agendas
                    null, // Notificaciones
                    null, // Consulta de seguimiento
                    referencia -> {

                        assertFalse(
                                SwingUtilities.isEventDispatchThread());

                        vinculaciones.add(referencia);

                        return proveedor.apply(referencia);
                    },
                    vista,
                    navegador);

            controlador.iniciar();
        });
    }

    private void autenticar(String dni) throws Exception {

        edt(() -> {

            elementos(vista, JTextField.class)
                    .stream()
                    .filter(campo ->
                            !(campo instanceof JPasswordField))
                    .findFirst()
                    .orElseThrow()
                    .setText(dni);

            elementos(vista, JPasswordField.class)
                    .getFirst()
                    .setText("clave-sintetica");

            boton(vista, "Iniciar sesión").doClick(0);
        });

        esperar(this::inicioDisponible);
    }

    private boolean inicioDisponible() {

        return elementos(vista, JButton.class)
                .getFirst()
                .isEnabled();
    }

    private String mensaje() {

        return elementos(vista, JTextArea.class)
                .getFirst()
                .getText();
    }

    private void cerrarSesionYEsperar() throws Exception {

        edt(() -> controlador.cerrarSesion());

        esperar(this::inicioDisponible);
    }

    private void comprobarRolNoAutorizado(Rol rol)
            throws Exception {

        // Preparar.
        sesiones.rol = rol;

        configurar(ref -> contrato);

        // Ejecutar.
        autenticar("USUARIO-001");

        // Comprobar.
        edt(() -> {

            SesionUsuario actual =
                    controlador.getSesionActual().orElseThrow();

            assertEquals(rol, actual.rol());

            assertTrue(
                    controlador.incidenciasEncuestasDe(actual)
                            .isEmpty());

            assertTrue(vinculaciones.isEmpty());

            assertEquals(1, sesiones.aperturas.get());

            assertTrue(sesiones.revocadas.isEmpty());

            assertFalse(vista.isVisible());
        });
    }

    private void comprobarFalloVinculacion()
            throws Exception {

        edt(() -> {

            assertTrue(
                    controlador.getSesionActual().isEmpty());

            assertTrue(
                    controlador.incidenciasEncuestasDe(
                            new SesionUsuario(Rol.PACIENTE))
                            .isEmpty());

            assertEquals(
                    List.of("SESION-PRUEBA-1"),
                    vinculaciones);

            assertEquals(
                    List.of("SESION-PRUEBA-1"),
                    sesiones.revocadas);

            assertEquals(1, sesiones.aperturas.get());

            assertTrue(vista.isVisible());

            assertEquals(
                    "No se ha podido completar el inicio de sesión. "
                            + "Inténtelo más tarde.",
                    mensaje());

            assertFalse(
                    mensaje().contains("DETALLE-INTERNO-CU04"));

            assertEquals(
                    0, vista.getContrasenaIntroducida().length);
        });
    }

    // --------------------------------------------------
    // Dobles de los contratos del servidor
    // --------------------------------------------------

    private static final class SesionesPrueba
            implements GestionSesiones {

        private volatile Rol rol = Rol.PACIENTE;

        private volatile boolean rechazar;

        private final AtomicInteger aperturas =
                new AtomicInteger();

        private final List<String> revocadas =
                new CopyOnWriteArrayList<>();

        @Override
        public Optional<SesionAutenticadaDto> abrirSesion(
                String dni, String contrasena) {

            assertFalse(
                    SwingUtilities.isEventDispatchThread());

            int numero = aperturas.incrementAndGet();

            if (rechazar) {
                return Optional.empty();
            }

            return Optional.of(
                    new SesionAutenticadaDto(
                            "SESION-PRUEBA-" + numero,
                            rol));
        }

        @Override
        public void cerrarSesion(String referencia) {

            assertFalse(
                    SwingUtilities.isEventDispatchThread());

            revocadas.add(referencia);
        }
    }

    private static final class ContratoSinOperaciones
            implements IncidenciasEncuestasPaciente {

        @Override
        public IncidenciaDto registrarIncidencia(
                String descripcion) {

            throw new AssertionError(
                    "No se esperaba registrar una incidencia");
        }

        @Override
        public List<IncidenciaDto> consultarIncidencias() {

            throw new AssertionError(
                    "No se esperaba consultar incidencias");
        }

        @Override
        public EncuestaSatisfaccionDto registrarEncuesta(
                int puntuacion, String comentario) {

            throw new AssertionError(
                    "No se esperaba registrar una encuesta");
        }

        @Override
        public List<EncuestaSatisfaccionDto> consultarEncuestas() {

            throw new AssertionError(
                    "No se esperaba consultar encuestas");
        }
    }
}