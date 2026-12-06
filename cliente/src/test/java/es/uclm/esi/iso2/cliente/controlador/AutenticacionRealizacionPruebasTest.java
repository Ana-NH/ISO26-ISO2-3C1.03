package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.util.EntornoRealizacion.Contrato;
import es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class AutenticacionRealizacionPruebasTest {
    private final SesionesSeguimientoPrueba sesiones = new SesionesSeguimientoPrueba();
    private final VistaInicioSesion vista = edt(VistaInicioSesion::new);
    private final List<String> enlaces = new CopyOnWriteArrayList<>();

    @ParameterizedTest(name = "CP-A-01 / CP-A-03 · {0}")
    @EnumSource(Rol.class)
    void vinculaSoloMedicoVigente(Rol rol) {
        sesiones.rol = rol;
        var contrato = new Contrato();
        var control = montar(ref -> contrato);
        acceder(vista);
        hasta(() -> control.getSesionActual().isPresent());
        enEdt(() -> {
            var actual = control.getSesionActual().orElseThrow();
            assertEquals(rol, actual.rol());
            assertSame(rol == Rol.MEDICO ? contrato : null, control.realizacionDe(actual).orElse(null));
            assertTrue(control.realizacionDe(new SesionUsuario(rol)).isEmpty());
            assertFalse(vista.isVisible());
            control.cerrarSesion();
        });
        hasta(() -> sesiones.revocadas.size() == 1);
        assertEquals(rol == Rol.MEDICO ? List.of("R1") : List.of(), enlaces);
        assertEquals(List.of("R1"), sesiones.revocadas);
    }

    @ParameterizedTest(name = "CP-A-05 · {0}")
    @ValueSource(strings = {"nulo", "argumento", "ejecucion"})
    void revocaReferenciaSiFallaElEnlace(String variante) {
        var control = montar(ref -> switch (variante) {
            case "nulo" -> null;
            case "argumento" -> throw new IllegalArgumentException("sentinela");
            default -> throw new IllegalStateException("sentinela");
        });
        acceder(vista);
        hasta(() -> componentes(vista, JButton.class).getFirst().isEnabled()
                && componentes(vista, JTextArea.class).getFirst().getText().contains("No se ha podido completar"));
        enEdt(() -> {
            assertTrue(control.getSesionActual().isEmpty());
            assertFalse(componentes(vista, JTextArea.class).getFirst().getText().contains("sentinela"));
        });
        assertEquals(List.of("R1"), enlaces);
        assertEquals(List.of("R1"), sesiones.revocadas);
    }

    @Test
    @DisplayName("CP-A-06 · revoca la referencia emitida por un login obsoleto")
    void revocaLoginObsoleto() {
        var retencion = new Retencion();
        var control = montar(ref -> {
            retencion.esperarLiberacion();
            return new Contrato();
        });
        try (retencion) {
            acceder(vista);
            retencion.esperarEntrada();
            enEdt(control::cerrarSesion);
        }
        hasta(() -> sesiones.revocadas.size() == 1 && componentes(vista, JButton.class).getFirst().isEnabled());
        enEdt(() -> {
            assertTrue(vista.isVisible());
            assertTrue(control.getSesionActual().isEmpty());
        });
        assertEquals(List.of("R1"), sesiones.revocadas);
    }

    private ControladorAutenticacion montar(Function<String, GestionRealizacionPruebas> factor) {
        return edt(() -> {
            var control = new ControladorAutenticacion(sesiones, ref -> citasSinOperaciones(), null, null, ref -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                enlaces.add(ref);
                return factor.apply(ref);
            }, vista, new NavegadorAplicacion(vista));
            control.iniciar();
            return control;
        });
    }
}
