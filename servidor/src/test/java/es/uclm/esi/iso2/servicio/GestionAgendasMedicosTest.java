package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Stream;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GestionAgendasMedicosTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 24);
    private static final LocalDate FECHA_SIGUIENTE = LocalDate.of(2026, 11, 25);

    private RepositorioAgendasMedicos repositorio;
    private GestionAgendasMedicos servicio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioAgendasMedicos();
        servicio = new GestionAgendasMedicosImpl(repositorio);
    }

    @Test
    @DisplayName("CP-01 Consulta los huecos H-001 y H-002 de MED-101")
    void cp01_consultaAgendaDeMedicoConDosHuecos() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        List<HuecoAgenda> resultado = servicio.consultarAgendaDiaria("MED-101", FECHA);

        // Comprobar
        assertAll(
                () -> assertEquals(2, resultado.size()),
                () -> assertTrue(resultado.stream().anyMatch(h -> "H-001".equals(h.getIdHueco()))),
                () -> assertTrue(resultado.stream().anyMatch(h -> "H-002".equals(h.getIdHueco()))));
    }

    @Test
    @DisplayName("CP-02 Consulta el hueco H-003 de MED-102")
    void cp02_consultaAgendaDeSegundoMedico() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        List<HuecoAgenda> resultado = servicio.consultarAgendaDiaria("MED-102", FECHA);

        // Comprobar
        assertAll(
                () -> assertEquals(1, resultado.size()),
                () -> assertEquals("H-003", resultado.get(0).getIdHueco()));
    }

    @Test
    @DisplayName("CP-03 Consulta un médico sin huecos")
    void cp03_consultaMedicoSinAgenda() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        List<HuecoAgenda> resultado = servicio.consultarAgendaDiaria("MED-999", FECHA);

        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("CP-04 Consulta una fecha sin registros")
    void cp04_consultaFechaSinAgenda() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        List<HuecoAgenda> resultado = servicio.consultarAgendaDiaria("MED-101", FECHA_SIGUIENTE);

        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("consultasInvalidas")
    @DisplayName("CP-05 a CP-08 Rechaza parámetros de consulta inválidos")
    void cp05_a_cp08_rechazaConsultaInvalida(
            String caso, String idMedico, LocalDate fecha) {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarAgendaDiaria(idMedico, fecha), caso);
    }

    @Test
    @DisplayName("CP-09 Devuelve lista vacía con repositorio vacío")
    void cp09_consultaRepositorioVacio() {
        // Preparar: el repositorio del servicio está vacío.

        // Ejecutar
        List<HuecoAgenda> resultado = servicio.consultarAgendaDiaria("MED-101", FECHA);

        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseConsulta")
    @DisplayName("PW-C01 a PW-C09 Cubre pares de médico y fecha")
    void cubrePairwiseConsulta(
            String caso, String idMedico, LocalDate fecha, int cantidadEsperada,
            boolean datosValidos) {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        if (!datosValidos) {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarAgendaDiaria(idMedico, fecha), caso);
        } else {
            assertEquals(cantidadEsperada,
                    servicio.consultarAgendaDiaria(idMedico, fecha).size(), caso);
        }
    }

    @Test
    @DisplayName("CP-10 Habilita un hueco contiguo por el extremo inicial")
    void cp10_habilitaHuecoContiguoAlInicio() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(8, 30), LocalTime.of(9, 0));

        // Comprobar
        assertHuecoCreado(resultado, "MED-101", FECHA,
                LocalTime.of(8, 30), LocalTime.of(9, 0));
    }

    @Test
    @DisplayName("CP-11 Rechaza un intervalo duplicado")
    void cp11_rechazaIntervaloDuplicado() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(9, 30), LocalTime.of(10, 0)));
    }

    @Test
    @DisplayName("CP-12 Rechaza un solapamiento parcial")
    void cp12_rechazaSolapamientoParcial() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(9, 15), LocalTime.of(9, 45)));
    }

    @Test
    @DisplayName("CP-13 Habilita un intervalo posterior libre")
    void cp13_habilitaIntervaloPosterior() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(10, 30), LocalTime.of(11, 0));

        // Comprobar
        assertAll(
                () -> assertNotNull(resultado.getIdHueco()),
                () -> assertFalse(resultado.getIdHueco().isBlank()),
                () -> assertEquals(LocalTime.of(10, 30), resultado.getHoraInicio()),
                () -> assertEquals(LocalTime.of(11, 0), resultado.getHoraFin()));
    }

    @Test
    @DisplayName("CP-14 Acepta el límite inferior del día")
    void cp14_habilitaDesdeMedianoche() {
        // Preparar

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.MIDNIGHT, LocalTime.of(0, 30));

        // Comprobar
        assertEquals(LocalTime.MIDNIGHT, resultado.getHoraInicio());
    }

    @Test
    @DisplayName("CP-15 Acepta un hueco hasta las 23:59")
    void cp15_habilitaHastaLas2359() {
        // Preparar

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(23, 30), LocalTime.of(23, 59));

        // Comprobar
        assertEquals(LocalTime.of(23, 59), resultado.getHoraFin());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("medicosInvalidos")
    @DisplayName("CP-16 a CP-18 Rechaza médico nulo, vacío o en blanco")
    void cp16_a_cp18_rechazaMedicoInvalido(String caso, String idMedico) {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        idMedico, FECHA, LocalTime.of(11, 0), LocalTime.of(11, 30)), caso);
    }

    @Test
    @DisplayName("CP-19 Permite habilitar para un médico sin agenda registrada")
    void cp19_habilitaParaMedicoSinRegistros() {
        // Preparar

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-999", FECHA, LocalTime.of(11, 0), LocalTime.of(11, 30));

        // Comprobar
        assertEquals("MED-999", resultado.getIdMedico());
    }

    @Test
    @DisplayName("CP-20 Rechaza fecha nula")
    void cp20_rechazaFechaNulaAlHabilitar() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", null, LocalTime.of(11, 0), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("CP-21 Rechaza hora de inicio nula")
    void cp21_rechazaInicioNulo() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, null, LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("CP-22 Rechaza hora de fin nula")
    void cp22_rechazaFinNulo() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(11, 0), null));
    }

    @Test
    @DisplayName("CP-23 Rechaza horas iguales")
    void cp23_rechazaHorasIguales() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(11, 30), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("CP-24 Rechaza una hora de fin anterior al inicio")
    void cp24_rechazaFinAnterior() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(11, 30), LocalTime.of(11, 0)));
    }

    @Test
    @DisplayName("CP-25 Acepta un hueco contiguo al final de H-002")
    void cp25_habilitaHuecoContiguoAlFinal() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30));

        // Comprobar
        assertEquals(LocalTime.of(10, 30), resultado.getHoraFin());
    }

    @Test
    @DisplayName("CP-26 Rechaza un solapamiento de un nanosegundo con H-001")
    void cp26_rechazaSolapamientoDeUnNanosegundoAntesDeH001() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA,
                        LocalTime.of(8, 30), LocalTime.of(9, 0, 0, 1)));
    }

    @Test
    @DisplayName("CP-27 Rechaza un solapamiento de un nanosegundo con H-002")
    void cp27_rechazaSolapamientoDeUnNanosegundoDespuesDeH002() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA,
                        LocalTime.of(9, 59, 59, 999_999_999), LocalTime.of(10, 30)));
    }

    @Test
    @DisplayName("CP-28 Acepta la duración mínima representable")
    void cp28_habilitaDuracionDeUnNanosegundo() {
        // Preparar

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA,
                LocalTime.of(11, 0), LocalTime.of(11, 0, 0, 1));

        // Comprobar
        assertEquals(LocalTime.of(11, 0, 0, 1), resultado.getHoraFin());
    }

    @Test
    @DisplayName("CP-29 Acepta LocalTime.MAX como hora de fin")
    void cp29_habilitaHastaLocalTimeMax() {
        // Preparar

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(23, 30), LocalTime.MAX);

        // Comprobar
        assertEquals(LocalTime.MAX, resultado.getHoraFin());
    }

    @Test
    @DisplayName("CP-30 Permite el mismo horario para médicos distintos")
    void cp30_noHaySolapamientoEntreMedicos() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-102", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));

        // Comprobar
        assertEquals("MED-102", resultado.getIdMedico());
    }

    @Test
    @DisplayName("CP-31 Permite el mismo horario en fechas distintas")
    void cp31_noHaySolapamientoEntreFechas() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        HuecoAgenda resultado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA_SIGUIENTE, LocalTime.of(9, 0), LocalTime.of(9, 30));

        // Comprobar
        assertEquals(FECHA_SIGUIENTE, resultado.getFecha());
    }

    @Test
    @DisplayName("CP-32 Rechaza un intervalo contenido en H-001")
    void cp32_rechazaIntervaloContenido() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(9, 5), LocalTime.of(9, 20)));
    }

    @Test
    @DisplayName("CP-33 Rechaza un intervalo que contiene varios huecos")
    void cp33_rechazaIntervaloQueContieneHuecos() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(8, 30), LocalTime.of(10, 30)));
    }

    @Test
    @DisplayName("CP-34 Un hueco bloqueado sigue impidiendo solapamientos")
    void cp34_huecoBloqueadoConservaSuIntervalo() {
        // Preparar
        cargarAgendaBase();
        servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    @Test
    @DisplayName("CP-35 Crea huecos contiguos con identificadores distintos")
    void cp35_habilitaHuecosContiguosConIdsDistintos() {
        // Preparar

        // Ejecutar
        HuecoAgenda primero = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(11, 0), LocalTime.of(11, 30));
        HuecoAgenda segundo = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(11, 30), LocalTime.of(12, 0));

        // Comprobar
        assertAll(
                () -> assertNotNull(primero.getIdHueco()),
                () -> assertFalse(primero.getIdHueco().isBlank()),
                () -> assertNotNull(segundo.getIdHueco()),
                () -> assertFalse(segundo.getIdHueco().isBlank()),
                () -> assertNotEquals(primero.getIdHueco(), segundo.getIdHueco()),
                () -> assertEquals(2, servicio.consultarAgendaDiaria("MED-101", FECHA).size()));
    }

    @Test
    @DisplayName("CP-36 El hueco creado aparece en la consulta diaria")
    void cp36_huecoHabilitadoSePuedeConsultar() {
        // Preparar

        // Ejecutar
        HuecoAgenda creado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(11, 0), LocalTime.of(11, 30));
        HuecoAgenda consultado = servicio.consultarAgendaDiaria("MED-101", FECHA).get(0);

        // Comprobar
        assertAll(
                () -> assertEquals(creado.getIdHueco(), consultado.getIdHueco()),
                () -> assertEquals("MED-101", consultado.getIdMedico()),
                () -> assertEquals(FECHA, consultado.getFecha()),
                () -> assertEquals(LocalTime.of(11, 0), consultado.getHoraInicio()),
                () -> assertEquals(LocalTime.of(11, 30), consultado.getHoraFin()),
                () -> assertEquals(EstadoHueco.DISPONIBLE, consultado.getEstado()),
                () -> assertNull(consultado.getIdCitaAsociada()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseHabilitacion")
    @DisplayName("PW-H01 a PW-H08 Cubre pares de entradas de habilitación")
    void cubrePairwiseHabilitacion(
            String caso, String idMedico, LocalDate fecha,
            LocalTime inicio, LocalTime fin, boolean valido) {
        // Preparar

        // Ejecutar / Comprobar
        if (valido) {
            assertNotNull(servicio.habilitarHuecoAgenda(idMedico, fecha, inicio, fin), caso);
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.habilitarHuecoAgenda(idMedico, fecha, inicio, fin), caso);
        }
    }

    @Test
    @DisplayName("CP-37 Bloquea un hueco disponible")
    void cp37_bloqueaHuecoDisponible() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        boolean resultado = servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.BLOQUEADO, repositorio.buscarPorId("H-001").getEstado()));
    }

    @Test
    @DisplayName("CP-38 No bloquea un hueco ocupado ni modifica sus datos")
    void cp38_rechazaBloquearHuecoOcupado() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.bloquearHuecoAgenda("H-002", "Operación clínica"));
        assertAll(
                () -> assertEquals(EstadoHueco.OCUPADO, repositorio.buscarPorId("H-002").getEstado()),
                () -> assertEquals("CITA-500", repositorio.buscarPorId("H-002").getIdCitaAsociada()));
    }

    @Test
    @DisplayName("CP-39 Rechaza bloquear un identificador inexistente")
    void cp39_rechazaBloquearHuecoInexistente() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.bloquearHuecoAgenda("H-999", "Mantenimiento"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("idsInvalidos")
    @DisplayName("CP-40 a CP-42 Rechaza IDs de bloqueo nulos o en blanco")
    void cp40_a_cp42_rechazaIdDeBloqueoInvalido(String caso, String idHueco) {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.bloquearHuecoAgenda(idHueco, "Mantenimiento"), caso);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("motivosInvalidos")
    @DisplayName("CP-43 a CP-45 Rechaza motivos inválidos sin alterar el hueco")
    void cp43_a_cp45_rechazaMotivoInvalido(String caso, String motivo) {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.bloquearHuecoAgenda("H-001", motivo), caso);
        assertEquals(EstadoHueco.DISPONIBLE, repositorio.buscarPorId("H-001").getEstado());
    }

    @Test
    @DisplayName("CP-46 Permite repetir el bloqueo de un hueco")
    void cp46_bloqueaHuecoBloqueado() {
        // Preparar
        cargarAgendaBase();
        servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Ejecutar
        boolean resultado = servicio.bloquearHuecoAgenda("H-001", "Segunda solicitud");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.BLOQUEADO, repositorio.buscarPorId("H-001").getEstado()));
    }

    @Test
    @DisplayName("CP-47 Desbloquea un hueco bloqueado")
    void cp47_desbloqueaHuecoBloqueado() {
        // Preparar
        cargarAgendaBase();
        servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Ejecutar
        boolean resultado = servicio.desbloquearHuecoAgenda("H-001");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.DISPONIBLE, repositorio.buscarPorId("H-001").getEstado()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("huecosNoDesbloqueables")
    @DisplayName("CP-48 y CP-49 Rechaza desbloquear estados distintos de BLOQUEADO")
    void cp48_a_cp49_rechazaDesbloquearEstadoIncorrecto(
            String caso, String idHueco, EstadoHueco estado) {
        // Preparar
        cargarAgendaBase();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.desbloquearHuecoAgenda(idHueco), caso);
        assertEquals(estado, repositorio.buscarPorId(idHueco).getEstado());
    }

    @Test
    @DisplayName("CP-50 Rechaza desbloquear un hueco inexistente")
    void cp50_rechazaDesbloquearInexistente() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.desbloquearHuecoAgenda("H-999"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("idsInvalidos")
    @DisplayName("CP-51 a CP-53 Rechaza IDs inválidos al desbloquear")
    void cp51_a_cp53_rechazaIdDeDesbloqueoInvalido(String caso, String idHueco) {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.desbloquearHuecoAgenda(idHueco), caso);
    }

    @Test
    @DisplayName("CP-54 Rechaza desbloquear un hueco dos veces")
    void cp54_rechazaSegundoDesbloqueo() {
        // Preparar
        cargarAgendaBase();
        servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");
        servicio.desbloquearHuecoAgenda("H-001");

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.desbloquearHuecoAgenda("H-001"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseBloqueo")
    @DisplayName("PW-B01 a PW-B10 Cubre pares de estado e identificador con motivo")
    void cubrePairwiseBloqueo(
            String caso, String idHueco, EstadoHueco estadoInicial,
            String motivo, boolean esperado) {
        // Preparar
        cargarAgendaBase();
        if (estadoInicial == EstadoHueco.BLOQUEADO) {
            HuecoAgenda hueco = repositorio.buscarPorId("H-001");
            hueco.setEstado(EstadoHueco.BLOQUEADO);
            repositorio.guardar(hueco);
        }

        // Ejecutar / Comprobar
        if (esperado) {
            assertTrue(servicio.bloquearHuecoAgenda(idHueco, motivo), caso);
            assertEquals(EstadoHueco.BLOQUEADO, repositorio.buscarPorId(idHueco).getEstado());
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.bloquearHuecoAgenda(idHueco, motivo), caso);
        }
    }

    @Test
    @DisplayName("CP-71 Rechaza construir el servicio con repositorio null")
    void cp71_rechazaRepositorioNulo() {
        // Preparar

        // Ejecutar / Comprobar
        assertThrows(NullPointerException.class,
                () -> new GestionAgendasMedicosImpl(null));
    }

    @Test
    @DisplayName("CP-73 Un solapamiento rechazado no modifica la agenda")
    void cp73_solapamientoFallidoConservaLaAgenda() {
        // Preparar
        cargarAgendaBase();
        List<String> idsAntes = servicio.consultarAgendaDiaria("MED-101", FECHA)
                .stream().map(HuecoAgenda::getIdHueco).toList();

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.habilitarHuecoAgenda(
                        "MED-101", FECHA, LocalTime.of(9, 15), LocalTime.of(9, 45)));

        // Comprobar
        assertEquals(idsAntes, servicio.consultarAgendaDiaria("MED-101", FECHA)
                .stream().map(HuecoAgenda::getIdHueco).toList());
    }

    @Test
    @DisplayName("CP-74 Un bloqueo rechazado conserva estado y cita asociada")
    void cp74_bloqueoFallidoConservaHuecoOcupado() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.bloquearHuecoAgenda("H-002", "Operación clínica"));

        // Comprobar
        assertAll(
                () -> assertEquals(EstadoHueco.OCUPADO, repositorio.buscarPorId("H-002").getEstado()),
                () -> assertEquals("CITA-500", repositorio.buscarPorId("H-002").getIdCitaAsociada()));
    }

    @Test
    @DisplayName("CP-75 Bloquear un hueco no modifica los otros")
    void cp75_bloqueoNoAfectaOtrosHuecos() {
        // Preparar
        cargarAgendaBase();

        // Ejecutar
        servicio.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Comprobar
        assertAll(
                () -> assertEquals(EstadoHueco.BLOQUEADO, repositorio.buscarPorId("H-001").getEstado()),
                () -> assertEquals(EstadoHueco.OCUPADO, repositorio.buscarPorId("H-002").getEstado()),
                () -> assertEquals(EstadoHueco.DISPONIBLE, repositorio.buscarPorId("H-003").getEstado()));
    }

    @Test
    @DisplayName("CP-76 Dos servicios comparten el repositorio inyectado")
    void cp76_serviciosCompartenRepositorio() {
        // Preparar
        GestionAgendasMedicos otroServicio = new GestionAgendasMedicosImpl(repositorio);

        // Ejecutar
        HuecoAgenda creado = servicio.habilitarHuecoAgenda(
                "MED-101", FECHA, LocalTime.of(11, 0), LocalTime.of(11, 30));

        // Comprobar
        assertTrue(otroServicio.consultarAgendaDiaria("MED-101", FECHA).stream()
                .anyMatch(h -> h.getIdHueco().equals(creado.getIdHueco())));
    }

    private void cargarAgendaBase() {
        HuecoAgenda disponible = new HuecoAgenda(
                "H-001", "MED-101", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));
        HuecoAgenda ocupado = new HuecoAgenda(
                "H-002", "MED-101", FECHA, LocalTime.of(9, 30), LocalTime.of(10, 0));
        ocupado.setEstado(EstadoHueco.OCUPADO);
        ocupado.setIdCitaAsociada("CITA-500");
        HuecoAgenda otroMedico = new HuecoAgenda(
                "H-003", "MED-102", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30));

        repositorio.guardar(disponible);
        repositorio.guardar(ocupado);
        repositorio.guardar(otroMedico);
    }

    private static void assertHuecoCreado(
            HuecoAgenda hueco, String idMedico, LocalDate fecha,
            LocalTime inicio, LocalTime fin) {
        assertAll(
                () -> assertNotNull(hueco),
                () -> assertEquals(idMedico, hueco.getIdMedico()),
                () -> assertEquals(fecha, hueco.getFecha()),
                () -> assertEquals(inicio, hueco.getHoraInicio()),
                () -> assertEquals(fin, hueco.getHoraFin()),
                () -> assertEquals(EstadoHueco.DISPONIBLE, hueco.getEstado()));
    }

    private static Stream<Arguments> consultasInvalidas() {
        return Stream.of(
                Arguments.of("CP-05", null, FECHA),
                Arguments.of("CP-06", "", FECHA),
                Arguments.of("CP-07", "   ", FECHA),
                Arguments.of("CP-08", "MED-101", null));
    }

    private static Stream<Arguments> pairwiseConsulta() {
        return Stream.of(
                Arguments.of("PW-C01", "MED-101", FECHA, 2, true),
                Arguments.of("PW-C02", "MED-101", FECHA_SIGUIENTE, 0, true),
                Arguments.of("PW-C03", "MED-101", null, 0, false),
                Arguments.of("PW-C04", "MED-999", FECHA, 0, true),
                Arguments.of("PW-C05", "MED-999", FECHA_SIGUIENTE, 0, true),
                Arguments.of("PW-C06", "MED-999", null, 0, false),
                Arguments.of("PW-C07", null, FECHA, 0, false),
                Arguments.of("PW-C08", null, FECHA_SIGUIENTE, 0, false),
                Arguments.of("PW-C09", null, null, 0, false));
    }

    private static Stream<Arguments> medicosInvalidos() {
        return Stream.of(
                Arguments.of("CP-16", null),
                Arguments.of("CP-17", ""),
                Arguments.of("CP-18", "   "));
    }

    private static Stream<Arguments> pairwiseHabilitacion() {
        return Stream.of(
                Arguments.of("PW-H01", "MED-101", FECHA,
                        LocalTime.of(11, 0), LocalTime.of(11, 30), true),
                Arguments.of("PW-H02", "MED-101", FECHA, null, null, false),
                Arguments.of("PW-H03", "MED-101", null, LocalTime.of(11, 0), null, false),
                Arguments.of("PW-H04", "MED-101", null, null, LocalTime.of(11, 30), false),
                Arguments.of("PW-H05", null, FECHA, LocalTime.of(11, 0), null, false),
                Arguments.of("PW-H06", null, FECHA, null, LocalTime.of(11, 30), false),
                Arguments.of("PW-H07", null, null,
                        LocalTime.of(11, 0), LocalTime.of(11, 30), false),
                Arguments.of("PW-H08", null, null, null, null, false));
    }

    private static Stream<Arguments> idsInvalidos() {
        return Stream.of(
                Arguments.of("ID nulo", null),
                Arguments.of("ID vacío", ""),
                Arguments.of("ID en blanco", "   "));
    }

    private static Stream<Arguments> motivosInvalidos() {
        return Stream.of(
                Arguments.of("CP-43", null),
                Arguments.of("CP-44", ""),
                Arguments.of("CP-45", "   "));
    }

    private static Stream<Arguments> huecosNoDesbloqueables() {
        return Stream.of(
                Arguments.of("CP-48", "H-003", EstadoHueco.DISPONIBLE),
                Arguments.of("CP-49", "H-002", EstadoHueco.OCUPADO));
    }

    private static Stream<Arguments> pairwiseBloqueo() {
        return Stream.of(
                Arguments.of("PW-B01", "H-001", EstadoHueco.DISPONIBLE, "Mantenimiento", true),
                Arguments.of("PW-B02", "H-001", EstadoHueco.DISPONIBLE, null, false),
                Arguments.of("PW-B03", "H-002", EstadoHueco.OCUPADO, "Mantenimiento", false),
                Arguments.of("PW-B04", "H-002", EstadoHueco.OCUPADO, null, false),
                Arguments.of("PW-B05", "H-001", EstadoHueco.BLOQUEADO, "Mantenimiento", true),
                Arguments.of("PW-B06", "H-001", EstadoHueco.BLOQUEADO, null, false),
                Arguments.of("PW-B07", "H-999", null, "Mantenimiento", false),
                Arguments.of("PW-B08", "H-999", null, null, false),
                Arguments.of("PW-B09", null, null, "Mantenimiento", false),
                Arguments.of("PW-B10", null, null, null, false));
    }
}
