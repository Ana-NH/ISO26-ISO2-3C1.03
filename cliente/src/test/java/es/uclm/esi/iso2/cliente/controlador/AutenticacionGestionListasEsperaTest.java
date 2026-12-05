package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Stream;

import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;

class AutenticacionGestionListasEsperaTest {

    private final ConcurrentLinkedQueue<String> revocadas = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<String> enlaces = new ConcurrentLinkedQueue<>();
    private final AtomicInteger emisiones = new AtomicInteger();
    private VistaInicioSesion vista;
    private ControladorAutenticacion control;

    @Test
    @DisplayName("AC-07")
    void soloExponeElContratoALaInstanciaActual() throws Exception {
        GestionListasEspera primera = new ContratoSinOperaciones();
        GestionListasEspera segunda = new ContratoSinOperaciones();
        montar(ref -> "ref-1".equals(ref) ? primera : segunda);
        iniciar();
        esperarEnEdt(() -> control.getSesionActual().isPresent());
        SesionUsuario anterior = enEdt(() -> control.getSesionActual().orElseThrow());
        enEdt(() -> {
            assertSame(primera, control.listasEsperaDe(anterior).orElseThrow());
            control.cerrarSesion();
            assertTrue(control.listasEsperaDe(anterior).isEmpty());
        });
        esperarEnEdt(() -> boton(vista, "Iniciar sesión").isEnabled());
        iniciar();
        esperarEnEdt(() -> control.getSesionActual().isPresent());
        enEdt(() -> {
            var actual = control.getSesionActual().orElseThrow();
            assertEquals(anterior, actual);
            assertNotSame(anterior, actual);
            assertTrue(control.listasEsperaDe(anterior).isEmpty());
            assertTrue(control.listasEsperaDe(new SesionUsuario(Rol.ADMINISTRATIVO)).isEmpty());
            control.accesoAutenticadoTerminado(anterior, false);
            assertSame(actual, control.getSesionActual().orElseThrow());
            assertSame(segunda, control.listasEsperaDe(actual).orElseThrow());
        });
        assertEquals(List.of("ref-1", "ref-2"), List.copyOf(enlaces));
        assertEquals(List.of("ref-1"), List.copyOf(revocadas));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("enlacesFallidos")
    void revocaReferenciaSiFallaElEnlace(String id, Function<String, GestionListasEspera> enlace) throws Exception {
        montar(enlace);
        iniciar();
        esperarEnEdt(() -> mensajes(vista).getText().contains("No se ha podido completar el inicio de sesión")
                && boton(vista, "Iniciar sesión").isEnabled());
        enEdt(() -> {
            assertTrue(vista.isVisible());
            assertTrue(control.getSesionActual().isEmpty());
            assertTrue(control.listasEsperaDe(new SesionUsuario(Rol.ADMINISTRATIVO)).isEmpty());
            assertEquals(0, vista.getContrasenaIntroducida().length);
        });
        assertEquals(List.of("ref-1"), List.copyOf(enlaces));
        assertEquals(List.of("ref-1"), List.copyOf(revocadas));
        assertEquals(1, emisiones.get());
    }

    static Stream<Arguments> enlacesFallidos() {
        Function<String, GestionListasEspera> nulo = ref -> null;
        Function<String, GestionListasEspera> fallo = ref -> { throw new IllegalStateException("Enlace fallido"); };
        return Stream.of(arguments("AC-08", nulo), arguments("AC-09", fallo));
    }

    private void montar(Function<String, GestionListasEspera> enlace) throws Exception {
        GestionSesiones sesiones = new GestionSesiones() {
            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                return Optional.of(new SesionAutenticadaDto("ref-" + emisiones.incrementAndGet(), Rol.ADMINISTRATIVO));
            }

            @Override
            public void cerrarSesion(String referencia) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                revocadas.add(referencia);
            }
        };
        enEdt(() -> {
            vista = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(vista);
            control = new ControladorAutenticacion(sesiones, r -> { throw new AssertionError("Rol de paciente inesperado"); },
                    referencia -> {
                        assertFalse(SwingUtilities.isEventDispatchThread());
                        enlaces.add(referencia);
                        return enlace.apply(referencia);
                    }, vista, navegador);
            control.iniciar();
        });
    }

    private void iniciar() throws Exception {
        enEdt(() -> {
            componentes(vista).filter(JTextField.class::isInstance).filter(c -> !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText("D01");
            componentes(vista).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText("clave-prueba");
            boton(vista, "Iniciar sesión").doClick(0);
        });
    }

    private static final class ContratoSinOperaciones implements GestionListasEspera {
        @Override public List<SolicitudPendienteDto> consultarListaEspera() { throw new AssertionError("Consulta no solicitada"); }
        @Override public void cambiarPrioridad(String id, PrioridadDto valor) { throw new AssertionError("Escritura no solicitada"); }
        @Override public List<HuecoAgendaDto> consultarHuecosDisponibles(String id, LocalDate fecha) { throw new AssertionError("Consulta no solicitada"); }
        @Override public CitaDto asignarHueco(String id, String hueco) { throw new AssertionError("Escritura no solicitada"); }
    }
}
