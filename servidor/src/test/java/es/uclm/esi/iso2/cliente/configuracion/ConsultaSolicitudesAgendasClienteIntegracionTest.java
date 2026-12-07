package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import javax.swing.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Pruebas de integración cliente-servidor del CU08.
 *
 * Utilizan la composición real del cliente y los servicios
 * reales del servidor. Únicamente se simulan las
 * dependencias externas de autenticación, identidad
 * profesional y catálogo.
 */
class ConsultaSolicitudesAgendasClienteIntegracionTest {

    private static final String DNI_MEDICO = "DNI-M1";
    private static final String DNI_OTRO_MEDICO = "DNI-M2";

    private static final String MEDICO = "MED-101";
    private static final String OTRO_MEDICO = "MED-202";

    private static final String PACIENTE = "PAC-101";
    private static final String TIPO = "TIPO-SINTETICO";
    private static final String CLAVE = "prueba";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 6);

    private static final LocalTime INICIO =
            LocalTime.of(10, 0);

    private static final LocalTime FIN =
            LocalTime.of(10, 30);

    private static final Clock RELOJ =
            Clock.fixed(
                    FECHA.atTime(INICIO)
                            .toInstant(ZoneOffset.UTC),
                    ZoneOffset.UTC);

    private static final String ENTRAR =
            "Iniciar sesión";

    private static final String MENU =
            "Consultar solicitudes y agendas";

    private static final String CONSULTAR_SOLICITUDES =
            "Consultar solicitudes";

    private static final String CONSULTAR_AGENDA =
            "Consultar agenda";

    private static final String VOLVER =
            "Volver al área del médico";

    private static final String SALIR =
            "Cerrar sesión";

    private static final String ERROR_SOLICITUDES =
            "No se han podido consultar las solicitudes. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private static final String ERROR_AGENDA =
            "No se ha podido consultar la agenda. "
            + "Compruebe su acceso o inténtelo de nuevo.";

    private static final int ESPERA_SEGUNDOS = 10;

    private ServicioSesiones sesiones;

    private String referenciaMedico;
    private String referenciaOtroMedico;

    private final AtomicReference<String> medicoSolicitante =
            new AtomicReference<>();

    private final AtomicReference<AccesoCu08> accesoEmitido =
            new AtomicReference<>();

    private final AtomicBoolean falloResolutor =
            new AtomicBoolean(false);

    private ComposicionCitasAdministrativas.ConCitasPaciente flujo;

    private ComposicionCitasAdministrativas administrativa;

    private JPanel raiz;

    private VistaInicioSesion inicio;

    private VistaConsultaSolicitudesAgendas vista;

    // ==================================================
    // PREPARACIÓN
    // ==================================================

    @BeforeEach
    void preparar() throws Exception {

        sesiones = new ServicioSesiones((dni, clave) -> {

            assertFalse(
                    SwingUtilities.isEventDispatchThread());

            if (!CLAVE.equals(clave)) {
                return null;
            }

            return switch (dni) {
                case DNI_MEDICO, DNI_OTRO_MEDICO ->
                        Rol.MEDICO;
                case PACIENTE -> Rol.PACIENTE;
                case "ADM" -> Rol.ADMINISTRATIVO;
                case "ADMIN" -> Rol.ADMINISTRADOR;
                default -> null;
            };
        });

        referenciaMedico = abrirSesionServidor(DNI_MEDICO);

        referenciaOtroMedico =
                abrirSesionServidor(DNI_OTRO_MEDICO);

        medicoSolicitante.set(referenciaMedico);

        flujo = ComposicionCitasAdministrativas
                .enMemoriaConCitasPaciente(
                        () -> sesiones
                                .admitirMedico(
                                        medicoSolicitante.get())
                                .flatMap(
                                    ConsultaSolicitudesAgendasClienteIntegracionTest
                                        ::resolver),
                        TIPO::equals,
                        sesiones);

        administrativa = flujo.administrativa();

        registrarPaciente(administrativa);

        montarCliente(flujo);
    }

    private static Optional<String> resolver(String dni) {

        return switch (dni) {
            case DNI_MEDICO -> Optional.of(MEDICO);
            case DNI_OTRO_MEDICO -> Optional.of(OTRO_MEDICO);
            default -> Optional.empty();
        };
    }

    private ResolutorIdentidadConsulta resolutorConsulta() {

        return new ResolutorIdentidadConsulta() {

            @Override
            public Optional<String> resolverIdMedicoSolicitudes(
                    String dniAutenticado) {

                assertFalse(
                        SwingUtilities.isEventDispatchThread());

                if (falloResolutor.get()) {
                    throw new IllegalStateException(
                            "Fallo externo sintético");
                }

                return resolver(dniAutenticado);
            }

            @Override
            public Optional<String> resolverIdMedicoAgenda(
                    String dniAutenticado) {

                assertFalse(
                        SwingUtilities.isEventDispatchThread());

                if (falloResolutor.get()) {
                    throw new IllegalStateException(
                            "Fallo externo sintético");
                }

                return resolver(dniAutenticado);
            }
        };
    }

    private void montarCliente(
            ComposicionCitasAdministrativas.ConCitasPaciente
                    composicion) throws Exception {

        var admin = composicion.administrativa();

        var cu08 = composicion
                .conConsultaSolicitudesAgendas(
                        resolutorConsulta());

        var aplicacion = AplicacionCliente.conCitasPaciente(
                composicion.sesiones(),
                composicion::citasPaciente,
                admin.citas(),
                admin.solicitudes(),
                admin.pacientes(),
                admin.agendas(),
                null,
                null,
                null,
                null,
                null,
                null,
                referencia -> {

                    ConsultaSolicitudesAgendas contrato =
                            cu08.consultaSolicitudesAgendas(
                                    referencia);

                    accesoEmitido.set(
                            new AccesoCu08(
                                    referencia, contrato));

                    return contrato;
                });

        enEdt(() -> {

            raiz = aplicacion.crearNavegador()
                    .getPanelPrincipal();

            inicio = componentes(
                    raiz, VistaInicioSesion.class)
                    .findFirst().orElseThrow();

            vista = componentes(
                    raiz, VistaConsultaSolicitudesAgendas.class)
                    .findFirst().orElseThrow();
        });
    }

    // ==================================================
    // INT01 - CU06
    // ==================================================

    @Test
    @DisplayName("INT01 - Visualizar una solicitud creada mediante CU06")
    void int01VisualizaSolicitudRegistrada() throws Exception {

        // Preparar.

        var solicitud = crearSolicitud();

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        // Ejecutar.

        consultarSolicitudes();

        // Comprobar.

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.PENDIENTE_CITACION);
    }

    // ==================================================
    // INT02 - CU13
    // ==================================================

    @Test
    @DisplayName("INT02 - Visualizar el cambio de estado producido por CU13")
    void int02VisualizaSolicitudCitada() throws Exception {

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.PENDIENTE_CITACION);

        administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.CITADA);
    }

    // ==================================================
    // INT03 - CU14
    // ==================================================

    @Test
    @DisplayName("INT03 - Visualizar un hueco habilitado mediante CU14")
    void int03VisualizaHuecoHabilitado() throws Exception {

        var hueco = habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> {

            assertEquals(
                    List.of(hueco.idHueco()),
                    ids(tablaAgenda()));

            assertEquals(
                    FECHA,
                    tablaAgenda().getValueAt(0, 1));

            assertEquals(
                    INICIO,
                    tablaAgenda().getValueAt(0, 2));

            assertEquals(
                    FIN,
                    tablaAgenda().getValueAt(0, 3));
        });
    }

    // ==================================================
    // INT04 - HUECOS BLOQUEADOS
    // ==================================================

    @Test
    @DisplayName("INT04 - Excluir los huecos bloqueados")
    void int04ExcluyeHuecosBloqueados() throws Exception {

        var hueco = habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> assertEquals(
                List.of(hueco.idHueco()),
                ids(tablaAgenda())));

        assertTrue(
                administrativa.agendas()
                        .bloquearHuecoAgenda(
                                hueco.idHueco(),
                                "Mantenimiento"));

        consultarAgenda();

        enEdt(() -> assertTrue(
                ids(tablaAgenda()).isEmpty()));

        assertEquals(
                EstadoHuecoDto.BLOQUEADO,
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA)
                        .getFirst().estado());
    }

    // ==================================================
    // INT05 - HUECOS OCUPADOS
    // ==================================================

    @Test
    @DisplayName("INT05 - Excluir los huecos ocupados")
    void int05ExcluyeHuecosOcupados() throws Exception {

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> assertEquals(
                List.of(hueco.idHueco()),
                ids(tablaAgenda())));

        administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        consultarAgenda();

        enEdt(() -> assertTrue(
                ids(tablaAgenda()).isEmpty()));

        assertEquals(
                EstadoHuecoDto.OCUPADO,
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA)
                        .getFirst().estado());
    }

    // ==================================================
    // INT06 - AISLAMIENTO DE SOLICITUDES
    // ==================================================

    @Test
    @DisplayName("INT06 - Cada médico visualiza sus propias solicitudes")
    void int06SeparaSolicitudesPorMedico() throws Exception {

        medicoSolicitante.set(referenciaMedico);

        var primera = crearSolicitud();

        medicoSolicitante.set(referenciaOtroMedico);

        var segunda = crearSolicitud();

        assertNotEquals(
                primera.idSolicitud(),
                segunda.idSolicitud());

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(primera.idSolicitud()),
                SolicitudPrueba.PENDIENTE_CITACION);

        cerrarSesion();

        iniciarSesion(DNI_OTRO_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(segunda.idSolicitud()),
                SolicitudPrueba.PENDIENTE_CITACION);
    }

    // ==================================================
    // INT07 - AISLAMIENTO DE AGENDAS
    // ==================================================

    @Test
    @DisplayName("INT07 - Mostrar únicamente la agenda autorizada")
    void int07SeparaAgendasPorMedico() throws Exception {

        var primero = habilitarHueco(MEDICO);

        var segundo = habilitarHueco(OTRO_MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> assertEquals(
                List.of(primero.idHueco()),
                ids(tablaAgenda())));

        cerrarSesion();

        iniciarSesion(DNI_OTRO_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> assertEquals(
                List.of(segundo.idHueco()),
                ids(tablaAgenda())));
    }

    // ==================================================
    // INT08 - CIERRE DE SESIÓN
    // ==================================================

    @Test
    @DisplayName("INT08 - Impedir consultas después de cerrar sesión")
    void int08ImpideConsultasTrasCerrarSesion()
            throws Exception {

        crearSolicitud();

        habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        consultarAgenda();

        var acceso = acceso();

        cerrarSesion();

        assertThrows(
                IllegalStateException.class,
                acceso.contrato()::consultarSolicitudes);

        assertThrows(
                IllegalStateException.class,
                () -> acceso.contrato()
                        .consultarAgendaDisponible(FECHA));

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());

            assertTrue(botonVisible(MENU).isEmpty());

            assertFalse(
                    botonConsulta(
                            CONSULTAR_SOLICITUDES)
                            .isEnabled());

            assertFalse(
                    botonConsulta(CONSULTAR_AGENDA)
                            .isEnabled());
        });
    }

    // ==================================================
    // INT09 - CONSULTAS DE SOLO LECTURA
    // ==================================================

    @Test
    @DisplayName("INT09 - Las consultas conservan el estado observable")
    void int09NoModificaDatos() throws Exception {

        var solicitud = crearSolicitud();

        var ocupado = habilitarHueco(MEDICO);

        administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                ocupado.idHueco());

        var disponible =
                administrativa.agendas()
                        .habilitarHuecoAgenda(
                                MEDICO,
                                FECHA,
                                LocalTime.of(11, 0),
                                LocalTime.of(11, 30));

        var agendaAntes =
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA);

        var citasAntes =
                administrativa.citas()
                        .consultarCitasPorPaciente(PACIENTE);

        var pacienteAntes =
                administrativa.pacientes()
                        .consultarPaciente(PACIENTE);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        var solicitudesAntes =
                acceso().contrato().consultarSolicitudes();

        for (int i = 0; i < 3; i++) {

            consultarSolicitudes();

            consultarAgenda();

            comprobarSolicitudes(
                    List.of(solicitud.idSolicitud()),
                    SolicitudPrueba.CITADA);

            enEdt(() -> assertEquals(
                    List.of(disponible.idHueco()),
                    ids(tablaAgenda())));
        }

        assertEquals(
                solicitudesAntes,
                acceso().contrato().consultarSolicitudes());

        assertEquals(
                agendaAntes,
                administrativa.agendas()
                        .consultarAgendaDiaria(MEDICO, FECHA));

        assertEquals(
                citasAntes,
                administrativa.citas()
                        .consultarCitasPorPaciente(PACIENTE));

        assertEquals(
                pacienteAntes,
                administrativa.pacientes()
                        .consultarPaciente(PACIENTE));
    }

    // ==================================================
    // INT10 - CU07
    // ==================================================

    @Test
    @DisplayName("INT10 - Visualizar solicitudes de seguimiento periódico")
    void int10VisualizaSeguimientoPeriodico()
            throws Exception {

        try (var seguimiento =
                ComposicionCitasAdministrativas
                        .enMemoriaConSeguimientoPeriodico(
                                () -> sesiones
                                        .admitirMedico(
                                                referenciaMedico)
                                        .flatMap(
                                            ConsultaSolicitudesAgendasClienteIntegracionTest
                                                ::resolver),
                                TIPO::equals,
                                sesiones,
                                ConsultaSolicitudesAgendasClienteIntegracionTest
                                        ::resolver,
                                RELOJ,
                                Duration.ofSeconds(1))) {

            var flujoSeguimiento =
                    seguimiento.citasConSesiones();

            registrarPaciente(
                    flujoSeguimiento.administrativa());

            var datos = new DatosPrescripcionSeguimientoDto(
                    PACIENTE,
                    TIPO,
                    "Control de seguimiento",
                    "Justificación sintética",
                    PrioridadDto.ORDINARIO,
                    FECHA,
                    1,
                    UnidadPeriodicidadDto.DIAS,
                    1);

            var prescripcion =
                    seguimiento
                            .seguimientoPeriodico(
                                    referenciaMedico)
                            .prescribirSeguimientoPeriodico(
                                    datos);

            String idEsperado =
                    "SOL-SEG-"
                    + prescripcion.idPrescripcion()
                    + "-1";

            montarCliente(flujoSeguimiento);

            iniciarSesion(DNI_MEDICO);

            abrirConsulta();

            consultarSolicitudes();

            comprobarSolicitudes(
                    List.of(idEsperado),
                    SolicitudPrueba.PENDIENTE_CITACION);

            cerrarSesion();
        }
    }

    // ==================================================
    // INT11 - CU10
    // ==================================================

    @Test
    @DisplayName("INT11 - Visualizar el estado actualizado mediante CU10")
    void int11VisualizaSolicitudRealizada()
            throws Exception {

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        var cita = administrativa.citas().asignarCita(
                solicitud.idSolicitud(),
                hueco.idHueco());

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.CITADA);

        var realizacion = flujo
                .conRealizacionPruebas(
                        ConsultaSolicitudesAgendasClienteIntegracionTest
                                ::resolver,
                        codigo -> TIPO.equals(codigo)
                                ? Optional.of(
                                        new TipoPruebaCatalogo(
                                                ModalidadPrueba.TAC,
                                                "Descripción sintética"))
                                : Optional.empty(),
                        RELOJ)
                .realizacionPruebas(referenciaMedico);

        var citaRealizable =
                realizacion.consultarCitas(FECHA)
                        .getFirst();

        assertEquals(
                cita.idCita(),
                citaRealizable.idCita());

        var datos = new DatosRealizacionPruebaDto(
                citaRealizable.idCita(),
                citaRealizable.idHueco(),
                citaRealizable.fechaProgramada(),
                null);

        var registro =
                realizacion.registrarRealizacion(datos);

        assertFalse(registro.idPrueba().isBlank());

        consultarSolicitudes();

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.REALIZADA);
    }

    // ==================================================
    // INT12 - AGENDA VACÍA
    // ==================================================

    @Test
    @DisplayName("INT12 - Mostrar correctamente una agenda vacía")
    void int12VisualizaAgendaVacia() throws Exception {

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarAgenda();

        enEdt(() -> {

            assertTrue(ids(tablaAgenda()).isEmpty());

            assertTrue(existeMensaje(
                    "No hay huecos disponibles "
                    + "para la fecha indicada."));
        });
    }

    // ==================================================
    // INT13 - SOLICITUDES VACÍAS
    // ==================================================

    @Test
    @DisplayName("INT13 - Mostrar correctamente una lista de solicitudes vacía")
    void int13VisualizaSolicitudesVacias()
            throws Exception {

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(existeMensaje(
                    "No se han encontrado solicitudes."));
        });
    }

    // ==================================================
    // INT14 - CAMBIO DE SESIÓN
    // ==================================================

    @Test
    @DisplayName("INT14 - Evitar mostrar datos de una sesión anterior")
    void int14LimpiaDatosEntreSesiones()
            throws Exception {

        crearSolicitud();

        habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        consultarAgenda();

        enEdt(() -> {

            assertFalse(ids(tablaSolicitudes()).isEmpty());

            assertFalse(ids(tablaAgenda()).isEmpty());
        });

        cerrarSesion();

        iniciarSesion(DNI_OTRO_MEDICO);

        abrirConsulta();

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());
        });

        consultarSolicitudes();

        consultarAgenda();

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());
        });
    }

    // ==================================================
    // INT15 - FALLO EXTERNO
    // ==================================================

    @Test
    @DisplayName("INT15 - Gestionar errores del resolutor de identidad")
    void int15GestionaFalloResolutor()
            throws Exception {

        var solicitud = crearSolicitud();

        var hueco = habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        consultarAgenda();

        falloResolutor.set(true);

        consultarSolicitudes();

        consultarAgenda();

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());

            assertTrue(existeMensaje(ERROR_SOLICITUDES));

            assertTrue(existeMensaje(ERROR_AGENDA));

            assertTrue(
                    botonConsulta(CONSULTAR_SOLICITUDES)
                            .isEnabled());

            assertTrue(
                    botonConsulta(CONSULTAR_AGENDA)
                            .isEnabled());
        });

        falloResolutor.set(false);

        consultarSolicitudes();

        consultarAgenda();

        comprobarSolicitudes(
                List.of(solicitud.idSolicitud()),
                SolicitudPrueba.PENDIENTE_CITACION);

        enEdt(() -> assertEquals(
                List.of(hueco.idHueco()),
                ids(tablaAgenda())));
    }

    // ==================================================
    // INT16 - NAVEGACIÓN CU00
    // ==================================================

    @Test
    @DisplayName("INT16 - Integrar la navegación común de CU00")
    void int16ReutilizaNavegacionComun()
            throws Exception {

        crearSolicitud();

        iniciarSesion(DNI_MEDICO);

        enEdt(() -> {

            assertTrue(botonVisible(MENU).isPresent());

            assertTrue(botonVisible(
                    "Solicitar prueba diagnóstica")
                    .isPresent());
        });

        abrirConsulta();

        consultarSolicitudes();

        pulsar(VOLVER);

        enEdt(() -> {

            assertTrue(botonVisible(MENU).isPresent());

            assertFalse(visibleEnTarjeta(vista));

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());

            assertEquals("", vista.leerFecha());
        });

        abrirConsulta();

        enEdt(() -> {

            assertTrue(visibleEnTarjeta(vista));

            assertTrue(ids(tablaSolicitudes()).isEmpty());
        });

        cerrarSesion();

        enEdt(() -> {

            assertTrue(visibleEnTarjeta(inicio));

            assertTrue(botonVisible(MENU).isEmpty());
        });
    }

    // ==================================================
    // INT17 - REVOCACIÓN DESDE EL SERVIDOR
    // ==================================================

    @Test
    @DisplayName("INT17 - Gestionar la revocación de una sesión desde el servidor")
    void int17GestionaSesionRevocada()
            throws Exception {

        crearSolicitud();

        habilitarHueco(MEDICO);

        iniciarSesion(DNI_MEDICO);

        abrirConsulta();

        consultarSolicitudes();

        consultarAgenda();

        var acceso = acceso();

        sesiones.cerrarSesion(acceso.referencia());

        consultarSolicitudes();

        consultarAgenda();

        enEdt(() -> {

            assertTrue(ids(tablaSolicitudes()).isEmpty());

            assertTrue(ids(tablaAgenda()).isEmpty());

            assertTrue(existeMensaje(ERROR_SOLICITUDES));

            assertTrue(existeMensaje(ERROR_AGENDA));

            assertTrue(visibleEnTarjeta(vista));
        });

        assertThrows(
                IllegalStateException.class,
                acceso.contrato()::consultarSolicitudes);

        assertThrows(
                IllegalStateException.class,
                () -> acceso.contrato()
                        .consultarAgendaDisponible(FECHA));

        cerrarSesion();
    }

    // ==================================================
    // MÉTODOS AUXILIARES DEL SERVIDOR
    // ==================================================

    private String abrirSesionServidor(String dni) {

        return sesiones.abrirSesion(dni, CLAVE)
                .orElseThrow()
                .referencia();
    }

    private static void registrarPaciente(
            ComposicionCitasAdministrativas composicion) {

        composicion.pacientes().darAltaPaciente(
                PACIENTE,
                new DatosPacienteDto(
                        "Nombre",
                        "Prueba",
                        LocalDate.of(1990, 1, 1),
                        "600000001",
                        "cu08@example.test"));
    }

    private SolicitudPruebaDto crearSolicitud() {

        return administrativa.solicitudes()
                .solicitarPruebaDiagnostica(
                        new DatosSolicitudPruebaDto(
                                PACIENTE,
                                TIPO,
                                "Indicación sintética",
                                "Justificación sintética",
                                PrioridadDto.ORDINARIO));
    }

    private HuecoAgendaDto habilitarHueco(String idMedico) {

        return administrativa.agendas()
                .habilitarHuecoAgenda(
                        idMedico,
                        FECHA,
                        INICIO,
                        FIN);
    }

    private AccesoCu08 acceso() {

        var acceso = accesoEmitido.get();

        assertNotNull(
                acceso,
                "CU00 debe vincular la sesión a CU08");

        return acceso;
    }

    // ==================================================
    // MÉTODOS AUXILIARES DEL CLIENTE
    // ==================================================

    private void iniciarSesion(String dni)
            throws Exception {

        accesoEmitido.set(null);

        enEdt(() -> {

            assertTrue(visibleEnTarjeta(inicio));

            componentes(inicio, JTextField.class)
                    .filter(campo ->
                            !(campo instanceof JPasswordField))
                    .findFirst()
                    .orElseThrow()
                    .setText(dni);

            componentes(inicio, JPasswordField.class)
                    .findFirst()
                    .orElseThrow()
                    .setText(CLAVE);

            pulsarEnEdt(ENTRAR);
        });

        esperarEnEdt(
                "el área médica",
                () -> botonVisible(MENU).isPresent());

        acceso();
    }

    private void abrirConsulta() throws Exception {

        pulsar(MENU);

        enEdt(() -> {

            assertTrue(visibleEnTarjeta(vista));

            assertTrue(
                    botonConsulta(CONSULTAR_SOLICITUDES)
                            .isEnabled());
        });
    }

    private void cerrarSesion() throws Exception {

        pulsar(SALIR);

        esperarEnEdt(
                "el regreso al inicio de sesión",
                () -> visibleEnTarjeta(inicio)
                        && botonVisible(ENTRAR)
                                .filter(JButton::isEnabled)
                                .isPresent());
    }

    private void consultarSolicitudes()
            throws Exception {

        enEdt(() -> {

            pestanas().setSelectedIndex(0);

            pulsarEnEdt(CONSULTAR_SOLICITUDES);

            assertFalse(
                    botonConsulta(CONSULTAR_SOLICITUDES)
                            .isEnabled());
        });

        esperarFinConsulta();
    }

    private void consultarAgenda()
            throws Exception {

        enEdt(() -> {

            pestanas().setSelectedIndex(1);

            componentes(vista, JTextField.class)
                    .findFirst()
                    .orElseThrow()
                    .setText(FECHA.toString());

            pulsarEnEdt(CONSULTAR_AGENDA);

            assertFalse(
                    botonConsulta(CONSULTAR_AGENDA)
                            .isEnabled());
        });

        esperarFinConsulta();
    }

    private void esperarFinConsulta()
            throws Exception {

        esperarEnEdt(
                "la finalización de la consulta",
                () -> botonConsulta(CONSULTAR_SOLICITUDES)
                            .isEnabled()
                        && botonConsulta(CONSULTAR_AGENDA)
                            .isEnabled());
    }

    private void comprobarSolicitudes(
            List<String> esperadas,
            String estado) throws Exception {

        enEdt(() -> {

            assertEquals(
                    esperadas,
                    ids(tablaSolicitudes()));

            for (int fila = 0;
                    fila < tablaSolicitudes().getRowCount();
                    fila++) {

                assertEquals(
                        estado,
                        tablaSolicitudes()
                                .getValueAt(fila, 1));
            }
        });
    }

    private JTabbedPane pestanas() {

        return componentes(vista, JTabbedPane.class)
                .findFirst().orElseThrow();
    }

    private JTable tablaSolicitudes() {

        return componentes(vista, JTable.class)
                .filter(tabla -> tabla.getColumnCount() == 2)
                .findFirst().orElseThrow();
    }

    private JTable tablaAgenda() {

        return componentes(vista, JTable.class)
                .filter(tabla -> tabla.getColumnCount() == 4)
                .findFirst().orElseThrow();
    }

    private JButton botonConsulta(String texto) {

        return componentes(vista, JButton.class)
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst().orElseThrow();
    }

    private boolean existeMensaje(String mensaje) {

        return componentes(vista, JLabel.class)
                .anyMatch(etiqueta ->
                        mensaje.equals(etiqueta.getText()));
    }

    private void pulsar(String texto) throws Exception {

        enEdt(() -> pulsarEnEdt(texto));
    }

    private void pulsarEnEdt(String texto) {

        JButton boton = botonVisible(texto)
                .orElseThrow(() ->
                        new AssertionError(
                                "Botón visible: " + texto));

        assertTrue(boton.isEnabled(), texto);

        boton.doClick(0);
    }

    private Optional<JButton> botonVisible(String texto) {

        return componentes(raiz, JButton.class)
                .filter(boton ->
                        texto.equals(boton.getText()))
                .filter(this::visibleEnTarjeta)
                .findFirst();
    }

    private boolean visibleEnTarjeta(Component componente) {

        for (Component actual = componente;
                actual != null && actual.isVisible();
                actual = actual.getParent()) {

            if (actual == raiz) {
                return true;
            }
        }

        return false;
    }

    private static <T extends Component>
            Stream<T> componentes(
                    Container panel, Class<T> tipo) {

        return Arrays.stream(panel.getComponents())
                .flatMap(componente ->
                        componente instanceof Container hijo
                                ? Stream.concat(
                                        Stream.of(componente),
                                        componentes(hijo, tipo))
                                : Stream.of(componente))
                .filter(tipo::isInstance)
                .map(tipo::cast);
    }

    private static List<String> ids(JTable tabla) {

        List<String> resultado = new ArrayList<>();

        for (int fila = 0;
                fila < tabla.getRowCount();
                fila++) {

            resultado.add(
                    (String) tabla.getValueAt(fila, 0));
        }

        return resultado;
    }

    // ==================================================
    // SINCRONIZACIÓN CON EL EDT
    // ==================================================

    private static void enEdt(Runnable accion)
            throws Exception {

        ejecutarEnEdt(() -> {

            accion.run();

            return null;
        });
    }

    private static <T> T ejecutarEnEdt(Callable<T> accion)
            throws Exception {

        var tarea = new FutureTask<>(accion);

        SwingUtilities.invokeLater(tarea);

        try {

            return tarea.get(
                    ESPERA_SEGUNDOS,
                    TimeUnit.SECONDS);

        } catch (java.util.concurrent.ExecutionException fallo) {

            if (fallo.getCause() instanceof AssertionError error) {

                throw error;
            }

            throw fallo;

        } finally {

            tarea.cancel(false);
        }
    }

    private static void esperarEnEdt(
            String esperado,
            BooleanSupplier condicion)
            throws Exception {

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

            terminada.get(
                    ESPERA_SEGUNDOS,
                    TimeUnit.SECONDS);

        } catch (java.util.concurrent.TimeoutException fallo) {

            throw new AssertionError(
                    "No se observó " + esperado,
                    fallo);

        } finally {

            enEdt(reloj::stop);
        }
    }

    private record AccesoCu08(
            String referencia,
            ConsultaSolicitudesAgendas contrato) {
    }
}