package es.uclm.esi.iso2.cliente.configuracion;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba.acceder;
import static es.uclm.esi.iso2.cliente.util.SesionesSeguimientoPrueba.citasSinOperaciones;
import static org.junit.jupiter.api.Assertions.*;

class AplicacionClienteSeguimientoPeriodicoTest {
    private static final String CU06 = "Solicitar prueba diagnóstica";
    private static final String CU07 = "Prescribir seguimiento periódico";
    private final SesionesSeguimientoPrueba sesiones = new SesionesSeguimientoPrueba();
    private final AtomicInteger registros06 = new AtomicInteger();
    private final List<String> enlaces = new CopyOnWriteArrayList<>();
    private final SolicitudPruebaDiagnostica solicitudes = datos -> {
        registros06.incrementAndGet();
        throw new AssertionError("CU06 no debía enviar");
    };
    private JPanel panel;
    private VistaInicioSesion inicio;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void terminaAccesoMedicoDesdeOtraTarjeta(boolean entrarCu06) {
        var retencion = new Retencion();
        var peticiones = new CopyOnWriteArrayList<DatosPrescripcionSeguimientoDto>();
        montar(nueva(datos -> {
            peticiones.add(datos);
            retencion.esperarLiberacion();
            throw new SecurityException();
        }));
        acceder(inicio);
        esperarAreaMedica();
        try (retencion) {
            enEdt(() -> {
                boton(panel, CU07).doClick(0);
                rellenar(vista(), F);
                registrar(vista()).doClick(0);
            });
            retencion.esperarEntrada();
            enEdt(() -> {
                boton(vista().getParent(), "Volver al área del médico").doClick(0);
                if (entrarCu06) {
                    boton(panel, CU06).doClick(0);
                }
                var vistaCu06 = componentes(panel, VistaSolicitudPruebaDiagnostica.class).getFirst();
                assertEquals(entrarCu06, visibleEnTarjeta(vistaCu06));
                assertEquals(!entrarCu06, visibleEnTarjeta(boton(panel, CU06)));
                assertFalse(vista().getParent().isVisible());
                assertEquals(!entrarCu06, boton(panel, CU07).isVisible());
                assertFalse(inicio.isVisible());
            });
            retencion.comprobarRetenida();
        }
        hasta(() -> inicio.isVisible() && sesiones.revocadas.size() == 1
                && boton(inicio, "Iniciar sesión").isEnabled());
        enEdt(() -> {
            String aviso = componentes(inicio, JTextArea.class).getFirst().getText();
            assertTrue(aviso.contains("denegado el acceso"), aviso);
            assertFalse(aviso.contains("expir"), aviso);
        });
        assertEquals(List.of("R1"), sesiones.revocadas);
        retencion.comprobarResultadoNominal();
        assertEquals(List.of(new DatosPrescripcionSeguimientoDto(F.dniPaciente(), F.codigoTipoPrueba(),
                F.indicacionClinica(), F.justificacion(), F.prioridad(), LocalDate.parse(F.fechaInicio()),
                1, F.unidad(), 3)), peticiones);
        assertEquals(0, registros06.get());
    }

    static Stream<Arguments> factoriasPrevias() {
        return Stream.of(6, 8, 9).flatMap(factoria -> Stream.of(Rol.MEDICO, Rol.PACIENTE, Rol.ADMINISTRATIVO)
                .map(rol -> Arguments.of(factoria, rol)));
    }

    @ParameterizedTest
    @MethodSource("factoriasPrevias")
    void conservaFactoriasSinCu07(int argumentos, Rol rol) {
        sesiones.rol = rol;
        montar(switch (argumentos) {
            case 6 -> AplicacionCliente.conCitasPaciente(sesiones, ref -> citasSinOperaciones(), null,
                    solicitudes, null, null);
            case 8 -> AplicacionCliente.conCitasPaciente(sesiones, ref -> citasSinOperaciones(), null,
                    solicitudes, null, null, null, null);
            case 9 -> AplicacionCliente.conCitasPaciente(sesiones, ref -> citasSinOperaciones(), null,
                    solicitudes, null, null, null, null, ref -> listasEspera());
            default -> throw new AssertionError(argumentos);
        });
        acceder(inicio);
        hasta(() -> !inicio.isVisible());
        enEdt(() -> {
            assertTrue(componentes(panel, VistaSeguimientoPeriodico.class).isEmpty());
            assertFalse(existeBoton(CU07));
            assertTrue(existeBoton(CU06));
            assertTrue(existeBoton("Mis citas"));
            assertEquals(argumentos == 9, existeBoton("Listas de espera"));
            assertEquals(rol == Rol.MEDICO, opcionDisponible(CU06));
            assertEquals(rol == Rol.PACIENTE, opcionDisponible("Mis citas"));
            assertEquals(rol == Rol.ADMINISTRATIVO && argumentos == 9, opcionDisponible("Listas de espera"));
            assertEquals(rol == Rol.MEDICO, opcionVisible(CU06));
            assertEquals(rol == Rol.PACIENTE, opcionVisible("Mis citas"));
            assertEquals(rol == Rol.ADMINISTRATIVO && argumentos == 9, opcionVisible("Listas de espera"));
        });
        assertTrue(enlaces.isEmpty());
        assertEquals(0, registros06.get());
    }

