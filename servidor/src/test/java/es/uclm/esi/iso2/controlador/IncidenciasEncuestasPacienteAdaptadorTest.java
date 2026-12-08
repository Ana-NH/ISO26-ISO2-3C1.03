
package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.EstadoIncidencia;
import es.uclm.esi.iso2.Incidencia;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.persistencia.RepositorioEncuestasEnMemoria;
import es.uclm.esi.iso2.persistencia.RepositorioIncidenciasEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

@DisplayName("CU04 - Adaptador de incidencias y encuestas")
class IncidenciasEncuestasPacienteAdaptadorTest {

    private static final String PACIENTE = "12345678A";
    private static final String OTRO_PACIENTE = "99999999X";
    private static final String MEDICO = "11111111H";
    private static final String ADMINISTRATIVO = "22222222J";
    private static final String ADMINISTRADOR = "33333333P";

    private static final String CONTRASENA = "clave-prueba";

    private static final Instant INSTANTE =
            Instant.parse("2026-12-08T10:00:00Z");

    private static final LocalDateTime FECHA =
            LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);

    private static final Clock RELOJ =
            Clock.fixed(INSTANTE, ZoneOffset.UTC);

    private RepositorioIncidenciasEnMemoria incidencias;
    private RepositorioEncuestasEnMemoria encuestas;

    private ServicioIncidenciasEncuestasPaciente servicio;
    private ServicioSesiones sesiones;

    private AtomicLong nanoTiempo;

    @BeforeEach
    void preparar() {
        incidencias = new RepositorioIncidenciasEnMemoria();
        encuestas = new RepositorioEncuestasEnMemoria();

        servicio = new ServicioIncidenciasEncuestasPaciente(
                incidencias, encuestas, RELOJ);

        nanoTiempo = new AtomicLong(0);

        // Simulación exclusiva de la dependencia externa SSO.
        AutenticacionSSO autenticacion = (dni, contrasena) -> {

            if (!CONTRASENA.equals(contrasena) || dni == null) {
                return null;
            }

            return switch (dni) {
                case PACIENTE, OTRO_PACIENTE -> Rol.PACIENTE;
                case MEDICO -> Rol.MEDICO;
                case ADMINISTRATIVO -> Rol.ADMINISTRATIVO;
                case ADMINISTRADOR -> Rol.ADMINISTRADOR;
                default -> null;
            };
        };

        sesiones = new ServicioSesiones(
                autenticacion,
                RELOJ,
                nanoTiempo::get,
                new SecureRandom(),
                Duration.ofMinutes(30),
                Duration.ofHours(8));
    }

    private String abrirSesion(String dni) {
        return sesiones.abrirSesion(dni, CONTRASENA)
                .orElseThrow()
                .referencia();
    }

    private IncidenciasEncuestasPacienteAdaptador crearAdaptador(
            String referencia) {

        return new IncidenciasEncuestasPacienteAdaptador(
                servicio, sesiones, referencia);
    }

    private IncidenciasEncuestasPacienteAdaptador autenticar(
            String dni) {

        return crearAdaptador(abrirSesion(dni));
    }

    private enum Operacion {
    REGISTRAR_INCIDENCIA,
    CONSULTAR_INCIDENCIAS,
    REGISTRAR_ENCUESTA,
    CONSULTAR_ENCUESTAS
}

    private void comprobarOperacionDenegada(
            IncidenciasEncuestasPacienteAdaptador adaptador,
            Operacion operacion) {

        switch (operacion) {
            case REGISTRAR_INCIDENCIA ->
                assertThrows(SecurityException.class,
                        () -> adaptador.registrarIncidencia(
                                "Incidencia de prueba"));

            case CONSULTAR_INCIDENCIAS ->
                assertThrows(SecurityException.class,
                        adaptador::consultarIncidencias);

            case REGISTRAR_ENCUESTA ->
                assertThrows(SecurityException.class,
                        () -> adaptador.registrarEncuesta(
                                3, "Comentario de prueba"));

            case CONSULTAR_ENCUESTAS ->
                assertThrows(SecurityException.class,
                        adaptador::consultarEncuestas);
    }
}

    @Test
    @DisplayName("AU-01 - Registrar incidencia como paciente autenticado")
    void registrarIncidenciaAutorizada() {
        // Preparar
        var adaptador = autenticar(PACIENTE);
        String descripcion = "Retraso en recepción";

        // Ejecutar
        IncidenciaDto resultado =
                adaptador.registrarIncidencia(descripcion);

        // Comprobar
        assertNotNull(resultado);
        assertEquals("INC-001", resultado.idIncidencia());
        assertEquals(descripcion, resultado.descripcion());
        assertEquals(FECHA, resultado.fechaRegistro());
        assertEquals(EstadoIncidenciaDto.ABIERTA,
                resultado.estado());

        assertEquals(1,
                incidencias.consultarPorPaciente(PACIENTE).size());

        assertEquals(PACIENTE,
                incidencias.consultarPorPaciente(PACIENTE)
                        .getFirst().getDniPaciente());
    }

    @Test
    @DisplayName("AU-02 - Consultar incidencias como paciente autenticado")
    void consultarIncidenciasAutorizadas() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        IncidenciaDto primera =
                adaptador.registrarIncidencia("Primera incidencia");

        IncidenciaDto segunda =
                adaptador.registrarIncidencia("Segunda incidencia");

        // Ejecutar
        List<IncidenciaDto> resultado =
                adaptador.consultarIncidencias();

        // Comprobar
        assertEquals(2, resultado.size());
        assertEquals(List.of(primera, segunda), resultado);
    }

    @Test
    @DisplayName("AU-03 - Registrar encuesta como paciente autenticado")
    void registrarEncuestaAutorizada() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        // Ejecutar
        EncuestaSatisfaccionDto resultado =
                adaptador.registrarEncuesta(5, "Buen servicio");

        // Comprobar
        assertNotNull(resultado);
        assertEquals("ENC-001", resultado.idEncuesta());
        assertEquals(5, resultado.puntuacion());
        assertEquals("Buen servicio", resultado.comentario());
        assertEquals(FECHA, resultado.fechaEnvio());

        assertEquals(1,
                encuestas.consultarPorPaciente(PACIENTE).size());

        assertEquals(PACIENTE,
                encuestas.consultarPorPaciente(PACIENTE)
                        .getFirst().getDniPaciente());
    }

    @Test
    @DisplayName("AU-04 - Consultar encuestas como paciente autenticado")
    void consultarEncuestasAutorizadas() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        EncuestaSatisfaccionDto primera =
                adaptador.registrarEncuesta(1, "Mejorable");

        EncuestaSatisfaccionDto segunda =
                adaptador.registrarEncuesta(5, "");

        // Ejecutar
        List<EncuestaSatisfaccionDto> resultado =
                adaptador.consultarEncuestas();

        // Comprobar
        assertEquals(2, resultado.size());
        assertEquals(List.of(primera, segunda), resultado);
    }

    @ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-05 - Denegar operaciones al médico")
