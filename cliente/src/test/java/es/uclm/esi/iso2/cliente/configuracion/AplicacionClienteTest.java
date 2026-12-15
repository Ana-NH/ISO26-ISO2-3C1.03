package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.ConfiguracionIntegracionDto;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.contratos.ParametroSistemaDto;
import es.uclm.esi.iso2.contratos.ResultadoIntegracionDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

class AplicacionClienteTest {

    private static final String ABRIR_CU06 = "Solicitar prueba diagnóstica";
    private static final String ABRIR_CU20 = "Gestionar integraciones";
    private static final AutenticacionSSO AUTENTICACION = (dni, clave) -> Rol.MEDICO;
    private static final AutenticacionSSO AUTENTICACION_ADMINISTRADOR =
            (dni, clave) -> Rol.ADMINISTRADOR;
    private static final SolicitudPruebaDiagnostica SOLICITUDES =
            datos -> fail("La composición del navegador no debe registrar solicitudes");

    private static final GestionPacientes PACIENTES = new GestionPacientes() {
        @Override
        public Optional<PacienteDto> consultarPaciente(String dni) {
            return Optional.empty();
        }

        @Override
        public PacienteDto darAltaPaciente(String dni, DatosPacienteDto datos) {
            return fail("Alta inesperada");
        }

        @Override
        public PacienteDto modificarPaciente(String dni, DatosPacienteDto datos) {
            return fail("Modificación inesperada");
        }

        @Override
        public PacienteDto darBajaPaciente(String dni) {
            return fail("Baja inesperada");
        }
    };

    private static final GestionParametrosSistema PARAMETROS = new GestionParametrosSistema() {
        @Override
        public boolean establecerParametro(String clave, String valor, String descripcion, String categoria) {
            return fail("Escritura inesperada");
        }

        @Override
        public Optional<ParametroSistemaDto> obtenerParametro(String clave) {
            return Optional.empty();
        }

        @Override
        public List<ParametroSistemaDto> obtenerTodosLosParametros() {
            return List.of();
        }

        @Override
        public boolean eliminarParametro(String clave) {
            return fail("Eliminación inesperada");
        }
    };

    private static final GestionIntegraciones INTEGRACIONES = new GestionIntegraciones() {
        @Override
        public IntegracionDto registrarIntegracion(Rol rolActor, ConfiguracionIntegracionDto configuracion) {
            return fail("Registro inesperado");
        }

        @Override
        public ResultadoIntegracionDto activarYVerificar(Rol rolActor, String idIntegracion) {
            return fail("Verificación inesperada");
        }

        @Override
        public EstadoIntegracionDto deshabilitarIntegracion(Rol rolActor, String idIntegracion) {
            return fail("Deshabilitación inesperada");
        }

        @Override
        public List<IntegracionDto> consultarIntegraciones(Rol rolActor) {
            return List.of();
        }
    };

    @Test
    void cpc45RechazaAutenticacionNula() {
        assertThrows(NullPointerException.class, () -> new AplicacionCliente(null));
    }

    @Test
    void creaObjetosConLosConstructoresYLasFabricas() {
        assertAll(
                () -> assertNotNull(new AplicacionCliente(AUTENTICACION)),
                () -> assertNotNull(new AplicacionCliente(AUTENTICACION, PACIENTES)),
                () -> assertNotNull(new AplicacionCliente(AUTENTICACION, PARAMETROS)),
                () -> assertNotNull(new AplicacionCliente(AUTENTICACION, PACIENTES, PARAMETROS)),
                () -> assertNotNull(AplicacionCliente.conSolicitudesMedico(AUTENTICACION, SOLICITUDES)),
                () -> assertNotNull(AplicacionCliente.conSolicitudesMedico(
                        AUTENTICACION, PACIENTES, PARAMETROS, SOLICITUDES)));
    }

    @Test
    void creaAplicacionConTodasLasDependencias() {
        var aplicacion = AplicacionCliente.completa(
                doble(GestionSesiones.class), ref -> null, doble(GestionCitasAdministrativas.class),
                SOLICITUDES, PACIENTES, doble(GestionAgendas.class), PARAMETROS, INTEGRACIONES,
                ref -> null, ref -> null, ref -> null, ref -> null, ref -> null, ref -> null,
                ref -> null, ref -> null, ref -> null, ref -> null, ref -> null, ref -> null, ref -> null);

        assertNotNull(aplicacion);
    }

