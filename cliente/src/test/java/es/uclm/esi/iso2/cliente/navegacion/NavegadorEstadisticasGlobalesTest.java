package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.pruebas.AccesoCu19Prueba.visible;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.boton;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.componentes;
import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.edt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorEstadisticasGlobalesTest {

    private static final String OPCION =
            "Estadísticas globales";

    @Test
    void rechazaRegistroDuplicadoSinCrearOtraTarjeta()
            throws Exception {

        edt(() -> {
            // Preparar
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();
            var entradas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    () -> {});

            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class,
                    () -> navegador.registrarEstadisticasGlobales(
                            new VistaEstadisticasGlobales(),
                            () -> true,
                            entradas::incrementAndGet,
                            () -> {}));

            var panel = navegador.getPanelPrincipal();

            var botones = componentes(panel, JButton.class)
                    .stream()
                    .filter(b -> OPCION.equals(b.getText()))
                    .toList();

            assertEquals(1, botones.size());

            assertEquals(1,
                    botones.getFirst().getActionListeners().length);

            assertEquals(1, componentes(
                    panel, VistaEstadisticasGlobales.class).size());

            assertSame(vista, componentes(
                    panel, VistaEstadisticasGlobales.class).getFirst());

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            botones.getFirst().doClick(0);

            assertTrue(vista.isVisible());
            assertEquals(1, entradas.get());
        });
    }

    @Test
    void permiteEntrarAlAdministradorConAcceso()
            throws Exception {

        edt(() -> {
            // Preparar
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();
            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            assertTrue(visible(opcion, panel));
            assertFalse(vista.isVisible());

            // Ejecutar
            opcion.doClick(0);

            // Comprobar
            assertTrue(vista.isVisible());
            assertEquals(1, entradas.get());
            assertEquals(0, salidas.get());
            assertFalse(visible(opcion, panel));
        });
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class,
            names = "ADMINISTRADOR",
            mode = EnumSource.Mode.EXCLUDE)
    void ocultaLaOpcionParaOtrosRoles(Rol rol)
            throws Exception {

        edt(() -> {
            // Preparar
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();
            var entradas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    () -> {});

            // Ejecutar
            navegador.mostrarVistaSegunRol(rol);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            // Comprobar
            assertFalse(visible(opcion, panel));

            opcion.doClick(0);

            assertFalse(vista.isVisible());
            assertEquals(0, entradas.get());
        });
    }

    @Test
    void ocultaLaOpcionEnElInicioDeSesion()
            throws Exception {

        edt(() -> {
            var inicio = new VistaInicioSesion();

            var navegador = new NavegadorAplicacion(inicio);

            var vista = new VistaEstadisticasGlobales();
            var entradas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    () -> {});

            navegador.mostrarInicioSesion();

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            assertTrue(inicio.isVisible());
            assertFalse(visible(opcion, panel));

            opcion.doClick(0);

            assertFalse(vista.isVisible());
            assertEquals(0, entradas.get());
        });
    }

    @Test
    void deniegaLaEntradaSinFachadaVinculada()
            throws Exception {

        edt(() -> {
            // Preparar
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();

            var disponible = new AtomicBoolean(false);
            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    disponible::get,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            // Comprobar acceso no disponible
            assertFalse(visible(opcion, panel));

            opcion.doClick(0);

            assertFalse(vista.isVisible());
            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());

            // Habilitar acceso
            disponible.set(true);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            assertTrue(visible(opcion, panel));

            opcion.doClick(0);

            assertTrue(vista.isVisible());
            assertEquals(1, entradas.get());
        });
    }

    @Test
    void revalidaLaDisponibilidadAntesDeEntrar()
            throws Exception {

        edt(() -> {
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();
            var disponible = new AtomicBoolean(true);
            var entradas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    disponible::get,
                    entradas::incrementAndGet,
                    () -> {});

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            assertTrue(visible(opcion, panel));

            // Se pierde el acceso antes de pulsar el botón.
            disponible.set(false);

            opcion.doClick(0);

            assertFalse(vista.isVisible());
            assertEquals(0, entradas.get());
        });
    }

    @Test
    void volverRecuperaElMenuDelAdministrador()
            throws Exception {

        edt(() -> {
            // Preparar
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();

            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            opcion.doClick(0);

            assertTrue(vista.isVisible());

            // Ejecutar
            navegador.volverDeEstadisticasGlobales();

            // Comprobar
            assertFalse(vista.isVisible());
            assertTrue(visible(opcion, panel));
            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());

            navegador.volverDeEstadisticasGlobales();

            assertEquals(1, salidas.get());
        });
    }

    @Test
    void notificaLaSalidaAlCerrarSesion()
            throws Exception {

        edt(() -> {
            var inicio = new VistaInicioSesion();

            var navegador = new NavegadorAplicacion(inicio);

            var vista = new VistaEstadisticasGlobales();
            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            opcion.doClick(0);

            assertTrue(vista.isVisible());

            navegador.mostrarInicioSesion();

            assertTrue(inicio.isVisible());
            assertFalse(vista.isVisible());
            assertFalse(visible(opcion, panel));
            assertEquals(1, entradas.get());
            assertEquals(1, salidas.get());

            navegador.volverDeEstadisticasGlobales();

            assertTrue(inicio.isVisible());
            assertEquals(1, salidas.get());
        });
    }

    @Test
    void permiteEntrarDeNuevoDespuesDeVolver()
            throws Exception {

        edt(() -> {
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();

            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();

            navegador.registrarEstadisticasGlobales(
                    vista,
                    () -> true,
                    entradas::incrementAndGet,
                    salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR);

            var panel = navegador.getPanelPrincipal();
            var opcion = boton(panel, OPCION);

            opcion.doClick(0);
            navegador.volverDeEstadisticasGlobales();
            opcion.doClick(0);

            assertTrue(vista.isVisible());
            assertEquals(2, entradas.get());
            assertEquals(1, salidas.get());

            navegador.volverDeEstadisticasGlobales();

            assertFalse(vista.isVisible());
            assertEquals(2, salidas.get());
        });
    }

    @Test
    void rechazaDependenciasNulas()
            throws Exception {

        edt(() -> {
            var navegador = new NavegadorAplicacion(
                    new VistaInicioSesion());

            var vista = new VistaEstadisticasGlobales();

            assertThrows(NullPointerException.class,
                    () -> navegador.registrarEstadisticasGlobales(
                            null, () -> true,
                            () -> {}, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> navegador.registrarEstadisticasGlobales(
                            vista, null,
                            () -> {}, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> navegador.registrarEstadisticasGlobales(
                            vista, () -> true,
                            null, () -> {}));

            assertThrows(NullPointerException.class,
                    () -> navegador.registrarEstadisticasGlobales(
                            vista, () -> true,
                            () -> {}, null));
        });
    }
}