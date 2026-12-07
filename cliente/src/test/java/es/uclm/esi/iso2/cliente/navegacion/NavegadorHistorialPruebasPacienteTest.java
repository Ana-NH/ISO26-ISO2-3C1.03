package es.uclm.esi.iso2.cliente.navegacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorHistorialPruebasPacienteTest {

    private static JButton buscarBoton(Container contenedor, String texto) {
        for (Component c : contenedor.getComponents()) {
            if (c instanceof JButton boton && texto.equals(boton.getText())) {
                return boton;
            }
            if (c instanceof Container sub) {
                JButton encontrado = buscarBoton(sub, texto);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    @Test
    @DisplayName("CP-NA-01: Doble registro de CU03 lanza IllegalStateException")
    void rechazarDobleRegistro() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NavegadorAplicacion navegador = new NavegadorAplicacion(new VistaInicioSesion());
            navegador.registrarHistorialPruebasPaciente(new JPanel(), () -> true, () -> {}, () -> {});
            assertThrows(IllegalStateException.class, () ->
                    navegador.registrarHistorialPruebasPaciente(new JPanel(), () -> true, () -> {}, () -> {}));
        });
    }

    @Test
    @DisplayName("CP-NA-02 y CP-NA-03: Entrar, volver y control de acceso del rol PACIENTE")
    void navegarYControlarAcceso() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NavegadorAplicacion navegador = new NavegadorAplicacion(new VistaInicioSesion());
            AtomicBoolean acceso = new AtomicBoolean(false);
            AtomicInteger entradas = new AtomicInteger();
            AtomicInteger salidas = new AtomicInteger();

            navegador.registrarHistorialPruebasPaciente(
                    new JPanel(), acceso::get, entradas::incrementAndGet, salidas::incrementAndGet);

            navegador.mostrarVistaSegunRol(Rol.PACIENTE);
            JButton botonEntrar = buscarBoton(navegador.getPanelPrincipal(), "Historial de pruebas");
            JButton botonVolver = buscarBoton(navegador.getPanelPrincipal(), "Volver al área del paciente");
            assertNotNull(botonEntrar);
            assertNotNull(botonVolver);

            // Sin permiso no entra
            botonEntrar.doClick();
            assertEquals(0, entradas.get());

            // Con permiso entra y vuelve
            acceso.set(true);
            botonEntrar.doClick();
            assertEquals(1, entradas.get());

            botonVolver.doClick();
            assertEquals(1, salidas.get());

            // Si pierde permiso estando dentro, volver redirige a inicio de sesión
            botonEntrar.doClick();
            acceso.set(false);
            botonVolver.doClick();
            assertEquals(2, salidas.get());
        });
    }
}