    @Test
    void cierraDesdeCu07YRechazaOtrosRoles() {
        var registros07 = new AtomicInteger();
        montar(nueva(datos -> {
            registros07.incrementAndGet();
            throw new AssertionError("No se solicitó un registro");
        }));
        acceder(inicio);
        esperarAreaMedica();
        enEdt(() -> {
            assertTrue(visibleEnTarjeta(boton(panel, CU06)));
            boton(panel, CU07).doClick(0);
            rellenar(vista(), F);
            assertEquals(F, vista().leerFormulario());
            boton(vista().getParent(), "Cerrar sesión").doClick(0);
            assertEquals(VACIO, vista().leerFormulario());
            assertEquals("", areaMensaje(vista()).getText());
            disponibilidad(vista(), false);
            assertTrue(inicio.isVisible());
        });
        hasta(() -> sesiones.revocadas.size() == 1 && boton(inicio, "Iniciar sesión").isEnabled());
        assertEquals(List.of("R1"), enlaces);
        assertEquals(0, registros07.get());
        sesiones.rol = Rol.ADMINISTRATIVO;
        acceder(inicio);
        hasta(() -> !inicio.isVisible());
        enEdt(() -> assertFalse(boton(panel, CU07).isVisible()));
        assertEquals(List.of("R1"), enlaces);
        assertEquals(List.of("R1"), sesiones.revocadas);
        assertEquals(0, registros07.get());
        assertEquals(0, registros06.get());
    }

    private AplicacionCliente nueva(GestionSeguimientoPeriodico contrato) {
        return AplicacionCliente.conCitasPaciente(sesiones, ref -> citasSinOperaciones(), null, solicitudes,
                null, null, null, null, null, ref -> {
                    assertFalse(SwingUtilities.isEventDispatchThread());
                    enlaces.add(ref);
                    return contrato;
                });
    }

    private void montar(AplicacionCliente aplicacion) {
        panel = edt(() -> aplicacion.crearNavegador().getPanelPrincipal());
        inicio = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
    }

    private void esperarAreaMedica() {
        hasta(() -> boton(panel, CU07).isVisible());
    }

    private VistaSeguimientoPeriodico vista() {
        return componentes(panel, VistaSeguimientoPeriodico.class).getFirst();
    }

    private boolean existeBoton(String texto) {
        return componentes(panel, JButton.class).stream().anyMatch(b -> texto.equals(b.getText()));
    }

    private boolean opcionVisible(String texto) {
        return componentes(panel, JButton.class).stream()
                .anyMatch(boton -> texto.equals(boton.getText()) && visibleEnTarjeta(boton));
    }

    private boolean opcionDisponible(String texto) {
        return componentes(panel, JButton.class).stream()
                .anyMatch(boton -> texto.equals(boton.getText()) && boton.isEnabled() && visibleEnTarjeta(boton));
    }

    private boolean visibleEnTarjeta(java.awt.Component componente) {
        while (componente != panel) {
            if (!componente.isVisible()) {
                return false;
            }
            componente = componente.getParent();
        }
        return true;
    }

    private static GestionListasEspera listasEspera() {
        return new GestionListasEspera() {
            public List<SolicitudPendienteDto> consultarListaEspera() { throw new AssertionError(); }
            public void cambiarPrioridad(String id, PrioridadDto prioridad) { throw new AssertionError(); }
            public List<HuecoAgendaDto> consultarHuecosDisponibles(String medico, LocalDate fecha) {
                throw new AssertionError();
            }
            public CitaDto asignarHueco(String id, String hueco) { throw new AssertionError(); }
        };
    }
}
