package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.ServicioConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.servicio.ServicioSesiones;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConsultaSolicitudesAgendasAdaptadorTest {

    private static final String DNI = "12345678A";
    private static final String MEDICO = "MED-CU08-001";
    private static final String AGENDA = "AGE-CU08-001";

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 6);

    private AtomicLong tiempo;
    private ServicioSesiones sesiones;

    private RepositorioSolicitudesMock repositorioSolicitudes;
    private RepositorioAgendasMedicos repositorioAgendas;

    private ServicioSolicitudesMedico servicioSolicitudes;
    private GestionAgendasMedicosImpl servicioAgendas;
    private ServicioConsultaSolicitudesAgendas servicio;

    private ResolutorIdentidadConsulta resolutor;
    private String referencia;

    @BeforeEach
    void preparar() {

        tiempo = new AtomicLong(0);

        sesiones = new ServicioSesiones(
                (dni, contrasena) -> switch (contrasena) {
                    case "medico" -> Rol.MEDICO;
                    case "paciente" -> Rol.PACIENTE;
                    case "administrativo" -> Rol.ADMINISTRATIVO;
                    default -> null;
                },
                Clock.systemUTC(),
                tiempo::get,
                new SecureRandom(),
                Duration.ofMinutes(30),
                Duration.ofHours(8));

        repositorioSolicitudes =
                new RepositorioSolicitudesMock();

        repositorioAgendas =
                new RepositorioAgendasMedicos();

        servicioSolicitudes =
                new ServicioSolicitudesMedico(
                        repositorioSolicitudes);

        servicioAgendas =
                new GestionAgendasMedicosImpl(
                        repositorioAgendas);

        servicio = new ServicioConsultaSolicitudesAgendas(
                servicioSolicitudes, servicioAgendas);

        resolutor = crearResolutor(
                Optional.of(MEDICO),
                Optional.of(AGENDA));

        referencia = abrirSesion("medico");
    }

    // =====================================================
    // CONSULTAS AUTORIZADAS
    // =====================================================

    @Test
    @DisplayName("AD01 Consulta solicitudes con autorización")
    void ad01_consultaSolicitudesAutorizada() {

        // Preparar
        SolicitudPrueba solicitud = crearSolicitud(MEDICO);

        // Ejecutar
        List<SolicitudPruebaDto> resultado =
                crearAdaptador().consultarSolicitudes();

        // Comprobar
        assertEquals(1, resultado.size());

        assertEquals(
                new SolicitudPruebaDto(
                        solicitud.getIdSolicitud(),
                        solicitud.getEstado()),
                resultado.getFirst());
    }

    @Test
    @DisplayName("AD02 Consulta agenda con autorización")
    void ad02_consultaAgendaAutorizada() {

        // Preparar
        crearHueco("H001", AGENDA);

        // Ejecutar
        List<HuecoAgendaDto> resultado =
                crearAdaptador().consultarAgendaDisponible(FECHA);

        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("H001", resultado.getFirst().idHueco());

        assertEquals(
                EstadoHuecoDto.DISPONIBLE,
                resultado.getFirst().estado());
    }

    // =====================================================
    // SESIONES Y ROLES
    // =====================================================

    @Test
    @DisplayName("AD03 Rechaza una referencia de sesión nula")
    void ad03_rechazaReferenciaNula() {

        // Preparar
        referencia = null;

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "referencia-incorrecta",
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
    })
    @DisplayName("AD04 Rechaza referencias de sesión incorrectas")
    void ad04_rechazaReferenciaIncorrecta(String valor) {

        // Preparar
        referencia = valor;

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @Test
    @DisplayName("AD05 Rechaza una sesión revocada")
    void ad05_rechazaSesionRevocada() {

        // Preparar
        sesiones.cerrarSesion(referencia);

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @Test
    @DisplayName("AD06 Rechaza una sesión caducada")
    void ad06_rechazaSesionCaducada() {

        // Preparar
        tiempo.addAndGet(
                Duration.ofMinutes(30).toNanos());

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @Test
    @DisplayName("AD07 Rechaza el acceso de un paciente")
    void ad07_rechazaPaciente() {

        // Preparar
        referencia = abrirSesion("paciente");

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @Test
    @DisplayName("AD08 Rechaza el acceso de un administrativo")
    void ad08_rechazaAdministrativo() {

        // Preparar
        referencia = abrirSesion("administrativo");

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    // =====================================================
    // AUTORIZACIÓN E IDENTIDAD
    // =====================================================

    @Test
    @DisplayName("AD09 Médico sin autorización de solicitudes")
    void ad09_rechazaConsultaSolicitudesNoAutorizada() {

        // Preparar
        resolutor = crearResolutor(
                Optional.empty(),
                Optional.of(AGENDA));

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> crearAdaptador().consultarSolicitudes());

        assertTrue(
                crearAdaptador()
                        .consultarAgendaDisponible(FECHA)
                        .isEmpty());
    }

    @Test
    @DisplayName("AD10 Médico sin autorización de agendas")
    void ad10_rechazaConsultaAgendaNoAutorizada() {

        // Preparar
        resolutor = crearResolutor(
                Optional.of(MEDICO),
                Optional.empty());

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> crearAdaptador()
                        .consultarAgendaDisponible(FECHA));

        assertTrue(
                crearAdaptador().consultarSolicitudes().isEmpty());
    }

    @Test
    @DisplayName("AD11 Rechaza una identidad profesional vacía")
    void ad11_rechazaIdentidadProfesionalVacia() {

        // Preparar
        resolutor = crearResolutor(
                Optional.of(""),
                Optional.of(AGENDA));

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> crearAdaptador().consultarSolicitudes());
    }

    @Test
    @DisplayName("AD12 Rechaza una identidad de agenda en blanco")
    void ad12_rechazaIdentidadAgendaEnBlanco() {

        // Preparar
        resolutor = crearResolutor(
                Optional.of(MEDICO),
                Optional.of("   "));

        // Ejecutar / Comprobar
        assertThrows(IllegalStateException.class,
                () -> crearAdaptador()
                        .consultarAgendaDisponible(FECHA));
    }

    @Test
    @DisplayName("AD13 Controla una respuesta nula del resolutor")
    void ad13_controlaResolutorNulo() {

        // Preparar
        resolutor = crearResolutor(null, null);

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    @Test
    @DisplayName("AD14 Controla un error técnico del resolutor")
    void ad14_controlaErrorTecnicoResolutor() {

        // Preparar
        resolutor = new ResolutorIdentidadConsulta() {

            @Override
            public Optional<String> resolverIdMedicoSolicitudes(
                    String dniAutenticado) {

                throw new IllegalStateException(
                        "Fallo técnico simulado");
            }

            @Override
            public Optional<String> resolverIdMedicoAgenda(
                    String dniAutenticado) {

                throw new IllegalStateException(
                        "Fallo técnico simulado");
            }
        };

        // Ejecutar / Comprobar
        comprobarAccesoDenegado(crearAdaptador());
    }

    // =====================================================
    // VALIDACIÓN Y RESULTADOS
    // =====================================================

    @Test
    @DisplayName("AD15 Rechaza una fecha nula")
    void ad15_rechazaFechaNula() {

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> crearAdaptador()
                        .consultarAgendaDisponible(null));
    }

    @Test
    @DisplayName("AD16 Devuelve una lista vacía de solicitudes")
    void ad16_consultaSinSolicitudes() {

        // Ejecutar
        List<SolicitudPruebaDto> resultado =
                crearAdaptador().consultarSolicitudes();

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("AD17 Devuelve una lista vacía de huecos")
    void ad17_consultaSinHuecos() {

        // Ejecutar
        List<HuecoAgendaDto> resultado =
                crearAdaptador().consultarAgendaDisponible(FECHA);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("AD18 Utiliza el identificador profesional y no el DNI")
    void ad18_utilizaIdentidadProfesional() {

        // Preparar
        SolicitudPrueba propia = crearSolicitud(MEDICO);

        crearSolicitud(DNI);
        crearSolicitud("OTRO-MEDICO");

        // Ejecutar
        List<SolicitudPruebaDto> resultado =
                crearAdaptador().consultarSolicitudes();

        // Comprobar
        assertEquals(1, resultado.size());

        assertEquals(
                propia.getIdSolicitud(),
                resultado.getFirst().idSolicitud());
    }

    @Test
    @DisplayName("AD19 Utiliza la identidad autorizada de agenda")
    void ad19_utilizaIdentidadAgenda() {

        // Preparar
        crearHueco("H001", AGENDA);
        crearHueco("H002", DNI);
        crearHueco("H003", MEDICO);

        // Ejecutar
        List<HuecoAgendaDto> resultado =
                crearAdaptador().consultarAgendaDisponible(FECHA);

        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("H001", resultado.getFirst().idHueco());
        assertEquals(AGENDA, resultado.getFirst().idMedico());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Solicitudes", "Agenda"})
    @DisplayName("AD20 Controla errores técnicos del servicio")
    void ad20_controlaErrorTecnicoServicio(String operacion) {

        // Preparar
        servicio = crearServicioConFallo();

        // Ejecutar
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> ejecutarConsulta(
                        crearAdaptador(), operacion));

        // Comprobar
        assertNotNull(error.getCause());
    }

    @Test
    @DisplayName("AD21 Comprueba la sesión en cada consulta")
    void ad21_rechazaConsultasTrasRevocacion() {

        // Preparar
        crearSolicitud(MEDICO);
        crearHueco("H001", AGENDA);

        ConsultaSolicitudesAgendasAdaptador adaptador =
                crearAdaptador();

        // Ejecutar / Comprobar
        assertEquals(
                1, adaptador.consultarSolicitudes().size());

        assertEquals(
                1, adaptador.consultarAgendaDisponible(FECHA).size());

        sesiones.cerrarSesion(referencia);

        comprobarAccesoDenegado(adaptador);
    }

    @Test
    @DisplayName("AD22 Convierte correctamente la solicitud a DTO")
    void ad22_convierteSolicitudDto() {

        // Preparar
        SolicitudPrueba solicitud = crearSolicitud(MEDICO);

        solicitud.setEstado("CITADA");
        repositorioSolicitudes.actualizar(solicitud);

        // Ejecutar
        SolicitudPruebaDto dto =
                crearAdaptador()
                        .consultarSolicitudes().getFirst();

        // Comprobar
        assertAll(
                () -> assertEquals(
                        solicitud.getIdSolicitud(),
                        dto.idSolicitud()),

                () -> assertEquals("CITADA", dto.estado()));
    }

    @Test
    @DisplayName("AD23 Convierte correctamente el hueco a DTO")
    void ad23_convierteHuecoDto() {

        // Preparar
        crearHueco("H001", AGENDA);

        // Ejecutar
        HuecoAgendaDto dto =
                crearAdaptador()
                        .consultarAgendaDisponible(FECHA)
                        .getFirst();

        // Comprobar
        assertAll(
                () -> assertEquals("H001", dto.idHueco()),
                () -> assertEquals(AGENDA, dto.idMedico()),
                () -> assertEquals(FECHA, dto.fecha()),
                () -> assertEquals(
                        LocalTime.of(9, 0), dto.horaInicio()),
                () -> assertEquals(
                        LocalTime.of(9, 30), dto.horaFin()),
                () -> assertEquals(
                        EstadoHuecoDto.DISPONIBLE, dto.estado()));
    }

    // =====================================================
    // CASOS ESPECIALES DEL CONSTRUCTOR
    // =====================================================

    @Test
    @DisplayName("Rechaza dependencias nulas del adaptador")
    void rechazaDependenciasNulas() {

        assertAll(
                () -> assertThrows(
                        NullPointerException.class,
                        () -> new ConsultaSolicitudesAgendasAdaptador(
                                null, sesiones, resolutor, referencia)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> new ConsultaSolicitudesAgendasAdaptador(
                                servicio, null, resolutor, referencia)),

                () -> assertThrows(
                        NullPointerException.class,
                        () -> new ConsultaSolicitudesAgendasAdaptador(
                                servicio, sesiones, null, referencia)));
    }

    // =====================================================
    // EACH-USE
    // =====================================================

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosEachUse")
    @DisplayName("Cobertura Each-Use del CU08")
    void coberturaEachUse(
            String caso,
            String operacion,
            boolean sesionValida,
            boolean autorizado,
            String datos) {

        comprobarCombinacion(
                operacion, sesionValida, autorizado, datos);
    }

    private static Stream<Arguments> casosEachUse() {

        return Stream.of(
                Arguments.of("EU01", "Solicitudes",
                        true, true, "Con datos"),

                Arguments.of("EU02", "Agenda",
                        true, true, "Sin datos"),

                Arguments.of("EU03", "Solicitudes",
                        false, true, "Con datos"),

                Arguments.of("EU04", "Agenda",
                        true, false, "Con datos"),

                Arguments.of("EU05", "Solicitudes",
                        true, true, "Error técnico"));
    }

    // =====================================================
    // PAIRWISE
    // =====================================================

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosPairwise")
    @DisplayName("Cobertura Pairwise del CU08")
    void coberturaPairwise(
            String caso,
            String operacion,
            boolean sesionValida,
            boolean autorizado,
            String datos) {

        comprobarCombinacion(
                operacion, sesionValida, autorizado, datos);
    }

    private static Stream<Arguments> casosPairwise() {

        return Stream.of(
                Arguments.of("PW01", "Solicitudes",
                        true, true, "Con datos"),

                Arguments.of("PW02", "Agenda",
                        false, false, "Con datos"),

                Arguments.of("PW03", "Solicitudes",
                        false, false, "Sin datos"),

                Arguments.of("PW04", "Agenda",
                        true, true, "Sin datos"),

                Arguments.of("PW05", "Solicitudes",
                        true, false, "Error técnico"),

                Arguments.of("PW06", "Agenda",
                        false, true, "Error técnico"),

                Arguments.of("PW07", "Solicitudes",
                        true, true, "Error técnico"),

                Arguments.of("PW08", "Agenda",
                        true, true, "Error técnico"),

                Arguments.of("PW09", "Solicitudes",
                        false, true, "Con datos"),

                Arguments.of("PW10", "Agenda",
                        true, false, "Sin datos"),

                Arguments.of("PW11", "Solicitudes",
                        false, true, "Sin datos"),

                Arguments.of("PW12", "Agenda",
                        true, false, "Con datos"));
    }

    @Test
    @DisplayName("La tabla Pairwise cubre las 30 parejas posibles")
    void verificaCoberturaTablaPairwise() {

        Set<List<Object>> parejasEsperadas = new HashSet<>();
        Set<List<Object>> parejasObtenidas = new HashSet<>();

        List<List<?>> factores = List.of(
                List.of("Solicitudes", "Agenda"),
                List.of(true, false),
                List.of(true, false),
                List.of("Con datos", "Sin datos", "Error técnico"));

        // Generar todas las parejas posibles.
        for (int i = 0; i < factores.size(); i++) {

            for (int j = i + 1; j < factores.size(); j++) {

                for (Object primero : factores.get(i)) {

                    for (Object segundo : factores.get(j)) {

                        parejasEsperadas.add(
                                List.of(i, primero, j, segundo));
                    }
                }
            }
        }

        // Obtener las parejas presentes en la tabla.
        casosPairwise().forEach(argumentos -> {

            Object[] valores = argumentos.get();

            for (int i = 1; i < valores.length; i++) {

                for (int j = i + 1; j < valores.length; j++) {

                    parejasObtenidas.add(
                            List.of(
                                    i - 1, valores[i],
                                    j - 1, valores[j]));
                }
            }
        });

        // Comprobar
        assertEquals(30, parejasEsperadas.size());
        assertEquals(parejasEsperadas, parejasObtenidas);
    }

    // =====================================================
    // MÉTODOS AUXILIARES
    // =====================================================

    private String abrirSesion(String contrasena) {

        return sesiones.abrirSesion(DNI, contrasena)
                .orElseThrow()
                .referencia();
    }

    private ConsultaSolicitudesAgendasAdaptador crearAdaptador() {

        return new ConsultaSolicitudesAgendasAdaptador(
                servicio, sesiones, resolutor, referencia);
    }

    private ResolutorIdentidadConsulta crearResolutor(
            Optional<String> identidadSolicitudes,
            Optional<String> identidadAgenda) {

        return new ResolutorIdentidadConsulta() {

            @Override
            public Optional<String> resolverIdMedicoSolicitudes(
                    String dniAutenticado) {

                assertEquals(DNI, dniAutenticado);

                return identidadSolicitudes;
            }

            @Override
            public Optional<String> resolverIdMedicoAgenda(
                    String dniAutenticado) {

                assertEquals(DNI, dniAutenticado);

                return identidadAgenda;
            }
        };
    }

    private SolicitudPrueba crearSolicitud(String idMedico) {

        return servicioSolicitudes.solicitarPruebaDiagnostica(
                DNI,
                idMedico,
                "RX-TORAX",
                "Indicación de prueba",
                "Justificación de prueba",
                Prioridad.ORDINARIO);
    }

    private void crearHueco(String idHueco, String idMedico) {

        repositorioAgendas.guardar(
                new HuecoAgenda(
                        idHueco,
                        idMedico,
                        FECHA,
                        LocalTime.of(9, 0),
                        LocalTime.of(9, 30)));
    }

    private void comprobarAccesoDenegado(
            ConsultaSolicitudesAgendasAdaptador adaptador) {

        assertAll(
                () -> assertThrows(
                        IllegalStateException.class,
                        adaptador::consultarSolicitudes),

                () -> assertThrows(
                        IllegalStateException.class,
                        () -> adaptador
                                .consultarAgendaDisponible(FECHA)));
    }

    private ServicioConsultaSolicitudesAgendas crearServicioConFallo() {

        ServicioSolicitudesMedico solicitudesConFallo =
                new ServicioSolicitudesMedico(repositorioSolicitudes) {

                    @Override
                    public List<SolicitudPrueba>
                            consultarSolicitudesPorMedico(
                                    String idMedico) {

                        throw new IllegalStateException(
                                "Fallo técnico simulado");
                    }
                };

        GestionAgendasMedicosImpl agendasConFallo =
                new GestionAgendasMedicosImpl(repositorioAgendas) {

                    @Override
                    public List<HuecoAgenda> consultarAgendaDiaria(
                            String idMedico, LocalDate fecha) {

                        throw new IllegalStateException(
                                "Fallo técnico simulado");
                    }
                };

        return new ServicioConsultaSolicitudesAgendas(
                solicitudesConFallo, agendasConFallo);
    }

    private List<?> ejecutarConsulta(
            ConsultaSolicitudesAgendasAdaptador adaptador,
            String operacion) {

        return "Solicitudes".equals(operacion)
                ? adaptador.consultarSolicitudes()
                : adaptador.consultarAgendaDisponible(FECHA);
    }

    private void comprobarCombinacion(
            String operacion,
            boolean sesionValida,
            boolean autorizado,
            String datos) {

        // Preparar
        if (!sesionValida) {
            sesiones.cerrarSesion(referencia);
        }

        if (!autorizado) {
            resolutor = crearResolutor(
                    Optional.empty(), Optional.empty());
        }

        if ("Con datos".equals(datos)) {
            crearSolicitud(MEDICO);
            crearHueco("H001", AGENDA);
        }

        if ("Error técnico".equals(datos)) {
            servicio = crearServicioConFallo();
        }

        // Comprobar que no se consulta el servicio
        // cuando la sesión o la autorización no son válidas.
        if (!sesionValida || !autorizado) {

            servicio = new ServicioConsultaSolicitudesAgendas(
                    servicioSolicitudes, servicioAgendas) {

                @Override
                public List<SolicitudPrueba> consultarSolicitudes(
                        String idMedico) {

                    fail("No debe consultar solicitudes sin autorización");

                    return List.of();
                }

                @Override
                public List<HuecoAgenda> consultarAgendaDisponible(
                        String idMedico, LocalDate fecha) {

                    fail("No debe consultar agendas sin autorización");

                    return List.of();
                }
            };
        }

        ConsultaSolicitudesAgendasAdaptador adaptador =
                crearAdaptador();

        // Ejecutar / Comprobar
        if (!sesionValida
                || !autorizado
                || "Error técnico".equals(datos)) {

            assertThrows(
                    IllegalStateException.class,
                    () -> ejecutarConsulta(adaptador, operacion));

        } else {

            List<?> resultado =
                    ejecutarConsulta(adaptador, operacion);

            assertNotNull(resultado);

            int cantidadEsperada =
                    "Con datos".equals(datos) ? 1 : 0;

            assertEquals(cantidadEsperada, resultado.size());
        }
    }
}