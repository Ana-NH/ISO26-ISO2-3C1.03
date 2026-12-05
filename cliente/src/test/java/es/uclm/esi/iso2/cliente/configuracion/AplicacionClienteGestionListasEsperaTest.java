package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.awt.Component;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;

class AplicacionClienteGestionListasEsperaTest {

    private static final String OPCION = "Listas de espera";
    private static final String REFERENCIA = "ref-cu15";
    private final ConcurrentLinkedQueue<String> enlaces = new ConcurrentLinkedQueue<>();
    private final AtomicInteger enlacesPaciente = new AtomicInteger();
    private final AtomicInteger consultas = new AtomicInteger();

    @Test
    @DisplayName("AC-01")
    void ocultaCu15SinSesionVinculada() throws Exception {
        enEdt(() -> {
            var navegador = aplicacion(Rol.ADMINISTRATIVO).crearNavegador();
            navegador.mostrarVistaSegunRol(Rol.ADMINISTRATIVO);
            var raiz = navegador.getPanelPrincipal();
            var opcion = boton(raiz, OPCION);
            assertFalse(visible(opcion, raiz));
            opcion.doClick(0);
            assertFalse(visible(panelCu15(raiz), raiz));
            assertTrue(destino(raiz, Rol.ADMINISTRATIVO));
            assertTrue(enlaces.isEmpty());
            assertEquals(0, consultas.get());
        });
    }

    @Test
    @DisplayName("AC-02")
    void conservaComposicionesSinCu15() throws Exception {
        GestionSesiones sesiones = sesiones(Rol.ADMINISTRATIVO);
        GestionCitasAdministrativas citas = citasAdministrativas();
        var aplicaciones = List.of(
                AplicacionCliente.conCitasPaciente(sesiones, this::enlazarPaciente, citas, null, null, null),
                AplicacionCliente.conCitasPaciente(sesiones, this::enlazarPaciente, citas, null, null, null, null, null));
        for (AplicacionCliente aplicacion : aplicaciones) {
            JPanel raiz = enEdt(() -> aplicacion.crearNavegador().getPanelPrincipal());
            iniciar(raiz);
            esperarEnEdt(() -> destino(raiz, Rol.ADMINISTRATIVO));
            enEdt(() -> {
                assertTrue(visible(boton(raiz, "Gestionar citas"), raiz));
                assertTrue(componentes(raiz).noneMatch(VistaGestionListasEspera.class::isInstance));
                assertTrue(componentes(raiz).filter(javax.swing.JButton.class::isInstance)
                        .map(javax.swing.JButton.class::cast).noneMatch(b -> OPCION.equals(b.getText())));
            });
        }
        assertTrue(enlaces.isEmpty());
        assertEquals(0, consultas.get());
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("otrosRoles")
    void limitaCu15AlRolAdministrativo(String id, Rol rol) throws Exception {
        JPanel raiz = enEdt(() -> aplicacion(rol).crearNavegador().getPanelPrincipal());
        iniciar(raiz);
        esperarEnEdt(() -> destino(raiz, rol));
        enEdt(() -> {
            assertFalse(visible(boton(raiz, OPCION), raiz));
            assertFalse(visible(panelCu15(raiz), raiz));
            assertEquals(rol == Rol.PACIENTE, visible(boton(raiz, "Mis citas"), raiz));
            assertEquals(rol == Rol.PACIENTE ? 1 : 0, enlacesPaciente.get());
            assertTrue(enlaces.isEmpty());
            assertEquals(0, consultas.get());
        });
    }

    static Stream<Arguments> otrosRoles() {
        return Stream.of(arguments("AC-03", Rol.PACIENTE), arguments("AC-04", Rol.MEDICO),
                arguments("AC-05", Rol.ADMINISTRADOR));
    }

    @Test
    @DisplayName("AC-06")
    void habilitaCu15ConElEnlaceDeLaSesion() throws Exception {
        JPanel raiz = enEdt(() -> aplicacion(Rol.ADMINISTRATIVO).crearNavegador().getPanelPrincipal());
        iniciar(raiz);
        esperarEnEdt(() -> visible(boton(raiz, OPCION), raiz));
        enEdt(() -> {
            assertTrue(destino(raiz, Rol.ADMINISTRATIVO));
            assertEquals(List.of(REFERENCIA), List.copyOf(enlaces));
            assertEquals(0, consultas.get());
            boton(raiz, OPCION).doClick(0);
            assertTrue(visible(panelCu15(raiz), raiz));
        });
        esperarEnEdt(() -> mensajes(panelCu15(raiz)).getText().contains("No hay solicitudes pendientes"));
        assertEquals(1, consultas.get());
        assertEquals(0, enlacesPaciente.get());
    }

    private AplicacionCliente aplicacion(Rol rol) {
        return AplicacionCliente.conCitasPaciente(sesiones(rol), this::enlazarPaciente, null, null, null, null,
                null, null, referencia -> {
                    assertFalse(SwingUtilities.isEventDispatchThread());
                    enlaces.add(referencia);
                    return contratoListas();
                });
    }

    private static GestionSesiones sesiones(Rol rol) {
        return new GestionSesiones() {
            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                assertEquals("D01", dni);
                assertEquals("clave-prueba", contrasena);
                return Optional.of(new SesionAutenticadaDto(REFERENCIA, rol));
            }

            @Override public void cerrarSesion(String referencia) { }
        };
    }

