package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.NotificacionesCu02Prueba.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.boton;
import static es.uclm.esi.iso2.cliente.SwingCu12.componentes;
import static es.uclm.esi.iso2.cliente.SwingCu12.enEdt;
import static es.uclm.esi.iso2.cliente.SwingCu12.esperarEnEdt;
import static es.uclm.esi.iso2.cliente.SwingCu12.mensajes;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaCitasPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;

class NavegacionNotificacionesPacienteTest {

    private static final String DNI_A = "12345678A";
    private static final String CLAVE_A = "paciente123";
    private static final String REFERENCIA = "referencia-cu02";
    private static final String NOTIFICACIONES = "Notificaciones";
    private static final String VOLVER = "Volver al área del paciente";

    private final Sesiones sesiones = new Sesiones();
    private final List<String> enlacesNotificaciones = new CopyOnWriteArrayList<>();
    private final List<String> enlacesCitas = new CopyOnWriteArrayList<>();
    private final List<String> consultasNotificaciones = new CopyOnWriteArrayList<>();
    private final List<String> consultasCitas = new CopyOnWriteArrayList<>();
    private final List<String> marcados = new CopyOnWriteArrayList<>();
    private NavegadorAplicacion navegador;

    @AfterEach
    void liberarCierre() {
        sesiones.liberarCierre.countDown();
    }

