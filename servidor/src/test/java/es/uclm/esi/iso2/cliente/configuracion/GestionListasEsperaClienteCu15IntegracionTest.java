package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Mismo paquete que CU01 para acceder a crearNavegador sin abrir un JFrame. */
class GestionListasEsperaClienteCu15IntegracionTest {

    private static final String ADMINISTRATIVO = "11223344C";
    private static final String CLAVE_SSO = "clave-prueba-cu15";
    private static final String PACIENTE = "12345678A";
    private static final String MEDICO = "MED-01";
    private static final String PRUEBA = "RX";
    private static final LocalDate FECHA_AGENDA = LocalDate.of(2028, 2, 29);
    private static final LocalTime INICIO_HUECO = LocalTime.of(9, 0);
    private static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    private static final int ESPERA_SEGUNDOS = 5;
    private static final String LISTAS = "Listas de espera";
    private static final String ACTUALIZAR = "Actualizar lista";
    private static final String CONSULTAR = "Consultar huecos";
    private static final String ASIGNAR = "Asignar hueco";
    private static final String VOLVER = "Volver al área administrativa";
    private static final String ENTRAR = "Iniciar sesión";
    private static final String SALIR = "Cerrar sesión";
    private static final String AVISO_SESION = "La sesión ha finalizado. Vuelva a iniciar sesión.";

    private final AtomicLong tiempoMonotonico = new AtomicLong();
    private final AtomicReference<AccesoCu15> accesoEmitido = new AtomicReference<>();
    private ComposicionCitasAdministrativas.ConCitasPaciente servidor;
    private JPanel raiz;
    private VistaInicioSesion inicio;
    private VistaGestionListasEspera listas;
    private String solicitudOrdinaria;
    private String solicitudPreferente;
    private String idHueco;

    @BeforeEach
    void montar() throws Exception {
        var autenticacion = new AutenticacionSSOService((dni, clave) -> {
            assertFalse(SwingUtilities.isEventDispatchThread(), "El proveedor SSO se llama fuera del EDT");
            return ADMINISTRATIVO.equals(dni) && CLAVE_SSO.equals(clave) ? Rol.ADMINISTRATIVO : null;
        });
        var sesiones = new ServicioSesiones(autenticacion,
                Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC),
                tiempoMonotonico::get, new SecureRandom(), INACTIVIDAD, Duration.ofHours(8));
        servidor = ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(
                () -> Optional.of(MEDICO), PRUEBA::equals, sesiones);
        var administrativa = servidor.administrativa();
        administrativa.pacientes().darAltaPaciente(PACIENTE,
                new DatosPacienteDto("Ana", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "ana@example.test"));
        solicitudOrdinaria = registrarSolicitud(PrioridadDto.ORDINARIO);
        solicitudPreferente = registrarSolicitud(PrioridadDto.PREFERENTE);
        idHueco = administrativa.agendas().habilitarHuecoAgenda(
                MEDICO, FECHA_AGENDA, INICIO_HUECO, INICIO_HUECO.plusMinutes(30)).idHueco();

