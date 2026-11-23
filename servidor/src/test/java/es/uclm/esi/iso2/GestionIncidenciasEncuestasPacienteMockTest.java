package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionIncidenciasEncuestasPacienteMockTest {

    private GestionIncidenciasEncuestasPacienteMock gestion;

    @BeforeEach
    void prepararGestion() {
        gestion = new GestionIncidenciasEncuestasPacienteMock();
    }

    @Test
    @DisplayName("Registra una incidencia válida con estado abierta y fecha actual")
    void registraIncidenciaValida() {
        // Preparar
        LocalDateTime antes = LocalDateTime.now();
        // Ejecutar
        Incidencia incidencia = gestion.registrarIncidencia(
                "12345678A", "Fallo en recepción");
        LocalDateTime despues = LocalDateTime.now();
        // Comprobar
        assertAll(
                () -> assertEquals("INC-003", incidencia.getIdIncidencia()),
                () -> assertEquals("12345678A", incidencia.getDniPaciente()),
                () -> assertEquals("Fallo en recepción", incidencia.getDescripcion()),
                () -> assertEquals(EstadoIncidencia.ABIERTA, incidencia.getEstado()),
                () -> assertTrue(!incidencia.getFechaRegistro().isBefore(antes)
                        && !incidencia.getFechaRegistro().isAfter(despues)));
    }

    @Test
    @DisplayName("Registra una incidencia con descripción de un carácter")
    void registraIncidenciaConDescripcionMinima() {
        // Preparar
        // Ejecutar
        Incidencia incidencia = gestion.registrarIncidencia("99999999X", "X");
        // Comprobar
        assertEquals("X", incidencia.getDescripcion());
    }

    @Test
    @DisplayName("Conserva una descripción válida con espacios alrededor")
    void registraIncidenciaConEspaciosAlrededor() {
        // Preparar
        // Ejecutar
        Incidencia incidencia = gestion.registrarIncidencia(
                "12345678A", "  Retraso  ");
        // Comprobar
        assertEquals("  Retraso  ", incidencia.getDescripcion());
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con DNI nulo")
    void rechazaRegistrarIncidenciaConDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia(null, "Descripción válida"));
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con DNI vacío")
    void rechazaRegistrarIncidenciaConDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia("", "Descripción válida"));
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con DNI en blanco")
    void rechazaRegistrarIncidenciaConDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia("   ", "Descripción válida"));
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con descripción nula")
    void rechazaRegistrarIncidenciaConDescripcionNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con descripción vacía")
    void rechazaRegistrarIncidenciaConDescripcionVacia() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia("12345678A", ""));
    }

    @Test
    @DisplayName("Rechaza registrar una incidencia con descripción en blanco")
    void rechazaRegistrarIncidenciaConDescripcionEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarIncidencia("12345678A", "   "));
    }

    @Test
    @DisplayName("Permite registrar una incidencia duplicada con otro identificador")
    void registraIncidenciaDuplicadaConIdentificadorDistinto() {
        // Preparar
        // Ejecutar
        Incidencia incidencia = gestion.registrarIncidencia(
                "12345678A", "Retraso en la sala de espera");
        // Comprobar
        assertEquals("INC-003", incidencia.getIdIncidencia());
        assertEquals(2, gestion.consultarIncidencias("12345678A").size());
    }

    @Test
    @DisplayName("Consulta la incidencia inicial del primer paciente")
    void consultaIncidenciasDelPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<Incidencia> incidencias = gestion.consultarIncidencias("12345678A");
        // Comprobar
        assertAll(
                () -> assertEquals(1, incidencias.size()),
                () -> assertEquals("INC-001", incidencias.get(0).getIdIncidencia()),
                () -> assertTrue(incidencias.stream()
                        .allMatch(incidencia -> "12345678A".equals(
                                incidencia.getDniPaciente()))));
    }

    @Test
    @DisplayName("Consulta la incidencia inicial del segundo paciente")
    void consultaIncidenciasDelSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<Incidencia> incidencias = gestion.consultarIncidencias("99999999X");
        // Comprobar
        assertAll(
                () -> assertEquals(1, incidencias.size()),
                () -> assertEquals("INC-002", incidencias.get(0).getIdIncidencia()));
    }

    @Test
    @DisplayName("Devuelve una lista vacía para un paciente sin incidencias")
    void consultaIncidenciasDePacienteInexistente() {
        // Preparar
        // Ejecutar
        List<Incidencia> incidencias = gestion.consultarIncidencias("11111111H");
        // Comprobar
        assertTrue(incidencias.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar incidencias con DNI nulo")
    void rechazaConsultarIncidenciasConDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarIncidencias(null));
    }

    @Test
    @DisplayName("Rechaza consultar incidencias con DNI vacío")
    void rechazaConsultarIncidenciasConDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarIncidencias(""));
    }

    @Test
    @DisplayName("Rechaza consultar incidencias con DNI en blanco")
    void rechazaConsultarIncidenciasConDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarIncidencias("   "));
    }

    @Test
    @DisplayName("Registra una encuesta válida con fecha actual e ID correlativo")
    void registraEncuestaValida() {
        // Preparar
        LocalDateTime antes = LocalDateTime.now();
        // Ejecutar
        EncuestaSatisfaccion encuesta = gestion.registrarEncuesta(
                "12345678A", 3, "Servicio correcto");
        LocalDateTime despues = LocalDateTime.now();
        // Comprobar
        assertAll(
                () -> assertEquals("ENC-002", encuesta.getIdEncuesta()),
                () -> assertEquals("12345678A", encuesta.getDniPaciente()),
                () -> assertEquals(3, encuesta.getPuntuacion()),
                () -> assertEquals("Servicio correcto", encuesta.getComentario()),
                () -> assertTrue(!encuesta.getFechaEnvio().isBefore(antes)
                        && !encuesta.getFechaEnvio().isAfter(despues)));
    }

    @Test
    @DisplayName("Registra una encuesta con puntuación mínima y comentario vacío")
    void registraEncuestaConPuntuacionMinimaYComentarioVacio() {
        // Preparar
        // Ejecutar
        EncuestaSatisfaccion encuesta = gestion.registrarEncuesta(
                "12345678A", 1, "");
        // Comprobar
        assertAll(
                () -> assertEquals(1, encuesta.getPuntuacion()),
                () -> assertEquals("", encuesta.getComentario()));
    }

    @Test
    @DisplayName("Registra una encuesta con puntuación máxima")
    void registraEncuestaConPuntuacionMaxima() {
        // Preparar
        // Ejecutar
        EncuestaSatisfaccion encuesta = gestion.registrarEncuesta(
                "99999999X", 5, "Excelente");
        // Comprobar
        assertEquals(5, encuesta.getPuntuacion());
    }

    @Test
    @DisplayName("Rechaza una encuesta con puntuación cero")
    void rechazaEncuestaConPuntuacionCero() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta("12345678A", 0, "Comentario"));
    }

    @Test
    @DisplayName("Rechaza una encuesta con puntuación seis")
    void rechazaEncuestaConPuntuacionSeis() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta("12345678A", 6, "Comentario"));
    }

    @Test
    @DisplayName("Rechaza registrar una encuesta con DNI nulo")
    void rechazaRegistrarEncuestaConDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta(null, 3, "Comentario"));
    }

    @Test
    @DisplayName("Rechaza registrar una encuesta con DNI vacío")
    void rechazaRegistrarEncuestaConDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta("", 3, "Comentario"));
    }

    @Test
    @DisplayName("Rechaza registrar una encuesta con DNI en blanco")
    void rechazaRegistrarEncuestaConDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta("   ", 3, "Comentario"));
    }

    @Test
    @DisplayName("Rechaza registrar una encuesta con comentario nulo")
    void rechazaRegistrarEncuestaConComentarioNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.registrarEncuesta("12345678A", 3, null));
    }

    @Test
    @DisplayName("Permite registrar una encuesta duplicada con otro identificador")
    void registraEncuestaDuplicadaConIdentificadorDistinto() {
        // Preparar
        // Ejecutar
        EncuestaSatisfaccion encuesta = gestion.registrarEncuesta(
                "12345678A", 5, "Trato excelente");
        // Comprobar
        assertEquals("ENC-002", encuesta.getIdEncuesta());
        assertEquals(2, gestion.consultarEncuestas("12345678A").size());
    }

    @Test
    @DisplayName("Consulta la encuesta inicial del primer paciente")
    void consultaEncuestasDelPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<EncuestaSatisfaccion> encuestas = gestion.consultarEncuestas("12345678A");
        // Comprobar
        assertAll(
                () -> assertEquals(1, encuestas.size()),
                () -> assertEquals("ENC-001", encuestas.get(0).getIdEncuesta()),
                () -> assertEquals(5, encuestas.get(0).getPuntuacion()));
    }

    @Test
    @DisplayName("Devuelve una lista vacía para el segundo paciente sin encuestas")
    void consultaEncuestasDelSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<EncuestaSatisfaccion> encuestas = gestion.consultarEncuestas("99999999X");
        // Comprobar
        assertTrue(encuestas.isEmpty());
    }

    @Test
    @DisplayName("Devuelve una lista vacía para un paciente sin encuestas")
    void consultaEncuestasDePacienteInexistente() {
        // Preparar
        // Ejecutar
        List<EncuestaSatisfaccion> encuestas = gestion.consultarEncuestas("11111111H");
        // Comprobar
        assertTrue(encuestas.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar encuestas con DNI nulo")
    void rechazaConsultarEncuestasConDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarEncuestas(null));
    }

    @Test
    @DisplayName("Rechaza consultar encuestas con DNI vacío")
    void rechazaConsultarEncuestasConDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarEncuestas(""));
    }

    @Test
    @DisplayName("Rechaza consultar encuestas con DNI en blanco")
    void rechazaConsultarEncuestasConDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestion.consultarEncuestas("   "));
    }
}
