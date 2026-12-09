package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.modelo.EstadoIncidenciasEncuestasPaciente.Fase;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;

@DisplayName("CU04 - Modelo de incidencias y encuestas del paciente")
class EstadoIncidenciasEncuestasPacienteTest {

    private EstadoIncidenciasEncuestasPaciente modelo;

    private IncidenciaDto incidencia1;
    private IncidenciaDto incidencia2;

    private EncuestaSatisfaccionDto encuesta1;
    private EncuestaSatisfaccionDto encuesta2;

    @BeforeEach
    void preparar() {

        modelo = new EstadoIncidenciasEncuestasPaciente();

        LocalDateTime fecha =
                LocalDateTime.of(2026, 12, 8, 10, 30);

        incidencia1 = new IncidenciaDto(
                "INC-1",
                "Error al consultar una cita",
                fecha,
                EstadoIncidenciaDto.ABIERTA);

        incidencia2 = new IncidenciaDto(
                "INC-2",
                "Problema de acceso",
                fecha.plusHours(1),
                EstadoIncidenciaDto.EN_REVISION);

        encuesta1 = new EncuestaSatisfaccionDto(
                "ENC-1",
                5,
                "Buena atención",
                fecha);

        encuesta2 = new EncuestaSatisfaccionDto(
                "ENC-2",
                1,
                "",
                fecha.plusHours(1));
    }

    @Test
    @DisplayName("M01 - El modelo comienza vacío y en fase inicial")
    void estadoInicial() {

        // Comprobar
        assertAll(
                () -> assertTrue(modelo.incidencias().isEmpty()),
                () -> assertTrue(modelo.encuestas().isEmpty()),
                () -> assertEquals(Fase.INICIAL, modelo.fase()));
    }

    @Test
    @DisplayName("M02 - Establecer una lista vacía de incidencias")
    void establecerIncidenciasVacias() {

        // Preparar
        modelo.establecerIncidencias(List.of(incidencia1));

        // Ejecutar
        modelo.establecerIncidencias(List.of());

        // Comprobar
        assertTrue(modelo.incidencias().isEmpty());
    }

    @Test
    @DisplayName("M03 - Establecer incidencias con datos")
    void establecerIncidenciasConDatos() {

        // Preparar
        List<IncidenciaDto> incidencias =
                List.of(incidencia1, incidencia2);

        // Ejecutar
        modelo.establecerIncidencias(incidencias);

        // Comprobar
        assertEquals(incidencias, modelo.incidencias());
    }

    @Test
    @DisplayName("M04 - Establecer una lista vacía de encuestas")
    void establecerEncuestasVacias() {

        // Preparar
        modelo.establecerEncuestas(List.of(encuesta1));

        // Ejecutar
        modelo.establecerEncuestas(List.of());

        // Comprobar
        assertTrue(modelo.encuestas().isEmpty());
    }

    @Test
    @DisplayName("M05 - Establecer encuestas con datos")
    void establecerEncuestasConDatos() {

        // Preparar
        List<EncuestaSatisfaccionDto> encuestas =
                List.of(encuesta1, encuesta2);

        // Ejecutar
        modelo.establecerEncuestas(encuestas);

        // Comprobar
        assertEquals(encuestas, modelo.encuestas());
    }

