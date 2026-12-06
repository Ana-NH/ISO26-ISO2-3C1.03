package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.*;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.cliente.configuracion.PanelClienteCu07Prueba;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorRealizacionPruebas;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RealizacionPruebasClienteCu10IntegracionTest {
    private static final Clock RELOJ = Clock.fixed(INSTANTE, ZoneOffset.UTC);
    private static final String OPCION = "Registrar realización de pruebas";
    private static final String REGISTRAR = "Registrar realización";

    @Test
    @DisplayName("CP-INT-01 · composición real, citas propias y revocación")
    void consultaCitasPropias() {
        var sesiones = new ServicioSesiones(SSO);
        var flujo = ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(MEDICO), TIPO::equals, sesiones);
        var admin = flujo.administrativa();
        var c1 = crearCita(admin, PACIENTE, MEDICO);
        var c2 = crearCita(admin, OTRO_PACIENTE, OTRO_MEDICO);
        var cu10 = flujo.conRealizacionPruebas(IDENTIDADES, EntornoCu10::tipo, RELOJ);
        var referencia = new AtomicReference<String>();
        var app = AplicacionCliente.conCitasPaciente(sesiones, flujo::citasPaciente, admin.citas(),
                admin.solicitudes(), admin.pacientes(), admin.agendas(), null, null, flujo::listasEspera, null,
                ref -> {
                    assertFalse(SwingUtilities.isEventDispatchThread());
                    referencia.set(ref);
                    return cu10.realizacionPruebas(ref);
                });
        var panel = edt(() -> PanelClienteCu07Prueba.montar(app));
        var login = edt(() -> componentes(panel, VistaInicioSesion.class).getFirst());
        var vista = edt(() -> componentes(panel, VistaRealizacionPruebas.class).getFirst());
        entrarConsultar(panel, login, vista, DNI_MEDICO);
        comprobarFila(vista, c1, PACIENTE);
        String primera = referencia.get();
        enEdt(() -> {
            boton(vista.getParent(), "Volver al área del médico").doClick(0);
            assertTrue(boton(panel, OPCION).isVisible());
            assertEquals(0, tabla(vista).getRowCount());
            boton(panel, OPCION).doClick(0);
            boton(vista.getParent(), "Cerrar sesión").doClick(0);
        });
        esperar(() -> login.isVisible() && componentes(login, JButton.class).getFirst().isEnabled());
        assertTrue(sesiones.admitirMedico(primera).isEmpty());
        entrarConsultar(panel, login, vista, DNI_OTRO_MEDICO);
        comprobarFila(vista, c2, OTRO_PACIENTE);
        enEdt(() -> boton(vista.getParent(), "Cerrar sesión").doClick(0));
        esperar(() -> login.isVisible() && componentes(login, JButton.class).getFirst().isEnabled());
        assertTrue(sesiones.admitirMedico(referencia.get()).isEmpty());
    }

    @Test
    @DisplayName("CP-INT-02 · registro con y sin incidencias sobre almacenes compartidos")
    void registraYRefresca() {
        var e = new EntornoCu10();
        var primera = asignar(e, "S1", "H1", PACIENTE);
        var segunda = asignar(e, "S2", "H2", OTRO_PACIENTE);
        var montaje = montar(e, false);
        entrarConsultar(montaje.panel(), montaje.login(), montaje.vista(), DNI_MEDICO);
        esperar(() -> tabla(montaje.vista()).getRowCount() == 2);
        registrar(montaje.vista(), primera.getIdCita(), "");
        esperar(() -> tabla(montaje.vista()).getRowCount() == 1 && mensaje(montaje.vista()).contains("Realización registrada"));
        comprobarRealizacion(e, montaje.vista(), primera.getIdCita(), "S1", "H1", PACIENTE, null, FECHA);

        registrar(montaje.vista(), segunda.getIdCita(), "  primera\nsegunda  ");
        esperar(() -> mensaje(montaje.vista()).contains("No hay citas disponibles"));
        assertEquals(0, edt(() -> tabla(montaje.vista()).getRowCount()));
        comprobarRealizacion(e, montaje.vista(), segunda.getIdCita(), "S2", "H2", OTRO_PACIENTE,
                "primera\nsegunda", FECHA.plusNanos(1));
        cerrar(montaje);
    }

    @Test
    @DisplayName("CP-INT-03 · el servidor rechaza la selección reprogramada")
    void rechazaSeleccionObsoleta() {
        var e = new EntornoCu10();
        var cita = asignar(e, "S1", "H1", PACIENTE);
        var montaje = montar(e, false);
        entrarConsultar(montaje.panel(), montaje.login(), montaje.vista(), DNI_MEDICO);
        esperar(() -> tabla(montaje.vista()).getRowCount() == 1);
        enEdt(() -> tabla(montaje.vista()).setRowSelectionInterval(0, 0));
        e.guardarHueco("H2", MEDICO, FECHA.minusMinutes(15), EstadoHueco.DISPONIBLE, null);
        e.administrativa.reprogramarCita(cita.getIdCita(), "H2");
        enEdt(() -> boton(montaje.vista(), REGISTRAR).doClick(0));
        esperar(() -> mensaje(montaje.vista()).contains("rechazó el registro"));
        assertFalse(edt(montaje.login()::isVisible));
        assertEquals(0, edt(() -> tabla(montaje.vista()).getRowCount()));
        assertTrue(e.realizaciones.buscarPorCita(cita.getIdCita()).isEmpty());
        enEdt(() -> boton(montaje.vista(), "Consultar").doClick(0));
        esperar(() -> tabla(montaje.vista()).getRowCount() == 1);
        assertEquals("09:45", edt(() -> tabla(montaje.vista()).getValueAt(0, 4)));
        assertEquals("H2", e.citas.buscarPorId(cita.getIdCita()).getIdHueco());
        cerrar(montaje);
    }

    @ParameterizedTest(name = "CP-INT-04 · denegación durante refresco={0}")
    @ValueSource(booleans = {false, true})
    void aplicaReautenticacion(boolean refresco) {
        var e = new EntornoCu10();
        var cita = asignar(e, "S1", "H1", PACIENTE);
        var montaje = montar(e, refresco);
        entrarConsultar(montaje.panel(), montaje.login(), montaje.vista(), DNI_MEDICO);
        esperar(() -> tabla(montaje.vista()).getRowCount() == 1);
        if (refresco) {
            registrar(montaje.vista(), cita.getIdCita(), "");
        } else {
            e.sesiones.cerrarSesion(montaje.referencia().get());
            enEdt(() -> boton(montaje.vista(), "Consultar").doClick(0));
        }
        esperar(() -> montaje.login().isVisible() && componentes(montaje.login(), JButton.class).getFirst().isEnabled());
        assertTrue(e.sesiones.admitirMedico(montaje.referencia().get()).isEmpty());
        enEdt(() -> {
            assertEquals(0, tabla(montaje.vista()).getRowCount());
            assertEquals("", montaje.vista().leerFecha());
            assertEquals("", montaje.vista().leerIncidencias());
            assertEquals("", mensaje(montaje.vista()));
            assertTrue(componentes(montaje.login(), JTextArea.class).getFirst().getText()
                    .contains(refresco ? "La operación se completó" : "denegado el acceso"));
        });
        assertEquals(refresco, e.realizaciones.buscarPorCita(cita.getIdCita()).isPresent());
        assertEquals(refresco ? EstadoCita.REALIZADA : EstadoCita.PROGRAMADA,
                e.citas.buscarPorId(cita.getIdCita()).getEstado());
    }

    private record Montaje(JPanel panel, VistaInicioSesion login, VistaRealizacionPruebas vista,
            AtomicReference<String> referencia) { }

    private static Montaje montar(EntornoCu10 e, boolean revocarTrasRegistro) {
        return edt(() -> {
            var login = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(login);
            var referencia = new AtomicReference<String>();
            var autenticacion = new ControladorAutenticacion(e.sesiones, ref ->
                    new CitasPacienteAdaptador(new GestionCitasPacienteService(e.operaciones),
                            () -> e.sesiones.admitirPaciente(ref)), null, null, ref -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                referencia.set(ref);
                var real = e.contrato(ref, IDENTIDADES);
                if (!revocarTrasRegistro) {
                    return real;
                }
                return new GestionRealizacionPruebas() {
                    @Override public List<CitaRealizacionDto> consultarCitas(LocalDate fecha) {
                        return real.consultarCitas(fecha);
                    }

                    @Override public RegistroRealizacionDto registrarRealizacion(DatosRealizacionPruebaDto datos) {
                        var resultado = real.registrarRealizacion(datos);
                        e.sesiones.cerrarSesion(ref);
                        return resultado;
                    }
                };
            }, login, navegador);
            var vista = new VistaRealizacionPruebas(cita -> true);
            var control = new ControladorRealizacionPruebas(vista, autenticacion::getSesionActual,
                    autenticacion::realizacionDe, autenticacion::accesoRealizacionTerminado, RELOJ);
            navegador.registrarRealizacionPruebas(vista,
                    () -> autenticacion.getSesionActual().flatMap(autenticacion::realizacionDe).isPresent(),
                    control::activar, control::desactivar, autenticacion::cerrarSesion);
            autenticacion.iniciar();
            return new Montaje(navegador.getPanelPrincipal(), login, vista, referencia);
        });
    }

    private static es.uclm.esi.iso2.Cita asignar(EntornoCu10 e, String solicitud, String hueco, String dni) {
        e.guardarSolicitud(solicitud, dni, TIPO, SolicitudPrueba.PENDIENTE_CITACION);
        e.guardarHueco(hueco, MEDICO, FECHA, EstadoHueco.DISPONIBLE, null);
        return e.administrativa.asignarCita(solicitud, hueco);
    }

    private static CitaDto crearCita(ComposicionCitasAdministrativas admin, String dni, String medico) {
        admin.pacientes().darAltaPaciente(dni, new DatosPacienteDto("Nombre", "Prueba", LocalDate.of(1990, 1, 1),
                "600000001", "cu10@example.test"));
        var solicitud = admin.solicitudes().solicitarPruebaDiagnostica(new DatosSolicitudPruebaDto(
                dni, TIPO, "Indicación sintética", "Justificación sintética", PrioridadDto.ORDINARIO));
        var hueco = admin.agendas().habilitarHuecoAgenda(medico, FECHA.toLocalDate(), FECHA.toLocalTime(),
                FECHA.plusMinutes(15).toLocalTime());
        return admin.citas().asignarCita(solicitud.idSolicitud(), hueco.idHueco());
    }

    private static void comprobarRealizacion(EntornoCu10 e, VistaRealizacionPruebas vista, String cita,
            String solicitud, String hueco, String dni, String incidencia, java.time.LocalDateTime fechaRegistro) {
        assertEquals(EstadoCita.REALIZADA, e.citas.buscarPorId(cita).getEstado());
        assertEquals(SolicitudPrueba.REALIZADA, e.solicitudes.buscarPorId(solicitud).getEstado());
        assertEquals(EstadoHueco.OCUPADO, e.agendas.buscarPorId(hueco).getEstado());
        assertEquals(cita, e.agendas.buscarPorId(hueco).getIdCitaAsociada());
        var registro = e.realizaciones.buscarPorCita(cita).orElseThrow();
        assertEquals(campos(registro.getIdPrueba(), dni, METADATOS.modalidad(), DESCRIPCION, fechaRegistro, false,
                cita, solicitud, MEDICO, TIPO, incidencia), camposRealizacion(registro));
        String aviso = edt(() -> mensaje(vista));
        assertTrue(aviso.contains(registro.getIdPrueba()));
        assertTrue(aviso.contains("10/02/2026 10:00:00"));
    }

    private static void comprobarFila(VistaRealizacionPruebas vista, CitaDto cita, String dni) {
        esperar(() -> tabla(vista).getRowCount() == 1);
        enEdt(() -> {
            assertEquals(cita.idCita(), tabla(vista).getValueAt(0, 0));
            assertEquals(dni, tabla(vista).getValueAt(0, 1));
            assertEquals(TIPO, tabla(vista).getValueAt(0, 2));
        });
    }

    private static void entrarConsultar(JPanel panel, VistaInicioSesion login, VistaRealizacionPruebas vista, String dni) {
        enEdt(() -> {
            componentes(login, JTextField.class).stream().filter(c -> !(c instanceof JPasswordField))
                    .findFirst().orElseThrow().setText(dni);
            componentes(login, JPasswordField.class).getFirst().setText("prueba");
            boton(login, "Iniciar sesión").doClick(0);
        });
        esperar(() -> boton(panel, OPCION).isVisible());
        enEdt(() -> {
            boton(panel, OPCION).doClick(0);
            componentes(vista, JTextField.class).getFirst().setText(FECHA.toLocalDate().toString());
            boton(vista, "Consultar").doClick(0);
        });
    }

    private static void registrar(VistaRealizacionPruebas vista, String id, String texto) {
        enEdt(() -> {
            JTable tabla = tabla(vista);
            var fila = java.util.stream.IntStream.range(0, tabla.getRowCount())
                    .filter(i -> id.equals(tabla.getValueAt(i, 0))).findFirst().orElseThrow();
            tabla.setRowSelectionInterval(fila, fila);
            componentes(vista, JTextArea.class).stream().filter(JTextArea::isEditable)
                    .findFirst().orElseThrow().setText(texto);
            boton(vista, REGISTRAR).doClick(0);
        });
    }

    private static void cerrar(Montaje montaje) {
        enEdt(() -> boton(montaje.vista().getParent(), "Cerrar sesión").doClick(0));
        esperar(() -> montaje.login().isVisible() && componentes(montaje.login(), JButton.class).getFirst().isEnabled());
    }

    private static JTable tabla(VistaRealizacionPruebas vista) {
        return componentes(vista, JTable.class).getFirst();
    }

    private static String mensaje(VistaRealizacionPruebas vista) {
        return componentes(vista, JTextArea.class).stream().filter(a -> !a.isEditable())
                .findFirst().orElseThrow().getText();
    }

    private static JButton boton(Component raiz, String texto) {
        return componentes(raiz, JButton.class).stream().filter(b -> texto.equals(b.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> componentes(Component raiz, Class<T> tipo) {
        var resultado = new ArrayList<T>();
        if (tipo.isInstance(raiz)) {
            resultado.add(tipo.cast(raiz));
        }
        if (raiz instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                resultado.addAll(componentes(hijo, tipo));
            }
        }
        return resultado;
    }

    private static void enEdt(Runnable tarea) {
        edt(() -> {
            tarea.run();
            return null;
        });
    }

    private static <T> T edt(Supplier<T> tarea) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        var futuro = new FutureTask<T>(tarea::get);
        SwingUtilities.invokeLater(futuro);
        return acotar(futuro);
    }

    private static void esperar(BooleanSupplier condicion) {
        assertFalse(SwingUtilities.isEventDispatchThread());
        var resultado = new CompletableFuture<Void>();
        Timer timer = edt(() -> {
            var sondeo = new Timer(15, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        resultado.complete(null);
                    }
                } catch (AssertionError | RuntimeException error) {
                    resultado.completeExceptionally(error);
                }
            });
            sondeo.start();
            return sondeo;
        });
        try {
            acotar(resultado);
        } finally {
            enEdt(timer::stop);
        }
    }

    private static <T> T acotar(Future<T> futuro) {
        try {
            return futuro.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        } catch (ExecutionException error) {
            if (error.getCause() instanceof AssertionError asercion) {
                throw asercion;
            }
            throw new AssertionError(error.getCause());
        } catch (TimeoutException error) {
            futuro.cancel(false);
            throw new AssertionError("El EDT no alcanzó el estado esperado", error);
        }
    }
}