void denegarMedico(Operacion operacion) {
    // Preparar
    var adaptador = autenticar(MEDICO);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-06 - Denegar operaciones al administrativo")
void denegarAdministrativo(Operacion operacion) {
    // Preparar
    var adaptador = autenticar(ADMINISTRATIVO);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-07 - Denegar operaciones al administrador")
void denegarAdministrador(Operacion operacion) {
    // Preparar
    var adaptador = autenticar(ADMINISTRADOR);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-08 - Denegar operaciones con referencia nula")
void denegarReferenciaNula(Operacion operacion) {
    // Preparar
    var adaptador = crearAdaptador(null);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-09 - Denegar operaciones con referencia inexistente")
void denegarReferenciaInexistente(Operacion operacion) {
    // Preparar
    String referencia = "A".repeat(43);
    var adaptador = crearAdaptador(referencia);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-10 - Denegar operaciones con referencia malformada")
void denegarReferenciaMalformada(Operacion operacion) {
    // Preparar
    var adaptador = crearAdaptador("referencia-invalida");

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-11 - Denegar operaciones tras revocar la sesión")
void denegarSesionRevocada(Operacion operacion) {
    // Preparar
    String referencia = abrirSesion(PACIENTE);
    var adaptador = crearAdaptador(referencia);

    adaptador.consultarIncidencias();
    sesiones.cerrarSesion(referencia);

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-12 - Denegar operaciones al alcanzar el límite de inactividad")
void denegarSesionCaducadaPorInactividad(Operacion operacion) {
    // Preparar
    var adaptador = autenticar(PACIENTE);

    nanoTiempo.set(Duration.ofMinutes(30).toNanos());

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

@ParameterizedTest(name = "{0}")
@EnumSource(Operacion.class)
@DisplayName("AU-13 - Denegar operaciones al alcanzar la vida absoluta")
void denegarSesionCaducadaPorVidaAbsoluta(Operacion operacion) {
    // Preparar
    var adaptador = autenticar(PACIENTE);

    for (int minuto = 15; minuto < 480; minuto += 15) {
        nanoTiempo.set(
                Duration.ofMinutes(minuto).toNanos());

        assertDoesNotThrow(
                () -> adaptador.consultarIncidencias());
    }

    nanoTiempo.set(Duration.ofHours(8).toNanos());

    // Ejecutar y comprobar
    comprobarOperacionDenegada(adaptador, operacion);
}

    @Test
    @DisplayName("AU-14 - Comprobar autorización antes de validar la descripción")
    void comprobarAutorizacionAntesDeDescripcion() {
        // Preparar
        var adaptador = crearAdaptador(null);

        // Ejecutar y comprobar
        assertThrows(SecurityException.class,
                () -> adaptador.registrarIncidencia(null));
    }

    @Test
    @DisplayName("AU-15 - Comprobar autorización antes de validar la puntuación")
    void comprobarAutorizacionAntesDePuntuacion() {
        // Preparar
        var adaptador = crearAdaptador(null);

        // Ejecutar y comprobar
        assertThrows(SecurityException.class,
                () -> adaptador.registrarEncuesta(0, ""));
    }

    @Test
    @DisplayName("AU-16 - Aislar las incidencias de dos pacientes")
    void aislarIncidenciasDePacientes() {
        // Preparar
        var primero = autenticar(PACIENTE);
        var segundo = autenticar(OTRO_PACIENTE);

        IncidenciaDto incidenciaPrimero =
                primero.registrarIncidencia("Incidencia paciente A");

        IncidenciaDto incidenciaSegundo =
                segundo.registrarIncidencia("Incidencia paciente B");

        // Ejecutar
        List<IncidenciaDto> resultadoPrimero =
                primero.consultarIncidencias();

        List<IncidenciaDto> resultadoSegundo =
                segundo.consultarIncidencias();

        // Comprobar
        assertEquals(List.of(incidenciaPrimero),
                resultadoPrimero);

        assertEquals(List.of(incidenciaSegundo),
                resultadoSegundo);

        assertFalse(resultadoPrimero.contains(incidenciaSegundo));
        assertFalse(resultadoSegundo.contains(incidenciaPrimero));
    }

    @Test
    @DisplayName("AU-17 - Aislar las encuestas de dos pacientes")
    void aislarEncuestasDePacientes() {
        // Preparar
        var primero = autenticar(PACIENTE);
        var segundo = autenticar(OTRO_PACIENTE);

        EncuestaSatisfaccionDto encuestaPrimero =
                primero.registrarEncuesta(5, "Paciente A");

        EncuestaSatisfaccionDto encuestaSegundo =
                segundo.registrarEncuesta(1, "Paciente B");

        // Ejecutar
        List<EncuestaSatisfaccionDto> resultadoPrimero =
                primero.consultarEncuestas();

        List<EncuestaSatisfaccionDto> resultadoSegundo =
                segundo.consultarEncuestas();

        // Comprobar
        assertEquals(List.of(encuestaPrimero),
                resultadoPrimero);

        assertEquals(List.of(encuestaSegundo),
                resultadoSegundo);

        assertFalse(resultadoPrimero.contains(encuestaSegundo));
        assertFalse(resultadoSegundo.contains(encuestaPrimero));
    }

    @Test
    @DisplayName("AU-18 - Rechazar descripción incorrecta con sesión válida")
    void rechazarDescripcionIncorrecta() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarIncidencia(null)),

                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarIncidencia("")),

                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarIncidencia("   "))
        );

        assertTrue(
                incidencias.consultarPorPaciente(PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("AU-19 - Rechazar encuesta incorrecta con sesión válida")
    void rechazarEncuestaIncorrecta() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarEncuesta(0, "")),

                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarEncuesta(6, "")),

                () -> assertThrows(IllegalArgumentException.class,
                        () -> adaptador.registrarEncuesta(3, null))
        );

        assertTrue(
                encuestas.consultarPorPaciente(PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("AU-20 - Impedir modificar la lista de incidencias DTO")
    void impedirModificarListaIncidencias() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        adaptador.registrarIncidencia("Incidencia de prueba");

        // Ejecutar
        List<IncidenciaDto> resultado =
                adaptador.consultarIncidencias();

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1, adaptador.consultarIncidencias().size());
    }

    @Test
    @DisplayName("AU-21 - Impedir modificar la lista de encuestas DTO")
    void impedirModificarListaEncuestas() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        adaptador.registrarEncuesta(3, "Comentario");

        // Ejecutar
        List<EncuestaSatisfaccionDto> resultado =
                adaptador.consultarEncuestas();

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1, adaptador.consultarEncuestas().size());
    }

    @Test
    @DisplayName("AU-22 - Convertir correctamente el estado EN_REVISION")
    void convertirEstadoEnRevision() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        Incidencia incidencia = new Incidencia(
                "INC-001", PACIENTE, "Incidencia en revisión", FECHA);

        incidencia.actualizarEstado(EstadoIncidencia.EN_REVISION);

        incidencias.guardar(incidencia);

        // Ejecutar
        IncidenciaDto resultado =
                adaptador.consultarIncidencias().getFirst();

        // Comprobar
        assertEquals("INC-001", resultado.idIncidencia());
        assertEquals(EstadoIncidenciaDto.EN_REVISION,
                resultado.estado());
    }

    @Test
    @DisplayName("AU-23 - Convertir correctamente el estado RESUELTA")
    void convertirEstadoResuelta() {
        // Preparar
        var adaptador = autenticar(PACIENTE);

        Incidencia incidencia = new Incidencia(
                "INC-001", PACIENTE, "Incidencia resuelta", FECHA);

        incidencia.actualizarEstado(EstadoIncidencia.RESUELTA);

        incidencias.guardar(incidencia);

        // Ejecutar
        IncidenciaDto resultado =
                adaptador.consultarIncidencias().getFirst();

        // Comprobar
        assertEquals("INC-001", resultado.idIncidencia());
        assertEquals(EstadoIncidenciaDto.RESUELTA,
                resultado.estado());
    }

    @Test
    @DisplayName("AU-24 - Rechazar un servicio de negocio nulo")
    void rechazarServicioNulo() {
        // Preparar
        String referencia = abrirSesion(PACIENTE);

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new IncidenciasEncuestasPacienteAdaptador(
                        null, sesiones, referencia));
    }

    @Test
    @DisplayName("AU-25 - Rechazar un servicio de sesiones nulo")
    void rechazarServicioSesionesNulo() {
        // Preparar
        String referencia = abrirSesion(PACIENTE);

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new IncidenciasEncuestasPacienteAdaptador(
                        servicio, null, referencia));
    }

    @Test
    @DisplayName("AU-26 - No almacenar incidencias de sesiones no autorizadas")
    void impedirAlmacenamientoIncidenciaNoAutorizada() {
        // Preparar
        var autorizado = autenticar(PACIENTE);
        var noAutorizado = autenticar(MEDICO);

        IncidenciaDto original =
                autorizado.registrarIncidencia("Incidencia original");

        // Ejecutar
        assertThrows(SecurityException.class,
                () -> noAutorizado.registrarIncidencia(
                        "Incidencia no autorizada"));

        // Comprobar
        assertEquals(List.of(original),
                autorizado.consultarIncidencias());

        assertTrue(
                incidencias.consultarPorPaciente(MEDICO).isEmpty());

        IncidenciaDto siguiente =
                autorizado.registrarIncidencia("Nueva incidencia");

        assertEquals("INC-002", siguiente.idIncidencia());
    }

    @Test
    @DisplayName("AU-27 - No almacenar encuestas de sesiones no autorizadas")
    void impedirAlmacenamientoEncuestaNoAutorizada() {
        // Preparar
        var autorizado = autenticar(PACIENTE);
        var noAutorizado = autenticar(MEDICO);

        EncuestaSatisfaccionDto original =
                autorizado.registrarEncuesta(5, "Encuesta original");

        // Ejecutar
        assertThrows(SecurityException.class,
                () -> noAutorizado.registrarEncuesta(
                        1, "Encuesta no autorizada"));

        // Comprobar
        assertEquals(List.of(original),
                autorizado.consultarEncuestas());

        assertTrue(
                encuestas.consultarPorPaciente(MEDICO).isEmpty());

        EncuestaSatisfaccionDto siguiente =
                autorizado.registrarEncuesta(3, "Nueva encuesta");

        assertEquals("ENC-002", siguiente.idEncuesta());
    }
}
