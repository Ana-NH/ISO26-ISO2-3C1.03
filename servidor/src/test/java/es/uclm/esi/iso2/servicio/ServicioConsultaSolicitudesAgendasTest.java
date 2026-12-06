package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ServicioConsultaSolicitudesAgendasTest {

    private static final String MEDICO = "MED-CU08-001";
    private static final String OTRO_MEDICO = "MED-CU08-002";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 6);

    private RepositorioSolicitudesMock repositorioSolicitudes;
    private RepositorioAgendasMedicos repositorioAgendas;

    private ServicioSolicitudesMedico servicioSolicitudes;
    private GestionAgendasMedicosImpl servicioAgendas;

    private ServicioConsultaSolicitudesAgendas servicio;

    @BeforeEach
    void preparar() {

        repositorioSolicitudes = new RepositorioSolicitudesMock();
        repositorioAgendas = new RepositorioAgendasMedicos();

        servicioSolicitudes =
                new ServicioSolicitudesMedico(repositorioSolicitudes);

        servicioAgendas =
                new GestionAgendasMedicosImpl(repositorioAgendas);

        servicio = new ServicioConsultaSolicitudesAgendas(
                servicioSolicitudes, servicioAgendas);
    }

    // =====================================================
    // CONSULTA DE SOLICITUDES
    // =====================================================

    @ParameterizedTest(name = "{0}")
    @MethodSource("estadosSolicitudes")
    @DisplayName("S01 a S03 Consulta solicitudes en distintos estados")
    void consultaSolicitudesPorEstado(
            String caso, String estado) {

        // Preparar
        SolicitudPrueba solicitud =
                crearSolicitud(MEDICO, estado);

        // Ejecutar
        List<SolicitudPrueba> resultado =
                servicio.consultarSolicitudes(MEDICO);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        solicitud.getIdSolicitud(),
                        resultado.getFirst().getIdSolicitud()),

                () -> assertEquals(
                        estado,
                        resultado.getFirst().getEstado()),

                () -> assertEquals(
                        MEDICO,
                        resultado.getFirst().getIdMedico()));
    }

    @Test
    @DisplayName("S04 Consulta solicitudes con estados diferentes")
    void s04_consultaSolicitudesConEstadosDiferentes() {

        // Preparar
        crearSolicitud(MEDICO, "PENDIENTE_CITACION");
        crearSolicitud(MEDICO, "CITADA");
        crearSolicitud(MEDICO, "REALIZADA");

        // Ejecutar
        List<SolicitudPrueba> resultado =
                servicio.consultarSolicitudes(MEDICO);

        // Comprobar
        assertEquals(3, resultado.size());

        Set<String> estados = resultado.stream()
                .map(SolicitudPrueba::getEstado)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("PENDIENTE_CITACION",
                        "CITADA", "REALIZADA"),
                estados);
    }

    @Test
    @DisplayName("S05 Médico sin solicitudes")
    void s05_consultaMedicoSinSolicitudes() {

        // Preparar

        // Ejecutar
        List<SolicitudPrueba> resultado =
                servicio.consultarSolicitudes(MEDICO);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("S06 Solo devuelve solicitudes del médico indicado")
    void s06_consultaSolicitudesDeUnSoloMedico() {

        // Preparar
        SolicitudPrueba propia =
                crearSolicitud(MEDICO, "PENDIENTE_CITACION");

        crearSolicitud(OTRO_MEDICO, "CITADA");

        // Ejecutar
        List<SolicitudPrueba> resultado =
                servicio.consultarSolicitudes(MEDICO);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        propia.getIdSolicitud(),
                        resultado.getFirst().getIdSolicitud()),

                () -> assertEquals(
                        MEDICO,
                        resultado.getFirst().getIdMedico()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("identificadoresSolicitudesInvalidos")
    @DisplayName("S07 a S09 Rechaza identificadores inválidos")
    void rechazaIdentificadorSolicitudesInvalido(
            String caso, String idMedico) {

        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarSolicitudes(idMedico),
                caso);
    }

    @Test
    @DisplayName("S10 Controla errores técnicos de solicitudes")
    void s10_controlaErrorTecnicoSolicitudes() {

        // Preparar
        repositorioSolicitudes.setSimularFallo(true);

        // Ejecutar
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> servicio.consultarSolicitudes(MEDICO));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        "No se han podido consultar las solicitudes.",
                        error.getMessage()),

                () -> assertNotNull(error.getCause()));
    }

    // =====================================================
    // CONSULTA DE AGENDAS DISPONIBLES
    // =====================================================

    @ParameterizedTest(name = "{0}")
    @MethodSource("estadosHuecos")
    @DisplayName("A01 a A03 Filtra los huecos según su estado")
    void consultaHuecosSegunEstado(
            String caso,
            EstadoHueco estado,
            int cantidadEsperada) {

        // Preparar
        crearHueco("H001", MEDICO, FECHA, 9, estado);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertEquals(cantidadEsperada, resultado.size());

        if (cantidadEsperada == 1) {
            assertAll(
                    () -> assertEquals(
                            "H001",
                            resultado.getFirst().getIdHueco()),

                    () -> assertEquals(
                            EstadoHueco.DISPONIBLE,
                            resultado.getFirst().getEstado()));
        }
    }

    @Test
    @DisplayName("A04 Solo devuelve huecos disponibles")
    void a04_filtraHuecosConEstadosDiferentes() {

        // Preparar
        crearHueco("H001", MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", MEDICO, FECHA,
                10, EstadoHueco.OCUPADO);

        crearHueco("H003", MEDICO, FECHA,
                11, EstadoHueco.BLOQUEADO);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        "H001",
                        resultado.getFirst().getIdHueco()),

                () -> assertEquals(
                        EstadoHueco.DISPONIBLE,
                        resultado.getFirst().getEstado()));
    }

    @Test
    @DisplayName("A05 Consulta una agenda vacía")
    void a05_consultaAgendaVacia() {

        // Preparar

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("A06 Solo devuelve huecos del médico indicado")
    void a06_consultaAgendaDeUnSoloMedico() {

        // Preparar
        crearHueco("H001", MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", OTRO_MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        "H001",
                        resultado.getFirst().getIdHueco()),

                () -> assertEquals(
                        MEDICO,
                        resultado.getFirst().getIdMedico()));
    }

    @Test
    @DisplayName("A07 Solo devuelve huecos de la fecha indicada")
    void a07_consultaAgendaDeUnaFecha() {

        // Preparar
        crearHueco("H001", MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", MEDICO, FECHA.plusDays(1),
                9, EstadoHueco.DISPONIBLE);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        "H001",
                        resultado.getFirst().getIdHueco()),

                () -> assertEquals(
                        FECHA,
                        resultado.getFirst().getFecha()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("parametrosAgendaInvalidos")
    @DisplayName("A08 a A11 Rechaza parámetros inválidos")
    void rechazaParametrosAgendaInvalidos(
            String caso, String idMedico, LocalDate fecha) {

        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarAgendaDisponible(
                        idMedico, fecha),
                caso);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fechasAlternativas")
    @DisplayName("A12 y A13 Consulta fechas anteriores y posteriores")
    void consultaFechasAlternativas(
            String caso, LocalDate fecha) {

        // Preparar
        crearHueco("H001", MEDICO, fecha,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", MEDICO, FECHA,
                10, EstadoHueco.DISPONIBLE);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, fecha);

        // Comprobar
        assertEquals(1, resultado.size());

        assertAll(
                () -> assertEquals(
                        "H001",
                        resultado.getFirst().getIdHueco()),

                () -> assertEquals(
                        fecha,
                        resultado.getFirst().getFecha()));
    }

    @Test
    @DisplayName("A14 Controla errores técnicos de agendas")
    void a14_controlaErrorTecnicoAgenda() {

        // Preparar
        GestionAgendasMedicosImpl agendasConFallo =
                new GestionAgendasMedicosImpl(repositorioAgendas) {

                    @Override
                    public List<HuecoAgenda> consultarAgendaDiaria(
                            String idMedico, LocalDate fecha) {

                        throw new IllegalStateException(
                                "Fallo técnico simulado");
                    }
                };

        ServicioConsultaSolicitudesAgendas servicioConFallo =
                new ServicioConsultaSolicitudesAgendas(
                        servicioSolicitudes, agendasConFallo);

        // Ejecutar
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> servicioConFallo.consultarAgendaDisponible(
                        MEDICO, FECHA));

        // Comprobar
        assertAll(
                () -> assertEquals(
                        "No se ha podido consultar la agenda.",
                        error.getMessage()),

                () -> assertNotNull(error.getCause()));
    }

    @Test
    @DisplayName("A15 Devuelve varios huecos disponibles")
    void a15_consultaVariosHuecosDisponibles() {

        // Preparar
        crearHueco("H001", MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", MEDICO, FECHA,
                10, EstadoHueco.DISPONIBLE);

        // Ejecutar
        List<HuecoAgenda> resultado =
                servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        assertEquals(2, resultado.size());

        Set<String> identificadores = resultado.stream()
                .map(HuecoAgenda::getIdHueco)
                .collect(Collectors.toSet());

        assertEquals(Set.of("H001", "H002"), identificadores);

        assertTrue(resultado.stream().allMatch(
                hueco -> hueco.getEstado()
                        == EstadoHueco.DISPONIBLE));
    }

    // =====================================================
    // CASOS ESPECIALES
    // =====================================================

    @Test
    @DisplayName("CE01 Rechaza servicio de solicitudes nulo")
    void ce01_rechazaServicioSolicitudesNulo() {

        // Ejecutar / Comprobar
        assertThrows(NullPointerException.class,
                () -> new ServicioConsultaSolicitudesAgendas(
                        null, servicioAgendas));
    }

    @Test
    @DisplayName("CE02 Rechaza servicio de agendas nulo")
    void ce02_rechazaServicioAgendasNulo() {

        // Ejecutar / Comprobar
        assertThrows(NullPointerException.class,
                () -> new ServicioConsultaSolicitudesAgendas(
                        servicioSolicitudes, null));
    }

    @Test
    @DisplayName("CE03 Controla una lista de solicitudes nula")
    void ce03_controlaListaSolicitudesNula() {

        // Preparar
        ServicioSolicitudesMedico solicitudesConFallo =
                new ServicioSolicitudesMedico(repositorioSolicitudes) {

                    @Override
                    public List<SolicitudPrueba>
                            consultarSolicitudesPorMedico(
                                    String idMedico) {
                        return null;
                    }
                };

        ServicioConsultaSolicitudesAgendas servicioConFallo =
                new ServicioConsultaSolicitudesAgendas(
                        solicitudesConFallo, servicioAgendas);

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> servicioConFallo.consultarSolicitudes(MEDICO));
    }

    @Test
    @DisplayName("CE03 Controla una lista de huecos nula")
    void ce03_controlaListaAgendaNula() {

        // Preparar
        GestionAgendasMedicosImpl agendasConFallo =
                new GestionAgendasMedicosImpl(repositorioAgendas) {

                    @Override
                    public List<HuecoAgenda> consultarAgendaDiaria(
                            String idMedico, LocalDate fecha) {
                        return null;
                    }
                };

        ServicioConsultaSolicitudesAgendas servicioConFallo =
                new ServicioConsultaSolicitudesAgendas(
                        servicioSolicitudes, agendasConFallo);

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> servicioConFallo.consultarAgendaDisponible(
                        MEDICO, FECHA));
    }

    @Test
    @DisplayName("CE08 Las consultas repetidas no modifican los datos")
    void ce08_consultasNoModificanDatos() {

        // Preparar
        SolicitudPrueba solicitud =
                crearSolicitud(MEDICO, "CITADA");

        crearHueco("H001", MEDICO, FECHA,
                9, EstadoHueco.DISPONIBLE);

        crearHueco("H002", MEDICO, FECHA,
                10, EstadoHueco.OCUPADO);

        // Ejecutar
        servicio.consultarSolicitudes(MEDICO);
        servicio.consultarAgendaDisponible(MEDICO, FECHA);

        servicio.consultarSolicitudes(MEDICO);
        servicio.consultarAgendaDisponible(MEDICO, FECHA);

        // Comprobar
        List<SolicitudPrueba> solicitudes =
                servicioSolicitudes.consultarSolicitudesPorMedico(
                        MEDICO);

        List<HuecoAgenda> huecos =
                servicioAgendas.consultarAgendaDiaria(MEDICO, FECHA);

        assertEquals(1, solicitudes.size());
        assertEquals(2, huecos.size());

        assertAll(
                () -> assertEquals(
                        solicitud.getIdSolicitud(),
                        solicitudes.getFirst().getIdSolicitud()),

                () -> assertEquals(
                        "CITADA",
                        solicitudes.getFirst().getEstado()),

                () -> assertTrue(huecos.stream().anyMatch(
                        hueco -> "H001".equals(hueco.getIdHueco())
                                && hueco.getEstado()
                                == EstadoHueco.DISPONIBLE)),

                () -> assertTrue(huecos.stream().anyMatch(
                        hueco -> "H002".equals(hueco.getIdHueco())
                                && hueco.getEstado()
                                == EstadoHueco.OCUPADO)));
    }

    // =====================================================
    // DATOS PARA PRUEBAS PARAMETRIZADAS
    // =====================================================

    private static Stream<Arguments> estadosSolicitudes() {

        return Stream.of(
                Arguments.of("S01", "PENDIENTE_CITACION"),
                Arguments.of("S02", "CITADA"),
                Arguments.of("S03", "REALIZADA"));
    }

    private static Stream<Arguments>
            identificadoresSolicitudesInvalidos() {

        return Stream.of(
                Arguments.of("S07", null),
                Arguments.of("S08", ""),
                Arguments.of("S09", "   "));
    }

    private static Stream<Arguments> estadosHuecos() {

        return Stream.of(
                Arguments.of("A01", EstadoHueco.DISPONIBLE, 1),
                Arguments.of("A02", EstadoHueco.OCUPADO, 0),
                Arguments.of("A03", EstadoHueco.BLOQUEADO, 0));
    }

    private static Stream<Arguments> parametrosAgendaInvalidos() {

        return Stream.of(
                Arguments.of("A08", MEDICO, null),
                Arguments.of("A09", null, FECHA),
                Arguments.of("A10", "", FECHA),
                Arguments.of("A11", "   ", FECHA));
    }

    private static Stream<Arguments> fechasAlternativas() {

        return Stream.of(
                Arguments.of("A12", FECHA.minusDays(1)),
                Arguments.of("A13", FECHA.plusDays(1)));
    }

    // =====================================================
    // MÉTODOS AUXILIARES
    // =====================================================

    private SolicitudPrueba crearSolicitud(
            String idMedico, String estado) {

        SolicitudPrueba solicitud =
                servicioSolicitudes.solicitarPruebaDiagnostica(
                        "12345678A",
                        idMedico,
                        "RX-TORAX",
                        "Indicación de prueba",
                        "Justificación de prueba",
                        Prioridad.ORDINARIO);

        solicitud.setEstado(estado);

        repositorioSolicitudes.actualizar(solicitud);

        return solicitud;
    }

    private void crearHueco(
            String idHueco,
            String idMedico,
            LocalDate fecha,
            int hora,
            EstadoHueco estado) {

        HuecoAgenda hueco = new HuecoAgenda(
                idHueco,
                idMedico,
                fecha,
                LocalTime.of(hora, 0),
                LocalTime.of(hora, 30));

        hueco.setEstado(estado);

        repositorioAgendas.guardar(hueco);
    }
}