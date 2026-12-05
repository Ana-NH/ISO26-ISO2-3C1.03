package es.uclm.esi.iso2.cliente.controlador;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba.acceder;
import static org.junit.jupiter.api.Assertions.*;

class AutenticacionSeguimientoPeriodicoTest {
    private final SesionesSeguimientoPrueba sesiones = new SesionesSeguimientoPrueba();
    private final VistaInicioSesion vista = edt(VistaInicioSesion::new);
    private final List<String> enlaces = new CopyOnWriteArrayList<>();
    private final AtomicInteger registros = new AtomicInteger();
    private final GestionSeguimientoPeriodico primero = datos -> respuesta("PLAN-01");
    private final GestionSeguimientoPeriodico segundo = datos -> respuesta("PLAN-02");

    @ParameterizedTest
    @EnumSource(Rol.class)
    void vinculaSoloMedicoConLaReferenciaEmitida(Rol rol) {
        sesiones.rol = rol;
        var control = montar(ref -> primero);
        acceder(vista);
        var actual = esperarSesion(control);
        enEdt(() -> {
            assertEquals(rol, actual.rol());
            assertSame(rol == Rol.MEDICO ? primero : null, control.seguimientoDe(actual).orElse(null));
            assertTrue(control.seguimientoDe(new SesionUsuario(rol)).isEmpty());
        });
        assertEquals(rol == Rol.MEDICO ? List.of("R1") : List.of(), enlaces);
        assertEquals(0, registros.get());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void revocaSiFallaElEnlace(boolean excepcion) {
        var control = montar(ref -> {
            if (excepcion) {
                throw new IllegalStateException("Fallo del enlace");
            }
            return null;
        });
        acceder(vista);
        hasta(() -> entradaDisponible() && componentes(vista, JTextArea.class).getFirst().getText()
                .contains("No se ha podido completar"));
        assertEquals(1, sesiones.aperturas.get());
        assertEquals(List.of("R1"), sesiones.revocadas);
        assertEquals(List.of("R1"), enlaces);
        enEdt(() -> {
            assertTrue(control.getSesionActual().isEmpty());
            assertTrue(control.seguimientoDe(new SesionUsuario(Rol.MEDICO)).isEmpty());
        });
        assertEquals(0, registros.get());
    }

    @Test
    void invalidaAccesoAnteriorAlCerrar() {
        var control = montar(ref -> ref.equals("R1") ? primero : segundo);
        acceder(vista);
        var a = esperarSesion(control);
        enEdt(() -> {
            assertSame(primero, control.seguimientoDe(a).orElseThrow());
            control.cerrarSesion();
            assertTrue(control.seguimientoDe(a).isEmpty());
        });
        hasta(() -> entradaDisponible() && sesiones.revocadas.size() == 1);
        acceder(vista);
        var b = esperarSesion(control);
        enEdt(() -> {
            assertNotSame(a, b);
            assertTrue(control.seguimientoDe(a).isEmpty());
            assertSame(segundo, control.seguimientoDe(b).orElseThrow());
            control.accesoAutenticadoTerminado(a, false);
            assertSame(b, control.getSesionActual().orElseThrow());
            assertSame(segundo, control.seguimientoDe(b).orElseThrow());
        });
        assertEquals(List.of("R1", "R2"), enlaces);
        assertEquals(List.of("R1"), sesiones.revocadas);
        assertEquals(0, registros.get());
    }

    @Test
    void revocaAccesoMedicoObsoleto() {
        var entrada = new CountDownLatch(1);
        var salida = new CountDownLatch(1);
        var control = montar(ref -> {
            entrada.countDown();
            esperar(salida);
            return primero;
        });
        try {
            acceder(vista);
            esperar(entrada);
            enEdt(control::cerrarSesion);
        } finally {
            salida.countDown();
        }
        hasta(() -> entradaDisponible() && sesiones.revocadas.size() == 1);
        enEdt(() -> {
            assertTrue(vista.isVisible());
            assertTrue(control.getSesionActual().isEmpty());
            assertTrue(control.seguimientoDe(new SesionUsuario(Rol.MEDICO)).isEmpty());
        });
        assertEquals(List.of("R1"), enlaces);
        assertEquals(List.of("R1"), sesiones.revocadas);
        assertEquals(0, registros.get());
    }

    private ControladorAutenticacion montar(Function<String, GestionSeguimientoPeriodico> enlace) {
        return edt(() -> {
            var control = new ControladorAutenticacion(sesiones, ref -> SesionesSeguimientoPrueba.citasSinOperaciones(),
                    null, ref -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                enlaces.add(ref);
                return enlace.apply(ref);
            }, vista, new NavegadorAplicacion(vista));
            control.iniciar();
            return control;
        });
    }

    private SesionUsuario esperarSesion(ControladorAutenticacion control) {
        hasta(() -> control.getSesionActual().isPresent());
        return edt(() -> control.getSesionActual().orElseThrow());
    }

    private boolean entradaDisponible() {
        return componentes(vista, JButton.class).getFirst().isEnabled();
    }

    private PrescripcionSeguimientoDto respuesta(String id) {
        registros.incrementAndGet();
        return new PrescripcionSeguimientoDto(id);
    }
}
