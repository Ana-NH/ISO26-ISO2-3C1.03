package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.contratos.*;

class ControladorGestionListasEsperaTest {

    private static final String ACTUALIZAR = "Actualizar lista";
    private static final String CONSULTAR = "Consultar huecos";
    private static final String CAMBIAR = "Cambiar prioridad";
    private static final String ASIGNAR = "Asignar hueco";
    private static final String MEDICO = "MED-01";
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private static final String LISTA_ACTUALIZADA = "Información · Lista de espera actualizada.";
    private static final String SIN_PENDIENTES = "Información · No hay solicitudes pendientes.";
    private static final String HUECOS_ACTUALIZADOS = "Información · Huecos disponibles actualizados.";
    private static final String CITA_CONFIRMADA = "Cita C01 asignada.";
    private static final String FALLO_ESCRITURA = "Error · No se pudo confirmar la operación.";
    private static final String RECHAZO_ESCRITURA = "Error · La operación fue rechazada.";
    private static final SolicitudPendienteDto S01 = solicitud("S01", PrioridadDto.ORDINARIO);
    private static final SolicitudPendienteDto S02 = solicitud("S02", PrioridadDto.PREFERENTE);
    private static final SolicitudPendienteDto S03 = solicitud("S03", PrioridadDto.ORDINARIO);
    private static final HuecoAgendaDto H01 = hueco("H01", LocalTime.NOON);
    private static final HuecoAgendaDto H02 = hueco("H02", LocalTime.of(13, 0));
    private static final CitaDto C01 = new CitaDto("C01", "D01", "S01", "H01", FECHA.atTime(12, 0), "RX",
            EstadoCitaDto.PROGRAMADA);
    private static final Llamada LISTA = new Llamada("consultarListaEspera", List.of());
    private static final Llamada AGENDA = new Llamada("consultarHuecosDisponibles", List.of(MEDICO, FECHA));
    private static final Llamada ASIGNACION = new Llamada("asignarHueco", List.of("S01", "H01"));

    private final Contrato contrato = new Contrato();
    private final List<Cierre> cierres = new ArrayList<>();
    private VistaGestionListasEspera vista;
    private ControladorGestionListasEspera control;
    private SesionUsuario sesion;
    private Contrato contratoLigado;
    private CountDownLatch sesionConsultada;

