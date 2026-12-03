package es.uclm.esi.iso2.cliente.navegacion;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.controlador.ControladorSolicitudesMedico;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

class NavegadorSolicitudPruebaDiagnosticaTest {

    private static final String ABRIR = "Solicitar prueba diagnóstica";
    private static final String VOLVER = "Volver al área del médico";

    @Test
    void entraDesdeElAreaMedicaYVuelveConAcceso() throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            JPanel areaMedica = visible(entorno.navegador);

            boton(areaMedica, ABRIR).doClick(0);
            assertTrue(componentes(visible(entorno.navegador)).anyMatch(entorno.vista::equals));
            assertEquals(1, entorno.entradas);
            assertEquals(0, entorno.salidas);

            boton(visible(entorno.navegador), VOLVER).doClick(0);
            assertSame(areaMedica, visible(entorno.navegador));
            assertEquals(1, entorno.salidas);
            boton(entorno.navegador.getPanelPrincipal(), VOLVER).doClick(0);
            assertEquals(1, entorno.salidas);
        });
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = "MEDICO", mode = EnumSource.Mode.EXCLUDE)
    void laOpcionEstaAusenteEnOtrosRolesYUnClicFueraDelAreaNoEntra(Rol rol) throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            var abrir = boton(visible(entorno.navegador), ABRIR);
            entorno.navegador.mostrarVistaSegunRol(rol);
            JPanel destino = visible(entorno.navegador);

            assertFalse(componentes(destino).anyMatch(componente ->
                    componente instanceof JButton boton && ABRIR.equals(boton.getText())));
            abrir.doClick(0);

            assertSame(destino, visible(entorno.navegador));
            assertEquals(0, entorno.entradas);
            assertEquals(0, entorno.salidas);
        });
    }

    @Test
    void impideEntrarSinAccesoMedico() throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            entorno.acceso = false;
            JPanel areaMedica = visible(entorno.navegador);

            boton(areaMedica, ABRIR).doClick(0);

            assertSame(areaMedica, visible(entorno.navegador));
            assertEquals(0, entorno.entradas);
            assertEquals(0, entorno.salidas);
        });
    }

    @Test
    void vuelveAlInicioSiSePierdeElAcceso() throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            boton(visible(entorno.navegador), ABRIR).doClick(0);
            entorno.acceso = false;

            boton(visible(entorno.navegador), VOLVER).doClick(0);

            assertSame(entorno.inicio, visible(entorno.navegador));
            assertEquals(1, entorno.entradas);
            assertEquals(1, entorno.salidas);
        });
    }

    @ParameterizedTest
    @EnumSource(Salida.class)
    void desactivaUnaVezAlSalirPorOtraRuta(Salida salida) throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            boton(visible(entorno.navegador), ABRIR).doClick(0);
            JPanel cu06 = visible(entorno.navegador);
            assertFalse(entorno.navegador.mostrarVistaSegunRol(null));
            assertSame(cu06, visible(entorno.navegador));
            assertEquals(0, entorno.salidas);

            if (salida == Salida.INICIO) {
                entorno.navegador.mostrarInicioSesion();
                assertSame(entorno.inicio, visible(entorno.navegador));
            } else {
                assertTrue(entorno.navegador.mostrarVistaSegunRol(Rol.ADMINISTRADOR));
                assertNotSame(cu06, visible(entorno.navegador));
            }
            assertEquals(1, entorno.salidas);
            entorno.navegador.mostrarInicioSesion();
            assertEquals(1, entorno.salidas);
        });
    }

    @Test
    void rechazaUnRegistroDuplicadoYConservaElOriginal() throws Exception {
        enEdt(() -> {
            var entorno = new Entorno();
            var otraVista = new JPanel();

            assertThrows(IllegalStateException.class, () -> entorno.navegador.registrarSolicitudPruebaDiagnostica(
                    otraVista, () -> false, () -> fail("Entrada duplicada"), () -> fail("Salida duplicada")));
            boton(visible(entorno.navegador), ABRIR).doClick(0);
            assertTrue(componentes(visible(entorno.navegador)).anyMatch(entorno.vista::equals));
            assertNull(otraVista.getParent());
            boton(visible(entorno.navegador), VOLVER).doClick(0);
            assertEquals(1, entorno.entradas);
            assertEquals(1, entorno.salidas);
        });
    }

    @ParameterizedTest
    @EnumSource(Dependencia.class)
    void rechazaUnaDependenciaNulaSinDejarUnRegistroParcial(Dependencia dependencia) throws Exception {
        enEdt(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            JPanel areaMedica = visible(navegador);
            int tarjetas = navegador.getPanelPrincipal().getComponentCount();
            var vista = new JPanel();

            assertThrows(NullPointerException.class, () -> navegador.registrarSolicitudPruebaDiagnostica(
                    dependencia == Dependencia.VISTA ? null : vista,
                    dependencia == Dependencia.ACCESO ? null : () -> true,
                    dependencia == Dependencia.ENTRADA ? null : () -> {},
                    dependencia == Dependencia.SALIDA ? null : () -> {}));
            assertEquals(tarjetas, navegador.getPanelPrincipal().getComponentCount());
            assertFalse(componentes(areaMedica).anyMatch(componente ->
                    componente instanceof JButton boton && ABRIR.equals(boton.getText())));
            assertNull(vista.getParent());

            navegador.registrarSolicitudPruebaDiagnostica(vista, () -> true, () -> {}, () -> {});
            boton(areaMedica, ABRIR).doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vista::equals));
        });
    }

    @Test
    void limpiaElFormularioRealAlSalirYAlReentrar() throws Exception {
        enEdt(() -> {
            var entorno = new Formulario(datos -> fail("Solo se está probando la navegación"));
            entorno.abrir();
            entorno.rellenar("12345678A");
            entorno.vista.mostrarError("Mensaje del contexto anterior");

            entorno.volver();
            comprobarFormularioVacio(entorno.vista);
            entorno.abrir();
            comprobarFormularioVacio(entorno.vista);
        });
    }

    @Test
    void permiteVolverDuranteUnRegistroYProtegeElFormularioNuevo() throws Exception {
        var ingresoAlContrato = new CountDownLatch(1);
        var completarContrato = new CountDownLatch(1);
        var llamadas = new AtomicInteger();
        var entorno = enEdt(() -> new Formulario(datos -> {
            llamadas.incrementAndGet();
            ingresoAlContrato.countDown();
            try {
                assertTrue(completarContrato.await(10, TimeUnit.SECONDS), "El escenario no liberó el contrato");
            } catch (InterruptedException excepcion) {
                Thread.currentThread().interrupt();
                throw new AssertionError(excepcion);
            }
            return new SolicitudPruebaDto("SOL-ANTERIOR", "PENDIENTE_CITACION");
        }));

        try {
            enEdt(() -> {
                entorno.abrir();
                entorno.rellenar("12345678A");
                boton(entorno.vista, "Registrar solicitud").doClick(0);
            });
            assertTrue(ingresoAlContrato.await(5, TimeUnit.SECONDS), "No se inició el registro");
            enEdt(() -> {
                assertFalse(boton(entorno.vista, "Registrando...").isEnabled());
                assertTrue(boton(visible(entorno.navegador), VOLVER).isEnabled());
                entorno.volver();
                comprobarFormularioVacio(entorno.vista);
                entorno.abrir();
                entorno.rellenar("87654321B");
                entorno.vista.mostrarError("Mensaje del contexto nuevo");
            });
        } finally {
            completarContrato.countDown();
        }

        esperarRespuestaDescartada(entorno.controlador);
        enEdt(() -> {
            assertTrue(componentes(visible(entorno.navegador)).anyMatch(entorno.vista::equals));
            assertEquals("87654321B", entorno.vista.getDniPacienteIntroducido());
            assertEquals("RX-TORAX", entorno.vista.getCodigoTipoPruebaIntroducido());
            assertEquals("Indicación", entorno.vista.getIndicacionClinicaIntroducida());
            assertEquals("Justificación", entorno.vista.getJustificacionIntroducida());
            assertEquals(PrioridadDto.ORDINARIO, entorno.vista.getPrioridadSeleccionada());
            assertEquals("Mensaje del contexto nuevo", mensaje(entorno.vista));
            assertTrue(boton(entorno.vista, "Registrar solicitud").isEnabled());
        });
        assertEquals(1, llamadas.get());
    }

    private static JPanel visible(NavegadorAplicacion navegador) {
        var tarjetas = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                .filter(Component::isVisible).toList();
        assertEquals(1, tarjetas.size());
        return assertInstanceOf(JPanel.class, tarjetas.getFirst());
    }

    private static void comprobarFormularioVacio(VistaSolicitudPruebaDiagnostica vista) {
        assertEquals("", vista.getDniPacienteIntroducido());
        assertEquals("", vista.getCodigoTipoPruebaIntroducido());
        assertEquals("", vista.getIndicacionClinicaIntroducida());
        assertEquals("", vista.getJustificacionIntroducida());
        assertNull(vista.getPrioridadSeleccionada());
        assertEquals("", mensaje(vista));
    }

    private static String mensaje(VistaSolicitudPruebaDiagnostica vista) {
        return componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .filter(area -> !area.isEditable()).findFirst().orElseThrow().getText();
    }

    private static JTextArea area(VistaSolicitudPruebaDiagnostica vista, String nombre) {
        return componentes(vista).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> nombre.equals(etiqueta.getText()))
                .map(etiqueta -> (JTextArea) etiqueta.getLabelFor()).findFirst().orElseThrow();
    }

    private static void esperarRespuestaDescartada(ControladorSolicitudesMedico controlador) throws Exception {
        // Como en la prueba del controlador, la respuesta descartada no emite una señal en la vista.
        var registro = ControladorSolicitudesMedico.class.getDeclaredField("registroEnCurso");
        registro.setAccessible(true);
        esperarEnEdt(() -> {
            try {
                return !registro.getBoolean(controlador);
            } catch (IllegalAccessException excepcion) {
                throw new AssertionError(excepcion);
            }
        });
    }

    private enum Dependencia { VISTA, ACCESO, ENTRADA, SALIDA }

    private enum Salida { INICIO, OTRO_ROL }

    private static final class Entorno {
        private final VistaInicioSesion inicio = new VistaInicioSesion();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
        private final JPanel vista = new JPanel();
        private boolean acceso = true;
        private int entradas;
        private int salidas;

        Entorno() {
            navegador.registrarSolicitudPruebaDiagnostica(vista, () -> acceso, () -> entradas++, () -> salidas++);
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
        }
    }

    private static final class Formulario {
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(new VistaInicioSesion());
        private final VistaSolicitudPruebaDiagnostica vista = new VistaSolicitudPruebaDiagnostica();
        private final ControladorSolicitudesMedico controlador;
        private final JPanel areaMedica;

        Formulario(SolicitudPruebaDiagnostica contrato) {
            var sesion = new SesionUsuario(Rol.MEDICO);
            controlador = new ControladorSolicitudesMedico(vista, contrato, () -> Optional.of(sesion));
            controlador.iniciar();
            navegador.registrarSolicitudPruebaDiagnostica(
                    vista, () -> sesion.rol() == Rol.MEDICO, controlador::activar, controlador::desactivar);
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            areaMedica = visible(navegador);
        }

        void abrir() {
            boton(areaMedica, ABRIR).doClick(0);
            assertTrue(componentes(visible(navegador)).anyMatch(vista::equals));
        }

        void volver() {
            boton(visible(navegador), VOLVER).doClick(0);
            assertSame(areaMedica, visible(navegador));
        }

        void rellenar(String dni) {
            campo(vista, "DNI del paciente").setText(dni);
            campo(vista, "Código del tipo de prueba").setText("RX-TORAX");
            area(vista, "Indicación clínica").setText("Indicación");
            area(vista, "Justificación").setText("Justificación");
            componentes(vista).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast)
                    .filter(radio -> "ORDINARIO".equals(radio.getText()))
                    .findFirst().orElseThrow().doClick(0);
        }
    }
}
