package es.uclm.esi.iso2.cliente.navegacion;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JPanel;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.Rol;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

class NavegadorSeguimientoPeriodicoTest {
    private static final String CU07 = "Prescribir seguimiento periódico";
    private static final String VOLVER = "Volver al área del médico";

    @Test
    void coexisteConCu06YDesactivaAlSalir() {
        enEdt(() -> {
            var entorno = new Entorno();
            var cu06 = new JPanel();
            var entradas06 = new AtomicInteger();
            var salidas06 = new AtomicInteger();
            entorno.navegador.registrarSolicitudPruebaDiagnostica(cu06, () -> true,
                    entradas06::incrementAndGet, salidas06::incrementAndGet);
            entorno.registrar();
            entorno.navegador.mostrarVistaSegunRol(Rol.MEDICO);
            var abrir06 = boton(entorno.panel, "Solicitar prueba diagnóstica");
            assertTrue(abrir06.isVisible());
            assertTrue(boton(entorno.panel, CU07).isVisible());
            abrir06.doClick(0);
            assertTrue(cu06.getParent().isVisible());
            assertEquals(1, entradas06.get());
            boton(cu06.getParent(), VOLVER).doClick(0);
            assertEquals(1, salidas06.get());
            boton(entorno.panel, CU07).doClick(0);
            assertTrue(entorno.vista.getParent().isVisible());
            assertEquals(1, entorno.entradas.get());
            boton(entorno.vista.getParent(), VOLVER).doClick(0);
            assertEquals(1, entorno.salidas.get());
            boton(entorno.panel, CU07).doClick(0);
            entorno.navegador.mostrarInicioSesion();
            assertFalse(entorno.vista.getParent().isVisible());
            assertEquals(2, entorno.entradas.get());
            assertEquals(2, entorno.salidas.get());
            assertEquals(1, salidas06.get());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void revalidaTarjetaYAccesoAlEntrar(boolean otraTarjeta) {
        enEdt(() -> {
            var entorno = new Entorno();
            entorno.registrar();
            entorno.acceso.set(otraTarjeta);
            entorno.navegador.mostrarVistaSegunRol(otraTarjeta ? Rol.PACIENTE : Rol.MEDICO);
            var abrir = boton(entorno.panel, CU07);
            assertFalse(abrir.isVisible());
            evento(abrir);
            assertEquals(0, entorno.entradas.get());
            assertEquals(0, entorno.salidas.get());
            assertFalse(entorno.vista.getParent().isVisible());
            entorno.acceso.set(true);
            entorno.navegador.mostrarVistaSegunRol(Rol.MEDICO);
            assertTrue(abrir.isVisible());
            assertTrue(abrir.isEnabled());
        });
    }

    @Test
    void impideRegistroDuplicadoDeTarjeta() {
        enEdt(() -> {
            var entorno = new Entorno();
            entorno.registrar();
            assertThrows(IllegalStateException.class, () -> entorno.navegador.registrarSeguimientoPeriodico(
                    new VistaSeguimientoPeriodico(), () -> true,
                    () -> fail("Entrada duplicada"), () -> fail("Salida duplicada"), () -> fail("Cierre duplicado")));
            assertEquals(1, componentes(entorno.panel, JButton.class).stream()
                    .filter(b -> CU07.equals(b.getText())).count());
            assertEquals(1, componentes(entorno.panel, VistaSeguimientoPeriodico.class).size());
            entorno.navegador.mostrarVistaSegunRol(Rol.MEDICO);
            boton(entorno.panel, CU07).doClick(0);
            boton(entorno.vista.getParent(), VOLVER).doClick(0);
            assertEquals(1, entorno.entradas.get());
            assertEquals(1, entorno.salidas.get());
        });
    }

    private static final class Entorno {
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(new VistaInicioSesion());
        private final JPanel panel = navegador.getPanelPrincipal();
        private final VistaSeguimientoPeriodico vista = new VistaSeguimientoPeriodico();
        private final AtomicBoolean acceso = new AtomicBoolean(true);
        private final AtomicInteger entradas = new AtomicInteger();
        private final AtomicInteger salidas = new AtomicInteger();

        private void registrar() {
            navegador.registrarSeguimientoPeriodico(vista, acceso::get, entradas::incrementAndGet,
                    salidas::incrementAndGet, () -> fail("No se pidió cerrar sesión"));
        }
    }
}