        var aplicacion = AplicacionCliente.conCitasPaciente(servidor.sesiones(), servidor::citasPaciente,
                administrativa.citas(), administrativa.solicitudes(), administrativa.pacientes(),
                administrativa.agendas(), null, null, referencia -> {
                    GestionListasEspera contrato = servidor.listasEspera(referencia);
                    accesoEmitido.set(new AccesoCu15(referencia, contrato));
                    return contrato;
                });
        enEdt(() -> {
            raiz = aplicacion.crearNavegador().getPanelPrincipal();
            inicio = componentes(raiz, VistaInicioSesion.class).findFirst().orElseThrow();
            listas = componentes(raiz, VistaGestionListasEspera.class).findFirst().orElseThrow();
        });
    }

    @Test
    @DisplayName("IT-01 · Ejecuta las cuatro operaciones con servicios reales")
    void ejecutaLasCuatroOperacionesConServiciosReales() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        enEdt(() -> {
            assertEquals(PrioridadDto.ORDINARIO, solicitudes().getValueAt(1, 3));
            seleccionar(solicitudes(), solicitudOrdinaria);
            selectorPrioridad().setSelectedItem(PrioridadDto.URGENTE);
            pulsarEnEdt("Cambiar prioridad");
        });
        esperarEnEdt("la prioridad actualizada y el nuevo orden", () ->
                ids(solicitudes()).equals(List.of(solicitudOrdinaria, solicitudPreferente))
                        && mensajeListas().equals("Confirmación · Prioridad actualizada."));
        enEdt(() -> assertEquals(PrioridadDto.URGENTE, solicitudes().getValueAt(0, 3)));
        assertEquals(PrioridadDto.URGENTE, acceso().contrato().consultarListaEspera().getFirst().prioridad());

        consultarHuecoDisponible();
        CitaDto cita = asignarSolicitudOrdinaria();
        assertAll(
                () -> assertEquals(EstadoCitaDto.PROGRAMADA, cita.estado()),
                () -> assertEquals(PACIENTE, cita.dniPaciente()),
                () -> assertEquals(solicitudOrdinaria, cita.idSolicitud()),
                () -> assertEquals(idHueco, cita.idHueco()),
                () -> assertEquals(FECHA_AGENDA.atTime(INICIO_HUECO), cita.fecha()),
                () -> assertEquals(PRUEBA, cita.tipoPrueba()),
                () -> assertEquals(List.of(solicitudPreferente), idsPendientesServidor()),
                () -> assertEquals(EstadoHuecoDto.OCUPADO, estadoHuecoServidor()));
    }

    @Test
    @DisplayName("IT-02 · Vuelve a CU00 tras la revocación")
    void vuelveACu00TrasRevocacion() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        AccesoCu15 acceso = acceso();
        assertEquals(List.of(solicitudPreferente, solicitudOrdinaria), idsPendientesServidor());

        servidor.sesiones().cerrarSesion(acceso.referencia());
        pulsar(ACTUALIZAR);

        comprobarRegresoAlInicio(AVISO_SESION);
        assertThrows(SecurityException.class, acceso.contrato()::consultarListaEspera);
    }

    @Test
    @DisplayName("IT-03 · Vuelve a CU00 tras expirar la sesión")
    void vuelveACu00TrasExpiracion() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        AccesoCu15 acceso = acceso();
        assertEquals(idHueco, acceso.contrato().consultarHuecosDisponibles(MEDICO, FECHA_AGENDA).getFirst().idHueco());

        tiempoMonotonico.addAndGet(INACTIVIDAD.toNanos() + 1);
        pulsar(CONSULTAR);

        comprobarRegresoAlInicio(AVISO_SESION);
        assertThrows(SecurityException.class, () -> acceso.contrato().consultarHuecosDisponibles(MEDICO, FECHA_AGENDA));
    }

    @Test
    @DisplayName("IT-04 · Recupera solicitud y hueco al cancelar en CU13")
    void recuperaSolicitudYHuecoTrasCancelarEnCu13() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        CitaDto cita = asignarSolicitudOrdinaria();

        pulsar(VOLVER);
        enEdt(() -> {
            assertTrue(botonVisible(LISTAS).isPresent());
            assertTrue(botonVisible("Gestionar citas").isPresent());
            comprobarPanelLimpio();
        });
        CitaDto cancelada = servidor.administrativa().citas().cancelarCita(cita.idCita());
        assertEquals(EstadoCitaDto.CANCELADA, cancelada.estado());
        assertEquals(cita.idCita(), cancelada.idCita());
        assertEquals(EstadoHuecoDto.DISPONIBLE, estadoHuecoServidor());

        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        enEdt(() -> {
            assertTrue(ids(solicitudes()).contains(solicitudOrdinaria));
            assertEquals(List.of(idHueco), ids(huecos()));
        });
        assertEquals(cancelada, servidor.administrativa().citas().consultarCitasPorPaciente(PACIENTE).getFirst());
    }

    @Test
    @DisplayName("IT-05 · Rechaza un hueco ocupado después de consultarlo")
    void rechazaHuecoOcupadoDespuesDeLaConsulta() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        CitaDto previa = servidor.administrativa().citas().asignarCita(solicitudPreferente, idHueco);
        assertEquals(EstadoHuecoDto.OCUPADO, estadoHuecoServidor());

        enEdt(() -> {
            assertEquals(List.of(idHueco), ids(huecos()));
            seleccionar(solicitudes(), solicitudOrdinaria);
            seleccionar(huecos(), idHueco);
            pulsarEnEdt(ASIGNAR);
        });
        esperarEnEdt("el rechazo funcional de la asignación", () ->
                mensajeListas().equals("Error · La operación fue rechazada. Actualice los listados y revise la selección."));
        enEdt(() -> {
            assertNull(listas.idSolicitudSeleccionada());
            assertNull(listas.idHuecoSeleccionado());
            assertFalse(botonVisible(ASIGNAR).orElseThrow().isEnabled());
            assertTrue(botonVisible(ACTUALIZAR).orElseThrow().isEnabled());
        });
        assertEquals(List.of(solicitudOrdinaria), idsPendientesServidor());
        assertEquals(List.of(previa), servidor.administrativa().citas().consultarCitasPorPaciente(PACIENTE));
        assertEquals(EstadoHuecoDto.OCUPADO, estadoHuecoServidor());
        pulsar(ACTUALIZAR);
        esperarEnEdt("la solicitud que continúa pendiente", () -> ids(solicitudes()).equals(List.of(solicitudOrdinaria)));
    }

    @Test
    @DisplayName("IT-06 · Limpia el panel y revoca al cerrar sesión")
    void limpiaAlVolverYRevocaAlCerrarSesion() throws Exception {
        iniciarSesion();
        abrirListas(List.of(solicitudPreferente, solicitudOrdinaria));
        consultarHuecoDisponible();
        AccesoCu15 acceso = acceso();
        enEdt(() -> {
            seleccionar(solicitudes(), solicitudOrdinaria);
            seleccionar(huecos(), idHueco);
            selectorPrioridad().setSelectedItem(PrioridadDto.URGENTE);
            assertEquals(MEDICO, listas.leerIdMedico());
            assertEquals(FECHA_AGENDA.toString(), listas.leerFecha());
            assertEquals(solicitudOrdinaria, listas.idSolicitudSeleccionada());
            assertEquals(idHueco, listas.idHuecoSeleccionado());
            assertEquals(PrioridadDto.URGENTE, listas.leerPrioridad());
            assertFalse(mensajeListas().isBlank());
            pulsarEnEdt(VOLVER);
            assertTrue(botonVisible(LISTAS).isPresent());
            comprobarPanelLimpio();
        });
        assertEquals(List.of(solicitudPreferente, solicitudOrdinaria), idsPendientesServidor());

        pulsar(SALIR);

        comprobarRegresoAlInicio("");
        assertThrows(SecurityException.class, acceso.contrato()::consultarListaEspera);
    }

    private String registrarSolicitud(PrioridadDto prioridad) {
        return servidor.administrativa().solicitudes().solicitarPruebaDiagnostica(
                new DatosSolicitudPruebaDto(PACIENTE, PRUEBA, "Indicación", "Justificación", prioridad)).idSolicitud();
    }

    private void iniciarSesion() throws Exception {
        enEdt(() -> {
            assertTrue(inicio.isVisible());
            componentes(inicio, JTextField.class).filter(campo -> !(campo instanceof JPasswordField))
                    .findFirst().orElseThrow().setText(ADMINISTRATIVO);
            componentes(inicio, JPasswordField.class).findFirst().orElseThrow().setText(CLAVE_SSO);
            pulsarEnEdt(ENTRAR);
        });
        esperarEnEdt("el área administrativa con acceso vinculado", () -> botonVisible(LISTAS).isPresent());
        acceso();
    }

    private void abrirListas(List<String> ordenEsperado) throws Exception {
        pulsar(LISTAS);
        esperarEnEdt("la carga inicial de pendientes", () -> listas.isVisible()
                && ids(solicitudes()).equals(ordenEsperado)
                && botonVisible(ACTUALIZAR).filter(JButton::isEnabled).isPresent());
    }

    private void consultarHuecoDisponible() throws Exception {
        enEdt(() -> {
            List<JTextField> campos = componentes(listas, JTextField.class).toList();
            assertEquals(2, campos.size());
            campos.get(0).setText(MEDICO);
            campos.get(1).setText(FECHA_AGENDA.toString());
            pulsarEnEdt(CONSULTAR);
        });
        esperarEnEdt("el hueco devuelto por la agenda real", () -> ids(huecos()).equals(List.of(idHueco))
                && mensajeListas().equals("Información · Huecos disponibles actualizados."));
        enEdt(() -> assertAll(
                () -> assertEquals(MEDICO, huecos().getValueAt(0, 1)),
                () -> assertEquals(FECHA_AGENDA, huecos().getValueAt(0, 2)),
                () -> assertEquals(INICIO_HUECO, huecos().getValueAt(0, 3))));
    }

    private CitaDto asignarSolicitudOrdinaria() throws Exception {
        enEdt(() -> {
            seleccionar(solicitudes(), solicitudOrdinaria);
            seleccionar(huecos(), idHueco);
            pulsarEnEdt(ASIGNAR);
        });
        esperarEnEdt("la confirmación y ambas recargas", () -> mensajeListas().startsWith("Confirmación · Cita ")
                && ids(solicitudes()).equals(List.of(solicitudPreferente)) && ids(huecos()).isEmpty());
        List<CitaDto> citas = servidor.administrativa().citas().consultarCitasPorPaciente(PACIENTE);
        assertEquals(1, citas.size());
        CitaDto cita = citas.getFirst();
        enEdt(() -> assertEquals("Confirmación · Cita " + cita.idCita() + " asignada.", mensajeListas()));
        return cita;
    }

    private void comprobarRegresoAlInicio(String aviso) throws Exception {
        esperarEnEdt("el inicio de CU00 disponible tras revocar la sesión", () ->
                inicio.isVisible() && botonVisible(ENTRAR).filter(JButton::isEnabled).isPresent());
        enEdt(() -> {
            assertEquals(aviso, texto(inicio));
            assertTrue(botonVisible(LISTAS).isEmpty());
            comprobarPanelLimpio();
        });
    }

    private void comprobarPanelLimpio() {
        assertAll(
                () -> assertFalse(listas.isVisible()),
                () -> assertEquals(List.of(), ids(solicitudes())),
                () -> assertEquals(List.of(), ids(huecos())),
                () -> assertEquals("", listas.leerIdMedico()),
                () -> assertEquals("", listas.leerFecha()),
                () -> assertNull(listas.leerPrioridad()),
                () -> assertNull(listas.idSolicitudSeleccionada()),
                () -> assertNull(listas.idHuecoSeleccionado()),
                () -> assertEquals("", mensajeListas()),
                () -> assertFalse(componentes(listas, JProgressBar.class).findFirst().orElseThrow().isVisible()));
    }

    private AccesoCu15 acceso() {
        AccesoCu15 acceso = accesoEmitido.get();
        assertNotNull(acceso, "CU00 debe haber vinculado la sesión administrativa a CU15");
        return acceso;
    }

    private List<String> idsPendientesServidor() {
        return acceso().contrato().consultarListaEspera().stream().map(SolicitudPendienteDto::idSolicitud).toList();
    }

    private EstadoHuecoDto estadoHuecoServidor() {
        return servidor.administrativa().agendas().consultarAgendaDiaria(MEDICO, FECHA_AGENDA).stream()
                .filter(hueco -> idHueco.equals(hueco.idHueco())).findFirst().orElseThrow().estado();
    }

    private JTable solicitudes() {
        return tabla("Solicitudes pendientes");
    }

    private JTable huecos() {
        return tabla("Huecos disponibles");
    }

    private JTable tabla(String nombre) {
        return componentes(listas, JTable.class)
                .filter(tabla -> nombre.equals(tabla.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow();
    }

    private JComboBox<?> selectorPrioridad() {
        return componentes(listas, JComboBox.class).findFirst().orElseThrow();
    }

    private String mensajeListas() {
        return texto(listas);
    }

    private static String texto(Container panel) {
        return componentes(panel, JTextArea.class).findFirst().orElseThrow().getText();
    }

    private void pulsar(String texto) throws Exception {
        enEdt(() -> pulsarEnEdt(texto));
    }

    private void pulsarEnEdt(String texto) {
        JButton boton = botonVisible(texto).orElseThrow(() -> new AssertionError("Botón visible: " + texto));
        assertTrue(boton.isEnabled(), texto);
        boton.doClick(0);
    }

    private Optional<JButton> botonVisible(String texto) {
        return componentes(raiz, JButton.class).filter(boton -> texto.equals(boton.getText()))
                .filter(this::visibleEnTarjeta).findFirst();
    }

    private boolean visibleEnTarjeta(Component componente) {
        for (Component actual = componente; actual != null && actual.isVisible(); actual = actual.getParent()) {
            if (actual == raiz) {
                return true;
            }
        }
        return false;
    }

    private static <T extends Component> Stream<T> componentes(Container panel, Class<T> tipo) {
        return Arrays.stream(panel.getComponents()).flatMap(componente -> componente instanceof Container hijo
                        ? Stream.concat(Stream.of(componente), componentes(hijo, tipo)) : Stream.of(componente))
                .filter(tipo::isInstance).map(tipo::cast);
    }

    private static List<String> ids(JTable tabla) {
        var ids = new ArrayList<String>();
        for (int fila = 0; fila < tabla.getRowCount(); fila++) {
            ids.add((String) tabla.getValueAt(fila, 0));
        }
        return ids;
    }

    private static void seleccionar(JTable tabla, String id) {
        int fila = ids(tabla).indexOf(id);
        assertTrue(fila >= 0, "Fila de " + id);
        tabla.setRowSelectionInterval(fila, fila);
    }

    private static void enEdt(Runnable accion) throws Exception {
        ejecutarEnEdt(() -> {
            accion.run();
            return null;
        });
    }

    private static <T> T ejecutarEnEdt(Callable<T> accion) throws Exception {
        var tarea = new FutureTask<>(accion);
        SwingUtilities.invokeLater(tarea);
        try {
            return tarea.get(ESPERA_SEGUNDOS, TimeUnit.SECONDS);
        } catch (ExecutionException fallo) {
            if (fallo.getCause() instanceof AssertionError asercion) {
                throw asercion;
            }
            throw fallo;
        } finally {
            tarea.cancel(false);
        }
    }

    private static void esperarEnEdt(String esperado, BooleanSupplier condicion) throws Exception {
        var terminada = new CompletableFuture<Void>();
        Timer reloj = ejecutarEnEdt(() -> {
            var temporizador = new Timer(10, evento -> {
                try {
                    if (condicion.getAsBoolean()) {
                        terminada.complete(null);
                    }
                } catch (RuntimeException | AssertionError fallo) {
                    terminada.completeExceptionally(fallo);
                }
            });
            temporizador.start();
            return temporizador;
        });
        try {
            terminada.get(ESPERA_SEGUNDOS, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException fallo) {
            throw new AssertionError("No se observó " + esperado, fallo);
        } finally {
            enEdt(reloj::stop);
        }
    }

    private record AccesoCu15(String referencia, GestionListasEspera contrato) { }
}
