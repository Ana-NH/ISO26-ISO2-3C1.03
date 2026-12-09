package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.SwingCu12.boton;
import static es.uclm.esi.iso2.cliente.SwingCu12.componentes;
import static es.uclm.esi.iso2.cliente.SwingCu12.enEdt;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

@DisplayName("CU04 - Navegación de incidencias y encuestas")
class NavegadorAplicacionCu04Test {

    private static final String OPCION =
            "Incidencias y encuestas";

    private NavegadorAplicacion navegador;
    private VistaInicioSesion inicio;
    private JPanel vista;

    private AtomicBoolean acceso;
    private AtomicInteger entradas;
    private AtomicInteger salidas;
    private AtomicInteger cierres;

    @BeforeEach
    void preparar() throws Exception {

        acceso = new AtomicBoolean(true);
        entradas = new AtomicInteger();
        salidas = new AtomicInteger();
        cierres = new AtomicInteger();

        enEdt(() -> {
            inicio = new VistaInicioSesion();
            navegador = new NavegadorAplicacion(inicio);
            vista = new JPanel();
        });
    }

    @Test
    @DisplayName("N01 - Registrar la pantalla CU04")
    void registrarPantalla() throws Exception {

        enEdt(() -> {

            registrarCu04();

            assertTrue(componentes(
                    navegador.getPanelPrincipal())
                    .anyMatch(c -> c == vista));

            assertSame(inicio, visible());
            assertFalse(opcionVisible());
            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());
        });
    }

    @Test
    @DisplayName("N02 - Paciente con contrato disponible")
    void opcionVisibleParaPaciente() throws Exception {

        enEdt(() -> {

            registrarCu04();

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertTrue(opcionVisible());
            assertTrue(boton(visible(), OPCION).isEnabled());
            assertEquals(0, entradas.get());
        });
    }

    @Test
    @DisplayName("N03 - Paciente sin contrato disponible")
    void opcionOcultaSinContrato() throws Exception {

        enEdt(() -> {

            acceso.set(false);

            registrarCu04();

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertFalse(opcionVisible());

            boton(navegador.getPanelPrincipal(), OPCION)
                    .doClick(0);

            assertTrue(areaVisible(Rol.PACIENTE));
            assertEquals(0, entradas.get());
        });
    }

    @ParameterizedTest(name = "{0} - Acceso no disponible para {1}")
    @CsvSource({
        "N04,MEDICO",
        "N05,ADMINISTRATIVO",
        "N06,ADMINISTRADOR"
    })
    void accesoNoDisponibleParaOtrosRoles(
            String caso, Rol rol) throws Exception {

        enEdt(() -> {

            registrarCu04();

            navegador.mostrarVistaSegunRol(rol);

            assertTrue(areaVisible(rol));
            assertFalse(opcionVisible());

            boton(navegador.getPanelPrincipal(), OPCION)
                    .doClick(0);

            assertTrue(areaVisible(rol));
            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());
        });
    }

    @Test
    @DisplayName("N07 - Activar la pantalla CU04")
    void activarPantalla() throws Exception {

        enEdt(() -> {

            registrarCu04();
            abrirCu04();

            assertTrue(vistaEnPantalla());
            assertEquals(1, entradas.get());
            assertEquals(0, salidas.get());
            assertFalse(opcionVisible());

            assertTrue(boton(
                    visible(), "Cerrar sesión").isEnabled());
        });
    }

    @Test
    @DisplayName("N08 - Volver al área del paciente")
    void desactivarAlVolver() throws Exception {

        enEdt(() -> {

            registrarCu04();
            abrirCu04();

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertTrue(areaVisible(Rol.PACIENTE));
            assertFalse(vistaEnPantalla());
            assertTrue(opcionVisible());
            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());
            assertEquals(0, cierres.get());

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertEquals(1, salidas.get());

            abrirCu04();

            assertEquals(2, entradas.get());
            assertTrue(vistaEnPantalla());
        });
    }

    @Test
    @DisplayName("N09 - Cerrar sesión desde CU04")
    void cerrarSesionDesdeCu04() throws Exception {

        enEdt(() -> {

            registrarCu04();
            abrirCu04();

            JButton cerrar = boton(
                    visible(), "Cerrar sesión");

            cerrar.doClick(0);

            assertSame(inicio, visible());
            assertFalse(vistaEnPantalla());
            assertFalse(opcionVisible());

            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());
            assertEquals(1, cierres.get());

            // Un botón de una tarjeta antigua no debe
            // volver a ejecutar el cierre de sesión.
            cerrar.doClick(0);

            assertEquals(1, cierres.get());
            assertEquals(1, salidas.get());
        });
    }

    @Test
    @DisplayName("N10 - Rechazar registro duplicado")
    void rechazarRegistroDuplicado() throws Exception {

        enEdt(() -> {

            registrarCu04();

            assertThrowsExactly(
                    IllegalStateException.class,
                    this::registrarCu04);

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            long opciones = componentes(
                    navegador.getPanelPrincipal())
                    .filter(JButton.class::isInstance)
                    .map(JButton.class::cast)
                    .filter(b -> OPCION.equals(b.getText()))
                    .count();

            assertEquals(1L, opciones);

            abrirCu04();

            assertEquals(1, entradas.get());
        });
    }

    @Test
    @DisplayName("N11 - Actualizar disponibilidad del contrato")
    void actualizarDisponibilidad() throws Exception {

        enEdt(() -> {

            acceso.set(false);

            registrarCu04();

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertFalse(opcionVisible());

            acceso.set(true);

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertTrue(opcionVisible());

            acceso.set(false);

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertFalse(opcionVisible());

            boton(navegador.getPanelPrincipal(), OPCION)
                    .doClick(0);

            assertEquals(0, entradas.get());
            assertTrue(areaVisible(Rol.PACIENTE));
        });
    }

    @Test
    @DisplayName("N12 - Mantener navegación de casos anteriores")
    void conservarNavegacionAnterior() throws Exception {

        enEdt(() -> {

            JPanel vistaNotificaciones = new JPanel();
            JPanel vistaSeguimientos = new JPanel();

            AtomicInteger entradasNotificaciones =
                    new AtomicInteger();

            AtomicInteger salidasNotificaciones =
                    new AtomicInteger();

            AtomicInteger entradasSeguimientos =
                    new AtomicInteger();

            AtomicInteger salidasSeguimientos =
                    new AtomicInteger();

            navegador.registrarNotificacionesPaciente(
                    vistaNotificaciones,
                    () -> true,
                    entradasNotificaciones::incrementAndGet,
                    salidasNotificaciones::incrementAndGet,
                    navegador::mostrarInicioSesion);

            navegador.registrarConsultaSeguimientoPaciente(
                    vistaSeguimientos,
                    () -> true,
                    entradasSeguimientos::incrementAndGet,
                    salidasSeguimientos::incrementAndGet,
                    navegador::mostrarInicioSesion);

            registrarCu04();

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertTrue(opcionVisible());

            assertTrue(boton(
                    visible(), "Notificaciones").isVisible());

            assertTrue(boton(
                    visible(), "Seguimientos").isVisible());

            // Acceso al CU02.
            boton(visible(), "Notificaciones").doClick(0);

            assertTrue(componentes(visible())
                    .anyMatch(c -> c == vistaNotificaciones));

            assertEquals(1, entradasNotificaciones.get());
            assertEquals(0, entradas.get());

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertEquals(1, salidasNotificaciones.get());

            // Acceso al CU05.
            boton(visible(), "Seguimientos").doClick(0);

            assertTrue(componentes(visible())
                    .anyMatch(c -> c == vistaSeguimientos));

            assertEquals(1, entradasSeguimientos.get());
            assertEquals(0, entradas.get());

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertEquals(1, salidasSeguimientos.get());

            // Acceso al CU04.
            abrirCu04();

            assertTrue(vistaEnPantalla());
            assertEquals(1, entradas.get());

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);

            assertEquals(1, salidas.get());
            assertEquals(1, salidasNotificaciones.get());
            assertEquals(1, salidasSeguimientos.get());

            assertTrue(opcionVisible());

            assertTrue(boton(
                    visible(), "Notificaciones").isVisible());

            assertTrue(boton(
                    visible(), "Seguimientos").isVisible());
        });
    }

    private void registrarCu04() {

        navegador.registrarIncidenciasEncuestasPaciente(
                vista,
                acceso::get,
                entradas::incrementAndGet,
                salidas::incrementAndGet,
                () -> {
                    cierres.incrementAndGet();
                    acceso.set(false);
                    navegador.mostrarInicioSesion();
                });
    }

    private void abrirCu04() {

        navegador.mostrarVistaSegunRol(Rol.PACIENTE);

        boton(visible(), OPCION).doClick(0);
    }

    private Container visible() {

        return (Container) Arrays.stream(
                navegador.getPanelPrincipal().getComponents())
                .filter(Component::isVisible)
                .findFirst()
                .orElseThrow();
    }

    private boolean opcionVisible() {

        return componentes(visible())
                .filter(JButton.class::isInstance)
                .map(JButton.class::cast)
                .anyMatch(b -> b.isVisible()
                        && OPCION.equals(b.getText()));
    }

    private boolean vistaEnPantalla() {

        return componentes(visible())
                .anyMatch(c -> c == vista);
    }

    private boolean areaVisible(Rol rol) {

        return componentes(visible())
                .filter(JLabel.class::isInstance)
                .map(JLabel.class::cast)
                .anyMatch(etiqueta ->
                        ("Área inicial: " + rol.name())
                                .equals(etiqueta.getText()));
    }
}