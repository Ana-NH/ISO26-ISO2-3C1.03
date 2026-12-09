package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.DatosCu05Cliente.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;

class NavegacionConsultaSeguimientoPacienteTest {

    private static final String SEGUIMIENTOS = "Seguimientos";
    private final Sesiones sesiones = new Sesiones();
    private final List<String> enlaces = new CopyOnWriteArrayList<>();
    private final AtomicInteger listados = new AtomicInteger();
    private NavegadorAplicacion navegador;

    @ParameterizedTest(name = "AUT01 · menú y proveedor para {0}")
    @EnumSource(Rol.class)
    void opcionPorRol(Rol rol) throws Exception {
        sesiones.rol = rol;
        montar(AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, this::enlazar));
        enEdt(() -> assertFalse(opcionVisible()));
        iniciar();
        esperarEnEdt(() -> texto(visible(), "Área inicial: " + rol.name()));
        enEdt(() -> assertEquals(rol == Rol.PACIENTE, opcionVisible()));
        assertEquals(rol == Rol.PACIENTE ? List.of("referencia-1") : List.of(), enlaces);
    }

    @Test
    @DisplayName("AUT01 / NAV02 · composición anterior sin proveedor de seguimientos")
    void montajeAnteriorSinCu05() throws Exception {
        montar(AplicacionCliente.conCitasPaciente(sesiones, referencia -> citas(), null, null, null, null));
        iniciar();
        esperarEnEdt(() -> texto(visible(), "Área inicial: PACIENTE"));
        enEdt(() -> {
            assertFalse(opcionVisible());
            assertTrue(boton(visible(), "Mis citas").isVisible());
        });
    }

    @Test
    @DisplayName("AUT03 · el acceso compara la instancia y no el valor del rol")
    void identidadDeSesion() throws Exception {
        var inicio = enEdt(() -> new VistaInicioSesion());
        var auth = enEdt(() -> {
            navegador = new NavegadorAplicacion(inicio);
            var autenticacion = new ControladorAutenticacion(sesiones, null, null, null, null, null, null,
                    null, this::enlazar, inicio, navegador);
            autenticacion.iniciar();
            return autenticacion;
        });
        iniciar();
        esperarEnEdt(() -> auth.getSesionActual().isPresent());
        var primera = enEdt(() -> auth.getSesionActual().orElseThrow());
        var otro = new SesionUsuario(Rol.PACIENTE);
        assertEquals(primera, otro);
        enEdt(() -> {
            assertTrue(auth.consultaSeguimientoDe(primera).isPresent());
            assertTrue(auth.consultaSeguimientoDe(otro).isEmpty());
            auth.cerrarSesion();
        });
        esperarEnEdt(() -> boton(visible(), "Iniciar sesión").isEnabled());
        iniciar();
        esperarEnEdt(() -> auth.getSesionActual().isPresent());
        enEdt(() -> {
            var segunda = auth.getSesionActual().orElseThrow();
            assertNotSame(primera, segunda);
            assertTrue(auth.consultaSeguimientoDe(primera).isEmpty());
            assertTrue(auth.consultaSeguimientoDe(segunda).isPresent());
        });
        assertEquals(List.of("referencia-1", "referencia-2"), enlaces);
        assertEquals(List.of("referencia-1"), sesiones.revocadas);
    }

    @Test
    @DisplayName("NAV01 / V06 · entrar, volver, reabrir y cerrar sin conservar datos")
    void cicloDeTarjeta() throws Exception {
        montar(AplicacionCliente.conConsultaSeguimientoPaciente(sesiones, this::enlazar));
        iniciar();
        esperarEnEdt(this::opcionVisible);
        var vista = abrirSeguimientos();
        enEdt(() -> {
            assertEquals(-1, planes(vista).getSelectedRow());
            assertTrue(boton(visible(), "Cerrar sesión").isEnabled());
            planes(vista).setRowSelectionInterval(0, 0);
        });
        esperarEnEdt(() -> ordinales(vista).equals(List.of(1, 2)));
        enEdt(() -> {
            boton(vista, VOLVER).doClick(0);
            assertTrue(opcionVisible());
            assertEquals(0, planes(vista).getRowCount());
            assertEquals(List.of(), ordinales(vista));
        });
        assertSame(vista, abrirSeguimientos());
        enEdt(() -> {
            assertEquals(-1, planes(vista).getSelectedRow());
            boton(visible(), "Cerrar sesión").doClick(0);
            assertInstanceOf(VistaInicioSesion.class, visible());
            assertEquals(0, planes(vista).getRowCount());
        });
        esperarEnEdt(() -> sesiones.revocadas.equals(List.of("referencia-1")));
        assertEquals(2, listados.get());
    }

    @Test
    @DisplayName("NAV02 · registro único de tarjeta y listeners")
    void noDuplicaListeners() throws Exception {
        enEdt(() -> {
            navegador = new NavegadorAplicacion(new VistaInicioSesion());
            var vista = new VistaConsultaSeguimientoPaciente();
            var sesion = new SesionUsuario(Rol.PACIENTE);
            var contrato = enlazar("local");
            var controlador = new ControladorConsultaSeguimientoPaciente(vista, () -> Optional.of(sesion),
                    usuario -> Optional.of(contrato), (usuario, completada) -> fail("Denegación inesperada"),
                    () -> navegador.mostrarVistaSegunRol(Rol.PACIENTE));
            controlador.iniciar();
            controlador.iniciar();
            navegador.registrarConsultaSeguimientoPaciente(vista, () -> true,
                    controlador::activar, controlador::desactivar, () -> { });
            assertThrowsExactly(IllegalStateException.class, () -> navegador.registrarConsultaSeguimientoPaciente(
                    vista, () -> true, controlador::activar, controlador::desactivar, () -> { }));
            navegador.mostrarVistaSegunRol(Rol.PACIENTE);
            assertEquals(1, componentes(visible()).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(b -> SEGUIMIENTOS.equals(b.getText())).count());
        });
        var vista = abrirSeguimientos();
        enEdt(() -> boton(vista, "Actualizar").doClick(0));
        esperarEnEdt(() -> listados.get() == 2 && boton(vista, "Actualizar").isEnabled());
        assertEquals(2, listados.get());
    }

    private void montar(AplicacionCliente aplicacion) throws Exception {
        navegador = enEdt(aplicacion::crearNavegador);
    }

    private void iniciar() throws Exception {
        enEdt(() -> {
            var inicio = assertInstanceOf(VistaInicioSesion.class, visible());
            componentes(inicio).filter(c -> c instanceof JTextField && !(c instanceof JPasswordField))
                    .map(JTextField.class::cast).findFirst().orElseThrow().setText("12345678A");
            componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                    .findFirst().orElseThrow().setText("prueba");
            boton(inicio, "Iniciar sesión").doClick(0);
        });
    }

    private VistaConsultaSeguimientoPaciente abrirSeguimientos() throws Exception {
        var vista = enEdt(() -> {
            boton(visible(), SEGUIMIENTOS).doClick(0);
            return componentes(visible()).filter(VistaConsultaSeguimientoPaciente.class::isInstance)
                    .map(VistaConsultaSeguimientoPaciente.class::cast).findFirst().orElseThrow();
        });
        esperarEnEdt(() -> planes(vista).getRowCount() == 2);
        return vista;
    }

    private Container visible() {
        return (Container) Arrays.stream(navegador.getPanelPrincipal().getComponents()).filter(Component::isVisible)
                .findFirst().orElseThrow();
    }

    private boolean opcionVisible() {
        return componentes(visible()).filter(JButton.class::isInstance).map(JButton.class::cast)
                .anyMatch(boton -> boton.isVisible() && SEGUIMIENTOS.equals(boton.getText()));
    }

    private ConsultaSeguimientoPaciente enlazar(String referencia) {
        enlaces.add(referencia);
        return new ConsultaSeguimientoPaciente() {
            @Override public List<SeguimientoPacienteDto> consultarSeguimientos() {
                listados.incrementAndGet();
                return List.of(P, Q);
            }

            @Override public Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String id, int desde) {
                return Optional.of(pagina(desde, 2, 12));
            }
        };
    }

    private static CitasPaciente citas() {
        return new CitasPaciente() {
            @Override public List<CitaPacienteDto> consultarCitas() { return List.of(); }
            @Override public boolean confirmarCita(String id) { throw new AssertionError(id); }
            @Override public boolean solicitarCambioCita(String id, String motivo) { throw new AssertionError(id); }
            @Override public boolean cancelarCita(String id) { throw new AssertionError(id); }
        };
    }

    private static final class Sesiones implements GestionSesiones {
        private Rol rol = Rol.PACIENTE;
        private final AtomicInteger aperturas = new AtomicInteger();
        private final List<String> revocadas = new CopyOnWriteArrayList<>();

        @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
            return Optional.of(new SesionAutenticadaDto("referencia-" + aperturas.incrementAndGet(), rol));
        }

        @Override public void cerrarSesion(String referencia) {
            revocadas.add(referencia);
        }
    }
}
