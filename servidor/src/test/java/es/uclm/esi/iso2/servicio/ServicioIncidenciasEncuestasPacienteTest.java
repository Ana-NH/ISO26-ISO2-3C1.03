
package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.Incidencia;
import es.uclm.esi.iso2.EncuestaSatisfaccion;
import es.uclm.esi.iso2.EstadoIncidencia;
import es.uclm.esi.iso2.persistencia.RepositorioIncidenciasEnMemoria;
import es.uclm.esi.iso2.persistencia.RepositorioEncuestasEnMemoria;

@DisplayName("CU04 - Servicio de incidencias y encuestas")
class ServicioIncidenciasEncuestasPacienteTest {

    private static final String PACIENTE = "12345678A";
    private static final String OTRO_PACIENTE = "99999999X";
    private static final String SIN_REGISTROS = "11111111H";

    private static final String DESCRIPCION = "Retraso en recepción";
    private static final String COMENTARIO = "Servicio correcto";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-08T10:00:00Z"),
            ZoneOffset.UTC);

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private RepositorioIncidenciasEnMemoria incidencias;
    private RepositorioEncuestasEnMemoria encuestas;
    private ServicioIncidenciasEncuestasPaciente servicio;

    @BeforeEach
    void preparar() {
        incidencias = new RepositorioIncidenciasEnMemoria();
        encuestas = new RepositorioEncuestasEnMemoria();

        servicio = new ServicioIncidenciasEncuestasPaciente(
                incidencias, encuestas, RELOJ);
    }

    // =====================================================
    // REGISTRO DE INCIDENCIAS
    // =====================================================

    @Test
    @DisplayName("CP-01 - Registrar una incidencia válida")
    void registrarIncidenciaValida() {
        // Preparar
        String descripcion = DESCRIPCION;

        // Ejecutar
        Incidencia resultado =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        // Comprobar
        assertEquals("INC-001", resultado.getIdIncidencia());
        assertEquals(PACIENTE, resultado.getDniPaciente());
        assertEquals(descripcion, resultado.getDescripcion());
        assertEquals(EstadoIncidencia.ABIERTA, resultado.getEstado());
        assertEquals(FECHA, resultado.getFechaRegistro());
        assertEquals(1, incidencias.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-02 - Registrar una descripción de un carácter")
    void registrarDescripcionMinima() {
        // Preparar
        String descripcion = "X";

        // Ejecutar
        Incidencia resultado =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        // Comprobar
        assertEquals(descripcion, resultado.getDescripcion());
    }

    @Test
    @DisplayName("CP-03 - Conservar los espacios de la descripción")
    void conservarEspaciosDescripcion() {
        // Preparar
        String descripcion = "  Retraso  ";

        // Ejecutar
        Incidencia resultado =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        // Comprobar
        assertEquals(descripcion, resultado.getDescripcion());
    }

    @Test
    @DisplayName("CP-04 - Rechazar DNI nulo al registrar incidencia")
    void registrarIncidenciaDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-05 - Rechazar DNI vacío al registrar incidencia")
    void registrarIncidenciaDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-06 - Rechazar DNI en blanco al registrar incidencia")
    void registrarIncidenciaDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, DESCRIPCION));
    }

    @Test
    @DisplayName("CP-07 - Rechazar descripción nula")
    void registrarDescripcionNula() {
        // Preparar
        String descripcion = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(
                        PACIENTE, descripcion));
    }

    @Test
    @DisplayName("CP-08 - Rechazar descripción vacía")
    void registrarDescripcionVacia() {
        // Preparar
        String descripcion = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(
                        PACIENTE, descripcion));
    }

    @Test
    @DisplayName("CP-09 - Rechazar descripción en blanco")
    void registrarDescripcionBlanca() {
        // Preparar
        String descripcion = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(
                        PACIENTE, descripcion));
    }

    @Test
    @DisplayName("CP-10 - Asignar identificadores distintos a incidencias iguales")
    void registrarIncidenciasIguales() {
        // Preparar
        String descripcion = DESCRIPCION;

        // Ejecutar
        Incidencia primera =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        Incidencia segunda =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        // Comprobar
        assertEquals("INC-001", primera.getIdIncidencia());
        assertEquals("INC-002", segunda.getIdIncidencia());
        assertNotEquals(primera.getIdIncidencia(),
                segunda.getIdIncidencia());
        assertEquals(2, servicio.consultarIncidencias(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-11 - Obtener la fecha de incidencia del reloj inyectado")
    void registrarIncidenciaFechaCorrecta() {
        // Preparar
        String descripcion = DESCRIPCION;

        // Ejecutar
        Incidencia resultado =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        // Comprobar
        assertEquals(FECHA, resultado.getFechaRegistro());
    }

    @Test
    @DisplayName("CP-12 - No almacenar incidencias con datos incorrectos")
    void incidenciaIncorrectaNoAlmacenada() {
        // Preparar
        String descripcion = "";

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(
                        PACIENTE, descripcion));

        // Comprobar
        assertTrue(incidencias.consultarPorPaciente(PACIENTE).isEmpty());

        Incidencia valida =
                servicio.registrarIncidencia(PACIENTE, DESCRIPCION);

        assertEquals("INC-001", valida.getIdIncidencia());
    }

    @Test
    @DisplayName("CP-13 - Conservar el titular de cada incidencia")
    void registrarIncidenciasPacientesDistintos() {
        // Preparar
        String descripcion = DESCRIPCION;

        // Ejecutar
        Incidencia primera =
                servicio.registrarIncidencia(PACIENTE, descripcion);

        Incidencia segunda =
                servicio.registrarIncidencia(
                        OTRO_PACIENTE, descripcion);

        // Comprobar
        assertEquals(PACIENTE, primera.getDniPaciente());
        assertEquals(OTRO_PACIENTE, segunda.getDniPaciente());
        assertNotEquals(primera.getIdIncidencia(),
                segunda.getIdIncidencia());
    }

    // =====================================================
    // CONSULTA DE INCIDENCIAS
    // =====================================================

    @Test
    @DisplayName("CP-14 - Consultar incidencias existentes")
    void consultarIncidenciasExistentes() {
        // Preparar
        Incidencia primera =
                servicio.registrarIncidencia(PACIENTE, "Primera");

        Incidencia segunda =
                servicio.registrarIncidencia(PACIENTE, "Segunda");

        // Ejecutar
        List<Incidencia> resultado =
                servicio.consultarIncidencias(PACIENTE);

        // Comprobar
        assertEquals(List.of(primera, segunda), resultado);
        assertEquals("Primera", resultado.get(0).getDescripcion());
        assertEquals("Segunda", resultado.get(1).getDescripcion());
    }

    @Test
    @DisplayName("CP-15 - Consultar un paciente sin incidencias")
    void consultarPacienteSinIncidencias() {
        // Preparar
        servicio.registrarIncidencia(PACIENTE, DESCRIPCION);

        // Ejecutar
        List<Incidencia> resultado =
                servicio.consultarIncidencias(SIN_REGISTROS);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("CP-16 - Rechazar consulta de incidencias con DNI nulo")
    void consultarIncidenciasDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarIncidencias(dni));
    }

    @Test
    @DisplayName("CP-17 - Rechazar consulta de incidencias con DNI vacío")
    void consultarIncidenciasDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarIncidencias(dni));
    }

    @Test
    @DisplayName("CP-18 - Rechazar consulta de incidencias con DNI en blanco")
    void consultarIncidenciasDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarIncidencias(dni));
    }

    @Test
    @DisplayName("CP-19 - Consultar únicamente incidencias propias")
    void consultarSoloIncidenciasPropias() {
        // Preparar
        Incidencia propia =
                servicio.registrarIncidencia(PACIENTE, "Propia");

        servicio.registrarIncidencia(OTRO_PACIENTE, "Ajena");

        // Ejecutar
        List<Incidencia> resultado =
                servicio.consultarIncidencias(PACIENTE);

        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals(propia, resultado.getFirst());
        assertEquals(PACIENTE,
                resultado.getFirst().getDniPaciente());
    }

    @Test
    @DisplayName("CP-20 - Impedir la modificación de la lista de incidencias")
    void listaIncidenciasInmutable() {
        // Preparar
        servicio.registrarIncidencia(PACIENTE, DESCRIPCION);

        // Ejecutar
        List<Incidencia> resultado =
                servicio.consultarIncidencias(PACIENTE);

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1, servicio.consultarIncidencias(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-21 - Proteger la incidencia almacenada frente a modificaciones")
    void protegerIncidenciaConsultada() {
        // Preparar
        servicio.registrarIncidencia(PACIENTE, DESCRIPCION);

        Incidencia consultada =
                servicio.consultarIncidencias(PACIENTE).getFirst();

        // Ejecutar
        consultada.actualizarEstado(EstadoIncidencia.RESUELTA);

        // Comprobar
        assertEquals(EstadoIncidencia.RESUELTA, consultada.getEstado());

        assertEquals(EstadoIncidencia.ABIERTA,
                servicio.consultarIncidencias(PACIENTE)
                        .getFirst().getEstado());
    }

    // =====================================================
    // REGISTRO DE ENCUESTAS
    // =====================================================

    @Test
    @DisplayName("CP-22 - Registrar una encuesta válida")
    void registrarEncuestaValida() {
        // Preparar
        int puntuacion = 3;

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals("ENC-001", resultado.getIdEncuesta());
        assertEquals(PACIENTE, resultado.getDniPaciente());
        assertEquals(puntuacion, resultado.getPuntuacion());
        assertEquals(COMENTARIO, resultado.getComentario());
        assertEquals(FECHA, resultado.getFechaEnvio());
        assertEquals(1, encuestas.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-23 - Registrar puntuación mínima válida")
    void registrarPuntuacionMinima() {
        // Preparar
        int puntuacion = 1;

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals(1, resultado.getPuntuacion());
    }

    @Test
    @DisplayName("CP-24 - Registrar puntuación máxima válida")
    void registrarPuntuacionMaxima() {
        // Preparar
        int puntuacion = 5;

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals(5, resultado.getPuntuacion());
    }

    @Test
    @DisplayName("CP-25 - Rechazar puntuación inferior al mínimo")
    void registrarPuntuacionInferior() {
        // Preparar
        int puntuacion = 0;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO));
    }

    @Test
    @DisplayName("CP-26 - Rechazar puntuación superior al máximo")
    void registrarPuntuacionSuperior() {
        // Preparar
        int puntuacion = 6;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO));
    }

    @Test
    @DisplayName("CP-27 - Rechazar DNI nulo al registrar encuesta")
    void registrarEncuestaDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(dni, 3, COMENTARIO));
    }

    @Test
    @DisplayName("CP-28 - Rechazar DNI vacío al registrar encuesta")
    void registrarEncuestaDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(dni, 3, COMENTARIO));
    }

    @Test
    @DisplayName("CP-29 - Rechazar DNI en blanco al registrar encuesta")
    void registrarEncuestaDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(dni, 3, COMENTARIO));
    }

    @Test
    @DisplayName("CP-30 - Rechazar comentario nulo")
    void registrarComentarioNulo() {
        // Preparar
        String comentario = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        PACIENTE, 3, comentario));
    }

    @Test
    @DisplayName("CP-31 - Permitir comentario vacío")
    void registrarComentarioVacio() {
        // Preparar
        String comentario = "";

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(PACIENTE, 1, comentario);

        // Comprobar
        assertEquals("", resultado.getComentario());
        assertEquals(1, resultado.getPuntuacion());
    }

    @Test
    @DisplayName("CP-32 - Permitir comentario en blanco")
    void registrarComentarioBlanco() {
        // Preparar
        String comentario = "   ";

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(PACIENTE, 3, comentario);

        // Comprobar
        assertEquals(comentario, resultado.getComentario());
    }

    @Test
    @DisplayName("CP-33 - Asignar identificadores distintos a encuestas iguales")
    void registrarEncuestasIguales() {
        // Preparar
        int puntuacion = 3;

        // Ejecutar
        EncuestaSatisfaccion primera =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        EncuestaSatisfaccion segunda =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals("ENC-001", primera.getIdEncuesta());
        assertEquals("ENC-002", segunda.getIdEncuesta());
        assertNotEquals(primera.getIdEncuesta(),
                segunda.getIdEncuesta());
        assertEquals(2, servicio.consultarEncuestas(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-34 - Obtener la fecha de encuesta del reloj inyectado")
    void registrarEncuestaFechaCorrecta() {
        // Preparar
        int puntuacion = 3;

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals(FECHA, resultado.getFechaEnvio());
    }

    @Test
    @DisplayName("CP-35 - No almacenar encuestas con datos incorrectos")
    void encuestaIncorrectaNoAlmacenada() {
        // Preparar
        int puntuacion = 0;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO));

        // Comprobar
        assertTrue(encuestas.consultarPorPaciente(PACIENTE).isEmpty());

        EncuestaSatisfaccion valida =
                servicio.registrarEncuesta(PACIENTE, 3, COMENTARIO);

        assertEquals("ENC-001", valida.getIdEncuesta());
    }

    @Test
    @DisplayName("CP-36 - Conservar el titular de cada encuesta")
    void registrarEncuestasPacientesDistintos() {
        // Preparar
        int puntuacion = 3;

        // Ejecutar
        EncuestaSatisfaccion primera =
                servicio.registrarEncuesta(
                        PACIENTE, puntuacion, COMENTARIO);

        EncuestaSatisfaccion segunda =
                servicio.registrarEncuesta(
                        OTRO_PACIENTE, puntuacion, COMENTARIO);

        // Comprobar
        assertEquals(PACIENTE, primera.getDniPaciente());
        assertEquals(OTRO_PACIENTE, segunda.getDniPaciente());
        assertNotEquals(primera.getIdEncuesta(),
                segunda.getIdEncuesta());
    }

    // =====================================================
    // CONSULTA DE ENCUESTAS
    // =====================================================

    @Test
    @DisplayName("CP-37 - Consultar encuestas existentes")
    void consultarEncuestasExistentes() {
        // Preparar
        EncuestaSatisfaccion primera =
                servicio.registrarEncuesta(PACIENTE, 1, "Primera");

        EncuestaSatisfaccion segunda =
                servicio.registrarEncuesta(PACIENTE, 5, "Segunda");

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                servicio.consultarEncuestas(PACIENTE);

        // Comprobar
        assertEquals(List.of(primera, segunda), resultado);
        assertEquals(1, resultado.get(0).getPuntuacion());
        assertEquals(5, resultado.get(1).getPuntuacion());
    }

    @Test
    @DisplayName("CP-38 - Consultar un paciente sin encuestas")
    void consultarPacienteSinEncuestas() {
        // Preparar
        servicio.registrarEncuesta(PACIENTE, 3, COMENTARIO);

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                servicio.consultarEncuestas(SIN_REGISTROS);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("CP-39 - Rechazar consulta de encuestas con DNI nulo")
    void consultarEncuestasDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarEncuestas(dni));
    }

    @Test
    @DisplayName("CP-40 - Rechazar consulta de encuestas con DNI vacío")
    void consultarEncuestasDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarEncuestas(dni));
    }

    @Test
    @DisplayName("CP-41 - Rechazar consulta de encuestas con DNI en blanco")
    void consultarEncuestasDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarEncuestas(dni));
    }

    @Test
    @DisplayName("CP-42 - Consultar únicamente encuestas propias")
    void consultarSoloEncuestasPropias() {
        // Preparar
        EncuestaSatisfaccion propia =
                servicio.registrarEncuesta(PACIENTE, 3, "Propia");

        servicio.registrarEncuesta(OTRO_PACIENTE, 5, "Ajena");

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                servicio.consultarEncuestas(PACIENTE);

        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals(propia, resultado.getFirst());
        assertEquals(PACIENTE,
                resultado.getFirst().getDniPaciente());
    }

    @Test
    @DisplayName("CP-43 - Impedir la modificación de la lista de encuestas")
    void listaEncuestasInmutable() {
        // Preparar
        servicio.registrarEncuesta(PACIENTE, 3, COMENTARIO);

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                servicio.consultarEncuestas(PACIENTE);

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1, servicio.consultarEncuestas(PACIENTE).size());
    }

    // =====================================================
    // INYECCIÓN DE DEPENDENCIAS
    // =====================================================

    @Test
    @DisplayName("CP-44 - Rechazar repositorio de incidencias nulo")
    void constructorIncidenciasNulas() {
        // Preparar
        RepositorioIncidenciasEnMemoria repositorio = null;

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new ServicioIncidenciasEncuestasPaciente(
                        repositorio, encuestas, RELOJ));
    }

    @Test
    @DisplayName("CP-45 - Rechazar repositorio de encuestas nulo")
    void constructorEncuestasNulas() {
        // Preparar
        RepositorioEncuestasEnMemoria repositorio = null;

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new ServicioIncidenciasEncuestasPaciente(
                        incidencias, repositorio, RELOJ));
    }

    @Test
    @DisplayName("CP-46 - Rechazar reloj nulo")
    void constructorRelojNulo() {
        // Preparar
        Clock reloj = null;

        // Ejecutar y comprobar
        assertThrows(NullPointerException.class,
                () -> new ServicioIncidenciasEncuestasPaciente(
                        incidencias, encuestas, reloj));
    }

    // =====================================================
    // PAIRWISE - REGISTRO DE INCIDENCIAS
    // =====================================================

    @Test
    @DisplayName("PW-I-01 - DNI válido y descripción válida")
    void pairwiseIncidencia01() {
        // Preparar
        String dni = PACIENTE;
        String descripcion = DESCRIPCION;

        // Ejecutar
        Incidencia resultado =
                servicio.registrarIncidencia(dni, descripcion);

        // Comprobar
        assertEquals(dni, resultado.getDniPaciente());
        assertEquals(descripcion, resultado.getDescripcion());
        assertEquals(EstadoIncidencia.ABIERTA, resultado.getEstado());
        assertEquals(1, servicio.consultarIncidencias(dni).size());
    }

    @Test
    @DisplayName("PW-I-02 - DNI válido y descripción no válida")
    void pairwiseIncidencia02() {
        // Preparar
        String dni = PACIENTE;
        String descripcion = "";

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, descripcion));

        // Comprobar
        assertTrue(servicio.consultarIncidencias(dni).isEmpty());
        assertEquals("INC-001", incidencias.siguienteIdentificador());
    }

    @Test
    @DisplayName("PW-I-03 - DNI no válido y descripción válida")
    void pairwiseIncidencia03() {
        // Preparar
        String dni = null;
        String descripcion = DESCRIPCION;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, descripcion));

        // Comprobar
        assertTrue(servicio.consultarIncidencias(PACIENTE).isEmpty());
        assertEquals("INC-001", incidencias.siguienteIdentificador());
    }

    @Test
    @DisplayName("PW-I-04 - DNI no válido y descripción no válida")
    void pairwiseIncidencia04() {
        // Preparar
        String dni = "";
        String descripcion = null;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarIncidencia(dni, descripcion));

        // Comprobar
        assertTrue(servicio.consultarIncidencias(PACIENTE).isEmpty());
        assertEquals("INC-001", incidencias.siguienteIdentificador());
    }

    // =====================================================
    // PAIRWISE - REGISTRO DE ENCUESTAS
    // =====================================================

    @Test
    @DisplayName("PW-E-01 - DNI, puntuación y comentario válidos")
    void pairwiseEncuesta01() {
        // Preparar
        String dni = PACIENTE;
        int puntuacion = 3;
        String comentario = COMENTARIO;

        // Ejecutar
        EncuestaSatisfaccion resultado =
                servicio.registrarEncuesta(dni, puntuacion, comentario);

        // Comprobar
        assertEquals(dni, resultado.getDniPaciente());
        assertEquals(puntuacion, resultado.getPuntuacion());
        assertEquals(comentario, resultado.getComentario());
        assertEquals(1, servicio.consultarEncuestas(dni).size());
    }

    @Test
    @DisplayName("PW-E-02 - DNI válido, puntuación y comentario no válidos")
    void pairwiseEncuesta02() {
        // Preparar
        String dni = PACIENTE;
        int puntuacion = 0;
        String comentario = null;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        dni, puntuacion, comentario));

        // Comprobar
        assertTrue(servicio.consultarEncuestas(dni).isEmpty());
        assertEquals("ENC-001", encuestas.siguienteIdentificador());
    }

    @Test
    @DisplayName("PW-E-03 - DNI no válido, puntuación válida y comentario no válido")
    void pairwiseEncuesta03() {
        // Preparar
        String dni = null;
        int puntuacion = 3;
        String comentario = null;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        dni, puntuacion, comentario));

        // Comprobar
        assertTrue(servicio.consultarEncuestas(PACIENTE).isEmpty());
        assertEquals("ENC-001", encuestas.siguienteIdentificador());
    }

    @Test
    @DisplayName("PW-E-04 - DNI y puntuación no válidos, comentario válido")
    void pairwiseEncuesta04() {
        // Preparar
        String dni = "";
        int puntuacion = 6;
        String comentario = COMENTARIO;

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarEncuesta(
                        dni, puntuacion, comentario));

        // Comprobar
        assertTrue(servicio.consultarEncuestas(PACIENTE).isEmpty());
        assertEquals("ENC-001", encuestas.siguienteIdentificador());
    }
}
