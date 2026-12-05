package es.uclm.esi.iso2.modelo;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class PrescripcionSeguimientoTest {
    @Test
    void cp10_getters() {
        var plan = plan("PRE-001");
        assertEquals(List.of("PRE-001", PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION,
                        Prioridad.ORDINARIO, HOY, 1, UnidadPeriodicidad.MESES, 3),
                List.of(plan.getIdPrescripcion(), plan.getDniPaciente(), plan.getIdMedico(),
                        plan.getCodigoTipoPrueba(), plan.getIndicacionClinica(), plan.getJustificacion(),
                        plan.getPrioridad(), plan.getFechaInicio(), plan.getIntervalo(),
                        plan.getUnidad(), plan.getNumeroPruebas()));
    }

    static Stream<Arguments> textosInvalidos() {
        return IntStream.range(0, 6).boxed().flatMap(campo ->
                Stream.of(null, "", "   ").map(valor -> Arguments.of(campo, valor)));
    }

    @ParameterizedTest
    @MethodSource("textosInvalidos")
    void cp11_textosInvalidos(int campo, String valor) {
        String[] datos = {"PRE-001", PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION};
        datos[campo] = valor;
        assertThrows(IllegalArgumentException.class, () -> new PrescripcionSeguimiento(
                datos[0], datos[1], datos[2], datos[3], datos[4], datos[5],
                Prioridad.ORDINARIO, HOY, 1, UnidadPeriodicidad.MESES, 3));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void cp12_valoresNulos(int campo) {
        assertThrows(IllegalArgumentException.class, () -> new PrescripcionSeguimiento("PRE-001", PACIENTE,
                MEDICO, TIPO, INDICACION, JUSTIFICACION, campo == 0 ? null : Prioridad.ORDINARIO,
                campo == 1 ? null : HOY, 1, campo == 2 ? null : UnidadPeriodicidad.MESES, 3));
    }

    @ParameterizedTest
    @CsvSource({"-1,3", "0,3", "1,-1", "1,0"})
    void cp13_limitesInvalidos(int intervalo, int numero) {
        assertThrows(IllegalArgumentException.class,
                () -> crear(HOY, intervalo, UnidadPeriodicidad.MESES, numero));
    }

    @Test
    void cp14_unicaFecha() {
        assertEquals(HOY, crear(HOY, 1, UnidadPeriodicidad.MESES, 1).calcularFechaOcurrencia(1));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 4})
    void cp15_ocurrenciaFueraDeRango(int numero) {
        assertThrows(IllegalArgumentException.class, () -> plan("PRE-001").calcularFechaOcurrencia(numero));
    }

    @Test
    void cp16_mesCorto() {
        assertEquals(List.of(HOY, LocalDate.parse("2027-02-28"), LocalDate.parse("2027-03-31")),
                fechas(plan("PRE-001")));
    }

    @Test
    void cp17_bisiesto() {
        assertEquals(List.of(LocalDate.parse("2028-01-31"), LocalDate.parse("2028-02-29"),
                LocalDate.parse("2028-03-31")),
                fechas(crear(LocalDate.parse("2028-01-31"), 1, UnidadPeriodicidad.MESES, 3)));
    }

    @ParameterizedTest
    @CsvSource({"DIAS,2027-02-02,2027-02-04", "SEMANAS,2027-02-14,2027-02-28", "MESES,2027-03-31,2027-05-31"})
    void cp18_intervaloDos(UnidadPeriodicidad unidad, LocalDate segunda, LocalDate tercera) {
        assertEquals(List.of(HOY, segunda, tercera), fechas(crear(HOY, 2, unidad, 3)));
    }

    @Test
    void cp19_fechaNoRepresentable() {
        assertThrows(IllegalArgumentException.class,
                () -> crear(LocalDate.MAX, 1, UnidadPeriodicidad.DIAS, 2));
    }

    @Test
    void cp20_multiplicacionLong() {
        assertEquals(HOY.plusDays(4294967294L),
                crear(HOY, Integer.MAX_VALUE, UnidadPeriodicidad.DIAS, 3).calcularFechaOcurrencia(3));
    }

    private static PrescripcionSeguimiento crear(LocalDate inicio, int intervalo, UnidadPeriodicidad unidad, int numero) {
        return new PrescripcionSeguimiento("PRE-001", PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION,
                Prioridad.ORDINARIO, inicio, intervalo, unidad, numero);
    }

    private static List<LocalDate> fechas(PrescripcionSeguimiento plan) {
        return IntStream.rangeClosed(1, plan.getNumeroPruebas()).mapToObj(plan::calcularFechaOcurrencia).toList();
    }
}
