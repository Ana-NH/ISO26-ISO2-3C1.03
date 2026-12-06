package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.OPCION;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NavegadorRealizacionPruebasTest {
    @Test
    @DisplayName("CP-A-07 / CP-A-08 · control de entrada, volver y cerrar")
    void controlaEntradaYSalidaMedica() {
        enEdt(() -> {
            var inicio = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(inicio);
            var tarjeta = new JPanel();
            var acceso = new AtomicBoolean(true);
            var acciones = new ArrayList<String>();
            navegador.registrarRealizacionPruebas(tarjeta, acceso::get, () -> acciones.add("entrar"),
                    () -> acciones.add("salir"), () -> {
                        acciones.add("cerrar");
                        navegador.mostrarInicioSesion();
                    });
            var opcion = boton(navegador.getPanelPrincipal(), OPCION);
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            evento(opcion);
            assertTrue(acciones.isEmpty());
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            acceso.set(false);
            evento(opcion);
            assertTrue(acciones.isEmpty());
            acceso.set(true);
            opcion.doClick(0);
            assertTrue(tarjeta.getParent().isVisible());
            boton(tarjeta.getParent(), "Volver al área del médico").doClick(0);
            assertFalse(tarjeta.getParent().isVisible());
            assertTrue(opcion.isVisible());
            opcion.doClick(0);
            boton(tarjeta.getParent(), "Cerrar sesión").doClick(0);
            assertTrue(inicio.isVisible());
            assertFalse(opcion.isVisible());
            assertEquals(List.of("entrar", "salir", "entrar", "cerrar", "salir"), acciones);
        });
    }
}