    private CitasPaciente enlazarPaciente(String referencia) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        assertEquals(REFERENCIA, referencia);
        enlacesPaciente.incrementAndGet();
        return new CitasPaciente() {
            @Override public List<CitaPacienteDto> consultarCitas() { throw new AssertionError("Entrada no solicitada"); }
            @Override public boolean confirmarCita(String id) { throw new AssertionError("Escritura no solicitada"); }
            @Override public boolean solicitarCambioCita(String id, String motivo) { throw new AssertionError("Escritura no solicitada"); }
            @Override public boolean cancelarCita(String id) { throw new AssertionError("Escritura no solicitada"); }
        };
    }

    private GestionListasEspera contratoListas() {
        return new GestionListasEspera() {
            @Override
            public List<SolicitudPendienteDto> consultarListaEspera() {
                assertFalse(SwingUtilities.isEventDispatchThread());
                consultas.incrementAndGet();
                return List.of();
            }

            @Override public void cambiarPrioridad(String id, PrioridadDto valor) { throw new AssertionError("Escritura no solicitada"); }
            @Override public List<HuecoAgendaDto> consultarHuecosDisponibles(String id, LocalDate fecha) { throw new AssertionError("Consulta no solicitada"); }
            @Override public CitaDto asignarHueco(String id, String hueco) { throw new AssertionError("Escritura no solicitada"); }
        };
    }

    private static GestionCitasAdministrativas citasAdministrativas() {
        return new GestionCitasAdministrativas() {
            @Override public List<SolicitudPendienteDto> consultarSolicitudesPendientes(String dni) { throw new AssertionError("Entrada no solicitada"); }
            @Override public List<CitaDto> consultarCitasPorPaciente(String dni) { throw new AssertionError("Entrada no solicitada"); }
            @Override public List<HuecoAgendaDto> consultarHuecosDisponibles(String id, LocalDate fecha) { throw new AssertionError("Consulta no solicitada"); }
            @Override public CitaDto asignarCita(String id, String hueco) { throw new AssertionError("Escritura no solicitada"); }
            @Override public CitaDto reprogramarCita(String id, String hueco) { throw new AssertionError("Escritura no solicitada"); }
            @Override public CitaDto cancelarCita(String id) { throw new AssertionError("Escritura no solicitada"); }
        };
    }

    private static void iniciar(JPanel raiz) throws Exception {
        enEdt(() -> {
            var vista = componentes(raiz).filter(VistaInicioSesion.class::isInstance)
                    .map(VistaInicioSesion.class::cast).findFirst().orElseThrow();
            componentes(vista).filter(JTextField.class::isInstance).filter(c -> !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText("D01");
            componentes(vista).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText("clave-prueba");
            boton(vista, "Iniciar sesión").doClick(0);
        });
    }

    private static VistaGestionListasEspera panelCu15(JPanel raiz) {
        return componentes(raiz).filter(VistaGestionListasEspera.class::isInstance)
                .map(VistaGestionListasEspera.class::cast).findFirst().orElseThrow();
    }

    private static boolean destino(JPanel raiz, Rol rol) {
        return componentes(raiz).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .anyMatch(l -> ("Área inicial: " + rol.name()).equals(l.getText()) && visible(l, raiz));
    }

    private static boolean visible(Component componente, JPanel raiz) {
        for (Component actual = componente; actual != null && actual.isVisible(); actual = actual.getParent()) {
            if (actual == raiz) {
                return true;
            }
        }
        return false;
    }
}
