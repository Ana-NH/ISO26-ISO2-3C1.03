
package es.uclm.esi.iso2.cliente.navegacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorGestionAgendasTest {

    private NavegadorAplicacion navegador;
    private VistaInicioSesion vistaInicioSesion;
    private VistaGestionAgendas vistaAgendas;

    private AtomicBoolean accesoAdministrativo;
    private AtomicInteger entradas;
    private AtomicInteger salidas;

    @BeforeEach
    void preparar() throws Exception {

        accesoAdministrativo = new AtomicBoolean(true);
        entradas = new AtomicInteger();
        salidas = new AtomicInteger();

        enEdt(() -> {

            vistaInicioSesion = new VistaInicioSesion();
            vistaAgendas = new VistaGestionAgendas();

            navegador = new NavegadorAplicacion(
                    vistaInicioSesion);
        });
    }

    // ==================================================
    // CPN01: REGISTRO DE LA PANTALLA CU14
    // ==================================================

    @Test
    void cpn01RegistraGestionAgendas() throws Exception {

        enEdt(() -> {

            registrarAgendas();

            assertNotNull(boton("Gestionar agendas"));

            assertTrue(SwingUtilities.isDescendingFrom(
                    vistaAgendas,
                    navegador.getPanelPrincipal()));

            assertTrue(vistaInicioSesion.isVisible());

            assertFalse(visibleEnNavegador(vistaAgendas));

            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());
        });
    }

    // ==================================================
    // CPN02: ACCESO ADMINISTRATIVO AUTORIZADO
    // ==================================================

    @Test
    void cpn02PermiteAccesoAdministrativo()
            throws Exception {

        enEdt(() -> {

            registrarAgendas();

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            assertTrue(visibleEnNavegador(
                    boton("Gestionar agendas")));

            boton("Gestionar agendas").doClick(0);

            assertTrue(visibleEnNavegador(vistaAgendas));

            assertEquals(1, entradas.get());
            assertEquals(0, salidas.get());

            assertFalse(vistaInicioSesion.isVisible());
        });
    }

    // ==================================================
    // CPN03: ACCESO ADMINISTRATIVO NO AUTORIZADO
    // ==================================================

    @Test
    void cpn03RechazaAccesoNoAutorizado()
            throws Exception {

        enEdt(() -> {

            registrarAgendas();

            accesoAdministrativo.set(false);

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            boton("Gestionar agendas").doClick(0);

            assertFalse(visibleEnNavegador(vistaAgendas));

            assertTrue(areaVisible(Rol.ADMINISTRATIVO));

            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());
        });
    }

    // ==================================================
    // CPN04: VOLVER AL ÁREA ADMINISTRATIVA
    // ==================================================

    @Test
    void cpn04VuelveAlAreaAdministrativa()
            throws Exception {

        enEdt(() -> {

            entrarEnAgendas();

            botonVisible(
                    "Volver al área administrativa")
                    .doClick(0);

            assertTrue(areaVisible(Rol.ADMINISTRATIVO));

            assertFalse(visibleEnNavegador(vistaAgendas));

            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());
        });
    }

    // ==================================================
    // CPN05: VOLVER SIN SESIÓN AUTORIZADA
    // ==================================================

    @Test
    void cpn05VuelveAlInicioSesionSinAutorizacion()
            throws Exception {

        enEdt(() -> {

            entrarEnAgendas();

            accesoAdministrativo.set(false);

            botonVisible(
                    "Volver al área administrativa")
                    .doClick(0);

            assertTrue(vistaInicioSesion.isVisible());

            assertFalse(visibleEnNavegador(vistaAgendas));

            assertFalse(areaVisible(Rol.ADMINISTRATIVO));

            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());
        });
    }

    // ==================================================
    // CPN06: REGISTRO DUPLICADO
    // ==================================================

    @Test
    void cpn06RechazaRegistroDuplicado()
            throws Exception {

        enEdt(() -> {

            registrarAgendas();

            assertThrows(
                    IllegalStateException.class,
                    () -> navegador.registrarGestionAgendas(
                            new VistaGestionAgendas(),
                            accesoAdministrativo::get,
                            entradas::incrementAndGet,
                            salidas::incrementAndGet));

            long botonesAgendas = buscarComponentes(
                    navegador.getPanelPrincipal(),
                    JButton.class)
                    .stream()
                    .filter(boton ->
                            "Gestionar agendas".equals(
                                    boton.getText()))
                    .count();

            assertEquals(1L, botonesAgendas);
        });
    }

    // ==================================================
    // CPN07: DEPENDENCIAS NULAS
    // ==================================================

    @Test
    void cpn07RechazaDependenciasNulas()
            throws Exception {

        enEdt(() -> {

            assertThrows(
                    NullPointerException.class,
                    () -> navegador.registrarGestionAgendas(
                            null,
                            accesoAdministrativo::get,
                            entradas::incrementAndGet,
                            salidas::incrementAndGet));

            assertThrows(
                    NullPointerException.class,
                    () -> navegador.registrarGestionAgendas(
                            vistaAgendas,
                            null,
                            entradas::incrementAndGet,
                            salidas::incrementAndGet));

            assertThrows(
                    NullPointerException.class,
                    () -> navegador.registrarGestionAgendas(
                            vistaAgendas,
                            accesoAdministrativo::get,
                            null,
                            salidas::incrementAndGet));

            assertThrows(
                    NullPointerException.class,
                    () -> navegador.registrarGestionAgendas(
                            vistaAgendas,
                            accesoAdministrativo::get,
                            entradas::incrementAndGet,
                            null));

            // Después de rechazar las dependencias nulas,
            // debe seguir siendo posible registrar CU14.
            registrarAgendas();

            assertNotNull(boton("Gestionar agendas"));
        });
    }

    // ==================================================
    // CPN08: COEXISTENCIA DE CU12 Y CU14
    // ==================================================

    @Test
    void cpn08CoexistenGestionPacientesYAgendas()
            throws Exception {

        enEdt(() -> {

            JPanel vistaPacientes = new JPanel();

            AtomicInteger entradasPacientes =
                    new AtomicInteger();

            AtomicInteger salidasPacientes =
                    new AtomicInteger();

            navegador.registrarGestionPacientes(
                    vistaPacientes,
                    accesoAdministrativo::get,
                    entradasPacientes::incrementAndGet,
                    salidasPacientes::incrementAndGet);

            registrarAgendas();

            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            JButton gestionarPacientes =
                    boton("Gestionar pacientes");

            JButton gestionarAgendas =
                    boton("Gestionar agendas");

            assertTrue(visibleEnNavegador(
                    gestionarPacientes));

            assertTrue(visibleEnNavegador(
                    gestionarAgendas));

            assertSame(
                    gestionarPacientes.getParent(),
                    gestionarAgendas.getParent());

            // Acceso al CU12.
            gestionarPacientes.doClick(0);

            assertTrue(visibleEnNavegador(vistaPacientes));

            assertFalse(visibleEnNavegador(vistaAgendas));

            assertEquals(1, entradasPacientes.get());

            botonVisible(
                    "Volver al área administrativa")
                    .doClick(0);

            assertEquals(1, salidasPacientes.get());

            // Acceso al CU14.
            gestionarAgendas.doClick(0);

            assertTrue(visibleEnNavegador(vistaAgendas));

            assertFalse(visibleEnNavegador(vistaPacientes));

            assertEquals(1, entradas.get());

            botonVisible(
                    "Volver al área administrativa")
                    .doClick(0);

            assertEquals(1, salidas.get());

            // Las dos opciones deben seguir disponibles.
            assertTrue(visibleEnNavegador(
                    gestionarPacientes));

            assertTrue(visibleEnNavegador(
                    gestionarAgendas));
        });
    }

    // ==================================================
    // CPN09: OTROS ROLES NO ACCEDEN AL CU14
    // ==================================================

    @Test
    void cpn09OtrosRolesNoAccedenAgendas()
            throws Exception {

        enEdt(() -> {

            registrarAgendas();

            Rol[] otrosRoles = {
                    Rol.PACIENTE,
                    Rol.MEDICO,
                    Rol.ADMINISTRADOR
            };

            for (Rol rol : otrosRoles) {

                navegador.mostrarVistaSegunRol(rol);

                assertTrue(areaVisible(rol));

                assertFalse(visibleEnNavegador(
                        boton("Gestionar agendas")));

                // Aunque se invoque programáticamente
                // el botón oculto, no debe abrir CU14.
                boton("Gestionar agendas").doClick(0);

                assertFalse(
                        visibleEnNavegador(vistaAgendas));

                assertTrue(areaVisible(rol));

                assertEquals(0, entradas.get());
                assertEquals(0, salidas.get());
            }
        });
    }

    // ==================================================
    // CPN10: SALIDA MEDIANTE NAVEGACIÓN GENERAL
    // ==================================================

    @Test
    void cpn10EjecutaSalidaAlCambiarTarjeta()
            throws Exception {

        enEdt(() -> {

            entrarEnAgendas();

            navegador.mostrarInicioSesion();

            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());

            assertTrue(vistaInicioSesion.isVisible());

            assertFalse(visibleEnNavegador(vistaAgendas));

            // No se debe ejecutar de nuevo la salida
            // si ya no estamos en CU14.
            navegador.mostrarInicioSesion();

            assertEquals(1, salidas.get());

            // Volver a entrar y cambiar a otro rol.
            navegador.mostrarVistaSegunRol(
                    Rol.ADMINISTRATIVO);

            boton("Gestionar agendas").doClick(0);

            assertEquals(2, entradas.get());

            navegador.mostrarVistaSegunRol(Rol.MEDICO);

            assertEquals(2, salidas.get());

            assertTrue(areaVisible(Rol.MEDICO));

            assertFalse(visibleEnNavegador(vistaAgendas));
        });
    }

    // ==================================================
    // MÉTODOS AUXILIARES
    // ==================================================

    private void registrarAgendas() {

        navegador.registrarGestionAgendas(
                vistaAgendas,
                accesoAdministrativo::get,
                entradas::incrementAndGet,
                salidas::incrementAndGet);
    }

    private void entrarEnAgendas() {

        registrarAgendas();

        navegador.mostrarVistaSegunRol(
                Rol.ADMINISTRATIVO);

        boton("Gestionar agendas").doClick(0);

        assertTrue(visibleEnNavegador(vistaAgendas));
    }

    private JButton boton(String texto) {

        return buscarComponentes(
                navegador.getPanelPrincipal(),
                JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "No se encontró el botón: "
                                        + texto));
    }

    private JButton botonVisible(String texto) {

        return buscarComponentes(
                navegador.getPanelPrincipal(),
                JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .filter(this::visibleEnNavegador)
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError(
                                "No se encontró el botón visible: "
                                        + texto));
    }

    private boolean areaVisible(Rol rol) {

        String texto = "Área inicial: " + rol.name();

        return buscarComponentes(
                navegador.getPanelPrincipal(),
                JLabel.class)
                .stream()
                .filter(etiqueta ->
                        texto.equals(etiqueta.getText()))
                .anyMatch(this::visibleEnNavegador);
    }

    private boolean visibleEnNavegador(
            Component componente) {

        Component actual = componente;

        while (actual != null) {

            if (!actual.isVisible()) {
                return false;
            }

            if (actual == navegador.getPanelPrincipal()) {
                return true;
            }

            actual = actual.getParent();
        }

        return false;
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Container contenedor,
                    Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        for (Component componente :
                contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {

                resultado.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {

                resultado.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return resultado;
    }

    private static void enEdt(Runnable accion)
            throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }
}
