package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.time.LocalDate;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.contratos.Rol;

class NavegadorGestionPacientesTest {

    @Test
    @DisplayName("NAV-01")
    void abreCu12DesdeAreaAdministrativa() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();

            pantallas.abrir();

            assertTrue(pantallas.enCu12());
            assertEquals(1, pantallas.entradas);
            assertEquals(0, pantallas.salidas);
        });
    }

    @ParameterizedTest(name = "NAV-02 {0}")
    @EnumSource(value = Rol.class, names = {"PACIENTE", "MEDICO", "ADMINISTRADOR"})
    void impideAccesoDesdeOtrosDestinos(Rol rol) throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.navegador.mostrarVistaSegunRol(rol);
            JPanel destino = pantallas.visible();

            boton(pantallas.navegador.getPanelPrincipal(), "Gestionar pacientes").doClick(0);

            assertSame(destino, pantallas.visible());
            assertFalse(componentes(destino).anyMatch(componente ->
                    componente instanceof JButton boton && "Gestionar pacientes".equals(boton.getText())));
            assertEquals(0, pantallas.entradas);
        });
    }

    @Test
    @DisplayName("NAV-03")
    void requiereAccesoAlAbrirCu12() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.acceso = false;

            pantallas.abrir();

            assertSame(pantallas.areaAdministrativa, pantallas.visible());
            assertEquals(0, pantallas.entradas);
        });
    }

    @ParameterizedTest(name = "NAV-04 salida={0}")
    @ValueSource(strings = {"volver", "inicio", "otro rol"})
    void limpiaAlSalirPorCadaRuta(String salida) throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.abrir();
            pantallas.vista.mostrarPaciente(new PacienteDto("TEST001", new DatosPacienteDto(
                    "Ana", "Prueba", LocalDate.of(1990, 5, 14), "1", "ana"), true));
            pantallas.vista.mostrarMensaje("Paciente encontrado.");
            JPanel gestion = pantallas.visible();

            assertFalse(pantallas.navegador.mostrarVistaSegunRol(null));
            assertSame(gestion, pantallas.visible());
            assertEquals("TEST001", pantallas.vista.leerFormulario().dni());
            switch (salida) {
                case "volver" -> {
                    boton(gestion, "Volver al área administrativa").doClick(0);
                    assertSame(pantallas.areaAdministrativa, pantallas.visible());
                }
                case "inicio" -> {
                    pantallas.navegador.mostrarInicioSesion();
                    assertSame(pantallas.inicio, pantallas.visible());
                }
                case "otro rol" -> {
                    assertTrue(pantallas.navegador.mostrarVistaSegunRol(Rol.MEDICO));
                    assertSame(pantallas.areaMedica, pantallas.visible());
                }
                default -> fail(salida);
            }

            assertFalse(pantallas.enCu12());
            assertEquals(1, pantallas.salidas);
            assertEquals("", pantallas.vista.leerFormulario().dni());
            assertEquals("", mensajes(pantallas.vista).getText());
        });
    }

    @Test
    @DisplayName("NAV-05")
    void vuelveAlInicioSiYaNoHayAcceso() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            pantallas.abrir();
            pantallas.acceso = false;
            campo(pantallas.vista, "DNI de búsqueda").setText("TEST001");

            boton(pantallas.visible(), "Volver al área administrativa").doClick(0);

            assertSame(pantallas.inicio, pantallas.visible());
            assertEquals(1, pantallas.salidas);
            assertEquals("", pantallas.vista.leerDniBusqueda());
        });
    }

    @Test
    @DisplayName("NAV-06")
    void rechazaRegistroDuplicado() throws Exception {
        enEdt(() -> {
            var pantallas = new Pantallas();
            var otraVista = new VistaGestionPacientes();

            assertThrows(IllegalStateException.class, () -> pantallas.navegador.registrarGestionPacientes(
                    otraVista, () -> true, () -> fail("Entrada duplicada"), () -> fail("Salida duplicada")));
            pantallas.abrir();

            assertTrue(pantallas.enCu12());
            assertEquals(1, pantallas.entradas);
            assertFalse(componentes(pantallas.navegador.getPanelPrincipal()).anyMatch(otraVista::equals));
        });
    }

    private static final class Pantallas {
        private final VistaInicioSesion inicio = new VistaInicioSesion();
        private final VistaGestionPacientes vista = new VistaGestionPacientes();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
        private final JPanel areaAdministrativa;
        private final JPanel areaMedica;
        private boolean acceso = true;
        private int entradas;
        private int salidas;

        Pantallas() {
            navegador.registrarGestionPacientes(vista, () -> acceso, () -> entradas++, () -> {
                salidas++;
                vista.limpiarFormulario();
            });
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            areaMedica = visible();
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            areaAdministrativa = visible();
        }

        void abrir() {
            boton(visible(), "Gestionar pacientes").doClick(0);
        }

        boolean enCu12() {
            return componentes(visible()).anyMatch(vista::equals);
        }

        JPanel visible() {
            var tarjetas = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                    .filter(Component::isVisible).toList();
            assertEquals(1, tarjetas.size());
            return assertInstanceOf(JPanel.class, tarjetas.getFirst());
        }
    }
}
