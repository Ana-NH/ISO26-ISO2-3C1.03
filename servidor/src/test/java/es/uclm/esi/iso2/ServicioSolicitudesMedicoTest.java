package es.uclm.esi.iso2;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicioSolicitudesMedicoTest {

    private RepositorioSolicitudesMock repositorio;
    private ServicioSolicitudesMedico servicio;

    @BeforeEach
    void prepararServicio() {
        repositorio = new RepositorioSolicitudesMock();
        servicio = new ServicioSolicitudesMedico(repositorio);
    }

    @Test
    void constructorConRepositorioNuloLanzaExcepcion() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new ServicioSolicitudesMedico(null));
    }

    @ParameterizedTest(name = "{0}, {1}, {2}, {3}")
    @MethodSource("datosValidosPrioridades")
    void solicitarPruebaConPrioridadesYDatosValidosRegistraSolicitud(
            String dni,
            String medico,
            String codigo,
            Prioridad prioridad) {
        int cantidadInicial = repositorio.consultarPorMedico(medico).size();
        SolicitudPrueba solicitud = servicio.solicitarPruebaDiagnostica(
                dni, medico, codigo, "Indicación válida",
                "Justificación válida", prioridad);

        // Comprobar
        assertNotNull(solicitud);
        assertTrue(solicitud.getIdSolicitud().startsWith("SOL-"));
        assertEquals(dni, solicitud.getDniPaciente());
        assertEquals(medico, solicitud.getIdMedico());
        assertEquals(codigo, solicitud.getCodigoTipoPrueba());
        assertEquals("Indicación válida", solicitud.getIndicacionClinica());
        assertEquals("Justificación válida", solicitud.getJustificacion());
        assertEquals(prioridad, solicitud.getPrioridad());
        assertEquals("PENDIENTE_CITACION", solicitud.getEstado());
        assertNotNull(solicitud.getFechaSolicitud());
        var guardadas = repositorio.consultarPorMedico(medico);
        assertEquals(cantidadInicial + 1, guardadas.size());
        assertTrue(guardadas.stream()
                .anyMatch(guardada -> solicitud.getIdSolicitud().equals(guardada.getIdSolicitud())));
    }

    @ParameterizedTest
    @MethodSource("datosLongitudesLimite")
    void solicitarPruebaConLongitudesLimiteAceptaSolicitud(
            String medico, String indicacion, String justificacion) {
        // Preparar
        // Ejecutar
        SolicitudPrueba solicitud = servicio.solicitarPruebaDiagnostica(
                "12345678A", medico, "RX-TORAX",
                indicacion, justificacion, Prioridad.ORDINARIO);

        // Comprobar
        assertEquals(medico, solicitud.getIdMedico());
        assertEquals(indicacion, solicitud.getIndicacionClinica());
        assertEquals(justificacion, solicitud.getJustificacion());
    }

    @ParameterizedTest
    @MethodSource("parametrosTextoInvalidos")
    void solicitarPruebaConParametrosObligatoriosInvalidosLanzaExcepcion(
            String dni,
            String medico,
            String codigo,
            String indicacion,
            String justificacion) {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.solicitarPruebaDiagnostica(
                        dni, medico, codigo, indicacion, justificacion,
                        Prioridad.ORDINARIO));
    }

    @Test
    void solicitarPruebaConPrioridadNulaLanzaExcepcion() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX",
                        "Indicación", "Justificación", null));
    }

    @ParameterizedTest
    @MethodSource("pacientePruebaFormatoInvalidos")
    void solicitarPruebaConPacienteOPruebaNoRegistradosOFormatoInexactoLanzaExcepcion(
            String dni, String codigo) {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.solicitarPruebaDiagnostica(
                        dni, "MED-001", codigo, "Indicación", "Justificación",
                        Prioridad.ORDINARIO));
    }

    @Test
    void solicitarPruebaDuplicadaGeneraIdentificadoresDistintos() {
        // Preparar
        // Ejecutar
        SolicitudPrueba primera = servicio.solicitarPruebaDiagnostica(
                "12345678A", "MED-DUP", "RX-TORAX",
                "Indicación", "Justificación", Prioridad.ORDINARIO);
        SolicitudPrueba segunda = servicio.solicitarPruebaDiagnostica(
                "12345678A", "MED-DUP", "RX-TORAX",
                "Indicación", "Justificación", Prioridad.ORDINARIO);

        // Comprobar
        assertNotEquals(primera.getIdSolicitud(), segunda.getIdSolicitud());
        assertEquals(2,
                servicio.consultarSolicitudesPorMedico("MED-DUP").size());
    }

    @ParameterizedTest(name = "{0} debe devolver {1} solicitudes")
    @MethodSource("medicosConSolicitudes")
    void consultarSolicitudesPorMedicoExistenteYSinResultados(
            String idMedico, int cantidadEsperada) {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes =
                servicio.consultarSolicitudesPorMedico(idMedico);

        // Comprobar
        assertEquals(cantidadEsperada, solicitudes.size());
        assertTrue(solicitudes.stream().allMatch(solicitud -> idMedico.equals(solicitud.getIdMedico())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MED-003", "med-001", " MED-001 "})
    void consultarSolicitudesPorMedicoSinCoincidenciaDevuelveListaVacia(
            String idMedico) {
        // Preparar
        // Ejecutar
        List<SolicitudPrueba> solicitudes =
                servicio.consultarSolicitudesPorMedico(idMedico);

        // Comprobar
        assertTrue(solicitudes.isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void consultarSolicitudesConIdMedicoInvalidoLanzaExcepcion(
            String idMedico) {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarSolicitudesPorMedico(idMedico));
    }

    @Test
    void operacionesAnteFalloDeRepositorioLanzanExcepcionControlada() {
        var solicitudesIniciales = repositorio.consultarPorMedico("MED-001");
        repositorio.setSimularFallo(true);

        var falloAlta = assertThrows(IllegalStateException.class,
                () -> servicio.solicitarPruebaDiagnostica(
                        "12345678A", "MED-001", "RX-TORAX",
                        "Indicación", "Justificación", Prioridad.ORDINARIO));
        var falloConsulta = assertThrows(IllegalStateException.class,
                () -> servicio.consultarSolicitudesPorMedico("MED-001"));
        assertEquals("No fue posible registrar la solicitud de prueba.", falloAlta.getMessage());
        assertEquals("No fue posible consultar las solicitudes del médico.", falloConsulta.getMessage());
        assertNotNull(falloAlta.getCause());
        assertNotNull(falloConsulta.getCause());

        repositorio.setSimularFallo(false);
        assertEquals(solicitudesIniciales, servicio.consultarSolicitudesPorMedico("MED-001"));
        var registrada = servicio.solicitarPruebaDiagnostica(
                "12345678A", "MED-001", "RX-TORAX", "Indicación", "Justificación", Prioridad.ORDINARIO);
        assertEquals(solicitudesIniciales.size() + 1, servicio.consultarSolicitudesPorMedico("MED-001").size());
        assertTrue(repositorio.existeSolicitud(registrada.getIdSolicitud()));
    }

    @Test
    void generaOtroIdentificadorCuandoElRepositorioIndicaUnaColision() {
        List<String> candidatos = new ArrayList<>();
        var repositorioConColision = new RepositorioSolicitudesMock() {
            @Override
            public boolean existeSolicitud(String idSolicitud) {
                candidatos.add(idSolicitud);
                return candidatos.size() == 1 || super.existeSolicitud(idSolicitud);
            }
        };
        var servicioConColision = new ServicioSolicitudesMedico(repositorioConColision);
        var iniciales = repositorioConColision.consultarPorMedico("MED-001");

        var registrada = servicioConColision.solicitarPruebaDiagnostica(
                "12345678A", "MED-001", "RX-TORAX", "Indicación", "Justificación", Prioridad.ORDINARIO);

        var guardadas = repositorioConColision.consultarPorMedico("MED-001");
        assertEquals(2, candidatos.size());
        assertNotEquals(candidatos.getFirst(), registrada.getIdSolicitud());
        assertEquals(candidatos.getLast(), registrada.getIdSolicitud());
        assertEquals(iniciales.size() + 1, guardadas.size());
        assertFalse(guardadas.stream()
                .anyMatch(solicitud -> candidatos.getFirst().equals(solicitud.getIdSolicitud())));
        assertTrue(guardadas.stream()
                .anyMatch(solicitud -> registrada.getIdSolicitud().equals(solicitud.getIdSolicitud())));
    }

    private static Stream<Arguments> datosValidosPrioridades() {
        return Stream.of(
                Arguments.of("12345678A", "MED-001", "RX-TORAX",
                        Prioridad.URGENTE),
                Arguments.of("87654321B", "MED-002", "TAC-CRANEAL",
                        Prioridad.PREFERENTE),
                Arguments.of("12345678A", "MED-001", "TAC-CRANEAL",
                        Prioridad.ORDINARIO),
                Arguments.of("87654321B", "MED-002", "TAC-CRANEAL",
                        Prioridad.URGENTE),
                Arguments.of("12345678A", "MED-001", "RX-TORAX",
                        Prioridad.PREFERENTE),
                Arguments.of("87654321B", "MED-002", "RX-TORAX",
                        Prioridad.ORDINARIO));
    }

    private static Stream<Arguments> datosLongitudesLimite() {
        return Stream.of(
                Arguments.of("M", "A", "B"),
                Arguments.of("M".repeat(500),
                        "I".repeat(500),
                        "J".repeat(500)));
    }

    private static Stream<Arguments> parametrosTextoInvalidos() {
        String validoDni = "12345678A";
        String validoMedico = "MED-001";
        String validoCodigo = "RX-TORAX";
        String validoIndicacion = "Indicación";
        String validoJustificacion = "Justificación";

        return Stream.of(
                Arguments.of(null, validoMedico, validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, null, validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, null,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        null, validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        validoIndicacion, null),
                Arguments.of("", validoMedico, validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, "", validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, "",
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        "", validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        validoIndicacion, ""),
                Arguments.of("   ", validoMedico, validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, "   ", validoCodigo,
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, "   ",
                        validoIndicacion, validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        "   ", validoJustificacion),
                Arguments.of(validoDni, validoMedico, validoCodigo,
                        validoIndicacion, "   "));
    }

    private static Stream<Arguments> pacientePruebaFormatoInvalidos() {
        return Stream.of(
                Arguments.of("00000000T", "RX-TORAX"),
                Arguments.of("12345678A", "PRUEBA-NO-EXISTE"),
                Arguments.of(" 12345678A ", "RX-TORAX"),
                Arguments.of("12345678A", "rx-torax"));
    }

    private static Stream<Arguments> medicosConSolicitudes() {
        return Stream.of(
                Arguments.of("MED-001", 2),
                Arguments.of("MED-002", 1));
    }
}
