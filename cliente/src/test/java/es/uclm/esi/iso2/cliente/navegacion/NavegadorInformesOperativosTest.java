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

import java.awt.Container;
import java.awt.Rectangle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorInformesOperativosTest {
    @Test
    @DisplayName("CPC46 — registro único de CU16")
    void rechazaRegistroDuplicadoSinCrearOtraTarjeta() throws Exception {
        edt(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            var vista = new VistaInformesOperativos();
            var entradas = new AtomicInteger();
            navegador.registrarInformesOperativos(vista, () -> true, entradas::incrementAndGet, () -> {});

            assertThrows(IllegalStateException.class, () -> navegador.registrarInformesOperativos(
                    new VistaInformesOperativos(), () -> true, entradas::incrementAndGet, () -> {}));

            var panel = navegador.getPanelPrincipal();
            var informes = componentes(panel, JButton.class).stream()
                    .filter(boton -> "Generar informes operativos".equals(boton.getText())).toList();
            assertEquals(1, informes.size());
            assertEquals(1, informes.getFirst().getActionListeners().length);
            assertEquals(1, componentes(panel, VistaInformesOperativos.class).size());
            assertSame(vista, componentes(panel, VistaInformesOperativos.class).getFirst());
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            informes.getFirst().doClick(0);
            assertTrue(vista.isVisible());
            assertEquals(1, entradas.get());
        });
    }

    @Test
    @DisplayName("CPC50 — fachada ausente y salida por cambio de tarjeta")
    void deniegaLaEntradaSinFachadaYNotificaLaSalidaExterna() throws Exception {
        edt(() -> {
            var inicio = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(inicio);
            var vista = new VistaInformesOperativos();
            var disponible = new AtomicBoolean();
            var entradas = new AtomicInteger();
            var salidas = new AtomicInteger();
            navegador.registrarInformesOperativos(vista, disponible::get, entradas::incrementAndGet,
                    salidas::incrementAndGet);
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            var informes = boton(navegador.getPanelPrincipal(), "Generar informes operativos");

            assertFalse(visible(informes, navegador.getPanelPrincipal()));
            informes.doClick(0);
            assertFalse(vista.isVisible());
            assertEquals(0, entradas.get());
            assertEquals(0, salidas.get());

            disponible.set(true);
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            assertTrue(visible(informes, navegador.getPanelPrincipal()));
            informes.doClick(0);
            assertTrue(vista.isVisible());
            assertEquals(1, entradas.get());
            navegador.mostrarInicioSesion();
            navegador.volverDeInformesOperativos();

            assertTrue(inicio.isVisible());
            assertFalse(vista.isVisible());
            assertFalse(visible(informes, navegador.getPanelPrincipal()));
            assertEquals(1, salidas.get());
        });
    }

    @Test
    @DisplayName("CPC52 — opción de informes al ancho mínimo")
    void mantieneAccesiblesLosInformesConElAreaAdministrativaCompleta() throws Exception {
        edt(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            navegador.registrarGestionPacientes(new JPanel(), () -> true, () -> {}, () -> {});
            navegador.registrarGestionAgendas(new JPanel(), () -> true, () -> {}, () -> {});
            navegador.registrarGestionCitasAdministrativas(new JPanel(), () -> true, () -> {}, () -> {});
            navegador.registrarGestionListasEspera(new VistaGestionListasEspera(), () -> true, () -> {}, () -> {});
            navegador.registrarInformesOperativos(new VistaInformesOperativos(), () -> true, () -> {}, () -> {});

            var panel = navegador.getPanelPrincipal();
            panel.setSize(520, 390);
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            distribuir(panel);

            var informes = boton(panel, "Generar informes operativos");
            var limites = SwingUtilities.convertRectangle(informes.getParent(), informes.getBounds(), panel);
            assertTrue(visible(informes, panel));
            assertTrue(limites.width > 0 && limites.height > 0);
            assertTrue(panel.getVisibleRect().contains(limites));
            assertTrue(new Rectangle(informes.getParent().getSize()).contains(informes.getBounds()));
        });
    }

    private static void distribuir(Container contenedor) {
        contenedor.doLayout();
        for (var componente : contenedor.getComponents()) {
            if (componente.isVisible() && componente instanceof Container hijo) {
                distribuir(hijo);
            }
        }
    }
}