    private static <T> T doble(Class<T> tipo) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] { tipo },
                (proxy, metodo, argumentos) -> {
                    throw new AssertionError("Llamada inesperada: " + metodo);
                }));
    }

    @Test
    void losConstructoresConservanLaValidacionDeDependenciasObligatorias() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new AplicacionCliente(null, PACIENTES)),
                () -> assertThrows(NullPointerException.class,
                        () -> new AplicacionCliente(AUTENTICACION, (GestionPacientes) null)),
                () -> assertThrows(NullPointerException.class, () -> new AplicacionCliente(null, PARAMETROS)),
                () -> assertThrows(NullPointerException.class,
                        () -> new AplicacionCliente(AUTENTICACION, (GestionParametrosSistema) null)),
                () -> assertThrows(NullPointerException.class,
                        () -> new AplicacionCliente(null, PACIENTES, PARAMETROS)),
                () -> assertThrows(NullPointerException.class,
                        () -> new AplicacionCliente(AUTENTICACION, null, PARAMETROS)),
                () -> assertThrows(NullPointerException.class,
                        () -> new AplicacionCliente(AUTENTICACION, PACIENTES, null)));
    }

    @Test
    void lasFabricasRechazanCadaDependenciaNula() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(null, SOLICITUDES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(AUTENTICACION, null)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(null, PACIENTES, PARAMETROS, SOLICITUDES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(AUTENTICACION, null, PARAMETROS, SOLICITUDES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(AUTENTICACION, PACIENTES, null, SOLICITUDES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conSolicitudesMedico(AUTENTICACION, PACIENTES, PARAMETROS, null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("configuraciones")
    void componeSoloLasOpcionesSuministradas(String caso, AplicacionCliente aplicacion,
            boolean cu06, boolean cu12, boolean cu17) throws Exception {
        enEdt(() -> {
            var navegador = aplicacion.crearNavegador();
            assertInstanceOf(VistaInicioSesion.class, visible(navegador));
            assertEquals(cu06 ? 1 : 0, componentes(navegador.getPanelPrincipal())
                    .filter(VistaSolicitudPruebaDiagnostica.class::isInstance).count());
            comprobarOpcion(navegador, Rol.MEDICO, ABRIR_CU06, cu06);
            comprobarOpcion(navegador, Rol.ADMINISTRATIVO, "Gestionar pacientes", cu12);
            comprobarOpcion(navegador, Rol.ADMINISTRADOR, "Configurar parámetros", cu17);
        });
    }

    @Test
    void inicializaCu06UnaVezYComparteLaSesionDelLogin() throws Exception {
        var llamadas = new AtomicInteger();
        var resultado = new SolicitudPruebaDto("SOL-COMPOSICION", "PENDIENTE_CITACION");
        var aplicacion = AplicacionCliente.conSolicitudesMedico(AUTENTICACION, datos -> {
            llamadas.incrementAndGet();
            return resultado;
        });
        var navegador = enEdt(() -> aplicacion.crearNavegador());
        var vista = enEdt(() -> componentes(navegador.getPanelPrincipal())
                .filter(VistaSolicitudPruebaDiagnostica.class::isInstance)
                .map(VistaSolicitudPruebaDiagnostica.class::cast).findFirst().orElseThrow());
        enEdt(() -> {
            comprobarListeners(vista);
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            var areaMedica = visible(navegador);
            boton(areaMedica, ABRIR_CU06).doClick(0);
            assertSame(areaMedica, visible(navegador));
            navegador.mostrarInicioSesion();
            var inicio = visible(navegador);
            componentes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText("DNI-PRUEBA");
            componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText("clave-prueba");
            boton(inicio, "Iniciar sesión").doClick(0);
        });
        esperarEnEdt(() -> !(visible(navegador) instanceof VistaInicioSesion));
        enEdt(() -> {
            var areaMedica = visible(navegador);
            var abrir = boton(areaMedica, ABRIR_CU06);
            assertFalse(componentes(areaMedica).anyMatch(vista::equals));
            assertEquals(0, llamadas.get());
            abrir.doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vista::equals));
            campo(vista, "DNI del paciente").setText("BORRADOR");
            boton(visible(navegador), "Volver al área del médico").doClick(0);
            assertSame(areaMedica, visible(navegador));
            assertEquals("", vista.getDniPacienteIntroducido());

            abrir.doClick(0);
            comprobarListeners(vista);
            campo(vista, "DNI del paciente").setText("12345678A");
            campo(vista, "Código del tipo de prueba").setText("RX-TORAX");
            componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                    .filter(JTextArea::isEditable).forEach(area -> area.setText("Texto de prueba"));
            componentes(vista).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast)
                    .filter(radio -> "ORDINARIO".equals(radio.getText()))
                    .findFirst().orElseThrow().doClick(0);
            boton(vista, "Registrar solicitud").doClick(0);
        });
        esperarEnEdt(() -> componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .anyMatch(area -> !area.isEditable() && area.getText().contains(resultado.idSolicitud())));
        assertEquals(1, llamadas.get());
    }

    @Test
    void componeCu20DeFormaIndividual() throws Exception {
        var aplicacion = AplicacionCliente.conGestionIntegraciones(AUTENTICACION_ADMINISTRADOR, INTEGRACIONES);
        var navegador = enEdt(aplicacion::crearNavegador);

        enEdt(() -> {
            assertEquals(1, componentes(navegador.getPanelPrincipal())
                    .filter(VistaGestionIntegraciones.class::isInstance).count());
            comprobarOpcion(navegador, Rol.ADMINISTRADOR, ABRIR_CU20, true);
            comprobarOpcion(navegador, Rol.ADMINISTRADOR, "Configurar parámetros", false);
            comprobarOpcion(navegador, Rol.ADMINISTRATIVO, "Gestionar pacientes", false);
            comprobarOpcion(navegador, Rol.MEDICO, ABRIR_CU06, false);
        });
    }

    @Test
    void componeCu20JuntoConCu12Cu17YCu06() throws Exception {
        var aplicacion = AplicacionCliente.conGestionIntegraciones(
                AUTENTICACION_ADMINISTRADOR, PACIENTES, PARAMETROS, SOLICITUDES, INTEGRACIONES);
        var navegador = enEdt(aplicacion::crearNavegador);

        enEdt(() -> {
            assertEquals(1, componentes(navegador.getPanelPrincipal())
                    .filter(VistaGestionPacientes.class::isInstance).count());
            assertEquals(1, componentes(navegador.getPanelPrincipal())
                    .filter(VistaConfiguracionParametros.class::isInstance).count());
            assertEquals(1, componentes(navegador.getPanelPrincipal())
                    .filter(VistaSolicitudPruebaDiagnostica.class::isInstance).count());
            assertEquals(1, componentes(navegador.getPanelPrincipal())
                    .filter(VistaGestionIntegraciones.class::isInstance).count());
            comprobarOpcion(navegador, Rol.ADMINISTRATIVO, "Gestionar pacientes", true);
            comprobarOpcion(navegador, Rol.ADMINISTRADOR, "Configurar parámetros", true);
            comprobarOpcion(navegador, Rol.ADMINISTRADOR, ABRIR_CU20, true);
            comprobarOpcion(navegador, Rol.MEDICO, ABRIR_CU06, true);
        });
    }

    @Test
    void lasFabricasDeCu20RechazanDependenciasNulas() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(null, INTEGRACIONES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(AUTENTICACION_ADMINISTRADOR, null)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(
                                null, PACIENTES, PARAMETROS, SOLICITUDES, INTEGRACIONES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(
                                AUTENTICACION_ADMINISTRADOR, null, PARAMETROS, SOLICITUDES, INTEGRACIONES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(
                                AUTENTICACION_ADMINISTRADOR, PACIENTES, null, SOLICITUDES, INTEGRACIONES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(
                                AUTENTICACION_ADMINISTRADOR, PACIENTES, PARAMETROS, null, INTEGRACIONES)),
                () -> assertThrows(NullPointerException.class,
                        () -> AplicacionCliente.conGestionIntegraciones(
                                AUTENTICACION_ADMINISTRADOR, PACIENTES, PARAMETROS, SOLICITUDES, null)));
    }

    private static Stream<Arguments> configuraciones() {
        return Stream.of(
                Arguments.of("CU00", new AplicacionCliente(AUTENTICACION), false, false, false),
                Arguments.of("CU12", new AplicacionCliente(AUTENTICACION, PACIENTES), false, true, false),
                Arguments.of("CU17", new AplicacionCliente(AUTENTICACION, PARAMETROS), false, false, true),
                Arguments.of("CU12 y CU17", new AplicacionCliente(AUTENTICACION, PACIENTES, PARAMETROS),
                        false, true, true),
                Arguments.of("CU06", AplicacionCliente.conSolicitudesMedico(AUTENTICACION, SOLICITUDES),
                        true, false, false),
                Arguments.of("CU06, CU12 y CU17",
                        AplicacionCliente.conSolicitudesMedico(AUTENTICACION, PACIENTES, PARAMETROS, SOLICITUDES),
                        true, true, true));
    }

    private static void comprobarOpcion(NavegadorAplicacion navegador, Rol rol, String texto, boolean presente) {
        assertTrue(navegador.mostrarVistaSegunRol(rol));
        assertEquals(presente, componentes(visible(navegador)).filter(JButton.class::isInstance)
                .map(JButton.class::cast).anyMatch(boton -> texto.equals(boton.getText())));
    }

    private static void comprobarListeners(VistaSolicitudPruebaDiagnostica vista) {
        assertEquals(1, boton(vista, "Registrar solicitud").getActionListeners().length);
        assertEquals(1, boton(vista, "Limpiar").getActionListeners().length);
    }

    private static JPanel visible(NavegadorAplicacion navegador) {
        var tarjetas = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                .filter(Component::isVisible).toList();
        assertEquals(1, tarjetas.size());
        return assertInstanceOf(JPanel.class, tarjetas.getFirst());
    }
}
