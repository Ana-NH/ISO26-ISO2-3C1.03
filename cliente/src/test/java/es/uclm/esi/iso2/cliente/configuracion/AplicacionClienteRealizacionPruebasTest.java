package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.*;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import javax.swing.*;

import es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class AplicacionClienteRealizacionPruebasTest {
    private static final String CU07 = "Prescribir seguimiento periódico";
    private final SesionesSeguimientoPrueba sesiones = new SesionesSeguimientoPrueba();

    @ParameterizedTest(name = "CP-A-02 · factoría previa de {0} argumentos")
    @ValueSource(ints = {6, 8, 9, 10})
    void conservaComposicionesPrevias(int aridad) {
        Function<String, CitasPaciente> citas = ref -> citasSinOperaciones();
        var app = switch (aridad) {
            case 6 -> AplicacionCliente.conCitasPaciente(sesiones, citas, null, null, null, null);
            case 8 -> AplicacionCliente.conCitasPaciente(sesiones, citas, null, null, null, null, null, null);
            case 9 -> AplicacionCliente.conCitasPaciente(sesiones, citas, null, null, null, null, null, null, null);
            case 10 -> AplicacionCliente.conCitasPaciente(sesiones, citas, null, null, null, null, null, null, null,
                    ref -> datos -> new PrescripcionSeguimientoDto("CU07"));
            default -> throw new AssertionError(aridad);
        };
        JPanel panel = montar(app);
        enEdt(() -> {
            assertTrue(componentes(panel, VistaRealizacionPruebas.class).isEmpty());
            assertTrue(componentes(panel, JButton.class).stream().noneMatch(b -> OPCION.equals(b.getText())));
            assertEquals(aridad == 10, componentes(panel, JButton.class).stream()
                    .anyMatch(b -> CU07.equals(b.getText()) && b.isVisible()));
        });
    }

    @Test
    @DisplayName("CP-A-07 / CP-A-08 / CP-A-09 · coexistencia autenticada y limpieza")
    void conservaComposicionesYCoexisteConCu07() {
        var enlaces07 = new CopyOnWriteArrayList<String>();
        var enlaces10 = new CopyOnWriteArrayList<String>();
        var contrato = new Contrato();
        contrato.responderConsulta = fecha -> List.of(cita("C1", fecha, EstadoCitaDto.PROGRAMADA));
        var app = AplicacionCliente.conCitasPaciente(sesiones, ref -> citasSinOperaciones(), null,
                null, null, null, null, null, null, ref -> {
                    assertFalse(SwingUtilities.isEventDispatchThread());
                    enlaces07.add(ref);
                    return datos -> { throw new SecurityException(); };
                }, ref -> {
                    assertFalse(SwingUtilities.isEventDispatchThread());
                    enlaces10.add(ref);
                    return contrato;
                });
        JPanel panel = montar(app);
        enEdt(() -> {
            boton(panel, CU07).doClick(0);
            var vista07 = componentes(panel, VistaSeguimientoPeriodico.class).getFirst();
            boton(vista07.getParent(), "Volver al área del médico").doClick(0);
            boton(panel, OPCION).doClick(0);
        });
        var vista = edt(() -> componentes(panel, VistaRealizacionPruebas.class).getFirst());
        enEdt(() -> boton(vista, "Consultar").doClick(0));
        hasta(() -> tabla(vista).getRowCount() == 1);
        enEdt(() -> {
            tabla(vista).setRowSelectionInterval(0, 0);
            incidencias(vista).setText("borrador");
            boton(vista.getParent(), "Volver al área del médico").doClick(0);
            assertTrue(boton(panel, CU07).isVisible());
            boton(panel, OPCION).doClick(0);
            assertEquals(0, tabla(vista).getRowCount());
            assertEquals("", vista.leerIncidencias());
            assertFalse(boton(vista, REGISTRAR).isEnabled());
            assertTrue(sesiones.revocadas.isEmpty());
            boton(vista.getParent(), "Cerrar sesión").doClick(0);
        });
        hasta(() -> sesiones.revocadas.size() == 1);
        assertEquals(List.of("R1"), enlaces07);
        assertEquals(List.of("R1"), enlaces10);
        assertEquals(List.of("R1"), sesiones.revocadas);
        enEdt(() -> {
            assertEquals("", vista.leerFecha());
            assertFalse(boton(panel, OPCION).isVisible());
        });

        var login = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
        hasta(() -> componentes(login, JButton.class).getFirst().isEnabled());
        acceder(login);
        hasta(() -> boton(panel, CU07).isVisible());
        enEdt(() -> {
            boton(panel, CU07).doClick(0);
            var vista07 = componentes(panel, VistaSeguimientoPeriodico.class).getFirst();
            rellenar(vista07, F);
            registrar(vista07).doClick(0);
        });
        hasta(() -> login.isVisible() && areaLogin(login).contains("denegado el acceso al seguimiento periódico")
                && sesiones.revocadas.size() == 2);
        assertEquals(List.of("R1", "R2"), sesiones.revocadas);
    }

    private static String areaLogin(VistaInicioSesion inicio) {
        return componentes(inicio, JTextArea.class).getFirst().getText();
    }

    private static JPanel montar(AplicacionCliente app) {
        JPanel panel = edt(() -> app.crearNavegador().getPanelPrincipal());
        var inicio = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
        acceder(inicio);
        hasta(() -> !inicio.isVisible());
        return panel;
    }
}
