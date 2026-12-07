package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorGestionIntegracionesTest {

    private static final String ABRIR = "Gestionar integraciones";
    private static final String VOLVER = "Volver al área de administrador";

    @Test
    void entraDesdeElAreaAdministradorYVuelveUnaVez() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            JPanel areaAdministrador = pantallas.visible();
            JButton abrir = boton(areaAdministrador, ABRIR);

            abrir.doClick(0);

            assertTrue(componentes(pantallas.visible()).anyMatch(pantallas.vista::equals));
            assertEquals(1, pantallas.entradas.get());
            assertEquals(0, pantallas.salidas.get());
            abrir.doClick(0);
            assertEquals(1, pantallas.entradas.get());

            JButton volver = boton(pantallas.visible(), VOLVER);
            volver.doClick(0);

            assertSame(areaAdministrador, pantallas.visible());
            assertEquals(1, pantallas.salidas.get());
            volver.doClick(0);
            assertEquals(1, pantallas.salidas.get());
        });
    }

    @Test
    void rechazaLaEntradaSinSesion() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.sesion = Optional.empty();
            pantallas.navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            JPanel areaAdministrador = pantallas.visible();

            boton(areaAdministrador, ABRIR).doClick(0);

            assertSame(areaAdministrador, pantallas.visible());
            assertEquals(0, pantallas.entradas.get());
            assertEquals(0, pantallas.salidas.get());
        });
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = "ADMINISTRADOR", mode = EnumSource.Mode.EXCLUDE)
    void rechazaLaEntradaConCualquierOtroRol(Rol rol) throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.sesion = Optional.of(new SesionUsuario(rol));
            pantallas.navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            JPanel areaAdministrador = pantallas.visible();

            boton(areaAdministrador, ABRIR).doClick(0);

            assertSame(areaAdministrador, pantallas.visible());
            assertEquals(0, pantallas.entradas.get());
            assertEquals(0, pantallas.salidas.get());
        });
    }

    @Test
    void impideEntrarDesdeOtroDestinoAunqueLaSesionSeaDeAdministrador() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.navegador.mostrarVistaSegunRol(Rol.MEDICO);
            JPanel areaMedica = pantallas.visible();

            boton(pantallas.navegador.getPanelPrincipal(), ABRIR).doClick(0);

            assertSame(areaMedica, pantallas.visible());
            assertEquals(0, pantallas.entradas.get());
            assertEquals(0, pantallas.salidas.get());
        });
    }

    @Test
    void vuelveAlInicioYDesactivaCuandoSePierdeElAcceso() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.abrir();
            pantallas.sesion = Optional.empty();

            JButton volver = boton(pantallas.visible(), VOLVER);
            volver.doClick(0);

            assertSame(pantallas.inicio, pantallas.visible());
            assertEquals(1, pantallas.entradas.get());
            assertEquals(1, pantallas.salidas.get());
            volver.doClick(0);
            assertEquals(1, pantallas.salidas.get());
        });
    }

    @ParameterizedTest
    @EnumSource(RutaSalida.class)
    void desactivaUnaVezAlSalirPorOtraRuta(RutaSalida ruta) throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.abrir();

            if (ruta == RutaSalida.INICIO) {
                pantallas.navegador.mostrarInicioSesion();
            } else {
                pantallas.navegador.mostrarVistaSegunRol(Rol.MEDICO);
            }

            assertEquals(1, pantallas.entradas.get());
            assertEquals(1, pantallas.salidas.get());
            pantallas.navegador.mostrarInicioSesion();
            assertEquals(1, pantallas.salidas.get());
        });
    }

    @ParameterizedTest
    @EnumSource(OrdenRegistro.class)
    void conservaLasOpcionesDeCu17YCu20EnAmbosOrdenesYNoAfectaCu12NiCu06(
            OrdenRegistro orden) throws Exception {
        enEdt(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            var vistaCu12 = new JPanel();
            var vistaCu17 = new JPanel();
            var vistaCu20 = new JPanel();
            var vistaCu06 = new JPanel();
            var entradasCu12 = new AtomicInteger();
            var salidasCu12 = new AtomicInteger();
            var entradasCu17 = new AtomicInteger();
            var salidasCu17 = new AtomicInteger();
            var entradasCu20 = new AtomicInteger();
            var salidasCu20 = new AtomicInteger();
            var entradasCu06 = new AtomicInteger();
            var salidasCu06 = new AtomicInteger();

            navegador.registrarGestionPacientes(
                    vistaCu12, () -> true, entradasCu12::incrementAndGet, salidasCu12::incrementAndGet);
            if (orden == OrdenRegistro.CU20_PRIMERO) {
                registrarCu20(navegador, vistaCu20, entradasCu20, salidasCu20);
                registrarCu17(navegador, vistaCu17, entradasCu17, salidasCu17);
            } else {
                registrarCu17(navegador, vistaCu17, entradasCu17, salidasCu17);
                registrarCu20(navegador, vistaCu20, entradasCu20, salidasCu20);
            }
            navegador.registrarSolicitudPruebaDiagnostica(
                    vistaCu06, () -> true, entradasCu06::incrementAndGet, salidasCu06::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            JPanel areaAdministrador = visible(navegador);
            assertNotNull(boton(areaAdministrador, "Configurar parámetros"));
            assertNotNull(boton(areaAdministrador, ABRIR));

            boton(areaAdministrador, ABRIR).doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vistaCu20::equals));
            boton(visible(navegador), VOLVER).doClick(0);
            assertEquals(1, entradasCu20.get());
            assertEquals(1, salidasCu20.get());
            assertNotNull(boton(visible(navegador), "Configurar parámetros"));
            assertNotNull(boton(visible(navegador), ABRIR));

            boton(visible(navegador), "Configurar parámetros").doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vistaCu17::equals));
            boton(visible(navegador), VOLVER).doClick(0);
            assertEquals(1, entradasCu17.get());
            assertEquals(1, salidasCu17.get());

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            boton(visible(navegador), "Gestionar pacientes").doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vistaCu12::equals));
            boton(visible(navegador), "Volver al área administrativa").doClick(0);
            assertEquals(1, entradasCu12.get());
            assertEquals(1, salidasCu12.get());

            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            boton(visible(navegador), "Solicitar prueba diagnóstica").doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vistaCu06::equals));
            boton(visible(navegador), "Volver al área del médico").doClick(0);
            assertEquals(1, entradasCu06.get());
            assertEquals(1, salidasCu06.get());

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            assertNotNull(boton(visible(navegador), "Configurar parámetros"));
            assertNotNull(boton(visible(navegador), ABRIR));
        });
    }

    @Test
    void rechazaArgumentosNulosSinDejarUnRegistroParcial() throws Exception {
        enEdt(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            var vista = new JPanel();
            int tarjetasIniciales = navegador.getPanelPrincipal().getComponentCount();

            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> navegador.registrarGestionIntegraciones(null, () -> true, () -> {}, () -> {})),
                    () -> assertThrows(NullPointerException.class,
                            () -> navegador.registrarGestionIntegraciones(vista, null, () -> {}, () -> {})),
                    () -> assertThrows(NullPointerException.class,
                            () -> navegador.registrarGestionIntegraciones(vista, () -> true, null, () -> {})),
                    () -> assertThrows(NullPointerException.class,
                            () -> navegador.registrarGestionIntegraciones(vista, () -> true, () -> {}, null)));

            assertEquals(tarjetasIniciales, navegador.getPanelPrincipal().getComponentCount());
            assertNull(vista.getParent());
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            assertFalse(componentes(visible(navegador)).anyMatch(componente ->
                    componente instanceof JButton boton && ABRIR.equals(boton.getText())));

            navegador.registrarGestionIntegraciones(vista, () -> true, () -> {}, () -> {});
            assertNotNull(boton(visible(navegador), ABRIR));
        });
    }

    @Test
    void rechazaElRegistroDuplicadoYConservaLaVistaOriginal() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            var otraVista = new JPanel();

            assertThrows(IllegalStateException.class, () -> pantallas.navegador.registrarGestionIntegraciones(
                    otraVista, () -> true, () -> fail("Entrada duplicada"), () -> fail("Salida duplicada")));
            pantallas.navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            pantallas.abrir();

            assertTrue(componentes(pantallas.visible()).anyMatch(pantallas.vista::equals));
            assertNull(otraVista.getParent());
            assertEquals(1, pantallas.entradas.get());
        });
    }

    private static void registrarCu17(
            NavegadorAplicacion navegador, JPanel vista, AtomicInteger entradas, AtomicInteger salidas) {
        navegador.registrarConfiguracionParametros(
                vista, () -> true, entradas::incrementAndGet, salidas::incrementAndGet);
    }

    private static void registrarCu20(
            NavegadorAplicacion navegador, JPanel vista, AtomicInteger entradas, AtomicInteger salidas) {
        navegador.registrarGestionIntegraciones(
                vista, () -> true, entradas::incrementAndGet, salidas::incrementAndGet);
    }

    private static JPanel visible(NavegadorAplicacion navegador) {
        var tarjetas = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                .filter(Component::isVisible).toList();
        assertEquals(1, tarjetas.size());
        return assertInstanceOf(JPanel.class, tarjetas.getFirst());
    }

    private enum OrdenRegistro {
        CU17_PRIMERO,
        CU20_PRIMERO
    }

    private enum RutaSalida {
        INICIO,
        OTRO_ROL
    }

    private static final class Pantallas {
        private final VistaInicioSesion inicio = new VistaInicioSesion();
        private final VistaGestionIntegraciones vista = new VistaGestionIntegraciones();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
        private final AtomicInteger entradas = new AtomicInteger();
        private final AtomicInteger salidas = new AtomicInteger();
        private Optional<SesionUsuario> sesion = Optional.of(new SesionUsuario(Rol.ADMINISTRADOR));

        Pantallas() {
            navegador.registrarGestionIntegraciones(
                    vista,
                    () -> sesion.map(SesionUsuario::rol).orElse(null) == Rol.ADMINISTRADOR,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);
        }

        void abrir() {
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            boton(visible(), ABRIR).doClick(0);
        }

        JPanel visible() {
            return NavegadorGestionIntegracionesTest.visible(navegador);
        }
    }
}
