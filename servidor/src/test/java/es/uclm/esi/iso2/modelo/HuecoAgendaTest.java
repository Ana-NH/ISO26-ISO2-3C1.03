package es.uclm.esi.iso2.modelo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class HuecoAgendaTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 24);

    @Test
    @DisplayName("CP-55 Construye un hueco válido con estado inicial y cita nula")
    void cp55_creaHuecoValido() {
        // Preparar

        // Ejecutar
        HuecoAgenda hueco = new HuecoAgenda(
                "H-001", "MED-101", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));

        // Comprobar
        assertAll(
                () -> assertEquals("H-001", hueco.getIdHueco()),
                () -> assertEquals("MED-101", hueco.getIdMedico()),
                () -> assertEquals(FECHA, hueco.getFecha()),
                () -> assertEquals(LocalTime.of(9, 0), hueco.getHoraInicio()),
                () -> assertEquals(LocalTime.of(9, 30), hueco.getHoraFin()),
                () -> assertEquals(EstadoHueco.DISPONIBLE, hueco.getEstado()),
                () -> assertNull(hueco.getIdCitaAsociada()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("medicosInvalidos")
    @DisplayName("CP-56 Rechaza médico nulo, vacío o en blanco")
    void cp56_rechazaMedicoInvalido(String caso, String idMedico) {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new HuecoAgenda(
                        "H-001", idMedico, FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)), caso);
    }

    @Test
    @DisplayName("CP-57 Rechaza fecha nula")
    void cp57_rechazaFechaNula() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new HuecoAgenda(
                        "H-001", "MED-101", null, LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    @Test
    @DisplayName("CP-58 Rechaza hora de inicio nula")
    void cp58_rechazaInicioNulo() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new HuecoAgenda(
                        "H-001", "MED-101", FECHA, null, LocalTime.of(9, 30)));
    }

    @Test
    @DisplayName("CP-59 Rechaza hora de fin nula")
    void cp59_rechazaFinNulo() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new HuecoAgenda(
                        "H-001", "MED-101", FECHA, LocalTime.of(9, 0), null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("intervalosInvalidos")
    @DisplayName("CP-60 Rechaza horas iguales o invertidas")
    void cp60_rechazaIntervaloInvalido(String caso, LocalTime inicio, LocalTime fin) {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new HuecoAgenda("H-001", "MED-101", FECHA, inicio, fin), caso);
    }

    @Test
    @DisplayName("CP-61 Actualiza el estado y la cita asociada")
    void cp61_actualizaEstadoYCita() {
        // Preparar
        HuecoAgenda hueco = new HuecoAgenda(
                "H-001", "MED-101", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));

        // Ejecutar
        hueco.setEstado(EstadoHueco.OCUPADO);
        hueco.setIdCitaAsociada("CITA-500");

        // Comprobar
        assertAll(
                () -> assertEquals(EstadoHueco.OCUPADO, hueco.getEstado()),
                () -> assertEquals("CITA-500", hueco.getIdCitaAsociada()));
    }

    private static Stream<Arguments> medicosInvalidos() {
        return Stream.of(
                Arguments.of("Médico nulo", null),
                Arguments.of("Médico vacío", ""),
                Arguments.of("Médico en blanco", "   "));
    }

    private static Stream<Arguments> intervalosInvalidos() {
        return Stream.of(
                Arguments.of("Horas iguales", LocalTime.of(9, 0), LocalTime.of(9, 0)),
                Arguments.of("Fin anterior", LocalTime.of(9, 30), LocalTime.of(9, 0)));
    }
}
