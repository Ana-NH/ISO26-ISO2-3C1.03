
package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Pruebas unitarias del controlador del CU08.
 *
 * Se utilizan el controlador, el modelo y la vista reales.
 * Se simulan las respuestas del contrato y se controla
 * el lanzamiento de los trabajadores asíncronos.
 *
 * Casos C01-C68 documentados en:
 * docs/pruebas/CU08-casos-prueba-cliente.md.
 */
class ControladorConsultaSolicitudesAgendasTest {

    private static final LocalDate FECHA_1 =
            LocalDate.of(2026, 12, 6);

    private static final LocalDate FECHA_2 =
            LocalDate.of(2026, 12, 7);

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-06T10:00:00Z"),
            ZoneId.of("Europe/Madrid"));

    private static final String ERROR_FECHA =
            "Introduzca una fecha válida con formato AAAA-MM-DD.";

    private static final String ERROR_SOLICITUDES =
            "No se han podido consultar las solicitudes. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private static final String ERROR_AGENDA =
            "No se ha podido consultar la agenda. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private static final SolicitudPruebaDto SOLICITUD_1 =
            new SolicitudPruebaDto("SOL001", "PENDIENTE");

    private static final SolicitudPruebaDto SOLICITUD_2 =
            new SolicitudPruebaDto("SOL002", "CITADA");

    private static final HuecoAgendaDto HUECO_1 =
            new HuecoAgendaDto(
                    "H001", "AGE001", FECHA_1,
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private static final HuecoAgendaDto HUECO_2 =
            new HuecoAgendaDto(
                    "H002", "AGE001", FECHA_1,
                    LocalTime.of(10, 0),
                    LocalTime.of(10, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private static final HuecoAgendaDto HUECO_3 =
            new HuecoAgendaDto(
                    "H003", "AGE001", FECHA_2,
                    LocalTime.of(11, 0),
                    LocalTime.of(11, 30),
                    EstadoHuecoDto.DISPONIBLE);

    private VistaConsultaSolicitudesAgendas vista;

    private ControladorConsultaSolicitudesAgendas controlador;

    private SesionUsuario sesion;

    private ConsultaSolicitudesAgendas contrato;

    private ContratoPrueba servicio;

    private List<SwingWorker<?, ?>> trabajadores;

    private boolean falloLanzamiento;

    @BeforeEach
    void preparar() throws Exception {

        edt(() -> {
            vista = new VistaConsultaSolicitudesAgendas();

            sesion = new SesionUsuario(Rol.MEDICO);

            servicio = new ContratoPrueba();

            contrato = servicio;

            trabajadores = new ArrayList<>();

            falloLanzamiento = false;

            controlador = new ControladorConsultaSolicitudesAgendas(
                    vista,
                    () -> Optional.ofNullable(sesion),
                    usuario -> Optional.ofNullable(contrato),
                    RELOJ,
                    worker -> {
                        if (falloLanzamiento) {
                            throw new IllegalStateException(
                                    "Fallo de lanzamiento simulado");
                        }

                        trabajadores.add(worker);
                    });
        });
    }

    // ---------------------------------------------------------
    // 10.1. Inicialización y acceso
    // ---------------------------------------------------------

    @Test
    @DisplayName("C01 - Activar CU08 como médico autorizado")
    void activarMedico() throws Exception {

        edt(() -> {
            controlador.activar();
            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C02 - Impedir acceso al paciente")
    void impedirPaciente() throws Exception {

        comprobarRolNoAutorizado(Rol.PACIENTE);
    }

    @Test
    @DisplayName("C03 - Impedir acceso al administrativo")
    void impedirAdministrativo() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRATIVO);
    }

    @Test
    @DisplayName("C04 - Impedir acceso al administrador")
    void impedirAdministrador() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRADOR);
    }

    @Test
    @DisplayName("C05 - Impedir acceso sin sesión")
    void impedirSinSesion() throws Exception {

        edt(() -> {
            sesion = null;

            controlador.activar();

            comprobarControles(false);
            comprobarTablasVacias();
        });
    }

    @Test
    @DisplayName("C06 - Impedir acceso sin contrato asociado")
    void impedirSinContrato() throws Exception {

        edt(() -> {
            contrato = null;

            controlador.activar();

            comprobarControles(false);
            comprobarTablasVacias();
        });
    }

    @Test
    @DisplayName("C07 - Inicializar dos veces no duplica eventos")
    void inicializacionRepetida() throws Exception {

        edt(() -> {
            controlador.iniciar();
            controlador.iniciar();
            controlador.activar();

            assertEquals(
                    1,
                    botonSolicitudes().getActionListeners().length);

            assertEquals(
                    1,
                    botonAgenda().getActionListeners().length);

            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C08 - Activar sin inicialización previa")
    void activarSinInicializar() throws Exception {

        activar();

        consultarSolicitudes();

        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C09 - Mostrar la fecha del reloj inyectado")
    void fechaInicial() throws Exception {

        edt(() -> {
            controlador.activar();

            assertEquals(
                    FECHA_1.toString(), vista.leerFecha());
        });
    }

    @Test
    @DisplayName("C10 - Desactivar elimina todos los resultados")
    void desactivarPantalla() throws Exception {

        activar();
        consultarSolicitudes();
        consultarAgenda();

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());
            assertEquals(2, tablaAgenda().getRowCount());

            controlador.desactivar();

            comprobarTablasVacias();
            comprobarControles(false);

            assertEquals("", vista.leerFecha());
        });
    }

    @Test
    @DisplayName("C11 - Activar no consulta automáticamente")
    void activarSinConsultar() throws Exception {

        edt(() -> {
            controlador.activar();

            assertTrue(trabajadores.isEmpty());
            assertEquals(0, servicio.llamadasSolicitudes);
            assertEquals(0, servicio.llamadasAgenda);
        });
    }

    // ---------------------------------------------------------
    // 10.2. Consulta de solicitudes
    // ---------------------------------------------------------

    @Test
    @DisplayName("C12 - Consultar varias solicitudes")
    void consultarVariasSolicitudes() throws Exception {

        activar();
        consultarSolicitudes();

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL001",
                    tablaSolicitudes().getValueAt(0, 0));

            assertEquals(
                    "PENDIENTE",
                    tablaSolicitudes().getValueAt(0, 1));

            assertEquals(
                    "SOL002",
                    tablaSolicitudes().getValueAt(1, 0));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C13 - Consultar una solicitud")
    void consultarUnaSolicitud() throws Exception {

        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1);

        activar();
        consultarSolicitudes();

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL001",
                    tablaSolicitudes().getValueAt(0, 0));
        });
    }

    @Test
    @DisplayName("C14 - Consultar solicitudes sin resultados")
    void consultarSolicitudesVacias() throws Exception {

        servicio.respuestaSolicitudes = List::of;

        activar();
        consultarSolicitudes();

        edt(() -> {
            assertEquals(0, tablaSolicitudes().getRowCount());

            assertTrue(contieneMensaje(
                    "No se han encontrado solicitudes."));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C15 - Gestionar IllegalStateException en solicitudes")
    void errorServidorSolicitudes() throws Exception {

        comprobarErrorSolicitudes(() -> {
            throw new IllegalStateException("Acceso rechazado");
        });
    }

    @Test
    @DisplayName("C16 - Gestionar un error técnico en solicitudes")
    void errorTecnicoSolicitudes() throws Exception {

        comprobarErrorSolicitudes(() -> {
            throw new RuntimeException("Fallo técnico");
        });
    }

    @Test
    @DisplayName("C17 - Gestionar una respuesta nula de solicitudes")
    void respuestaSolicitudesNula() throws Exception {

        comprobarErrorSolicitudes(() -> null);
    }

    @Test
    @DisplayName("C18 - Gestionar solicitudes con elementos nulos")
    void respuestaConSolicitudNula() throws Exception {

        comprobarErrorSolicitudes(
                () -> Arrays.asList(SOLICITUD_1, null));
    }

    @Test
    @DisplayName("C19 - Repetir consulta sustituye los resultados")
    void repetirConsultaSolicitudes() throws Exception {

        activar();
        consultarSolicitudes();

        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_2);

        consultarSolicitudes();

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL002",
                    tablaSolicitudes().getValueAt(0, 0));

            assertEquals(2, servicio.llamadasSolicitudes);
        });
    }

    @Test
    @DisplayName("C20 - Recuperar la consulta de solicitudes tras error")
    void recuperarSolicitudesTrasError() throws Exception {

        comprobarErrorSolicitudes(() -> {
            throw new IllegalStateException("Fallo simulado");
        });

        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1);

        consultarSolicitudes();

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());
            assertFalse(contieneMensaje(ERROR_SOLICITUDES));
            comprobarControles(true);
        });
    }

    // ---------------------------------------------------------
    // 10.3. Consulta de agenda
    // ---------------------------------------------------------

    @Test
    @DisplayName("C21 - Consultar varios huecos disponibles")
    void consultarVariosHuecos() throws Exception {

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(2, tablaAgenda().getRowCount());

            assertEquals(
                    "H001", tablaAgenda().getValueAt(0, 0));

            assertEquals(
                    FECHA_1, tablaAgenda().getValueAt(0, 1));

            assertEquals(
                    "H002", tablaAgenda().getValueAt(1, 0));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C22 - Consultar un hueco disponible")
    void consultarUnHueco() throws Exception {

        servicio.respuestaAgenda = () -> List.of(HUECO_1);

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(1, tablaAgenda().getRowCount());

            assertEquals(
                    "H001", tablaAgenda().getValueAt(0, 0));
        });
    }

    @Test
    @DisplayName("C23 - Consultar una agenda sin huecos")
    void consultarAgendaVacia() throws Exception {

        servicio.respuestaAgenda = List::of;

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(0, tablaAgenda().getRowCount());

            assertTrue(contieneMensaje(
                    "No hay huecos disponibles para la fecha indicada."));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C24 - Rechazar una fecha vacía")
    void rechazarFechaVacia() throws Exception {

        comprobarFechaInvalida("");
    }

    @Test
    @DisplayName("C25 - Rechazar un formato de fecha incorrecto")
    void rechazarFormatoIncorrecto() throws Exception {

        comprobarFechaInvalida("06/12/2026");
    }

    @Test
    @DisplayName("C26 - Rechazar una fecha inexistente")
    void rechazarFechaInexistente() throws Exception {

        comprobarFechaInvalida("2026-02-30");
    }

    @Test
    @DisplayName("C27 - Aceptar una fecha válida de año bisiesto")
    void aceptarFechaBisiesta() throws Exception {

        servicio.respuestaAgenda = List::of;

        activar();

        cambiarFecha("2028-02-29");

        consultarAgenda();

        assertEquals(
                LocalDate.of(2028, 2, 29),
                servicio.ultimaFecha);

        assertEquals(1, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("C28 - Rechazar el 29 de febrero de un año no bisiesto")
    void rechazarFechaNoBisiesta() throws Exception {

        comprobarFechaInvalida("2027-02-29");
    }

    @Test
    @DisplayName("C29 - Rechazar un mes inválido")
    void rechazarMesInvalido() throws Exception {

        comprobarFechaInvalida("2026-13-01");
    }

    @Test
    @DisplayName("C30 - Rechazar un día inválido")
    void rechazarDiaInvalido() throws Exception {

        comprobarFechaInvalida("2026-12-00");
    }

    @Test
    @DisplayName("C31 - Rechazar un formato incompleto")
    void rechazarFormatoIncompleto() throws Exception {

        comprobarFechaInvalida("2026-1-6");
    }

    @Test
    @DisplayName("C32 - Rechazar una entrada no numérica")
    void rechazarEntradaNoNumerica() throws Exception {

        comprobarFechaInvalida("abc");
    }

    @Test
    @DisplayName("C33 - Rechazar una entrada en blanco")
    void rechazarEntradaEnBlanco() throws Exception {

        comprobarFechaInvalida("   ");
    }

    @Test
    @DisplayName("C34 - Gestionar IllegalStateException en agenda")
    void errorServidorAgenda() throws Exception {

        comprobarErrorAgenda(() -> {
            throw new IllegalStateException("Acceso rechazado");
        });
    }

    @Test
    @DisplayName("C35 - Gestionar un error técnico en agenda")
    void errorTecnicoAgenda() throws Exception {

        comprobarErrorAgenda(() -> {
            throw new RuntimeException("Fallo técnico");
        });
    }

    @Test
    @DisplayName("C36 - Gestionar una respuesta nula de agenda")
    void respuestaAgendaNula() throws Exception {

        comprobarErrorAgenda(() -> null);
    }

    @Test
    @DisplayName("C37 - Gestionar una agenda con elementos nulos")
    void respuestaConHuecoNulo() throws Exception {

        comprobarErrorAgenda(
                () -> Arrays.asList(HUECO_1, null));
    }

    @Test
    @DisplayName("C38 - Cambiar la fecha elimina los huecos anteriores")
    void cambiarFechaEliminaHuecos() throws Exception {

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(2, tablaAgenda().getRowCount());

            campoFecha().setText(FECHA_2.toString());

            assertEquals(0, tablaAgenda().getRowCount());

            assertTrue(contieneMensaje(
                    "Pulse Consultar agenda."));

            assertEquals(1, servicio.llamadasAgenda);
        });
    }

    @Test
    @DisplayName("C39 - Consultar nuevamente después de cambiar la fecha")
    void consultarNuevaFecha() throws Exception {

        activar();
        consultarAgenda();

        servicio.respuestaAgenda = () -> List.of(HUECO_3);

        cambiarFecha(FECHA_2.toString());

        consultarAgenda();

        edt(() -> {
            assertEquals(1, tablaAgenda().getRowCount());

            assertEquals(
                    "H003", tablaAgenda().getValueAt(0, 0));

            assertEquals(
                    FECHA_2, tablaAgenda().getValueAt(0, 1));

            assertEquals(2, servicio.llamadasAgenda);
        });
    }

    @Test
    @DisplayName("C40 - Enviar exactamente la fecha seleccionada")
    void enviarFechaSeleccionada() throws Exception {

        servicio.respuestaAgenda = List::of;

        activar();

        cambiarFecha(FECHA_2.toString());

        consultarAgenda();

        assertEquals(FECHA_2, servicio.ultimaFecha);
    }

    @Test
    @DisplayName("C41 - Recuperar la consulta tras una fecha inválida")
    void recuperarTrasFechaInvalida() throws Exception {

        comprobarFechaInvalida("2026-02-30");

        cambiarFecha(FECHA_1.toString());

        consultarAgenda();

        edt(() -> {
            assertEquals(2, tablaAgenda().getRowCount());

            assertFalse(contieneMensaje(ERROR_FECHA));

            comprobarControles(true);
        });
    }

    // ---------------------------------------------------------
    // 10.4. Concurrencia y gestión de sesiones
    // ---------------------------------------------------------

    @Test
    @DisplayName("C42 - Consultar solicitudes fuera del EDT")
    void solicitudesFueraEdt() throws Exception {

        activar();
        consultarSolicitudes();

        assertFalse(servicio.solicitudesEnEdt);
        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C43 - Consultar agenda fuera del EDT")
    void agendaFueraEdt() throws Exception {

        activar();
        consultarAgenda();

        assertFalse(servicio.agendaEnEdt);
        assertEquals(1, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("C44 - Actualizar los resultados gráficos desde el EDT")
    void actualizarVistaDesdeEdt() throws Exception {

        AtomicBoolean eventoRecibido = new AtomicBoolean();

        AtomicBoolean actualizacionEnEdt =
                new AtomicBoolean(true);

        activar();

        edt(() -> {
            tablaSolicitudes().getModel()
                    .addTableModelListener(evento -> {
                        eventoRecibido.set(true);

                        if (!SwingUtilities.isEventDispatchThread()) {
                            actualizacionEnEdt.set(false);
                        }
                    });

            botonSolicitudes().doClick(0);

            eventoRecibido.set(false);
        });

        completarPendiente();

        assertTrue(eventoRecibido.get());
        assertTrue(actualizacionEnEdt.get());

        edt(() -> assertEquals(
                2, tablaSolicitudes().getRowCount()));
    }

    @Test
    @DisplayName("C45 - Impedir consultar agenda mientras hay solicitudes pendientes")
    void impedirAgendaSimultanea() throws Exception {

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);

            comprobarControles(false);

            botonAgenda().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);
        assertEquals(0, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("C46 - Impedir consultar solicitudes mientras hay agenda pendiente")
    void impedirSolicitudesSimultaneas() throws Exception {

        activar();

        edt(() -> {
            botonAgenda().doClick(0);

            comprobarControles(false);

            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(0, servicio.llamadasSolicitudes);
        assertEquals(1, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("C47 - Una pulsación repetida no duplica consultas")
    void impedirConsultaDuplicada() throws Exception {

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);
            botonSolicitudes().doClick(0);
            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C48 - Descartar resultados si se cierra la sesión")
    void descartarTrasCerrarSesion() throws Exception {

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);
            sesion = null;
        });

        completarPendiente();

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("C49 - Descartar resultados al abandonar la pantalla")
    void descartarTrasAbandonarPantalla() throws Exception {

        activar();

        edt(() -> {
            botonAgenda().doClick(0);

            controlador.desactivar();
        });

        completarPendiente();

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("C50 - Descartar resultados al sustituir al médico")
    void descartarTrasCambiarMedico() throws Exception {

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);

            sesion = new SesionUsuario(Rol.MEDICO);
        });

        completarPendiente();

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("C51 - Descartar resultados si cambia el contrato")
    void descartarTrasCambiarContrato() throws Exception {

        activar();

        edt(() -> {
            botonAgenda().doClick(0);

            contrato = new ContratoPrueba();
        });

        completarPendiente();

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("C52 - Impedir consultar con una sesión que ya no es válida")
    void impedirConsultaSesionInvalida() throws Exception {

        activar();

        edt(() -> {
            sesion = null;

            botonSolicitudes().doClick(0);

            assertTrue(trabajadores.isEmpty());

            comprobarControles(false);
            comprobarTablasVacias();
        });

        assertEquals(0, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C53 - Cambiar fecha sin sesión desactiva sin modificar el documento durante la notificación")
    void cambiarFechaSinSesion() throws Exception {

        activar();

        edt(() -> {
            sesion = null;

            assertDoesNotThrow(() ->
                    campoFecha().setText(FECHA_2.toString()));
        });

        // Permitir que se procese la desactivación diferida.
        edt(() -> {
            comprobarControles(false);
            comprobarTablasVacias();

            assertEquals("", vista.leerFecha());
        });
    }

    @Test
    @DisplayName("C54 - Gestionar un fallo al lanzar la consulta de solicitudes")
    void falloLanzamientoSolicitudes() throws Exception {

        activar();

        edt(() -> {
            falloLanzamiento = true;

            botonSolicitudes().doClick(0);

            assertTrue(trabajadores.isEmpty());

            assertTrue(contieneMensaje(ERROR_SOLICITUDES));

            comprobarControles(true);
        });

        assertEquals(0, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("C55 - Gestionar un fallo al lanzar la consulta de agenda")
    void falloLanzamientoAgenda() throws Exception {

        activar();

        edt(() -> {
            falloLanzamiento = true;

            botonAgenda().doClick(0);

            assertTrue(trabajadores.isEmpty());

            assertTrue(contieneMensaje(ERROR_AGENDA));

            comprobarControles(true);
        });

        assertEquals(0, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("C56 - No mostrar errores de consultas obsoletas")
    void descartarErrorObsoleto() throws Exception {

        servicio.respuestaSolicitudes = () -> {
            throw new IllegalStateException("Error anterior");
        };

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);

            controlador.desactivar();
        });

        completarPendiente();

        edt(() -> {
            assertFalse(contieneMensaje(ERROR_SOLICITUDES));

            comprobarTablasVacias();
            comprobarControles(false);
        });
    }

    @Test
    @DisplayName("C57 - Una respuesta anterior no modifica la nueva sesión")
    void conservarNuevaSesion() throws Exception {

        activar();

        ContratoPrueba nuevoServicio = new ContratoPrueba();

        nuevoServicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_2);

        edt(() -> {
            botonSolicitudes().doClick(0);

            sesion = new SesionUsuario(Rol.MEDICO);

            contrato = nuevoServicio;

            controlador.activar();

            botonSolicitudes().doClick(0);

            assertEquals(2, trabajadores.size());
        });

        // Completar primero la consulta de la nueva sesión.
        completarTrabajador(1);

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL002",
                    tablaSolicitudes().getValueAt(0, 0));
        });

        // Completar después la consulta de la sesión anterior.
        completarTrabajador(0);

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL002",
                    tablaSolicitudes().getValueAt(0, 0));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C58 - Un error de agenda conserva las solicitudes")
    void errorAgendaConservaSolicitudes() throws Exception {

        activar();
        consultarSolicitudes();

        servicio.respuestaAgenda = () -> {
            throw new IllegalStateException("Error de agenda");
        };

        consultarAgenda();

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());

            assertEquals(0, tablaAgenda().getRowCount());

            assertTrue(contieneMensaje(ERROR_AGENDA));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C59 - Un error de solicitudes conserva la agenda")
    void errorSolicitudesConservaAgenda() throws Exception {

        activar();
        consultarAgenda();

        servicio.respuestaSolicitudes = () -> {
            throw new IllegalStateException(
                    "Error de solicitudes");
        };

        consultarSolicitudes();

        edt(() -> {
            assertEquals(2, tablaAgenda().getRowCount());

            assertEquals(0, tablaSolicitudes().getRowCount());

            assertTrue(contieneMensaje(ERROR_SOLICITUDES));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C60 - Recuperar el funcionamiento tras un fallo de lanzamiento")
    void recuperarTrasFalloLanzamiento() throws Exception {

        activar();

        edt(() -> {
            falloLanzamiento = true;

            botonSolicitudes().doClick(0);

            assertTrue(contieneMensaje(ERROR_SOLICITUDES));

            comprobarControles(true);

            falloLanzamiento = false;
        });

        consultarSolicitudes();

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());

            assertFalse(contieneMensaje(ERROR_SOLICITUDES));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("C61 - Una invalidación diferida anterior no desactiva la nueva sesión")
    void descartarInvalidacionDiferida() throws Exception {

        activar();

        edt(() -> {
            sesion = null;

            campoFecha().setText(FECHA_2.toString());

            sesion = new SesionUsuario(Rol.MEDICO);

            controlador.activar();
        });

        // La invalidación anterior ya no debe afectar
        // al contexto de la nueva sesión.
        edt(() -> {
            comprobarControles(true);

            assertEquals(
                    FECHA_1.toString(), vista.leerFecha());
        });

        consultarSolicitudes();

        edt(() -> assertEquals(
                2, tablaSolicitudes().getRowCount()));
    }

    @Test
    @DisplayName("C62 - Desactivar repetidamente es seguro")
    void desactivarRepetidamente() throws Exception {

        activar();
        consultarSolicitudes();

        edt(() -> {
            controlador.desactivar();

            assertDoesNotThrow(controlador::desactivar);

            comprobarTablasVacias();
            comprobarControles(false);

            assertEquals("", vista.leerFecha());
        });
    }

    // ---------------------------------------------------------
    // 10.5. Inyección de dependencias
    // ---------------------------------------------------------

    @Test
    @DisplayName("C63 - Rechazar una vista nula")
    void vistaNula() throws Exception {

        edt(() -> assertThrows(
                NullPointerException.class,
                () -> new ControladorConsultaSolicitudesAgendas(
                        null,
                        () -> Optional.of(sesion),
                        usuario -> Optional.of(contrato),
                        RELOJ,
                        trabajadores::add)));
    }

    @Test
    @DisplayName("C64 - Rechazar un proveedor de sesión nulo")
    void proveedorSesionNulo() throws Exception {

        edt(() -> assertThrows(
                NullPointerException.class,
                () -> new ControladorConsultaSolicitudesAgendas(
                        vista,
                        null,
                        usuario -> Optional.of(contrato),
                        RELOJ,
                        trabajadores::add)));
    }

    @Test
    @DisplayName("C65 - Rechazar un proveedor de contrato nulo")
    void proveedorContratoNulo() throws Exception {

        edt(() -> assertThrows(
                NullPointerException.class,
                () -> new ControladorConsultaSolicitudesAgendas(
                        vista,
                        () -> Optional.of(sesion),
                        null,
                        RELOJ,
                        trabajadores::add)));
    }

    @Test
    @DisplayName("C66 - Rechazar un reloj nulo")
    void relojNulo() throws Exception {

        edt(() -> assertThrows(
                NullPointerException.class,
                () -> new ControladorConsultaSolicitudesAgendas(
                        vista,
                        () -> Optional.of(sesion),
                        usuario -> Optional.of(contrato),
                        null,
                        trabajadores::add)));
    }

    @Test
    @DisplayName("C67 - Rechazar un ejecutor nulo")
    void ejecutorNulo() throws Exception {

        edt(() -> assertThrows(
                NullPointerException.class,
                () -> new ControladorConsultaSolicitudesAgendas(
                        vista,
                        () -> Optional.of(sesion),
                        usuario -> Optional.of(contrato),
                        RELOJ,
                        null)));
    }

    @Test
    @DisplayName("C68 - El constructor habitual utiliza SwingWorker")
    void constructorHabitual() throws Exception {

        CountDownLatch resultadoMostrado =
                new CountDownLatch(1);

        edt(() -> {
            controlador =
                    new ControladorConsultaSolicitudesAgendas(
                            vista,
                            () -> Optional.of(sesion),
                            usuario -> Optional.of(contrato),
                            RELOJ);

            controlador.activar();

            tablaSolicitudes().getModel()
                    .addTableModelListener(evento -> {
                        if (tablaSolicitudes().getRowCount() == 2) {
                            resultadoMostrado.countDown();
                        }
                    });

            botonSolicitudes().doClick(0);
        });

        assertTrue(
                resultadoMostrado.await(5, TimeUnit.SECONDS),
                "No se han mostrado los resultados");

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());

            comprobarControles(true);
        });

        assertEquals(1, servicio.llamadasSolicitudes);

        assertFalse(servicio.solicitudesEnEdt);
    }

        // ---------------------------------------------------------
    // Valores límite: VL01-VL23
    // ---------------------------------------------------------

    @Test
    @DisplayName("VL01 - Cero solicitudes")
    void vl01CeroSolicitudes() throws Exception {
        servicio.respuestaSolicitudes = List::of;
        activar();
        consultarSolicitudes();

        edt(() -> {
            assertEquals(0, tablaSolicitudes().getRowCount());
            assertTrue(contieneMensaje(
                    "No se han encontrado solicitudes."));
        });
    }

    @Test
    @DisplayName("VL02 - Una solicitud")
    void vl02UnaSolicitud() throws Exception {
        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1);

        activar();
        consultarSolicitudes();

        edt(() -> assertEquals(
                1, tablaSolicitudes().getRowCount()));
    }

    @Test
    @DisplayName("VL03 - Dos solicitudes")
    void vl03DosSolicitudes() throws Exception {
        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1, SOLICITUD_2);

        activar();
        consultarSolicitudes();

        edt(() -> assertEquals(
                2, tablaSolicitudes().getRowCount()));
    }

    @Test
    @DisplayName("VL04 - Cero huecos disponibles")
    void vl04CeroHuecos() throws Exception {
        servicio.respuestaAgenda = List::of;

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(0, tablaAgenda().getRowCount());
            assertTrue(contieneMensaje(
                    "No hay huecos disponibles para la fecha indicada."));
        });
    }

    @Test
    @DisplayName("VL05 - Un hueco disponible")
    void vl05UnHueco() throws Exception {
        servicio.respuestaAgenda =
                () -> List.of(HUECO_1);

        activar();
        consultarAgenda();

        edt(() -> assertEquals(
                1, tablaAgenda().getRowCount()));
    }

    @Test
    @DisplayName("VL06 - Dos huecos disponibles")
    void vl06DosHuecos() throws Exception {
        servicio.respuestaAgenda =
                () -> List.of(HUECO_1, HUECO_2);

        activar();
        consultarAgenda();

        edt(() -> assertEquals(
                2, tablaAgenda().getRowCount()));
    }

    @Test
    @DisplayName("VL07 - Fecha de nueve caracteres")
    void vl07FechaCorta() throws Exception {
        comprobarFechaInvalida("2026-12-6");
    }

    @Test
    @DisplayName("VL08 - Fecha de diez caracteres")
    void vl08FechaCorrecta() throws Exception {
        comprobarFechaValidaLimite("2026-12-06");
    }

    @Test
    @DisplayName("VL09 - Fecha de once caracteres")
    void vl09FechaLarga() throws Exception {
        comprobarFechaInvalida("2026-12-006");
    }

    @Test
    @DisplayName("VL10 - Mes cero")
    void vl10MesCero() throws Exception {
        comprobarFechaInvalida("2026-00-06");
    }

    @Test
    @DisplayName("VL11 - Primer mes del año")
    void vl11PrimerMes() throws Exception {
        comprobarFechaValidaLimite("2026-01-06");
    }

    @Test
    @DisplayName("VL12 - Último mes del año")
    void vl12UltimoMes() throws Exception {
        comprobarFechaValidaLimite("2026-12-06");
    }

    @Test
    @DisplayName("VL13 - Mes trece")
    void vl13MesTrece() throws Exception {
        comprobarFechaInvalida("2026-13-06");
    }

    @Test
    @DisplayName("VL14 - Día cero de diciembre")
    void vl14DiaCero() throws Exception {
        comprobarFechaInvalida("2026-12-00");
    }

    @Test
    @DisplayName("VL15 - Primer día de diciembre")
    void vl15PrimerDia() throws Exception {
        comprobarFechaValidaLimite("2026-12-01");
    }

    @Test
    @DisplayName("VL16 - Último día de diciembre")
    void vl16UltimoDia() throws Exception {
        comprobarFechaValidaLimite("2026-12-31");
    }

    @Test
    @DisplayName("VL17 - Día treinta y dos de diciembre")
    void vl17DiaTreintaDos() throws Exception {
        comprobarFechaInvalida("2026-12-32");
    }

    @Test
    @DisplayName("VL18 - Último día de febrero no bisiesto")
    void vl18FebreroNoBisiestoValido() throws Exception {
        comprobarFechaValidaLimite("2027-02-28");
    }

    @Test
    @DisplayName("VL19 - Día 29 de febrero no bisiesto")
    void vl19FebreroNoBisiestoInvalido() throws Exception {
        comprobarFechaInvalida("2027-02-29");
    }

    @Test
    @DisplayName("VL20 - Día 29 de febrero bisiesto")
    void vl20FebreroBisiestoValido() throws Exception {
        comprobarFechaValidaLimite("2028-02-29");
    }

    @Test
    @DisplayName("VL21 - Día 30 de febrero bisiesto")
    void vl21FebreroBisiestoInvalido() throws Exception {
        comprobarFechaInvalida("2028-02-30");
    }

    @Test
    @DisplayName("VL22 - Cero consultas pendientes")
    void vl22SinConsultasPendientes() throws Exception {
        activar();

        edt(() -> {
            assertTrue(trabajadores.isEmpty());
            comprobarControles(true);

            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);

        edt(() -> comprobarControles(true));
    }

    @Test
    @DisplayName("VL23 - Una consulta pendiente")
    void vl23UnaConsultaPendiente() throws Exception {
        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());

            comprobarControles(false);

            botonSolicitudes().doClick(0);
            botonAgenda().doClick(0);

            assertEquals(1, trabajadores.size());
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);
        assertEquals(0, servicio.llamadasAgenda);

        edt(() -> comprobarControles(true));
    }

    private void comprobarFechaValidaLimite(String fecha)
            throws Exception {

        servicio.respuestaAgenda = List::of;

        activar();
        cambiarFecha(fecha);
        consultarAgenda();

        assertEquals(1, servicio.llamadasAgenda);
        assertEquals(
                LocalDate.parse(fecha),
                servicio.ultimaFecha);

        edt(() -> {
            assertFalse(contieneMensaje(ERROR_FECHA));
            assertFalse(contieneMensaje(ERROR_AGENDA));
            assertEquals(0, tablaAgenda().getRowCount());
            comprobarControles(true);
        });
    }

        // ---------------------------------------------------------
    // Cobertura Each-Use: EU01-EU12
    // ---------------------------------------------------------

    @Test
    @DisplayName("EU01 - Solicitudes, médico autorizado, un resultado")
    void eu01SolicitudUnResultado() throws Exception {
        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1);

        activar();
        consultarSolicitudes();

        assertEquals(1, servicio.llamadasSolicitudes);

        edt(() -> {
            assertEquals(1, tablaSolicitudes().getRowCount());
            assertEquals("SOL001",
                    tablaSolicitudes().getValueAt(0, 0));
            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("EU02 - Agenda, médico autorizado, varios resultados")
    void eu02AgendaVariosResultados() throws Exception {
        servicio.respuestaAgenda =
                () -> List.of(HUECO_1, HUECO_2);

        activar();
        cambiarFecha(FECHA_1.toString());
        consultarAgenda();

        assertEquals(1, servicio.llamadasAgenda);
        assertEquals(FECHA_1, servicio.ultimaFecha);

        edt(() -> {
            assertEquals(2, tablaAgenda().getRowCount());
            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("EU03 - Solicitudes, respuesta vacía")
    void eu03SolicitudesVacias() throws Exception {
        servicio.respuestaSolicitudes = List::of;

        activar();
        consultarSolicitudes();

        assertEquals(1, servicio.llamadasSolicitudes);

        edt(() -> {
            assertEquals(0, tablaSolicitudes().getRowCount());
            assertTrue(contieneMensaje(
                    "No se han encontrado solicitudes."));
            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("EU04 - Agenda, fecha válida y error del servidor")
    void eu04ErrorAgenda() throws Exception {
        comprobarErrorAgenda(() -> {
            throw new IllegalStateException("Error de agenda");
        });

        assertEquals(1, servicio.llamadasAgenda);
        assertEquals(FECHA_1, servicio.ultimaFecha);
    }

    @Test
    @DisplayName("EU05 - Solicitudes, respuesta nula")
    void eu05RespuestaNula() throws Exception {
        comprobarErrorSolicitudes(() -> null);

        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("EU06 - Agenda, fecha vacía")
    void eu06FechaVacia() throws Exception {
        comprobarFechaInvalida("");
    }

    @Test
    @DisplayName("EU07 - Agenda, formato incorrecto")
    void eu07FormatoIncorrecto() throws Exception {
        comprobarFechaInvalida("06/12/2026");
    }

    @Test
    @DisplayName("EU08 - Agenda, fecha inexistente")
    void eu08FechaInexistente() throws Exception {
        comprobarFechaInvalida("2026-02-30");
    }

    @Test
    @DisplayName("EU09 - Solicitudes, usuario no médico")
    void eu09OtroRol() throws Exception {
        comprobarRolNoAutorizado(Rol.PACIENTE);
    }

    @Test
    @DisplayName("EU10 - Agenda, ausencia de sesión")
    void eu10SinSesion() throws Exception {
        edt(() -> {
            sesion = null;

            controlador.activar();

            comprobarControles(false);
            comprobarTablasVacias();

            botonAgenda().doClick(0);

            assertTrue(trabajadores.isEmpty());
        });

        assertEquals(0, servicio.llamadasAgenda);
        assertEquals(0, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("EU11 - Solicitudes, médico sin contrato")
    void eu11SinContrato() throws Exception {
        edt(() -> {
            contrato = null;

            controlador.activar();

            comprobarControles(false);
            comprobarTablasVacias();

            botonSolicitudes().doClick(0);

            assertTrue(trabajadores.isEmpty());
        });

        assertEquals(0, servicio.llamadasSolicitudes);
        assertEquals(0, servicio.llamadasAgenda);
    }

    @Test
    @DisplayName("EU12 - Agenda, un resultado y contexto obsoleto")
    void eu12AgendaObsoleta() throws Exception {
        servicio.respuestaAgenda =
                () -> List.of(HUECO_1);

        activar();
        cambiarFecha(FECHA_1.toString());

        edt(() -> {
            botonAgenda().doClick(0);

            assertEquals(1, trabajadores.size());

            controlador.desactivar();
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasAgenda);
        assertEquals(FECHA_1, servicio.ultimaFecha);

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);

            assertFalse(contieneMensaje(
                    "Huecos disponibles: 1"));
        });
    }

        // ---------------------------------------------------------
    // Cobertura Pairwise: PW01-PW06
    // ---------------------------------------------------------

    @Test
    @DisplayName("PW01 - Solicitudes, resultados, contexto vigente")
    void pw01SolicitudesResultadosVigente() throws Exception {
        servicio.respuestaSolicitudes =
                () -> List.of(SOLICITUD_1, SOLICITUD_2);

        activar();
        consultarSolicitudes();

        assertEquals(1, servicio.llamadasSolicitudes);

        edt(() -> {
            assertEquals(2, tablaSolicitudes().getRowCount());

            assertTrue(contieneMensaje(
                    "Solicitudes encontradas: 2"));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("PW02 - Solicitudes, respuesta vacía, contexto obsoleto")
    void pw02SolicitudesVaciasObsoleto() throws Exception {
        servicio.respuestaSolicitudes = List::of;

        activar();

        edt(() -> {
            botonSolicitudes().doClick(0);

            assertEquals(1, trabajadores.size());

            controlador.desactivar();
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasSolicitudes);

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);

            assertFalse(contieneMensaje(
                    "No se han encontrado solicitudes."));

            assertFalse(contieneMensaje(ERROR_SOLICITUDES));
        });
    }

    @Test
    @DisplayName("PW03 - Solicitudes, error, contexto vigente")
    void pw03SolicitudesErrorVigente() throws Exception {
        comprobarErrorSolicitudes(() -> {
            throw new IllegalStateException(
                    "Error de solicitudes");
        });

        assertEquals(1, servicio.llamadasSolicitudes);
    }

    @Test
    @DisplayName("PW04 - Agenda, resultados, contexto obsoleto")
    void pw04AgendaResultadosObsoleto() throws Exception {
        servicio.respuestaAgenda =
                () -> List.of(HUECO_1, HUECO_2);

        activar();

        edt(() -> {
            botonAgenda().doClick(0);

            assertEquals(1, trabajadores.size());

            controlador.desactivar();
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasAgenda);

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);

            assertFalse(contieneMensaje(
                    "Huecos disponibles: 2"));

            assertFalse(contieneMensaje(ERROR_AGENDA));
        });
    }

    @Test
    @DisplayName("PW05 - Agenda, respuesta vacía, contexto vigente")
    void pw05AgendaVaciaVigente() throws Exception {
        servicio.respuestaAgenda = List::of;

        activar();
        consultarAgenda();

        assertEquals(1, servicio.llamadasAgenda);

        edt(() -> {
            assertEquals(0, tablaAgenda().getRowCount());

            assertTrue(contieneMensaje(
                    "No hay huecos disponibles para la fecha indicada."));

            comprobarControles(true);
        });
    }

    @Test
    @DisplayName("PW06 - Agenda, error, contexto obsoleto")
    void pw06AgendaErrorObsoleto() throws Exception {
        servicio.respuestaAgenda = () -> {
            throw new IllegalStateException(
                    "Error de agenda anterior");
        };

        activar();

        edt(() -> {
            botonAgenda().doClick(0);

            assertEquals(1, trabajadores.size());

            controlador.desactivar();
        });

        completarPendiente();

        assertEquals(1, servicio.llamadasAgenda);

        edt(() -> {
            comprobarTablasVacias();
            comprobarControles(false);

            assertFalse(contieneMensaje(ERROR_AGENDA));
        });
    }
    // ---------------------------------------------------------
    // Métodos auxiliares
    // ---------------------------------------------------------

    private void activar() throws Exception {

        edt(controlador::activar);
    }

    private void cambiarFecha(String fecha) throws Exception {

        edt(() -> campoFecha().setText(fecha));
    }

    private void consultarSolicitudes() throws Exception {

        edt(() -> botonSolicitudes().doClick(0));

        completarPendiente();
    }

    private void consultarAgenda() throws Exception {

        edt(() -> botonAgenda().doClick(0));

        completarPendiente();
    }

    private void comprobarRolNoAutorizado(Rol rol)
            throws Exception {

        edt(() -> {
            sesion = new SesionUsuario(rol);

            controlador.activar();

            comprobarControles(false);
            comprobarTablasVacias();

            botonSolicitudes().doClick(0);
            botonAgenda().doClick(0);

            assertTrue(trabajadores.isEmpty());
        });

        assertEquals(0, servicio.llamadasSolicitudes);
        assertEquals(0, servicio.llamadasAgenda);
    }

    private void comprobarFechaInvalida(String fecha)
            throws Exception {

        activar();

        edt(() -> {
            campoFecha().setText(fecha);

            botonAgenda().doClick(0);

            assertTrue(contieneMensaje(ERROR_FECHA));

            assertTrue(trabajadores.isEmpty());

            assertEquals(0, tablaAgenda().getRowCount());

            comprobarControles(true);
        });

        assertEquals(0, servicio.llamadasAgenda);
    }

    private void comprobarErrorSolicitudes(
            Supplier<List<SolicitudPruebaDto>> respuesta)
            throws Exception {

        servicio.respuestaSolicitudes = respuesta;

        activar();
        consultarSolicitudes();

        edt(() -> {
            assertEquals(0, tablaSolicitudes().getRowCount());

            assertTrue(contieneMensaje(ERROR_SOLICITUDES));

            comprobarControles(true);
        });
    }

    private void comprobarErrorAgenda(
            Supplier<List<HuecoAgendaDto>> respuesta)
            throws Exception {

        servicio.respuestaAgenda = respuesta;

        activar();
        consultarAgenda();

        edt(() -> {
            assertEquals(0, tablaAgenda().getRowCount());

            assertTrue(contieneMensaje(ERROR_AGENDA));

            comprobarControles(true);
        });
    }

    private void comprobarControles(boolean habilitados) {

        assertAll(
                () -> assertEquals(
                        habilitados,
                        botonSolicitudes().isEnabled()),
                () -> assertEquals(
                        habilitados,
                        botonAgenda().isEnabled()),
                () -> assertEquals(
                        habilitados,
                        campoFecha().isEnabled()));
    }

    private void comprobarTablasVacias() {

        assertAll(
                () -> assertEquals(
                        0, tablaSolicitudes().getRowCount()),
                () -> assertEquals(
                        0, tablaAgenda().getRowCount()));
    }

    /**
     * Ejecuta el único trabajador pendiente.
     */
    private void completarPendiente() throws Exception {

        completarTrabajador(0);
    }

    /**
     * Ejecuta un trabajador y espera a que SwingWorker
     * notifique la finalización desde el EDT.
     *
     * No se utilizan esperas arbitrarias mediante Thread.sleep.
     */
    private void completarTrabajador(int indice)
            throws Exception {

        CountDownLatch terminado = new CountDownLatch(1);

        edt(() -> {
            assertTrue(
                    trabajadores.size() > indice,
                    "No existe el trabajador pendiente");

            SwingWorker<?, ?> worker =
                    trabajadores.remove(indice);

            worker.addPropertyChangeListener(evento -> {
                if ("state".equals(evento.getPropertyName())
                        && evento.getNewValue()
                        == SwingWorker.StateValue.DONE) {

                    terminado.countDown();
                }
            });

            worker.execute();
        });

        assertTrue(
                terminado.await(5, TimeUnit.SECONDS),
                "La consulta no ha finalizado");

        // Esperar a que terminen las actualizaciones gráficas.
        edt(() -> { });
    }

    /**
     * Ejecuta una acción sobre los componentes Swing.
     */
    private static void edt(Runnable accion) throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }

    private JButton botonSolicitudes() {

        return buscarBoton("Consultar solicitudes");
    }

    private JButton botonAgenda() {

        return buscarBoton("Consultar agenda");
    }

    private JButton buscarBoton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra el botón: " + texto));
    }

    private JTextField campoFecha() {

        return buscarComponentes(vista, JTextField.class)
                .stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra el campo de fecha"));
    }

    private JTable tablaSolicitudes() {

        return buscarTabla("Identificador");
    }

    private JTable tablaAgenda() {

        return buscarTabla("Hueco");
    }

    private JTable buscarTabla(String primeraColumna) {

        return buscarComponentes(vista, JTable.class)
                .stream()
                .filter(tabla -> tabla.getColumnCount() > 0)
                .filter(tabla -> primeraColumna.equals(
                        tabla.getColumnName(0)))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra la tabla: "
                        + primeraColumna));
    }

    private boolean contieneMensaje(String mensaje) {

        return buscarComponentes(vista, JLabel.class)
                .stream()
                .anyMatch(etiqueta ->
                        mensaje.equals(etiqueta.getText()));
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Component componente,
                    Class<T> tipo) {

        List<T> encontrados = new ArrayList<>();

        if (tipo.isInstance(componente)) {

            encontrados.add(tipo.cast(componente));
        }

        if (componente instanceof Container contenedor) {

            for (Component hijo : contenedor.getComponents()) {

                encontrados.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return encontrados;
    }

    // ---------------------------------------------------------
    // Dependencia simulada del contrato
    // ---------------------------------------------------------

    /**
     * Simula únicamente las respuestas recibidas del servidor.
     *
     * No implementa reglas de negocio ni sustituye las pruebas
     * de integración con los servicios reales.
     */
    private static final class ContratoPrueba
            implements ConsultaSolicitudesAgendas {

        private volatile int llamadasSolicitudes;

        private volatile int llamadasAgenda;

        private volatile LocalDate ultimaFecha;

        private volatile boolean solicitudesEnEdt;

        private volatile boolean agendaEnEdt;

        private volatile Supplier<List<SolicitudPruebaDto>>
                respuestaSolicitudes =
                        () -> List.of(SOLICITUD_1, SOLICITUD_2);

        private volatile Supplier<List<HuecoAgendaDto>>
                respuestaAgenda =
                        () -> List.of(HUECO_1, HUECO_2);

        @Override
        public List<SolicitudPruebaDto> consultarSolicitudes() {

            llamadasSolicitudes++;

            solicitudesEnEdt =
                    SwingUtilities.isEventDispatchThread();

            return respuestaSolicitudes.get();
        }

        @Override
        public List<HuecoAgendaDto> consultarAgendaDisponible(
                LocalDate fecha) {

            llamadasAgenda++;

            ultimaFecha = fecha;

            agendaEnEdt =
                    SwingUtilities.isEventDispatchThread();

            return respuestaAgenda.get();
        }
    }
}
