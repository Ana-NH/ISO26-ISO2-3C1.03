package es.uclm.esi.iso2.contratos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU04 - Contratos compartidos")
class ContratosIncidenciasEncuestasTest {

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private static final String ID_INCIDENCIA = "INC-001";
    private static final String ID_ENCUESTA = "ENC-001";
    private static final String DESCRIPCION = "Retraso en la consulta";
    private static final String COMENTARIO = "Buena atención";

    @Test
    @DisplayName("DTO-01 - Crear incidencia DTO con datos válidos")
    void crearIncidenciaValida() {
        IncidenciaDto dto = new IncidenciaDto(
                ID_INCIDENCIA, DESCRIPCION, FECHA,
                EstadoIncidenciaDto.ABIERTA);

        assertAll(
                () -> assertEquals(ID_INCIDENCIA, dto.idIncidencia()),
                () -> assertEquals(DESCRIPCION, dto.descripcion()),
                () -> assertEquals(FECHA, dto.fechaRegistro()),
                () -> assertEquals(
                        EstadoIncidenciaDto.ABIERTA, dto.estado())
        );
    }

    @Test
    @DisplayName("DTO-02 - Rechazar identificador de incidencia nulo")
    void rechazarIdIncidenciaNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        null, DESCRIPCION, FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-03 - Rechazar identificador de incidencia vacío")
    void rechazarIdIncidenciaVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        "", DESCRIPCION, FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-04 - Rechazar identificador de incidencia en blanco")
    void rechazarIdIncidenciaEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        "   ", DESCRIPCION, FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-05 - Rechazar descripción nula")
    void rechazarDescripcionNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        ID_INCIDENCIA, null, FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-06 - Rechazar descripción vacía")
    void rechazarDescripcionVacia() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        ID_INCIDENCIA, "", FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-07 - Rechazar descripción en blanco")
    void rechazarDescripcionEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new IncidenciaDto(
                        ID_INCIDENCIA, "   ", FECHA,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-08 - Rechazar fecha de incidencia nula")
    void rechazarFechaIncidenciaNula() {
        assertThrows(NullPointerException.class,
                () -> new IncidenciaDto(
                        ID_INCIDENCIA, DESCRIPCION, null,
                        EstadoIncidenciaDto.ABIERTA));
    }

    @Test
    @DisplayName("DTO-09 - Rechazar estado de incidencia nulo")
    void rechazarEstadoNulo() {
        assertThrows(NullPointerException.class,
                () -> new IncidenciaDto(
                        ID_INCIDENCIA, DESCRIPCION, FECHA, null));
    }

    @Test
    @DisplayName("DTO-10 - Crear encuesta DTO con datos válidos")
    void crearEncuestaValida() {
        EncuestaSatisfaccionDto dto =
                new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 3, COMENTARIO, FECHA);

        assertAll(
                () -> assertEquals(ID_ENCUESTA, dto.idEncuesta()),
                () -> assertEquals(3, dto.puntuacion()),
                () -> assertEquals(COMENTARIO, dto.comentario()),
                () -> assertEquals(FECHA, dto.fechaEnvio())
        );
    }

    @Test
    @DisplayName("DTO-11 - Rechazar identificador de encuesta nulo")
    void rechazarIdEncuestaNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        null, 3, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("DTO-12 - Rechazar identificador de encuesta vacío")
    void rechazarIdEncuestaVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        "", 3, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("DTO-13 - Rechazar identificador de encuesta en blanco")
    void rechazarIdEncuestaEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        "   ", 3, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("DTO-14 - Rechazar puntuación inferior al mínimo")
    void rechazarPuntuacionCero() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 0, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("DTO-15 - Admitir puntuación mínima")
    void admitirPuntuacionMinima() {
        EncuestaSatisfaccionDto dto =
                new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 1, COMENTARIO, FECHA);

        assertEquals(1, dto.puntuacion());
    }

    @Test
    @DisplayName("DTO-16 - Admitir puntuación máxima")
    void admitirPuntuacionMaxima() {
        EncuestaSatisfaccionDto dto =
                new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 5, COMENTARIO, FECHA);

        assertEquals(5, dto.puntuacion());
    }

    @Test
    @DisplayName("DTO-17 - Rechazar puntuación superior al máximo")
    void rechazarPuntuacionSeis() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 6, COMENTARIO, FECHA));
    }

    @Test
    @DisplayName("DTO-18 - Rechazar comentario nulo")
    void rechazarComentarioNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 3, null, FECHA));
    }

    @Test
    @DisplayName("DTO-19 - Admitir comentario vacío")
    void admitirComentarioVacio() {
        EncuestaSatisfaccionDto dto =
                new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 3, "", FECHA);

        assertEquals("", dto.comentario());
    }

    @Test
    @DisplayName("DTO-20 - Rechazar fecha de encuesta nula")
    void rechazarFechaEncuestaNula() {
        assertThrows(NullPointerException.class,
                () -> new EncuestaSatisfaccionDto(
                        ID_ENCUESTA, 3, COMENTARIO, null));
    }
}