    @Test
    @DisplayName("M06 - La lista original de incidencias no altera el modelo")
    void copiaDefensivaIncidencias() {

        // Preparar
        List<IncidenciaDto> original =
                new ArrayList<>(List.of(incidencia1));

        modelo.establecerIncidencias(original);

        // Ejecutar
        original.clear();
        original.add(incidencia2);

        // Comprobar
        assertEquals(
                List.of(incidencia1),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M07 - La lista original de encuestas no altera el modelo")
    void copiaDefensivaEncuestas() {

        // Preparar
        List<EncuestaSatisfaccionDto> original =
                new ArrayList<>(List.of(encuesta1));

        modelo.establecerEncuestas(original);

        // Ejecutar
        original.clear();
        original.add(encuesta2);

        // Comprobar
        assertEquals(
                List.of(encuesta1),
                modelo.encuestas());
    }

    @Test
    @DisplayName("M08 - La lista devuelta de incidencias es inmutable")
    void incidenciasInmutables() {

        // Preparar
        modelo.establecerIncidencias(List.of(incidencia1));

        // Ejecutar y comprobar
        assertThrows(
                UnsupportedOperationException.class,
                () -> modelo.incidencias().add(incidencia2));

        assertEquals(
                List.of(incidencia1),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M09 - La lista devuelta de encuestas es inmutable")
    void encuestasInmutables() {

        // Preparar
        modelo.establecerEncuestas(List.of(encuesta1));

        // Ejecutar y comprobar
        assertThrows(
                UnsupportedOperationException.class,
                () -> modelo.encuestas().add(encuesta2));

        assertEquals(
                List.of(encuesta1),
                modelo.encuestas());
    }

    @Test
    @DisplayName("M10 - Agregar una incidencia a una lista vacía")
    void agregarPrimeraIncidencia() {

        // Ejecutar
        modelo.agregarIncidencia(incidencia1);

        // Comprobar
        assertEquals(
                List.of(incidencia1),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M11 - Agregar una incidencia conservando las anteriores")
    void agregarIncidenciaConDatosPrevios() {

        // Preparar
        modelo.establecerIncidencias(List.of(incidencia1));

        // Ejecutar
        modelo.agregarIncidencia(incidencia2);

        // Comprobar
        assertEquals(
                List.of(incidencia1, incidencia2),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M12 - Agregar una encuesta a una lista vacía")
    void agregarPrimeraEncuesta() {

        // Ejecutar
        modelo.agregarEncuesta(encuesta1);

        // Comprobar
        assertEquals(
                List.of(encuesta1),
                modelo.encuestas());
    }

    @Test
    @DisplayName("M13 - Agregar una encuesta conservando las anteriores")
    void agregarEncuestaConDatosPrevios() {

        // Preparar
        modelo.establecerEncuestas(List.of(encuesta1));

        // Ejecutar
        modelo.agregarEncuesta(encuesta2);

        // Comprobar
        assertEquals(
                List.of(encuesta1, encuesta2),
                modelo.encuestas());
    }

    @ParameterizedTest(name = "M14 - Cambiar a fase {0}")
    @EnumSource(Fase.class)
    void cambiarFase(Fase fase) {

        // Ejecutar
        modelo.cambiarFase(fase);

        // Comprobar
        assertEquals(fase, modelo.fase());
    }

    @Test
    @DisplayName("M15 - Limpiar el modelo elimina los datos y restaura la fase")
    void limpiarModeloConDatos() {

        // Preparar
        modelo.establecerIncidencias(
                List.of(incidencia1, incidencia2));

        modelo.establecerEncuestas(
                List.of(encuesta1, encuesta2));

        modelo.cambiarFase(Fase.LISTO);

        // Ejecutar
        modelo.limpiar();

        // Comprobar
        assertAll(
                () -> assertTrue(modelo.incidencias().isEmpty()),
                () -> assertTrue(modelo.encuestas().isEmpty()),
                () -> assertEquals(Fase.INICIAL, modelo.fase()));
    }

    @Test
    @DisplayName("M16 - Limpiar un modelo vacío conserva el estado inicial")
    void limpiarModeloVacio() {

        // Ejecutar
        modelo.limpiar();
        modelo.limpiar();

        // Comprobar
        assertAll(
                () -> assertTrue(modelo.incidencias().isEmpty()),
                () -> assertTrue(modelo.encuestas().isEmpty()),
                () -> assertEquals(Fase.INICIAL, modelo.fase()));
    }

    @Test
    @DisplayName("M17 - Rechazar una lista nula de incidencias")
    void rechazarListaIncidenciasNula() {

        // Preparar
        modelo.establecerIncidencias(List.of(incidencia1));

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> modelo.establecerIncidencias(null));

        assertEquals(
                List.of(incidencia1),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M18 - Rechazar una lista nula de encuestas")
    void rechazarListaEncuestasNula() {

        // Preparar
        modelo.establecerEncuestas(List.of(encuesta1));

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> modelo.establecerEncuestas(null));

        assertEquals(
                List.of(encuesta1),
                modelo.encuestas());
    }

    @Test
    @DisplayName("M19 - Rechazar una incidencia nula")
    void rechazarIncidenciaNula() {

        // Preparar
        modelo.establecerIncidencias(List.of(incidencia1));

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> modelo.agregarIncidencia(null));

        assertEquals(
                List.of(incidencia1),
                modelo.incidencias());
    }

    @Test
    @DisplayName("M20 - Rechazar una encuesta nula")
    void rechazarEncuestaNula() {

        // Preparar
        modelo.establecerEncuestas(List.of(encuesta1));

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> modelo.agregarEncuesta(null));

        assertEquals(
                List.of(encuesta1),
                modelo.encuestas());
    }

    @Test
    @DisplayName("M21 - Rechazar una fase nula")
    void rechazarFaseNula() {

        // Preparar
        modelo.cambiarFase(Fase.LISTO);

        // Ejecutar y comprobar
        assertThrows(
                NullPointerException.class,
                () -> modelo.cambiarFase(null));

        assertEquals(Fase.LISTO, modelo.fase());
    }
}