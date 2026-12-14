package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasMedico;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.DetalleTiempoEsperaMedicoDto;
import es.uclm.esi.iso2.contratos.DetalleUsoRecursoMedicoDto;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.ModalidadPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NavegacionEstadisticasMedicoTest {

    private static final String OPCION = "Consultar estadísticas";
    private static final EstadisticasSolicitudesMedicoDto RESULTADO =
            new EstadisticasSolicitudesMedicoDto(
                    "MED-11", 10, 7, 5, 3, 2, 1.25, 2.75,
                    List.of(new DetalleTiempoEsperaMedicoDto(
                            PrioridadDto.values()[0], 10, 7, 5, 1.25, 2.75, 8)),
                    List.of(new DetalleUsoRecursoMedicoDto(
                            ModalidadPruebaDto.values()[0], "Sala Norte", 8, 5, 120, 42.5)),
                    5, 4, 80.0);

    @Test
    @DisplayName("CP-NA-01 · registra una sola tarjeta de estadísticas")
    void rechazaRegistroDuplicado() throws Exception {
        AtomicBoolean acceso = new AtomicBoolean(true);
        enEdt(() -> {
            NavegadorAplicacion navegador = new NavegadorAplicacion(new VistaInicioSesion());
            navegador.registrarEstadisticasMedico(
                    new JPanel(), acceso::get, () -> { }, () -> { }, () -> { });

            assertNotNull(boton(navegador.getPanelPrincipal(), OPCION));
            assertThrows(IllegalStateException.class, () -> navegador.registrarEstadisticasMedico(
                    new JPanel(), acceso::get, () -> { }, () -> { }, () -> { }));
        });
    }

    @Test
    @DisplayName("CP-NA-02 · limita la visibilidad al área médica y al acceso vigente")
    void controlaVisibilidadPorRolYAcceso() throws Exception {
        AtomicBoolean acceso = new AtomicBoolean(false);
        AtomicReferenceBox referencia = enEdt(() -> {
            VistaInicioSesion inicio = new VistaInicioSesion();
            NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
            navegador.registrarEstadisticasMedico(
                    new JPanel(), acceso::get, () -> { }, () -> { }, () -> { });
            return new AtomicReferenceBox(navegador, boton(navegador.getPanelPrincipal(), OPCION));
        });

        enEdt(() -> referencia.navegador().mostrarVistaSegunRol(Rol.MEDICO));
        assertFalse(referencia.opcion().isVisible());

        acceso.set(true);
        enEdt(() -> referencia.navegador().mostrarVistaSegunRol(Rol.MEDICO));
        assertTrue(referencia.opcion().isVisible());

        enEdt(() -> referencia.navegador().mostrarVistaSegunRol(Rol.ADMINISTRATIVO));
        assertFalse(referencia.opcion().isVisible());
    }

    @Test
    @DisplayName("CP-NA-03 · ejecuta entrada y salida al navegar por CU11")
    void activaYDesactivaLaTarjeta() throws Exception {
        AtomicInteger entradas = new AtomicInteger();
        AtomicInteger salidas = new AtomicInteger();
        AtomicBoolean acceso = new AtomicBoolean(true);
        NavegacionFixture fixture = enEdt(() -> {
            VistaInicioSesion inicio = new VistaInicioSesion();
            NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
            JPanel vista = new JPanel();
            navegador.registrarEstadisticasMedico(
                    vista, acceso::get, entradas::incrementAndGet, salidas::incrementAndGet, () -> { });
            navegador.mostrarVistaSegunRol(Rol.MEDICO);
            return new NavegacionFixture(navegador, vista);
        });

        enEdt(() -> boton(fixture.navegador().getPanelPrincipal(), OPCION).doClick(0));
        assertEquals(1, entradas.get());
        assertTrue(fixture.vista().getParent().isVisible());

        enEdt(() -> fixture.navegador().mostrarVistaSegunRol(Rol.MEDICO));
        assertEquals(1, salidas.get());
        assertFalse(fixture.vista().getParent().isVisible());
    }

    @Test
    @DisplayName("CP-IN-01 · compone CU11 con sesión autenticada y consulta")
    void componeAutenticacionNavegacionYConsulta() throws Exception {
        List<String> referenciasVinculadas = new CopyOnWriteArrayList<>();
        List<String> referenciasConsultadas = new CopyOnWriteArrayList<>();
        List<FiltroEstadisticasMedicoDto> filtros = new CopyOnWriteArrayList<>();
        AtomicBoolean vinculacionEnEdt = new AtomicBoolean();
        AtomicBoolean consultaEnEdt = new AtomicBoolean();
        AtomicInteger revocaciones = new AtomicInteger();

        GestionSesiones sesiones = new GestionSesiones() {
            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
                return Optional.of(new SesionAutenticadaDto("REF-CU11", Rol.MEDICO));
            }

            @Override
            public void cerrarSesion(String referencia) {
                assertEquals("REF-CU11", referencia);
                revocaciones.incrementAndGet();
            }
        };
        AplicacionCliente aplicacion = AplicacionCliente.conEstadisticasMedico(
                sesiones,
                referencia -> {
                    vinculacionEnEdt.set(SwingUtilities.isEventDispatchThread());
                    referenciasVinculadas.add(referencia);
                    return (referenciaSesion, filtro) -> {
                        referenciasConsultadas.add(referenciaSesion);
                        consultaEnEdt.set(SwingUtilities.isEventDispatchThread());
                        filtros.add(filtro);
                        return RESULTADO;
                    };
                });

        NavegadorAplicacion navegador = enEdt(aplicacion::crearNavegador);
        JPanel panel = navegador.getPanelPrincipal();
        VistaInicioSesion inicio = componentes(panel, VistaInicioSesion.class).getFirst();
        enEdt(() -> {
            List<JTextField> campos = componentes(inicio, JTextField.class);
            campos.get(0).setText("12345678Z");
            campos.get(1).setText("clave-sintetica");
            boton(inicio, "Iniciar sesión").doClick(0);
        });
        hasta(() -> boton(panel, OPCION).isVisible());

        VistaEstadisticasMedico vista = componentes(panel, VistaEstadisticasMedico.class).getFirst();
        enEdt(() -> boton(panel, OPCION).doClick(0));
        hasta(() -> !filtros.isEmpty()
                && "10".equals(etiqueta(vista, "valorTotalSolicitudes").getText()));

        assertAll(
                () -> assertEquals(List.of("REF-CU11"), referenciasVinculadas),
                () -> assertEquals(List.of("REF-CU11"), referenciasConsultadas),
                () -> assertFalse(vinculacionEnEdt.get()),
                () -> assertEquals(1, filtros.size()),
                () -> assertNull(filtros.getFirst().idMedico()),
                () -> assertFalse(consultaEnEdt.get()));

        enEdt(() -> boton(vista.getParent(), "Cerrar sesión").doClick(0));
        hasta(() -> revocaciones.get() == 1 && inicio.isVisible());
        assertFalse(boton(panel, OPCION).isVisible());
    }

    private static JLabel etiqueta(VistaEstadisticasMedico vista, String nombre) {
        return componentes(vista, JLabel.class).stream()
                .filter(etiqueta -> nombre.equals(etiqueta.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static void enEdt(Runnable accion) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            accion.run();
        } else {
            SwingUtilities.invokeAndWait(accion);
        }
    }

    private static <T> T enEdt(java.util.concurrent.Callable<T> accion) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            return accion.call();
        }
        java.util.concurrent.atomic.AtomicReference<T> resultado = new java.util.concurrent.atomic.AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                resultado.set(accion.call());
            } catch (Exception excepcion) {
                throw new RuntimeException(excepcion);
            }
        });
        return resultado.get();
    }

    private record AtomicReferenceBox(NavegadorAplicacion navegador, JButton opcion) {
    }

    private record NavegacionFixture(NavegadorAplicacion navegador, JPanel vista) {
    }
}
