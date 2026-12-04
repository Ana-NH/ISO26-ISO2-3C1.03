package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.controlador.SwingCu01Test.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;

class AutenticacionCitasPacienteTest {

    private final Sesiones sesiones = new Sesiones();
    private final AtomicInteger enlaces = new AtomicInteger();
    private VistaInicioSesion vista;
    private ControladorAutenticacion controlador;
    private NavegadorAplicacion navegador;

    @ParameterizedTest
    @EnumSource(Rol.class)
    void autenticaUnaVezYConservaElDestinoDeCadaRol(Rol rol) throws Exception {
        sesiones.rol = rol;
        montar(ref -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals("referencia", ref);
            enlaces.incrementAndGet();
            return contrato();
        });
        iniciar();
        esperar(() -> controlador.getSesionActual().isPresent() && inicioDisponible());
        edt(() -> {
            var usuario = controlador.getSesionActual().orElseThrow();
            assertEquals(rol, usuario.rol());
            assertEquals(rol == Rol.PACIENTE, controlador.citasDe(usuario).isPresent());
            assertEquals(rol == Rol.PACIENTE ? 1 : 0, enlaces.get());
            assertEquals(1, sesiones.aperturas.get());
            assertTrue(mensajeArea(rol));
            assertEquals(0, elementos(vista, JPasswordField.class).getFirst().getPassword().length);
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void distingueCredencialesRechazadasFalloTecnicoYFalloDeEnlace(int caso) throws Exception {
        sesiones.rol = caso == 0 ? null : Rol.PACIENTE;
        sesiones.fallaApertura = caso == 1;
        montar(ref -> { throw new IllegalStateException(); });
        iniciar();
        esperar(this::inicioDisponible);
        edt(() -> {
            assertTrue(controlador.getSesionActual().isEmpty());
            assertTrue(mensaje(caso == 0 ? "Compruebe sus credenciales" : "No se ha podido completar"));
        });
        assertEquals(1, sesiones.aperturas.get());
        assertEquals(caso == 2 ? 1 : 0, sesiones.cierres.get());
    }

    @Test
    void cerrarSesionConRevocacionFallidaEliminaAccesoYPermiteCambiarUsuario() throws Exception {
        montar(ref -> contrato());
        iniciar();
        esperar(() -> controlador.getSesionActual().isPresent() && inicioDisponible());
        sesiones.fallaRevocacion = true;
        var anterior = new AtomicReference<es.uclm.esi.iso2.cliente.modelo.SesionUsuario>();
        edt(() -> {
            anterior.set(controlador.getSesionActual().orElseThrow());
            controlador.cerrarSesion();
            assertTrue(controlador.getSesionActual().isEmpty());
            assertTrue(controlador.citasDe(anterior.get()).isEmpty());
        });
        esperar(() -> mensaje("No se pudo confirmar la revocación") && inicioDisponible());
        iniciar();
        esperar(() -> controlador.getSesionActual().isPresent());
        edt(() -> {
            assertNotSame(anterior.get(), controlador.getSesionActual().orElseThrow());
            assertTrue(controlador.citasDe(anterior.get()).isEmpty());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void cerrarVentanaRevocaInclusoUnaAperturaQueTodaviaNoHaRespondido(boolean duranteLogin) throws Exception {
        if (duranteLogin) {
            sesiones.continuar = new CountDownLatch(1);
        }
        montar(ref -> contrato());
        iniciar();
        if (duranteLogin) {
            assertTrue(sesiones.abriendo.await(5, TimeUnit.SECONDS));
        } else {
            esperar(() -> controlador.getSesionActual().isPresent());
        }
        var cerrada = new CountDownLatch(1);
        try {
            edt(() -> controlador.cerrarAplicacion(cerrada::countDown));
            if (duranteLogin) {
                assertEquals(1, cerrada.getCount());
            }
        } finally {
            if (duranteLogin) {
                sesiones.continuar.countDown();
            }
        }
        assertTrue(cerrada.await(5, TimeUnit.SECONDS));
        assertEquals(1, sesiones.cierres.get());
        edt(() -> assertTrue(controlador.getSesionActual().isEmpty()));
    }

    private void montar(Function<String, CitasPaciente> enlace) throws Exception {
        edt(() -> {
            vista = new VistaInicioSesion();
            navegador = new NavegadorAplicacion(vista);
            controlador = new ControladorAutenticacion(sesiones, enlace, vista, navegador);
            controlador.iniciar();
        });
    }

    private void iniciar() throws Exception {
        edt(() -> {
            elementos(vista, JTextField.class).getFirst().setText("usuario");
            elementos(vista, JPasswordField.class).getFirst().setText("clave");
            boton(vista, "Iniciar sesión").doClick(0);
        });
    }

    private boolean inicioDisponible() {
        return elementos(vista, javax.swing.JButton.class).getFirst().isEnabled();
    }

    private boolean mensaje(String texto) {
        return elementos(vista, JTextArea.class).stream().anyMatch(l -> l.getText().contains(texto));
    }

    private boolean mensajeArea(Rol rol) {
        for (var tarjeta : navegador.getPanelPrincipal().getComponents()) {
            if (tarjeta.isVisible() && elementos(tarjeta, JLabel.class)
                    .stream().anyMatch(l -> l.getText().equals("Área inicial: " + rol.name()))) {
                return true;
            }
        }
        return false;
    }

    private static CitasPaciente contrato() {
        return new CitasPaciente() {
            @Override public List<CitaPacienteDto> consultarCitas() { return List.of(); }
            @Override public boolean confirmarCita(String id) { return false; }
            @Override public boolean solicitarCambioCita(String id, String motivo) { return false; }
            @Override public boolean cancelarCita(String id) { return false; }
        };
    }

    private static final class Sesiones implements GestionSesiones {
        private Rol rol = Rol.PACIENTE;
        private boolean fallaApertura;
        private volatile boolean fallaRevocacion;
        private final AtomicInteger aperturas = new AtomicInteger();
        private final AtomicInteger cierres = new AtomicInteger();
        private final CountDownLatch abriendo = new CountDownLatch(1);
        private CountDownLatch continuar;
        @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            aperturas.incrementAndGet();
            abriendo.countDown();
            if (continuar != null) {
                try {
                    assertTrue(continuar.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(fallo);
                }
            }
            if (fallaApertura) {
                throw new IllegalStateException();
            }
            return rol == null ? Optional.empty() : Optional.of(new SesionAutenticadaDto("referencia", rol));
        }
        @Override public void cerrarSesion(String referencia) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals("referencia", referencia);
            cierres.incrementAndGet();
            if (fallaRevocacion) {
                throw new IllegalStateException("Referencia ficticia que no debe mostrarse");
            }
        }
    }
}
