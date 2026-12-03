package es.uclm.esi.iso2.cliente.navegacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorConfiguracionParametrosTest {

    @Test
    @DisplayName("CP-NA-01 y CP-NA-02: Navegar a CU17 y volver al área de administrador o inicio de sesión")
    void navegarYVolverDesdeConfiguracionParametros() throws Exception {
        AtomicInteger entradas = new AtomicInteger();
        AtomicInteger salidas = new AtomicInteger();
        AtomicBoolean accesoAdmin = new AtomicBoolean(true);
        AtomicReference<NavegadorAplicacion> refNav = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            NavegadorAplicacion nav = new NavegadorAplicacion(new VistaInicioSesion());
            VistaConfiguracionParametros vista = new VistaConfiguracionParametros();
            nav.registrarConfiguracionParametros(
                    vista, accesoAdmin::get, entradas::incrementAndGet, salidas::incrementAndGet);
            refNav.set(nav);

            nav.mostrarVistaSegunRol(Rol.ADMINISTRADOR);
            JButton botonEntrar = buscarBoton(nav.getPanelPrincipal(), "Configurar parámetros");
            JButton botonVolver = buscarBoton(nav.getPanelPrincipal(), "Volver al área de administrador");
            assertNotNull(botonEntrar);
            assertNotNull(botonVolver);

            // Entrar con acceso permitido
            botonEntrar.doClick();
            assertEquals(1, entradas.get());
            assertEquals(0, salidas.get());

            // Volver con acceso permitido
            botonVolver.doClick();
            assertEquals(1, salidas.get());

            // Entrar de nuevo y volver tras perder acceso
            botonEntrar.doClick();
            assertEquals(2, entradas.get());
            accesoAdmin.set(false);
            botonVolver.doClick();
            assertEquals(2, salidas.get());
        });
    }

    @Test
    @DisplayName("CP-NA-03: Registrar CU17 dos veces lanza IllegalStateException")
    void rechazarRegistroDuplicado() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NavegadorAplicacion nav = new NavegadorAplicacion(new VistaInicioSesion());
            nav.registrarConfiguracionParametros(new JPanel(), () -> true, () -> {}, () -> {});
            assertThrows(
                    IllegalStateException.class,
                    () -> nav.registrarConfiguracionParametros(new JPanel(), () -> true, () -> {}, () -> {}));
        });
    }

    private static JButton buscarBoton(Container contenedor, String texto) {
        for (Component comp : contenedor.getComponents()) {
            if (comp instanceof JButton boton && texto.equals(boton.getText())) {
                return boton;
            }
            if (comp instanceof Container hijo) {
                JButton encontrado = buscarBoton(hijo, texto);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }
}