    @BeforeEach
    void montar() throws Exception {
        enEdt(() -> {
            vista = new VistaGestionListasEspera();
            sesion = new SesionUsuario(Rol.ADMINISTRATIVO);
            contratoLigado = contrato;
            control = new ControladorGestionListasEspera(vista, () -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                if (sesionConsultada != null) {
                    sesionConsultada.countDown();
                    sesionConsultada = null;
                }
                return Optional.of(sesion);
            }, usuario -> usuario == sesion ? Optional.ofNullable(contratoLigado) : Optional.empty(),
                    (usuario, completada) -> {
                        assertTrue(SwingUtilities.isEventDispatchThread());
                        cierres.add(new Cierre(usuario, completada));
                    });
        });
    }

    @Test
    @DisplayName("LE-01")
    void consultaAlActivarConUnaSolicitud() throws Exception {
        activar();
        enEdt(() -> {
            assertEquals(List.of("S01"), ids(tabla(0)));
            assertEquals(S01.prioridad(), tabla(0).getValueAt(0, 3));
            assertFalse(progreso().isVisible());
        });
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("LE-02")
    void actualizaConListaVacia() throws Exception {
        base();
        enEdt(() -> seleccionarSolicitud(PrioridadDto.URGENTE));
        contrato.pendientes = List::of;
        pulsar(ACTUALIZAR);
        esperarMensaje(SIN_PENDIENTES);
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(0)));
            assertNull(vista.idSolicitudSeleccionada());
            assertFalse(boton(vista, CAMBIAR).isEnabled());
            assertFalse(boton(vista, ASIGNAR).isEnabled());
        });
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("LE-03")
    void conservaOrdenDelContrato() throws Exception {
        base();
        var urgente = solicitud("S01", PrioridadDto.URGENTE);
        contrato.pendientes = () -> List.of(S02, urgente);
        pulsar(ACTUALIZAR);
        esperarLista();
        enEdt(() -> {
            assertEquals(List.of("S02", "S01"), ids(tabla(0)));
            assertEquals(S02.prioridad(), tabla(0).getValueAt(0, 3));
            assertEquals(urgente.prioridad(), tabla(0).getValueAt(1, 3));
            assertEquals(urgente.fechaSolicitud(), tabla(0).getValueAt(1, 5));
        });
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("LE-04")
    void informaFalloDeConsultaYPermiteReintentar() throws Exception {
        base();
        enEdt(() -> seleccionarSolicitud(PrioridadDto.URGENTE));
        contrato.pendientes = falla(new IllegalStateException("Fallo de lectura"));
        pulsar(ACTUALIZAR);
        esperarMensaje("Error · No se pudo consultar la lista de espera.");
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(0)));
            assertNull(vista.idSolicitudSeleccionada());
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertTrue(cierres.isEmpty());
        });
        contrato.comprobar(LISTA);
        contrato.pendientes = () -> List.of(S01);
        pulsar(ACTUALIZAR);
        esperarLista();
        enEdt(() -> assertEquals(List.of("S01"), ids(tabla(0))));
        contrato.comprobar(LISTA, LISTA);
    }

    @Test
    @DisplayName("LE-05")
    void terminaAccesoAnteDenegacionDeLista() throws Exception {
        base();
        contrato.pendientes = falla(new SecurityException());
        pulsar(ACTUALIZAR);
        comprobarCierre(false);
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("LE-06")
    void rechazaListaNulaDelContrato() throws Exception {
        base();
        contrato.pendientes = () -> null;
        pulsar(ACTUALIZAR);
        esperarMensaje("Error · No se pudo consultar la lista de espera.");
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(0)));
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
        });
        contrato.comprobar(LISTA);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("criteriosAgenda")
    void validaYDelegaCriterioDeAgenda(String id, String medico, String fecha, String aviso) throws Exception {
        base();
        contrato.huecos = () -> List.of(H02, H01);
        consultar(medico, fecha);
        if (aviso != null) {
            enEdt(() -> assertTrue(mensaje().startsWith("Validación · " + aviso)));
            contrato.comprobar();
            return;
        }
        esperarMensaje(HUECOS_ACTUALIZADOS);
        enEdt(() -> {
            assertEquals(List.of("H02", "H01"), ids(tabla(1)));
            assertEquals(MEDICO, tabla(1).getValueAt(0, 1));
            assertEquals(FECHA, tabla(1).getValueAt(0, 2));
        });
        contrato.comprobar(AGENDA);
    }

    static Stream<Arguments> criteriosAgenda() {
        return Stream.of(arguments("AG-01", " MED-01 ", " 2028-02-29 ", null),
                arguments("AG-02", MEDICO, "", "Introduzca una fecha válida"),
                arguments("AG-03", "", FECHA.toString(), "Introduzca el ID del médico"),
                arguments("AG-04", "   ", "29/02/2028", "Introduzca el ID del médico"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fechasInvalidas")
    void rechazaFechaEnBlancoOMalFormada(String id, String fecha) throws Exception {
        base();
        consultar(MEDICO, fecha);
        enEdt(() -> assertEquals("Validación · Introduzca una fecha válida con formato AAAA-MM-DD.", mensaje()));
        contrato.comprobar();
    }

    static Stream<Arguments> fechasInvalidas() {
        return Stream.of(arguments("AG-05", "   "), arguments("AG-06", "29/02/2028"),
                arguments("AG-07", "2027-02-29"));
    }

    @Test
    @DisplayName("AG-08")
    void informaAgendaSinHuecos() throws Exception {
        base();
        contrato.huecos = List::of;
        consultar(MEDICO, FECHA.toString());
        esperarMensaje("Información · No hay huecos disponibles.");
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(1)));
            assertFalse(boton(vista, ASIGNAR).isEnabled());
        });
        contrato.comprobar(AGENDA);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallosAgenda")
    void distingueFalloDeConsultaDeHuecos(String id, RuntimeException fallo, String aviso) throws Exception {
        baseAsignacion();
        contrato.huecos = fallo == null ? () -> null : falla(fallo);
        pulsar(CONSULTAR);
        esperarMensaje("Error · " + aviso);
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(1)));
            assertNull(vista.idHuecoSeleccionado());
            assertFalse(boton(vista, ASIGNAR).isEnabled());
            assertTrue(boton(vista, CONSULTAR).isEnabled());
        });
        contrato.comprobar(AGENDA);
    }

    static Stream<Arguments> fallosAgenda() {
        String tecnico = "No se pudieron consultar los huecos.";
        return Stream.of(arguments("AG-09", new IllegalArgumentException(), "La consulta fue rechazada."),
                arguments("AG-10", new IllegalStateException(), tecnico), arguments("AG-12", null, tecnico));
    }

    @Test
    @DisplayName("AG-11")
    void terminaAccesoAnteDenegacionDeHuecos() throws Exception {
        base();
        contrato.huecos = falla(new SecurityException());
        consultar(MEDICO, FECHA.toString());
        comprobarCierre(false);
        contrato.comprobar(AGENDA);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("prioridadesValidas")
    void cambiaPrioridadYRecargaPendientes(String id, PrioridadDto prioridad, PrioridadDto anterior) throws Exception {
        contrato.pendientes = () -> List.of(solicitud("S01", anterior));
        base();
        contrato.pendientes = () -> List.of(solicitud("S01", prioridad));
        cambiar(prioridad);
        esperarMensaje("Confirmación · Prioridad actualizada.");
        enEdt(() -> assertEquals(prioridad, tabla(0).getValueAt(0, 3)));
        contrato.comprobar(cambio(prioridad), LISTA);
    }

    static Stream<Arguments> prioridadesValidas() {
        return Stream.of(arguments("PR-01", PrioridadDto.PREFERENTE, PrioridadDto.ORDINARIO),
                arguments("PR-02", PrioridadDto.ORDINARIO, PrioridadDto.PREFERENTE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("seleccionesDePrioridadIncompletas")
    void impideCambioSinSeleccionCompleta(String id, boolean solicitud, PrioridadDto prioridad) throws Exception {
        base();
        enEdt(() -> {
            if (solicitud) {
                tabla(0).setRowSelectionInterval(0, 0);
            }
            selector().setSelectedItem(prioridad);
            invocarAccionInhabilitada(CAMBIAR);
            assertEquals("Validación · Seleccione una solicitud y una prioridad.", mensaje());
        });
        contrato.comprobar();
    }

    static Stream<Arguments> seleccionesDePrioridadIncompletas() {
        return Stream.of(arguments("PR-03", true, null), arguments("PR-04", false, PrioridadDto.URGENTE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallosDePrioridad")
    void distingueFalloDeEscrituraDePrioridad(String id, RuntimeException fallo, String aviso) throws Exception {
        base();
        contrato.prioridad = () -> { throw fallo; };
        cambiar(PrioridadDto.URGENTE);
        esperarMensaje(aviso);
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(0)));
            assertNull(vista.idSolicitudSeleccionada());
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertTrue(cierres.isEmpty());
        });
        contrato.comprobar(cambio(PrioridadDto.URGENTE));
    }

    static Stream<Arguments> fallosDePrioridad() {
        return Stream.of(arguments("PR-05", new IllegalArgumentException(), RECHAZO_ESCRITURA),
                arguments("PR-06", new IllegalStateException(), FALLO_ESCRITURA));
    }

    @Test
    @DisplayName("AS-01")
    void asignaConDtoYRecargaAmbasTablas() throws Exception {
        baseAsignacion();
        prepararRecargas(false, false);
        pulsar(ASIGNAR);
        esperarMensaje("Confirmación · " + CITA_CONFIRMADA);
        enEdt(() -> comprobarTablasTrasAsignar(false, false));
        contrato.comprobar(ASIGNACION, LISTA, AGENDA);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("seleccionesDeAsignacionIncompletas")
    void impideAsignacionSinSeleccionCompleta(String id, int tablaSinSeleccion) throws Exception {
        baseAsignacion();
        enEdt(() -> {
            tabla(tablaSinSeleccion).clearSelection();
            invocarAccionInhabilitada(ASIGNAR);
            assertEquals("Validación · Seleccione una solicitud y un hueco de la consulta actual.", mensaje());
        });
        contrato.comprobar();
    }

    static Stream<Arguments> seleccionesDeAsignacionIncompletas() {
        return Stream.of(arguments("AS-02", 0), arguments("AS-03", 1));
    }

    @Test
    @DisplayName("AS-04")
    void trataCitaNulaComoEscrituraNoConfirmada() throws Exception {
        baseAsignacion();
        contrato.asignacion = () -> null;
        pulsar(ASIGNAR);
        esperarMensaje(FALLO_ESCRITURA);
        enEdt(() -> {
            assertFalse(mensaje().contains("C01"));
            comprobarTablasTrasAsignar(true, true);
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertTrue(boton(vista, CONSULTAR).isEnabled());
        });
        contrato.comprobar(ASIGNACION);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("escrituras")
    void resuelveEscrituraSegunContexto(String id, Escritura operacion, Resultado resultado, boolean obsoleto)
            throws Exception {
        if (operacion == Escritura.PRIORIDAD) {
            contrato.pendientes = () -> List.of(S02, S01);
            base();
            enEdt(() -> {
                assertEquals(List.of("S02", "S01"), ids(tabla(0)));
                tabla(0).setRowSelectionInterval(1, 1);
                selector().setSelectedItem(PrioridadDto.URGENTE);
            });
            contrato.pendientes = () -> List.of(solicitud("S01", PrioridadDto.URGENTE), S02);
        } else {
            baseAsignacion();
            prepararRecargas(false, false);
        }
        try (var bloqueo = new Bloqueo()) {
            if (operacion == Escritura.PRIORIDAD) {
                contrato.prioridad = () -> bloqueo.responder(() -> resultado.devolver(null));
            } else {
                contrato.asignacion = () -> bloqueo.responder(() -> resultado.devolver(C01));
            }
            pulsar(operacion == Escritura.PRIORIDAD ? CAMBIAR : ASIGNAR);
            bloqueo.esperarEntrada();
            if (obsoleto) {
                comprobarConOtraSesion(bloqueo);
            } else {
                bloqueo.close();
                comprobarEscrituraVigente(resultado);
            }
        }
        Llamada escritura = operacion == Escritura.PRIORIDAD ? cambio(PrioridadDto.URGENTE) : ASIGNACION;
        List<Llamada> llamadas = new ArrayList<>(List.of(escritura));
        if (resultado == Resultado.EXITO) {
            llamadas.add(LISTA);
            if (operacion == Escritura.ASIGNACION) {
                llamadas.add(AGENDA);
            }
        }
        contrato.comprobar(llamadas.toArray(Llamada[]::new));
    }

    static Stream<Arguments> escrituras() {
        return Stream.of(arguments("PW-01", Escritura.PRIORIDAD, Resultado.EXITO, false),
                arguments("PW-02", Escritura.PRIORIDAD, Resultado.RECHAZO, true),
                arguments("PW-03", Escritura.PRIORIDAD, Resultado.DENEGADO, false),
                arguments("PW-04", Escritura.PRIORIDAD, Resultado.FALLO, true),
                arguments("PW-05", Escritura.ASIGNACION, Resultado.EXITO, true),
                arguments("PW-06", Escritura.ASIGNACION, Resultado.RECHAZO, false),
                arguments("PW-07", Escritura.ASIGNACION, Resultado.DENEGADO, true),
                arguments("PW-08", Escritura.ASIGNACION, Resultado.FALLO, false));
    }

    private void comprobarEscrituraVigente(Resultado resultado) throws Exception {
        switch (resultado) {
            case EXITO -> {
                esperarMensaje("Confirmación · Prioridad actualizada.");
                enEdt(() -> {
                    assertEquals(List.of("S01", "S02"), ids(tabla(0)));
                    assertEquals(PrioridadDto.URGENTE, tabla(0).getValueAt(0, 3));
                    assertTrue(cierres.isEmpty());
                });
            }
            case DENEGADO -> comprobarCierre(false);
            case RECHAZO, FALLO -> {
                esperarMensaje(resultado == Resultado.RECHAZO ? RECHAZO_ESCRITURA : FALLO_ESCRITURA);
                enEdt(() -> {
                    comprobarTablasTrasAsignar(true, true);
                    assertTrue(boton(vista, ACTUALIZAR).isEnabled());
                    assertTrue(boton(vista, CONSULTAR).isEnabled());
                    assertTrue(cierres.isEmpty());
                });
            }
        }
    }

    private void comprobarConOtraSesion(Bloqueo anterior) throws Exception {
        Contrato nuevo = new Contrato();
        nuevo.pendientes = () -> List.of(S03);
        cambiarSesion(nuevo);
        esperarLista();
        var señal = observarSiguienteConsultaDeSesion();
        anterior.close();
        esperar(señal, "Finalización del trabajo anterior en el EDT");
        enEdt(() -> {
            assertEquals(List.of("S03"), ids(tabla(0)));
            assertEquals(List.of(), ids(tabla(1)));
            assertEquals(LISTA_ACTUALIZADA, mensaje());
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertFalse(progreso().isVisible());
            assertTrue(cierres.isEmpty());
        });
        nuevo.comprobar(LISTA);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallosRecargaPrioridad")
    void distingueRecargaDeCambioConfirmado(String id, RuntimeException fallo) throws Exception {
        base();
        contrato.pendientes = falla(fallo);
        cambiar(PrioridadDto.URGENTE);
        if (fallo instanceof SecurityException) {
            comprobarCierre(true);
        } else {
            esperarMensaje("Error · Prioridad actualizada. No se pudo actualizar la lista de espera.");
            enEdt(() -> {
                assertEquals(List.of(), ids(tabla(0)));
                assertNull(vista.idSolicitudSeleccionada());
                assertTrue(boton(vista, ACTUALIZAR).isEnabled());
                assertTrue(cierres.isEmpty());
            });
        }
        contrato.comprobar(cambio(PrioridadDto.URGENTE), LISTA);
    }

    static Stream<Arguments> fallosRecargaPrioridad() {
        return Stream.of(arguments("RC-01", new IllegalStateException()), arguments("RC-02", new SecurityException()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallosRecargaAsignacion")
    void recargaListadosDeAsignacionPorSeparado(String id, boolean fallaLista, boolean fallaAgenda) throws Exception {
        baseAsignacion();
        prepararRecargas(fallaLista, fallaAgenda);
        pulsar(ASIGNAR);
        esperarMensaje("Error · " + CITA_CONFIRMADA);
        enEdt(() -> {
            comprobarTablasTrasAsignar(fallaLista, fallaAgenda);
            assertEquals(fallaLista, mensaje().contains("No se pudo actualizar la lista de espera."));
            assertEquals(fallaAgenda, mensaje().contains("No se pudieron actualizar los huecos."));
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertTrue(boton(vista, CONSULTAR).isEnabled());
            assertTrue(cierres.isEmpty());
        });
        contrato.comprobar(ASIGNACION, LISTA, AGENDA);
    }

    static Stream<Arguments> fallosRecargaAsignacion() {
        return Stream.of(arguments("RC-03", true, false), arguments("RC-04", false, true),
                arguments("RC-05", true, true));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("denegacionesRecarga")
    void cierraAccesoSiFallaAutorizacionDeRecarga(String id, boolean deniegaLista) throws Exception {
        baseAsignacion();
        if (deniegaLista) {
            contrato.pendientes = falla(new SecurityException());
        } else {
            contrato.huecos = falla(new SecurityException());
        }
        pulsar(ASIGNAR);
        comprobarCierre(true);
        if (deniegaLista) {
            contrato.comprobar(ASIGNACION, LISTA);
        } else {
            contrato.comprobar(ASIGNACION, LISTA, AGENDA);
        }
    }

    static Stream<Arguments> denegacionesRecarga() {
        return Stream.of(arguments("RC-06", true), arguments("RC-07", false));
    }

    @Test
    @DisplayName("AX-01")
    void conservaEdtOperativoYSinConsultasDuplicadas() throws Exception {
        base();
        var tablaActualizada = new CountDownLatch(1);
        enEdt(() -> tabla(0).getModel().addTableModelListener(evento -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            tablaActualizada.countDown();
        }));
        try (var bloqueo = new Bloqueo()) {
            contrato.pendientes = () -> bloqueo.responder(() -> List.of(S02));
            pulsar(ACTUALIZAR);
            bloqueo.esperarEntrada();
            enEdt(() -> {
                assertTrue(progreso().isVisible());
                invocarAccionInhabilitada(ACTUALIZAR);
                assertEquals(List.of("S01"), ids(tabla(0)));
            });
            contrato.comprobar(LISTA);
        }
        esperar(tablaActualizada, "Actualización de la tabla en el EDT");
        esperarLista();
        enEdt(() -> assertEquals(List.of("S02"), ids(tabla(0))));
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("AX-02")
    void bloqueaDobleAsignacionDuranteLaCarga() throws Exception {
        baseAsignacion();
        prepararRecargas(false, false);
        try (var bloqueo = new Bloqueo()) {
            contrato.asignacion = () -> bloqueo.responder(() -> C01);
            pulsar(ASIGNAR);
            bloqueo.esperarEntrada();
            enEdt(() -> {
                invocarAccionInhabilitada(ASIGNAR);
                assertFalse(boton(vista, ACTUALIZAR).isEnabled());
                assertFalse(boton(vista, CONSULTAR).isEnabled());
                assertFalse(boton(vista, CAMBIAR).isEnabled());
                assertTrue(boton(vista, "Volver al área administrativa").isEnabled());
            });
            contrato.comprobar(ASIGNACION);
        }
        esperarMensaje("Confirmación · " + CITA_CONFIRMADA);
        contrato.comprobar(ASIGNACION, LISTA, AGENDA);
    }

    @Test
    @DisplayName("AX-03")
    void descartaAgendaDeRevisionAnterior() throws Exception {
        base();
        try (var bloqueo = new Bloqueo()) {
            contrato.huecos = () -> bloqueo.responder(() -> List.of(H01));
            consultar(MEDICO, FECHA.toString());
            bloqueo.esperarEntrada();
            enEdt(() -> {
                campo(vista, "ID de médico").setText("MED-02");
                campo(vista, "ID de médico").setText(MEDICO);
            });
            contrato.comprobar(AGENDA);
        }
        esperarEnEdt(() -> boton(vista, CONSULTAR).isEnabled());
        enEdt(() -> {
            assertEquals(List.of(), ids(tabla(1)));
            assertFalse(boton(vista, ASIGNAR).isEnabled());
            assertEquals("Información · Consulte los huecos para el médico y la fecha indicados.", mensaje());
        });
        contrato.comprobar(AGENDA);
    }

    @Test
    @DisplayName("AX-04")
    void reconsultaAlVolverConLaMismaSesion() throws Exception {
        try (var anterior = new Bloqueo(); var siguiente = new Bloqueo()) {
            contrato.pendientes = () -> anterior.responder(() -> List.of(S01));
            enEdt(control::activar);
            anterior.esperarEntrada();
            enEdt(() -> {
                control.desactivar();
                control.activar();
                assertTrue(mensaje().contains("Esperando a que termine"));
                assertFalse(boton(vista, ACTUALIZAR).isEnabled());
            });
            contrato.comprobar(LISTA);
            contrato.pendientes = () -> siguiente.responder(() -> List.of(S02));
            anterior.close();
            siguiente.esperarEntrada();
            enEdt(() -> assertEquals(List.of(), ids(tabla(0))));
            siguiente.close();
            esperarLista();
            enEdt(() -> assertEquals(List.of("S02"), ids(tabla(0))));
            contrato.comprobar(LISTA, LISTA);
        }
    }

    @Test
    @DisplayName("AX-05")
    void descartaDenegacionDeSesionAnterior() throws Exception {
        try (var anterior = new Bloqueo(); var siguiente = new Bloqueo()) {
            contrato.pendientes = () -> anterior.responder(falla(new SecurityException()));
            enEdt(control::activar);
            anterior.esperarEntrada();
            Contrato nuevo = new Contrato();
            nuevo.pendientes = () -> siguiente.responder(() -> List.of(S03));
            cambiarSesion(nuevo);
            siguiente.esperarEntrada();
            var señal = observarSiguienteConsultaDeSesion();
            anterior.close();
            esperar(señal, "Descarte de la denegación anterior");
            enEdt(() -> {
                assertTrue(progreso().isVisible());
                assertFalse(boton(vista, ACTUALIZAR).isEnabled());
                assertTrue(cierres.isEmpty());
                assertEquals(List.of(), ids(tabla(0)));
            });
            siguiente.close();
            esperarLista();
            enEdt(() -> {
                assertEquals(List.of("S03"), ids(tabla(0)));
                assertTrue(cierres.isEmpty());
            });
            contrato.comprobar(LISTA);
            nuevo.comprobar(LISTA);
        }
    }

    @Test
    @DisplayName("AX-06")
    void limpiaSinConsultasInducidasPorEventos() throws Exception {
        baseAsignacion();
        enEdt(() -> selector().setSelectedItem(PrioridadDto.URGENTE));
        contrato.pendientes = () -> List.of(S02, S01);
        pulsar(ACTUALIZAR);
        esperarLista();
        enEdt(() -> {
            assertEquals(List.of("S02", "S01"), ids(tabla(0)));
            assertNull(vista.idSolicitudSeleccionada());
            assertEquals("H01", vista.idHuecoSeleccionado());
            control.desactivar();
            comprobarPanelLimpio();
        });
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("AX-07")
    void invalidaAgendaAlEditarCriterio() throws Exception {
        baseAsignacion();
        enEdt(() -> {
            assertEquals(List.of("H01"), ids(tabla(1)));
            assertEquals("H01", vista.idHuecoSeleccionado());
            assertTrue(boton(vista, ASIGNAR).isEnabled());
            campo(vista, "Fecha (AAAA-MM-DD)").setText("2028-03-01");
            assertEquals(List.of(), ids(tabla(1)));
            assertNull(vista.idHuecoSeleccionado());
            assertFalse(boton(vista, ASIGNAR).isEnabled());
            assertEquals(List.of("S01"), ids(tabla(0)));
        });
        contrato.comprobar();
    }

    @Test
    @DisplayName("AX-08")
    void iniciaListenersUnaSolaVez() throws Exception {
        base();
        enEdt(() -> {
            int inicial = boton(vista, ACTUALIZAR).getActionListeners().length;
            control.iniciar();
            control.iniciar();
            assertEquals(inicial, boton(vista, ACTUALIZAR).getActionListeners().length);
            boton(vista, ACTUALIZAR).doClick(0);
        });
        esperarLista();
        contrato.comprobar(LISTA);
    }

    @Test
    @DisplayName("AX-09")
    void conservaConfirmacionAlInvalidarAgenda() throws Exception {
        baseAsignacion();
        prepararRecargas(false, false);
        try (var bloqueo = new Bloqueo()) {
            contrato.asignacion = () -> bloqueo.responder(() -> C01);
            pulsar(ASIGNAR);
            bloqueo.esperarEntrada();
            enEdt(() -> campo(vista, "ID de médico").setText("MED-02"));
        }
        esperarMensaje("Confirmación · " + CITA_CONFIRMADA);
        enEdt(() -> {
            assertEquals(List.of("S02"), ids(tabla(0)));
            assertEquals(List.of(), ids(tabla(1)));
            assertEquals("MED-02", vista.leerIdMedico());
        });
        contrato.comprobar(ASIGNACION, LISTA, AGENDA);
    }

    @Test
    @DisplayName("AC-10")
    void rechazaActivacionSinContratoVinculado() throws Exception {
        enEdt(() -> {
            contratoLigado = null;
            control.activar();
            assertTrue(mensaje().startsWith("Error · Se requiere una sesión administrativa"));
            for (String accion : List.of(ACTUALIZAR, CONSULTAR, CAMBIAR, ASIGNAR)) {
                assertFalse(boton(vista, accion).isEnabled());
            }
            assertTrue(cierres.isEmpty());
        });
        contrato.comprobar();
    }

    private void activar() throws Exception {
        enEdt(control::activar);
        esperarLista();
    }

    private void base() throws Exception {
        activar();
        contrato.comprobar(LISTA);
        contrato.llamadas.clear();
    }

    private void baseAsignacion() throws Exception {
        base();
        consultar(MEDICO, FECHA.toString());
        esperarMensaje(HUECOS_ACTUALIZADOS);
        contrato.comprobar(AGENDA);
        contrato.llamadas.clear();
        enEdt(() -> {
            tabla(0).setRowSelectionInterval(0, 0);
            tabla(1).setRowSelectionInterval(0, 0);
            assertTrue(boton(vista, ASIGNAR).isEnabled());
        });
    }

    private void prepararRecargas(boolean fallaLista, boolean fallaAgenda) {
        contrato.pendientes = fallaLista ? falla(new IllegalStateException()) : () -> List.of(S02);
        contrato.huecos = fallaAgenda ? falla(new IllegalStateException()) : () -> List.of(H02);
    }

    private void comprobarTablasTrasAsignar(boolean listaInvalida, boolean agendaInvalida) {
        assertEquals(listaInvalida ? List.of() : List.of("S02"), ids(tabla(0)));
        assertEquals(agendaInvalida ? List.of() : List.of("H02"), ids(tabla(1)));
        assertNull(vista.idSolicitudSeleccionada());
        assertNull(vista.idHuecoSeleccionado());
        assertFalse(boton(vista, ASIGNAR).isEnabled());
    }

    private void cambiarSesion(Contrato nuevo) throws Exception {
        enEdt(() -> {
            var anterior = sesion;
            control.desactivar();
            sesion = new SesionUsuario(Rol.ADMINISTRATIVO);
            assertEquals(anterior, sesion);
            assertNotSame(anterior, sesion);
            contratoLigado = nuevo;
            control.activar();
        });
    }

    private CountDownLatch observarSiguienteConsultaDeSesion() throws Exception {
        var señal = new CountDownLatch(1);
        enEdt(() -> { sesionConsultada = señal; });
        return señal;
    }

    private void comprobarCierre(boolean completada) throws Exception {
        esperarEnEdt(() -> !cierres.isEmpty());
        enEdt(() -> {
            assertEquals(1, cierres.size());
            assertSame(sesion, cierres.getFirst().sesion());
            assertEquals(completada, cierres.getFirst().completada());
            comprobarPanelLimpio();
        });
    }

    private void comprobarPanelLimpio() {
        assertEquals(List.of(), ids(tabla(0)));
        assertEquals(List.of(), ids(tabla(1)));
        assertEquals("", vista.leerIdMedico());
        assertEquals("", vista.leerFecha());
        assertEquals("", mensaje());
        assertNull(vista.leerPrioridad());
        assertNull(vista.idSolicitudSeleccionada());
        assertNull(vista.idHuecoSeleccionado());
        assertFalse(progreso().isVisible());
        assertFalse(boton(vista, ACTUALIZAR).isEnabled());
    }

    private void seleccionarSolicitud(PrioridadDto prioridad) {
        tabla(0).setRowSelectionInterval(0, 0);
        selector().setSelectedItem(prioridad);
    }

    private void cambiar(PrioridadDto prioridad) throws Exception {
        enEdt(() -> {
            seleccionarSolicitud(prioridad);
            pulsarEnEdt(CAMBIAR);
        });
    }

    private void consultar(String medico, String fecha) throws Exception {
        enEdt(() -> {
            campo(vista, "ID de médico").setText(medico);
            campo(vista, "Fecha (AAAA-MM-DD)").setText(fecha);
            pulsarEnEdt(CONSULTAR);
        });
    }

    private void pulsar(String texto) throws Exception {
        enEdt(() -> pulsarEnEdt(texto));
    }

    private void pulsarEnEdt(String texto) {
        JButton boton = boton(vista, texto);
        assertTrue(boton.isEnabled(), texto);
        boton.doClick(0);
    }

    private void invocarAccionInhabilitada(String texto) {
        JButton boton = boton(vista, texto);
        assertFalse(boton.isEnabled(), texto);
        var listeners = boton.getActionListeners();
        assertEquals(1, listeners.length);
        listeners[0].actionPerformed(new ActionEvent(boton, ActionEvent.ACTION_PERFORMED, texto));
    }

    private void esperarLista() throws Exception {
        esperarMensaje(LISTA_ACTUALIZADA);
    }

    private void esperarMensaje(String prefijo) throws Exception {
        esperarEnEdt(() -> mensaje().startsWith(prefijo));
    }

    private String mensaje() {
        return mensajes(vista).getText();
    }

    private JTable tabla(int numero) {
        return componentes(vista).filter(JTable.class::isInstance).map(JTable.class::cast)
                .skip(numero).findFirst().orElseThrow();
    }

    private JComboBox<?> selector() {
        return componentes(vista).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                .findFirst().orElseThrow();
    }

    private JProgressBar progreso() {
        return componentes(vista).filter(JProgressBar.class::isInstance).map(JProgressBar.class::cast)
                .findFirst().orElseThrow();
    }

    private static List<String> ids(JTable tabla) {
        List<String> ids = new ArrayList<>();
        for (int fila = 0; fila < tabla.getRowCount(); fila++) {
            ids.add((String) tabla.getValueAt(fila, 0));
        }
        return ids;
    }

    private static void esperar(CountDownLatch señal, String descripcion) throws InterruptedException {
        assertTrue(señal.await(5, TimeUnit.SECONDS), descripcion);
    }

    private static <T> Supplier<T> falla(RuntimeException fallo) {
        return () -> { throw fallo; };
    }

    private static SolicitudPendienteDto solicitud(String id, PrioridadDto prioridad) {
        return new SolicitudPendienteDto(id, "D01", MEDICO, "RX", prioridad, FECHA.atStartOfDay());
    }

    private static HuecoAgendaDto hueco(String id, LocalTime inicio) {
        return new HuecoAgendaDto(id, MEDICO, FECHA, inicio, inicio.plusMinutes(30), EstadoHuecoDto.DISPONIBLE);
    }

    private static Llamada cambio(PrioridadDto prioridad) {
        return new Llamada("cambiarPrioridad", List.of("S01", prioridad));
    }

    private record Cierre(SesionUsuario sesion, boolean completada) { }

    private record Llamada(String operacion, List<?> argumentos) { }

    private enum Escritura { PRIORIDAD, ASIGNACION }

    private enum Resultado {
        EXITO, RECHAZO, DENEGADO, FALLO;

        <T> T devolver(T exito) {
            return switch (this) {
                case EXITO -> exito;
                case RECHAZO -> throw new IllegalArgumentException("Rechazada");
                case DENEGADO -> throw new SecurityException("Denegada");
                case FALLO -> throw new IllegalStateException("Error técnico");
            };
        }
    }

    private static final class Contrato implements GestionListasEspera {
        private final ConcurrentLinkedQueue<Llamada> llamadas = new ConcurrentLinkedQueue<>();
        private volatile Supplier<List<SolicitudPendienteDto>> pendientes = () -> List.of(S01);
        private volatile Supplier<List<HuecoAgendaDto>> huecos = () -> List.of(H01);
        private volatile Runnable prioridad = () -> { };
        private volatile Supplier<CitaDto> asignacion = () -> C01;

        @Override
        public List<SolicitudPendienteDto> consultarListaEspera() {
            registrar(LISTA);
            return pendientes.get();
        }

        @Override
        public void cambiarPrioridad(String id, PrioridadDto valor) {
            registrar(new Llamada("cambiarPrioridad", List.of(id, valor)));
            prioridad.run();
        }

        @Override
        public List<HuecoAgendaDto> consultarHuecosDisponibles(String id, LocalDate fecha) {
            registrar(new Llamada("consultarHuecosDisponibles", List.of(id, fecha)));
            return huecos.get();
        }

        @Override
        public CitaDto asignarHueco(String id, String hueco) {
            registrar(new Llamada("asignarHueco", List.of(id, hueco)));
            return asignacion.get();
        }

        private void registrar(Llamada llamada) {
            assertFalse(SwingUtilities.isEventDispatchThread(), llamada.operacion());
            llamadas.add(llamada);
        }

        void comprobar(Llamada... esperadas) {
            assertEquals(List.of(esperadas), List.copyOf(llamadas));
        }
    }

    private static final class Bloqueo implements AutoCloseable {
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch salida = new CountDownLatch(1);

        <T> T responder(Supplier<T> resultado) {
            entrada.countDown();
            try {
                esperar(salida, "Liberación del contrato");
                return resultado.get();
            } catch (InterruptedException fallo) {
                Thread.currentThread().interrupt();
                throw new AssertionError(fallo);
            }
        }

        void esperarEntrada() throws InterruptedException {
            esperar(entrada, "Entrada al contrato");
        }

        @Override
        public void close() {
            salida.countDown();
        }
    }
}