    @Test
    @DisplayName("NAV01")
    void habilitaLaTarjetaYReutilizaLaSesionPaciente() throws Exception {
        crear(AplicacionCliente.conNotificacionesPaciente(sesiones, this::enlazarNotificaciones));
        enEdt(() -> {
            assertInstanceOf(CardLayout.class, navegador.getPanelPrincipal().getLayout());
            assertFalse(tieneBotonVisible(NOTIFICACIONES));
        });
        iniciarSesionPaciente();
        Component areaPaciente = enEdt(this::visible);
        assertEquals(List.of(REFERENCIA), enlacesNotificaciones);
        assertTrue(consultasNotificaciones.isEmpty());

        VistaNotificacionesPaciente vista = abrirNotificaciones();
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(0, 0);
            assertEquals(A1.mensaje(), detalle(vista).getText());
            boton(vista, VOLVER).doClick(0);
            assertSame(areaPaciente, visible());
            comprobarLimpieza(vista);
        });
        assertTrue(sesiones.revocaciones.isEmpty());
        assertSame(vista, abrirNotificaciones());

        assertEquals(List.of(new Apertura(DNI_A, CLAVE_A)), sesiones.aperturas);
        assertEquals(List.of(REFERENCIA), enlacesNotificaciones);
        assertEquals(List.of("T", "T"), consultasNotificaciones);
        assertTrue(sesiones.revocaciones.isEmpty());
        assertTrue(marcados.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"NAV02,MEDICO,87654321B,medico123", "NAV03,ADMINISTRATIVO,11223344C,administrativo123",
            "NAV04,ADMINISTRADOR,44332211D,administrador123"})
    void ocultaCu02ParaOtrosRoles(String caso, Rol rol, String dni, String clave) throws Exception {
        sesiones.rol = rol;
        crear(AplicacionCliente.conNotificacionesPaciente(sesiones, this::enlazarNotificaciones));
        iniciarSesion(dni, clave);
        esperarEnEdt(() -> areaVisible(rol));

        enEdt(() -> assertFalse(tieneBotonVisible(NOTIFICACIONES)));
        assertEquals(List.of(new Apertura(dni, clave)), sesiones.aperturas);
        assertTrue(enlacesNotificaciones.isEmpty());
        assertTrue(consultasNotificaciones.isEmpty());
        assertTrue(marcados.isEmpty());
        assertTrue(sesiones.revocaciones.isEmpty());
    }

    @Test
    @DisplayName("NAV05")
    void conservaComposicionPreviaSinCu02() throws Exception {
        crear(AplicacionCliente.conCitasPaciente(sesiones, this::enlazarCitas, null, null, null, null));
        iniciarSesionPaciente();
        enEdt(() -> {
            assertFalse(tieneBotonVisible(NOTIFICACIONES));
            assertTrue(componentes(navegador.getPanelPrincipal()).noneMatch(VistaNotificacionesPaciente.class::isInstance));
        });
        abrirCitasYVolver();

        assertEquals(List.of(REFERENCIA), enlacesCitas);
        assertEquals(List.of("T"), consultasCitas);
        assertTrue(enlacesNotificaciones.isEmpty());
        assertTrue(consultasNotificaciones.isEmpty());
        assertTrue(sesiones.revocaciones.isEmpty());
    }

    @Test
    @DisplayName("NAV06")
    void comparteSesionConCu01() throws Exception {
        crear(AplicacionCliente.conCitasPaciente(sesiones, this::enlazarCitas, null, null, null, null,
                null, null, null, null, null, null, null, this::enlazarNotificaciones));
        iniciarSesionPaciente();
        Component areaPaciente = enEdt(this::visible);

        abrirCitasYVolver();
        assertEquals(List.of("T"), consultasCitas);
        assertTrue(consultasNotificaciones.isEmpty());
        assertTrue(sesiones.revocaciones.isEmpty());
        enEdt(() -> assertSame(areaPaciente, visible()));

        VistaNotificacionesPaciente vista = abrirNotificaciones();
        enEdt(() -> {
            boton(vista, VOLVER).doClick(0);
            assertSame(areaPaciente, visible());
        });
        assertEquals(List.of(new Apertura(DNI_A, CLAVE_A)), sesiones.aperturas);
        assertEquals(List.of(REFERENCIA), enlacesNotificaciones);
        assertEquals(List.of(REFERENCIA), enlacesCitas);
        assertEquals(List.of("T"), consultasNotificaciones);
        assertEquals(List.of("T"), consultasCitas);
        assertTrue(marcados.isEmpty());
        assertTrue(sesiones.revocaciones.isEmpty());
    }

    @Test
    @DisplayName("NAV07")
    void revocaLaSesionSiNoSePuedeEnlazarCu02() throws Exception {
        crear(AplicacionCliente.conNotificacionesPaciente(sesiones, referencia -> {
            enlacesNotificaciones.add(referencia);
            return null;
        }));
        iniciarSesion(DNI_A, CLAVE_A);
        esperarEnEdt(() -> visible() instanceof VistaInicioSesion inicio
                && "No se ha podido completar el inicio de sesión. Inténtelo más tarde.".equals(mensajes(inicio).getText())
                && boton(inicio, "Iniciar sesión").isEnabled());

        assertEquals(List.of(new Apertura(DNI_A, CLAVE_A)), sesiones.aperturas);
        assertEquals(List.of(REFERENCIA), enlacesNotificaciones);
        assertEquals(List.of(REFERENCIA), sesiones.revocaciones);
        assertTrue(consultasNotificaciones.isEmpty());
        enEdt(() -> assertFalse(tieneBotonVisible(NOTIFICACIONES)));
    }

    @Test
    @DisplayName("NAV08")
    void mantieneLaValidacionDeCamposDeCu00() throws Exception {
        crear(AplicacionCliente.conNotificacionesPaciente(sesiones, this::enlazarNotificaciones));
        iniciarSesion("", CLAVE_A);

        enEdt(() -> {
            VistaInicioSesion inicio = assertInstanceOf(VistaInicioSesion.class, visible());
            assertEquals("Introduzca el DNI y la contraseña.", mensajes(inicio).getText());
            assertEquals(0, inicio.getContrasenaIntroducida().length);
            assertTrue(boton(inicio, "Iniciar sesión").isEnabled());
        });
        assertTrue(sesiones.aperturas.isEmpty());
        assertTrue(enlacesNotificaciones.isEmpty());
        assertTrue(consultasNotificaciones.isEmpty());
    }

    @Test
    @DisplayName("NAV09")
    void cierraSesionYLimpiaLaTarjeta() throws Exception {
        sesiones.retenerCierre = true;
        crear(AplicacionCliente.conNotificacionesPaciente(sesiones, this::enlazarNotificaciones));
        iniciarSesionPaciente();
        VistaNotificacionesPaciente vista = abrirNotificaciones();
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(0, 0);
            assertEquals(A1.mensaje(), detalle(vista).getText());
            boton(contenedorVisible(), "Cerrar sesión").doClick(0);

            VistaInicioSesion inicio = assertInstanceOf(VistaInicioSesion.class, visible());
            assertFalse(boton(inicio, "Iniciar sesión").isEnabled());
            comprobarLimpieza(vista);
            assertFalse(tieneBotonVisible(NOTIFICACIONES));
        });
        assertTrue(sesiones.entradaCierre.await(5, TimeUnit.SECONDS), "CU00 no solicitó revocar la sesión");
        assertEquals(List.of(REFERENCIA), sesiones.revocaciones);

        sesiones.liberarCierre.countDown();
        esperarEnEdt(() -> visible() instanceof VistaInicioSesion inicio && boton(inicio, "Iniciar sesión").isEnabled());
        assertEquals(List.of("T"), consultasNotificaciones);
        assertTrue(marcados.isEmpty());
    }

    private void crear(AplicacionCliente aplicacion) throws Exception {
        navegador = enEdt(aplicacion::crearNavegador);
    }

    private void iniciarSesionPaciente() throws Exception {
        iniciarSesion(DNI_A, CLAVE_A);
        esperarEnEdt(() -> areaVisible(Rol.PACIENTE));
    }

    private void iniciarSesion(String dni, String clave) throws Exception {
        enEdt(() -> {
            VistaInicioSesion inicio = assertInstanceOf(VistaInicioSesion.class, visible());
            componentes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText(dni);
            componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText(clave);
            boton(inicio, "Iniciar sesión").doClick(0);
        });
    }

    private VistaNotificacionesPaciente abrirNotificaciones() throws Exception {
        VistaNotificacionesPaciente vista = enEdt(() -> {
            assertTrue(tieneBotonVisible(NOTIFICACIONES));
            boton(contenedorVisible(), NOTIFICACIONES).doClick(0);
            return componentes(contenedorVisible()).filter(VistaNotificacionesPaciente.class::isInstance)
                    .map(VistaNotificacionesPaciente.class::cast).findFirst().orElseThrow();
        });
        esperarEnEdt(() -> mensajesTabla(vista).equals(List.of(A1.mensaje())) && boton(vista, "Actualizar").isEnabled());
        return vista;
    }

    private void abrirCitasYVolver() throws Exception {
        VistaCitasPaciente vista = enEdt(() -> {
            assertTrue(tieneBotonVisible("Mis citas"));
            boton(contenedorVisible(), "Mis citas").doClick(0);
            return componentes(contenedorVisible()).filter(VistaCitasPaciente.class::isInstance)
                    .map(VistaCitasPaciente.class::cast).findFirst().orElseThrow();
        });
        esperarEnEdt(() -> "No hay citas.".equals(mensajes(vista).getText()) && boton(vista, "Actualizar").isEnabled());
        enEdt(() -> {
            boton(contenedorVisible(), VOLVER).doClick(0);
            assertTrue(areaVisible(Rol.PACIENTE));
        });
    }

    private Component visible() {
        return Arrays.stream(navegador.getPanelPrincipal().getComponents()).filter(Component::isVisible)
                .findFirst().orElseThrow();
    }

    private Container contenedorVisible() {
        return assertInstanceOf(Container.class, visible());
    }

    private boolean areaVisible(Rol rol) {
        return componentes(contenedorVisible()).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .anyMatch(etiqueta -> ("Área inicial: " + rol.name()).equals(etiqueta.getText()));
    }

    private boolean tieneBotonVisible(String texto) {
        return componentes(contenedorVisible()).filter(JButton.class::isInstance).map(JButton.class::cast)
                .anyMatch(boton -> boton.isVisible() && texto.equals(boton.getText()));
    }

    private static void comprobarLimpieza(VistaNotificacionesPaciente vista) {
        assertTrue(mensajesTabla(vista).isEmpty());
        assertEquals(Optional.empty(), vista.idSeleccionado());
        assertEquals("", detalle(vista).getText());
        assertEquals("", estado(vista).getText());
    }

    private NotificacionesPaciente enlazarNotificaciones(String referencia) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        enlacesNotificaciones.add(referencia);
        return new NotificacionesPaciente() {
            @Override public List<NotificacionDto> consultarNotificaciones() {
                assertFalse(SwingUtilities.isEventDispatchThread());
                consultasNotificaciones.add("T");
                return List.of(A1);
            }

            @Override public List<NotificacionDto> consultarNotificacionesNoLeidas() {
                consultasNotificaciones.add("P");
                return fail("No se solicitó el modo Pendientes");
            }

            @Override public boolean marcarComoLeida(String idNotificacion) {
                marcados.add(idNotificacion);
                return fail("No se solicitó el marcado");
            }
        };
    }

    private CitasPaciente enlazarCitas(String referencia) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        enlacesCitas.add(referencia);
        return new CitasPaciente() {
            @Override public List<CitaPacienteDto> consultarCitas() {
                assertFalse(SwingUtilities.isEventDispatchThread());
                consultasCitas.add("T");
                return List.of();
            }

            @Override public boolean confirmarCita(String idCita) {
                return fail("Confirmación inesperada");
            }

            @Override public boolean solicitarCambioCita(String idCita, String motivo) {
                return fail("Cambio inesperado");
            }

            @Override public boolean cancelarCita(String idCita) {
                return fail("Cancelación inesperada");
            }
        };
    }

    private record Apertura(String dni, String contrasena) { }

    private static final class Sesiones implements GestionSesiones {
        private final List<Apertura> aperturas = new CopyOnWriteArrayList<>();
        private final List<String> revocaciones = new CopyOnWriteArrayList<>();
        private final CountDownLatch entradaCierre = new CountDownLatch(1);
        private final CountDownLatch liberarCierre = new CountDownLatch(1);
        private Rol rol = Rol.PACIENTE;
        private boolean retenerCierre;

        @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            aperturas.add(new Apertura(dni, contrasena));
            return Optional.of(new SesionAutenticadaDto(REFERENCIA, rol));
        }

        @Override public void cerrarSesion(String referencia) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            revocaciones.add(referencia);
            entradaCierre.countDown();
            if (retenerCierre) {
                try {
                    assertTrue(liberarCierre.await(10, TimeUnit.SECONDS), "No se liberó la revocación");
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError("Se interrumpió la revocación", fallo);
                }
            }
        }
    }
}
