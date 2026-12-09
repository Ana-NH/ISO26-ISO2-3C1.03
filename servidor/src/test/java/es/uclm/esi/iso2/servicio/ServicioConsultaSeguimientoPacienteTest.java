package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCu10.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.cu05.MatricesCu05;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

class ServicioConsultaSeguimientoPacienteTest {

    private static final String PLAN = "P-1";
    private static final String ID_SOLICITUD = "SOL-SEG-P-1-1";
    private static final LocalDate INICIO = LocalDate.of(2026, 2, 27);
    private static final OcurrenciaSeguimientoDto SIN_RELACIONES = ocurrencia(1);
    private final EntornoCu10 entorno = new EntornoCu10();
    private final RepositorioPrescripcionesSeguimiento planes = new RepositorioPrescripcionesSeguimiento();

    @Nested
    class Dto {

        @Test
        @DisplayName("EU-A01 / EU-A04 · campos válidos y valores mínimos")
        void minimos() {
            assertEquals(PLAN, resumen(PLAN, TIPO, INICIO, 1, UnidadPeriodicidadDto.DIAS, 1).idPrescripcion());
            assertEquals(TIPO, resumen(PLAN, TIPO, INICIO, 1, UnidadPeriodicidadDto.DIAS, 1).codigoTipoPrueba());
            assertEquals(ID_SOLICITUD, solicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION).idSolicitud());
            assertEquals(1, SIN_RELACIONES.numeroOcurrencia());
        }

        @ParameterizedTest(name = "EU-A02 · identificadores y códigos [{0}]")
        @NullSource
        @ValueSource(strings = {"", " "})
        void identificadoresInvalidos(String texto) {
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> resumen(texto, TIPO, INICIO, 1, UnidadPeriodicidadDto.DIAS, 1));
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> resumen(PLAN, texto, INICIO, 1, UnidadPeriodicidadDto.DIAS, 1));
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> new SolicitudSeguimientoDto(texto, EstadoSolicitudSeguimientoDto.CITADA));
        }

        @Test
        @DisplayName("EU-A03 · fecha o unidad ausente")
        void sinFechaOUnidad() {
            assertThrowsExactly(NullPointerException.class,
                    () -> resumen(PLAN, TIPO, null, 1, UnidadPeriodicidadDto.DIAS, 1));
            assertThrowsExactly(NullPointerException.class, () -> resumen(PLAN, TIPO, INICIO, 1, null, 1));
            assertThrowsExactly(NullPointerException.class,
                    () -> new OcurrenciaSeguimientoDto(1, null, Optional.empty(), Optional.empty(), Optional.empty()));
        }

        @ParameterizedTest(name = "EU-A05 · cantidades y ordinal {0}")
        @ValueSource(ints = {0, -1})
        void noPositivos(int valor) {
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> resumen(PLAN, TIPO, INICIO, valor, UnidadPeriodicidadDto.DIAS, 1));
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> resumen(PLAN, TIPO, INICIO, 1, UnidadPeriodicidadDto.DIAS, valor));
            assertThrowsExactly(IllegalArgumentException.class, () -> ocurrencia(valor));
        }

        @Test
        @DisplayName("EU-A06 / EU-A07 · opcionales vacíos, contenedores y estado nulo")
        void contenedores() {
            assertTrue(SIN_RELACIONES.solicitud().isEmpty());
            assertTrue(SIN_RELACIONES.citaVigente().isEmpty());
            assertTrue(SIN_RELACIONES.fechaRealizacion().isEmpty());
            assertTrue(new PaginaOcurrenciasSeguimientoDto(List.of(SIN_RELACIONES), OptionalInt.empty())
                    .siguienteOcurrencia().isEmpty());
            assertThrowsExactly(NullPointerException.class,
                    () -> new OcurrenciaSeguimientoDto(1, INICIO, null, Optional.empty(), Optional.empty()));
            assertThrowsExactly(NullPointerException.class,
                    () -> new OcurrenciaSeguimientoDto(1, INICIO, Optional.empty(), null, Optional.empty()));
            assertThrowsExactly(NullPointerException.class,
                    () -> new OcurrenciaSeguimientoDto(1, INICIO, Optional.empty(), Optional.empty(), null));
            assertThrowsExactly(NullPointerException.class, () -> new PaginaOcurrenciasSeguimientoDto(null, OptionalInt.empty()));
            assertThrowsExactly(NullPointerException.class, () -> new PaginaOcurrenciasSeguimientoDto(List.of(SIN_RELACIONES), null));
            assertThrowsExactly(NullPointerException.class, () -> new SolicitudSeguimientoDto(ID_SOLICITUD, null));
        }

        @Test
        @DisplayName("EU-A08 · copia defensiva y continuación")
        void copiaPagina() {
            var origen = new ArrayList<>(List.of(ocurrencia(4), ocurrencia(5)));
            var pagina = new PaginaOcurrenciasSeguimientoDto(origen, OptionalInt.of(6));
            origen.clear();
            assertEquals(List.of(ocurrencia(4), ocurrencia(5)), pagina.ocurrencias());
            assertThrowsExactly(UnsupportedOperationException.class, () -> pagina.ocurrencias().add(ocurrencia(6)));
            assertEquals(OptionalInt.of(6), pagina.siguienteOcurrencia());
        }

        @Test
        @DisplayName("EU-A09 · lista vacía, elemento nulo y saltos de ordinal")
        void paginasInvalidas() {
            for (var filas : List.of(List.<OcurrenciaSeguimientoDto>of(), List.of(ocurrencia(4), ocurrencia(4)),
                    List.of(ocurrencia(4), ocurrencia(6)), List.of(ocurrencia(5), ocurrencia(4)))) {
                assertThrowsExactly(IllegalArgumentException.class,
                        () -> new PaginaOcurrenciasSeguimientoDto(filas, OptionalInt.empty()));
            }
            assertThrowsExactly(NullPointerException.class,
                    () -> new PaginaOcurrenciasSeguimientoDto(Arrays.asList(ocurrencia(4), null), OptionalInt.empty()));
        }

        @ParameterizedTest(name = "EU-A10 · continuación inválida {0}")
        @ValueSource(ints = {5, 7, 0})
        void continuacionInvalida(int siguiente) {
            assertThrowsExactly(IllegalArgumentException.class, () -> new PaginaOcurrenciasSeguimientoDto(
                    List.of(ocurrencia(4), ocurrencia(5)), OptionalInt.of(siguiente)));
        }

        @Test
        @DisplayName("EU-A11 · fin y continuación en el límite de int")
        void limiteDto() {
            int max = Integer.MAX_VALUE;
            assertTrue(new PaginaOcurrenciasSeguimientoDto(List.of(ocurrencia(max - 1), ocurrencia(max)),
                    OptionalInt.empty()).siguienteOcurrencia().isEmpty());
            for (int siguiente : new int[]{Integer.MIN_VALUE, 1}) {
                assertThrowsExactly(IllegalArgumentException.class, () -> new PaginaOcurrenciasSeguimientoDto(
                        List.of(ocurrencia(max)), OptionalInt.of(siguiente)));
            }
        }

        @Test
        @DisplayName("EU-A12 · proyecciones operativas válidas")
        void combinacionesValidas() {
            for (var estado : List.of(EstadoCitaDto.PROGRAMADA, EstadoCitaDto.CONFIRMADA, EstadoCitaDto.CAMBIO_SOLICITADO)) {
                var cita = citaDto(estado);
                assertEquals(Optional.of(cita), relacion(EstadoSolicitudSeguimientoDto.CITADA, cita, null).citaVigente());
            }
            assertEquals(Optional.of(FECHA), relacion(EstadoSolicitudSeguimientoDto.REALIZADA, null, FECHA).fechaRealizacion());
            assertTrue(relacion(EstadoSolicitudSeguimientoDto.REALIZADA, null, null).fechaRealizacion().isEmpty());
        }

        @Test
        @DisplayName("EU-A13 / EU-A14 · combinaciones operativas inválidas")
        void combinacionesInvalidas() {
            for (var estado : Arrays.asList(null, EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION,
                    EstadoSolicitudSeguimientoDto.REALIZADA)) {
                assertThrowsExactly(IllegalArgumentException.class, () -> relacion(estado, citaDto(EstadoCitaDto.PROGRAMADA), null));
            }
            for (var estado : List.of(EstadoCitaDto.CANCELADA, EstadoCitaDto.REALIZADA)) {
                assertThrowsExactly(IllegalArgumentException.class,
                        () -> relacion(EstadoSolicitudSeguimientoDto.CITADA, citaDto(estado), null));
            }
            for (var estado : Arrays.asList(null, EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION,
                    EstadoSolicitudSeguimientoDto.CITADA)) {
                assertThrowsExactly(IllegalArgumentException.class, () -> relacion(estado, null, FECHA));
            }
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> relacion(EstadoSolicitudSeguimientoDto.CITADA, citaDto(EstadoCitaDto.PROGRAMADA), FECHA));
        }

        @Test
        @DisplayName("EU-A15 · cita vigente incompleta")
        void citaIncompleta() {
            for (String texto : Arrays.asList(null, "", " ")) {
                comprobarCitaInvalida(new CitaPacienteDto(texto, FECHA, TIPO, EstadoCitaDto.PROGRAMADA));
                comprobarCitaInvalida(new CitaPacienteDto(CITA, FECHA, texto, EstadoCitaDto.PROGRAMADA));
            }
            comprobarCitaInvalida(new CitaPacienteDto(CITA, null, TIPO, EstadoCitaDto.PROGRAMADA));
            comprobarCitaInvalida(new CitaPacienteDto(CITA, FECHA, TIPO, null));
        }

        private void comprobarCitaInvalida(CitaPacienteDto cita) {
            assertThrowsExactly(IllegalArgumentException.class,
                    () -> relacion(EstadoSolicitudSeguimientoDto.CITADA, cita, null));
        }
    }

    @ParameterizedTest(name = "EU-C01 · {0} propios y {1} ajenos")
    @CsvSource({"0,0", "1,0", "3,0", "0,2", "2,2"})
    void planesPropios(int propios, int ajenos) {
        for (int i = 0; i < propios; i++) {
            planes.guardar(plan("A" + i, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 1));
        }
        for (int i = 0; i < ajenos; i++) {
            planes.guardar(plan("B" + i, OTRO_PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 1));
        }
        assertEquals(java.util.stream.IntStream.range(0, propios).mapToObj(i -> "A" + i).toList(),
                servicio(3).consultarSeguimientos(PACIENTE).stream().map(SeguimientoPacienteDto::idPrescripcion).toList());
    }

    @Test
    @DisplayName("EU-C02 · orden, proyección íntegra e inmutabilidad")
    void ordenDePlanes() {
        planes.guardar(plan("A3", PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 1));
        planes.guardar(plan("B1", OTRO_PACIENTE, INICIO.minusDays(2), 1, UnidadPeriodicidad.DIAS, 1));
        planes.guardar(plan("A1", PACIENTE, INICIO, 2, UnidadPeriodicidad.MESES, 3));
        planes.guardar(plan("A2", PACIENTE, INICIO.minusDays(1), 2, UnidadPeriodicidad.SEMANAS, 2));
        var lista = servicio(3).consultarSeguimientos(PACIENTE);
        assertEquals(List.of(resumen("A2", TIPO, INICIO.minusDays(1), 2, UnidadPeriodicidadDto.SEMANAS, 2),
                resumen("A1", TIPO, INICIO, 2, UnidadPeriodicidadDto.MESES, 3),
                resumen("A3", TIPO, INICIO, 1, UnidadPeriodicidadDto.DIAS, 1)), lista);
        assertThrowsExactly(UnsupportedOperationException.class, () -> lista.add(lista.getFirst()));
    }

    @ParameterizedTest(name = "{0} · total {1}, máximo {2}, desde {3}")
    @CsvSource({"EU-D01,9,3,1,3,4", "EU-D01,9,3,4,3,7", "EU-D01,9,3,7,3,0",
            "EU-D02,8,3,7,2,0", "EU-D02,8,3,2,3,5", "EU-D03,1,1,1,1,0",
            "EU-D03,3,1,1,1,2", "EU-D03,3,1,3,1,0"})
    void bordesDePagina(String caso, int total, int maximo, int inicio, int filas, int siguiente) {
        guardarPlan(total);
        comprobarPagina(pagina(servicio(maximo), inicio), inicio, filas, siguiente);
    }

    @Test
    @DisplayName("EU-D06 / EU-D07 · validación y ocultación del plan ajeno")
    void entradasDePagina() {
        var consultasPlan = new AtomicInteger();
        var planesObservados = new RepositorioPrescripcionesSeguimiento() {
            @Override public synchronized PrescripcionSeguimiento buscarPorId(String id) {
                consultasPlan.incrementAndGet();
                return super.buscarPorId(id);
            }
        };
        planesObservados.guardar(plan(PLAN, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 3));
        planesObservados.guardar(plan("Q", OTRO_PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 1));
        var contador = new SolicitudesObservadas(entorno.pacientes);
        var operaciones = new OperacionesCitas(entorno.citas, contador, entorno.agendas);
        var consulta = new ServicioConsultaSeguimientoPaciente(planesObservados, operaciones, entorno.realizaciones, 3);
        for (String id : Arrays.asList(null, "", " ")) {
            assertThrowsExactly(IllegalArgumentException.class, () -> consulta.consultarOcurrencias(PACIENTE, id, 1));
        }
        for (int ordinal : new int[]{0, -1}) {
            assertThrowsExactly(IllegalArgumentException.class, () -> consulta.consultarOcurrencias(PACIENTE, PLAN, ordinal));
        }
        assertEquals(0, consultasPlan.get());
        assertThrowsExactly(IllegalArgumentException.class, () -> consulta.consultarOcurrencias(PACIENTE, PLAN, 4));
        assertEquals(1, consultasPlan.get());
        assertEquals(Optional.empty(), consulta.consultarOcurrencias(PACIENTE, "Q", 1));
        assertEquals(Optional.empty(), consulta.consultarOcurrencias(PACIENTE, "Q", 2));
        assertEquals(Optional.empty(), consulta.consultarOcurrencias(PACIENTE, "desconocido", 1));
        assertEquals(0, contador.lecturas.get());
    }

    @Test
    @DisplayName("EU-D08 · plan de tamaño MAX y último ordinal")
    void limiteDePagina() {
        guardarPlan(Integer.MAX_VALUE);
        var contador = new SolicitudesObservadas(entorno.pacientes);
        var consulta = servicio(100, contador);
        comprobarPagina(pagina(consulta, 1), 1, 100, 101);
        assertEquals(100, contador.lecturas.getAndSet(0));
        comprobarPagina(pagina(consulta, Integer.MAX_VALUE - 100), Integer.MAX_VALUE - 100, 100, Integer.MAX_VALUE);
        assertEquals(100, contador.lecturas.getAndSet(0));
        comprobarPagina(pagina(consulta, Integer.MAX_VALUE), Integer.MAX_VALUE, 1, 0);
        assertEquals(1, contador.lecturas.get());
    }

    @ParameterizedTest(name = "{0} · {1}")
    @CsvSource({"EU-E01,DIAS,2,2026-02-27,2026-03-01,2026-03-03",
            "EU-E02,SEMANAS,2,2026-12-28,2027-01-11,2027-01-25",
            "EU-E03,MESES,1,2023-01-31,2023-02-28,2023-03-31",
            "EU-E03,MESES,1,2024-01-31,2024-02-29,2024-03-31",
            "EU-E04,MESES,2,2024-01-31,2024-03-31,2024-05-31"})
    void calendario(String caso, UnidadPeriodicidad unidad, int intervalo, LocalDate primera, LocalDate segunda,
            LocalDate tercera) {
        planes.guardar(plan(PLAN, PACIENTE, primera, intervalo, unidad, 3));
        assertEquals(List.of(primera, segunda, tercera), pagina(servicio(3), 1).ocurrencias().stream()
                .map(OcurrenciaSeguimientoDto::fechaTeorica).toList());
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}, {5}")
    @MethodSource("matrizP2")
    void matrizCalendario(String caso, String unidad, int intervalo, String inicio, int maximo, String posicion) {
        LocalDate fecha = switch (inicio) {
            case "Día 15" -> LocalDate.of(2023, 1, 15);
            case "31 ene común" -> LocalDate.of(2023, 1, 31);
            case "31 ene bisiesto" -> LocalDate.of(2024, 1, 31);
            default -> throw new AssertionError(inicio);
        };
        var tipo = switch (unidad) {
            case "Días" -> UnidadPeriodicidad.DIAS;
            case "Semanas" -> UnidadPeriodicidad.SEMANAS;
            case "Meses" -> UnidadPeriodicidad.MESES;
            default -> throw new AssertionError(unidad);
        };
        int total = switch (posicion) {
            case "Final completa" -> 3 * maximo;
            case "Final parcial" -> 4 * maximo - 1;
            default -> 3 * maximo + 1;
        };
        int desde = switch (posicion) {
            case "Primera" -> 1;
            case "Intermedia" -> maximo + 1;
            case "Final completa" -> 2 * maximo + 1;
            case "Final parcial" -> 3 * maximo + 1;
            default -> throw new AssertionError(posicion);
        };
        planes.guardar(plan(PLAN, PACIENTE, fecha, intervalo, tipo, total));
        var pagina = pagina(servicio(maximo), desde);
        int filas = posicion.equals("Final parcial") ? maximo - 1 : maximo;
        comprobarPagina(pagina, desde, filas, posicion.startsWith("Final") ? 0 : desde + filas);
        for (var ocurrencia : pagina.ocurrencias()) {
            long desplazamiento = (ocurrencia.numeroOcurrencia() - 1L) * intervalo;
            LocalDate esperada = switch (tipo) {
                case DIAS -> fecha.plusDays(desplazamiento);
                case SEMANAS -> fecha.plusWeeks(desplazamiento);
                case MESES -> fecha.plusMonths(desplazamiento);
            };
            assertEquals(esperada, ocurrencia.fechaTeorica());
            comprobarAusenciaOperativa(ocurrencia);
        }
    }

    static Stream<Arguments> matrizP2() throws IOException {
        return MatricesCu05.filas("P2", 14, 88, List.of(List.of("Días", "Semanas", "Meses"), List.of("1", "2"),
                List.of("Día 15", "31 ene común", "31 ene bisiesto"), List.of("1", "3", "100"),
                List.of("Primera", "Intermedia", "Final completa", "Final parcial")),
                fila -> !fila.get(3).equals("1") || !fila.get(4).equals("Final parcial"));
    }

    @ParameterizedTest(name = "EU-F01 · {0}")
    @ValueSource(strings = {"ausente", "PENDIENTE_CITACION", "CITADA", "REALIZADA"})
    void estadosDeSolicitud(String estado) {
        guardarPlan(1);
        switch (estado) {
            case "ausente" -> { }
            case "PENDIENTE_CITACION" -> guardarSolicitud(estado);
            case "CITADA" -> {
                guardarSolicitud(estado);
                guardarCita(CITA, ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.PROGRAMADA);
            }
            case "REALIZADA" -> cadenaRealizada(true);
            default -> throw new AssertionError(estado);
        }
        var actual = primera();
        assertEquals(INICIO, actual.fechaTeorica());
        assertEquals(estado.equals("ausente") ? Optional.empty()
                : Optional.of(solicitud(EstadoSolicitudSeguimientoDto.valueOf(estado))), actual.solicitud());
        assertEquals(estado.equals("CITADA"), actual.citaVigente().isPresent());
        assertEquals(estado.equals("REALIZADA"), actual.fechaRealizacion().isPresent());
    }

    @ParameterizedTest(name = "EU-F02 · solicitud incompatible por {0}")
    @ValueSource(strings = {"paciente", "tipo", "médico", "identificador", "desconocido", "nulo"})
    void solicitudIncoherente(String variante) {
        guardarPlan(1);
        var solicitudes = new SolicitudesObservadas(entorno.pacientes);
        var solicitud = new SolicitudPrueba(ID_SOLICITUD, variante.equals("paciente") ? OTRO_PACIENTE : PACIENTE,
                variante.equals("médico") ? MEDICO : OTRO_MEDICO, variante.equals("tipo") ? "OTRO-TIPO" : TIPO,
                "indicación de prueba", "justificación de prueba", Prioridad.ORDINARIO);
        solicitud.setEstado(switch (variante) {
            case "desconocido" -> "DESCONOCIDO";
            case "nulo" -> null;
            default -> SolicitudPrueba.PENDIENTE_CITACION;
        });
        solicitudes.guardar(solicitud);
        solicitudes.idIncoherente = variante.equals("identificador");
        var avisos = new ArrayList<java.util.logging.LogRecord>();
        var logger = java.util.logging.Logger.getLogger(ServicioConsultaSeguimientoPaciente.class.getName());
        var observador = new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord aviso) {
                avisos.add(aviso);
            }
            @Override public void flush() { }
            @Override public void close() { }
        };
        logger.addHandler(observador);
        try {
            var resultado = pagina(servicio(1, solicitudes), 1).ocurrencias().getFirst();
            assertEquals(INICIO, resultado.fechaTeorica());
            comprobarAusenciaOperativa(resultado);
        } finally {
            logger.removeHandler(observador);
        }
        assertFalse(avisos.isEmpty());
        for (var aviso : avisos) {
            assertNull(aviso.getParameters());
            assertNull(aviso.getThrown());
            for (String dato : List.of(ID_SOLICITUD, PACIENTE, OTRO_PACIENTE, MEDICO, OTRO_MEDICO, TIPO,
                    "indicación de prueba", "justificación de prueba", "DESCONOCIDO")) {
                assertFalse(aviso.getMessage().contains(dato));
            }
        }
        assertNotNull(solicitudes.buscarPorId(ID_SOLICITUD));
    }

    @ParameterizedTest(name = "EU-G01 · cita {0}")
    @NullSource
    @EnumSource(EstadoCita.class)
    void estadosDeCita(EstadoCita estado) {
        guardarPlan(1);
        String estadoSolicitud = estado == null || estado == EstadoCita.CANCELADA ? SolicitudPrueba.PENDIENTE_CITACION
                : estado == EstadoCita.REALIZADA ? SolicitudPrueba.REALIZADA : SolicitudPrueba.CITADA;
        guardarSolicitud(estadoSolicitud);
        if (estado != null) {
            guardarCita(CITA, ID_SOLICITUD, PACIENTE, TIPO, estado);
        }
        var actual = primera();
        assertEquals(EstadoSolicitudSeguimientoDto.valueOf(estadoSolicitud), actual.solicitud().orElseThrow().estado());
        if (estadoSolicitud.equals(SolicitudPrueba.CITADA)) {
            assertEquals(citaDto(EstadoCitaDto.valueOf(estado.name())), actual.citaVigente().orElseThrow());
        } else {
            assertTrue(actual.citaVigente().isEmpty());
        }
        assertTrue(actual.fechaRealizacion().isEmpty());
    }

    @Test
    @DisplayName("EU-G02 · reprogramación, cancelación y recitación con CU13 real")
    void cicloDeCita() {
        guardarPlan(1);
        guardarSolicitud(SolicitudPrueba.PENDIENTE_CITACION);
        entorno.guardarHueco("original", MEDICO, FECHA, EstadoHueco.DISPONIBLE, null);
        entorno.guardarHueco("destino", MEDICO, FECHA.plusHours(1), EstadoHueco.DISPONIBLE, null);
        var cita = entorno.administrativa.asignarCita(ID_SOLICITUD, "original");
        assertEquals(FECHA, primera().citaVigente().orElseThrow().fecha());
        entorno.administrativa.reprogramarCita(cita.getIdCita(), "destino");
        assertEquals(new CitaPacienteDto(cita.getIdCita(), FECHA.plusHours(1), TIPO, EstadoCitaDto.PROGRAMADA),
                primera().citaVigente().orElseThrow());
        entorno.administrativa.cancelarCita(cita.getIdCita());
        assertEquals(solicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION), primera().solicitud().orElseThrow());
        assertTrue(primera().citaVigente().isEmpty());
        var nueva = entorno.administrativa.asignarCita(ID_SOLICITUD, "original");
        assertNotEquals(cita.getIdCita(), nueva.getIdCita());
        assertEquals(nueva.getIdCita(), primera().citaVigente().orElseThrow().idCita());
    }

    @ParameterizedTest(name = "EU-G03 · vínculo de cita {0}")
    @ValueSource(strings = {"ajena", "solicitud", "tipo", "duplicada"})
    void citaIncoherente(String variante) {
        guardarPlan(1);
        guardarSolicitud(SolicitudPrueba.CITADA);
        guardarCita(CITA, variante.equals("solicitud") ? "S-AJENA" : ID_SOLICITUD,
                variante.equals("ajena") ? OTRO_PACIENTE : PACIENTE, variante.equals("tipo") ? "OTRO-TIPO" : TIPO,
                EstadoCita.PROGRAMADA);
        if (variante.equals("duplicada")) {
            guardarCita("C2", ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.CONFIRMADA);
        }
        comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto.CITADA, primera());
    }

    @ParameterizedTest(name = "EU-G04 · {0} frente a cita {1}")
    @CsvSource({"CITADA,ausente", "CITADA,REALIZADA", "REALIZADA,CONFIRMADA", "PENDIENTE_CITACION,PROGRAMADA"})
    void estadosIncompatibles(EstadoSolicitudSeguimientoDto solicitud, String cita) {
        guardarPlan(1);
        guardarSolicitud(solicitud.name());
        if (!cita.equals("ausente")) {
            guardarCita(CITA, ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.valueOf(cita));
        }
        comprobarSoloSolicitud(solicitud, primera());
    }

    @ParameterizedTest(name = "EU-H01 · realizador {0}")
    @ValueSource(strings = {MEDICO, OTRO_MEDICO})
    void realizacionVerificable(String realizador) {
        guardarPlan(1);
        cadenaRealizada(false);
        entorno.realizaciones.insertar(prueba(CITA, ID_SOLICITUD, PACIENTE, TIPO, realizador));
        var actual = primera();
        assertEquals(solicitud(EstadoSolicitudSeguimientoDto.REALIZADA), actual.solicitud().orElseThrow());
        assertEquals(Optional.of(FECHA), actual.fechaRealizacion());
        assertTrue(actual.citaVigente().isEmpty());
    }

    @ParameterizedTest(name = "EU-H02 · evidencia {0}")
    @ValueSource(strings = {"ausente", "paciente", "cita", "solicitud", "tipo"})
    void realizacionIncompatible(String variante) {
        guardarPlan(1);
        cadenaRealizada(false);
        var prueba = prueba(variante.equals("cita") ? "C2" : CITA,
                variante.equals("solicitud") ? "S2" : ID_SOLICITUD,
                variante.equals("paciente") ? OTRO_PACIENTE : PACIENTE,
                variante.equals("tipo") ? "OTRO-TIPO" : TIPO, MEDICO);
        if (!variante.equals("ausente")) {
            entorno.realizaciones.insertar(prueba);
        }
        // El índice real no puede devolver una prueba de C2 al consultar C1.
        var soloCitaIncompatible = new RepositorioPruebasRealizadas() {
            @Override public synchronized Optional<PruebaRealizada> buscarPorCita(String id) {
                assertEquals(CITA, id);
                return Optional.of(prueba);
            }
        };
        var consulta = variante.equals("cita")
                ? new ServicioConsultaSeguimientoPaciente(planes, entorno.operaciones, soloCitaIncompatible, 1)
                : servicio(1);
        comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto.REALIZADA, pagina(consulta, 1).ocurrencias().getFirst());
    }

    @Test
    @DisplayName("EU-H03 · historial legado con fecha, paciente y tipo coincidentes")
    void pruebaLegada() {
        guardarPlan(1);
        cadenaRealizada(false);
        var legado = new PruebaRealizada("LEGADA", PACIENTE, METADATOS.modalidad(), TIPO, FECHA, false);
        assertNull(legado.getIdCita());
        assertNull(legado.getIdSolicitud());
        var legadoObservable = new RepositorioPruebasRealizadas() {
            @Override public synchronized Optional<PruebaRealizada> buscarPorCita(String id) {
                assertEquals(CITA, id);
                return Optional.of(legado);
            }
        };
        var consulta = new ServicioConsultaSeguimientoPaciente(planes, entorno.operaciones, legadoObservable, 1);
        comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto.REALIZADA, pagina(consulta, 1).ocurrencias().getFirst());
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}")
    @MethodSource("matrizP3")
    void matrizRelaciones(String caso, String estado, String estadoCita, String realizacion, String coherencia) {
        guardarPlan(1);
        var solicitudEsperada = switch (estado) {
            case "Ausente" -> Optional.<SolicitudSeguimientoDto>empty();
            case "Pendiente" -> Optional.of(solicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION));
            case "Citada" -> Optional.of(solicitud(EstadoSolicitudSeguimientoDto.CITADA));
            case "Realizada" -> Optional.of(solicitud(EstadoSolicitudSeguimientoDto.REALIZADA));
            default -> throw new AssertionError(estado);
        };
        solicitudEsperada.ifPresent(s -> guardarSolicitud(s.estado().name()));
        var cita = switch (estadoCita) {
            case "Ausente" -> null;
            case "Cancelada histórica" -> EstadoCita.CANCELADA;
            case "Programada" -> EstadoCita.PROGRAMADA;
            case "Confirmada" -> EstadoCita.CONFIRMADA;
            case "Cambio solicitado" -> EstadoCita.CAMBIO_SOLICITADO;
            case "Realizada" -> EstadoCita.REALIZADA;
            default -> throw new AssertionError(estadoCita);
        };
        if (cita != null) {
            guardarCita(CITA, ID_SOLICITUD, PACIENTE, TIPO, cita);
        }
        if (realizacion.equals("Presente")) {
            entorno.realizaciones.insertar(prueba(CITA, ID_SOLICITUD, PACIENTE, TIPO, MEDICO));
        }
        var citaEsperada = estado.equals("Citada") ? Optional.of(citaDto(EstadoCitaDto.valueOf(cita.name())))
                : Optional.<CitaPacienteDto>empty();
        assertEquals(new OcurrenciaSeguimientoDto(1, INICIO, solicitudEsperada, citaEsperada,
                realizacion.equals("Presente") ? Optional.of(FECHA) : Optional.empty()), primera());
    }

    static Stream<Arguments> matrizP3() throws IOException {
        return MatricesCu05.filas("P3", 7, 31, List.of(List.of("Ausente", "Pendiente", "Citada", "Realizada"),
                List.of("Ausente", "Cancelada histórica", "Programada", "Confirmada", "Cambio solicitado", "Realizada"),
                List.of("Ausente", "Presente"), List.of("Sin vínculo operativo", "Verificada")), fila -> {
                    String solicitud = fila.get(0);
                    String cita = fila.get(1);
                    boolean realizada = fila.get(2).equals("Presente");
                    boolean verificada = fila.get(3).equals("Verificada");
                    return switch (solicitud) {
                        case "Ausente" -> cita.equals("Ausente") && !realizada && !verificada;
                        case "Pendiente" -> !realizada && (verificada ? cita.equals("Cancelada histórica")
                                : cita.equals("Ausente"));
                        case "Citada" -> !realizada && verificada
                                && List.of("Programada", "Confirmada", "Cambio solicitado").contains(cita);
                        case "Realizada" -> cita.equals("Realizada") && realizada && verificada;
                        default -> false;
                    };
                });
    }

    @Test
    @DisplayName("EU-J01 · lecturas de repositorio filtradas e independientes")
    void repositorios() {
        guardarPlan(1);
        planes.guardar(plan("Q", OTRO_PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 2));
        var propios = planes.consultarPorPaciente(PACIENTE);
        assertEquals(List.of(PLAN), propios.stream().map(PrescripcionSeguimiento::getIdPrescripcion).toList());
        assertThrowsExactly(UnsupportedOperationException.class, propios::clear);
        guardarCita("vigente", ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.PROGRAMADA);
        guardarCita("hecha", ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.REALIZADA);
        guardarCita("cancelada", ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.CANCELADA);
        guardarCita("ajena", ID_SOLICITUD, OTRO_PACIENTE, TIPO, EstadoCita.PROGRAMADA);
        guardarCita("otra-solicitud", "S2", PACIENTE, TIPO, EstadoCita.PROGRAMADA);
        entorno.citas.guardar(new Cita("legada", PACIENTE, FECHA, TIPO));
        var citas = entorno.citas.consultarNoCanceladasPorSolicitudes(PACIENTE, Set.of(ID_SOLICITUD));
        assertEquals(Set.of("vigente", "hecha"), Set.copyOf(citas.stream().map(Cita::getIdCita).toList()));
        citas.stream().filter(cita -> cita.getIdCita().equals("vigente")).findFirst().orElseThrow()
                .setEstado(EstadoCita.CANCELADA);
        assertEquals(EstadoCita.PROGRAMADA, entorno.citas.buscarPorId("vigente").getEstado());
        assertThrowsExactly(UnsupportedOperationException.class, citas::clear);
        assertTrue(entorno.citas.consultarNoCanceladasPorSolicitudes(PACIENTE, Set.of()).isEmpty());
    }

    @Test
    @DisplayName("EU-J02 · regla compartida de identificación y emisión")
    void identificadorPeriodico() {
        var plan = plan(PLAN, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 12);
        assertEquals("SOL-SEG-P-1-1", ServicioSeguimientoPeriodico.idSolicitudOcurrencia(plan, 1));
        assertEquals("SOL-SEG-P-1-12", ServicioSeguimientoPeriodico.idSolicitudOcurrencia(plan, 12));
        var seguimiento = seguimiento(Clock.fixed(INSTANTE, MADRID));
        var registrada = seguimiento.registrarPrescripcion(PACIENTE, OTRO_MEDICO, TIPO, "indicación",
                "justificación", Prioridad.ORDINARIO, FECHA.toLocalDate(), 1, UnidadPeriodicidad.DIAS, 1);
        String esperado = "SOL-SEG-" + registrada.getIdPrescripcion() + "-1";
        assertNotNull(entorno.solicitudes.buscarPorId(esperado));
        var consulta = servicio(1).consultarOcurrencias(PACIENTE, registrada.getIdPrescripcion(), 1).orElseThrow();
        assertEquals(new SolicitudSeguimientoDto(esperado, EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION),
                consulta.ocurrencias().getFirst().solicitud().orElseThrow());
    }

    @Test
    @DisplayName("CON01 / INT09 · consulta entre pasadas de generación reales")
    void duranteGeneracion() throws Exception {
        var segundaPasada = new CountDownLatch(1);
        var segundaTerminada = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var lecturas = new AtomicInteger();
        var reloj = new Clock() {
            @Override public ZoneId getZone() {
                return MADRID;
            }

            @Override public Clock withZone(ZoneId zona) {
                return Clock.fixed(INSTANTE, zona);
            }

            @Override public Instant instant() {
                int lectura = lecturas.incrementAndGet();
                if (lectura == 2) {
                    segundaPasada.countDown();
                    esperar(liberar);
                } else if (lectura == 3) {
                    segundaTerminada.countDown();
                }
                return lectura == 1 ? INSTANTE : INSTANTE.plus(Duration.ofDays(1));
            }
        };
        planes.guardar(plan(PLAN, PACIENTE, FECHA.toLocalDate(), 1, UnidadPeriodicidad.DIAS, 2));
        var programador = new ProgramadorSeguimientoPeriodico(seguimiento(reloj), Duration.ofMillis(1));
        try {
            programador.iniciar();
            esperar(segundaPasada);
            var parciales = pagina(servicio(2), 1).ocurrencias();
            assertEquals(solicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION),
                    parciales.getFirst().solicitud().orElseThrow());
            assertEquals(FECHA.toLocalDate().plusDays(1), parciales.getLast().fechaTeorica());
            comprobarAusenciaOperativa(parciales.getLast());
            liberar.countDown();
            esperar(segundaTerminada);
            assertEquals(List.of(ID_SOLICITUD, "SOL-SEG-P-1-2"), pagina(servicio(2), 1).ocurrencias().stream()
                    .map(fila -> fila.solicitud().orElseThrow().idSolicitud()).toList());
            assertEquals(2, entorno.solicitudes.consultarPendientes().size());
        } finally {
            liberar.countDown();
            programador.close();
        }
    }

    @ParameterizedTest(name = "{0} / INT09 · página durante {1}")
    @CsvSource({"CON02,asignación", "CON03,reprogramación", "CON04,cancelación", "CON05,realización"})
    void capturaAtomica(String caso, String transicion) throws Exception {
        guardarPlan(1);
        boolean asignacion = transicion.equals("asignación");
        entorno.guardarHueco("destino", MEDICO, FECHA.plusHours(1), EstadoHueco.DISPONIBLE, null);
        if (asignacion) {
            guardarSolicitud(SolicitudPrueba.PENDIENTE_CITACION);
            comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION, primera());
        } else {
            entorno.preparar(CITA, ID_SOLICITUD, HUECO, PACIENTE, MEDICO, EstadoCita.CONFIRMADA, FECHA);
            assertEquals(citaDto(EstadoCitaDto.CONFIRMADA), primera().citaVigente().orElseThrow());
        }
        var punto = transicion.equals("realización") ? EntornoCu10.Punto.REALIZACION : EntornoCu10.Punto.CITA;
        boolean despues = punto != EntornoCu10.Punto.REALIZACION;
        var dentro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var iniciado = new CountDownLatch(1);
        var escritor = new AtomicReference<Thread>();
        var lector = new AtomicReference<Thread>();
        entorno.intervencion = (mutacion, trasEscritura) -> {
            if (mutacion == punto && trasEscritura == despues && dentro.getCount() > 0) {
                escritor.set(Thread.currentThread());
                dentro.countDown();
                esperar(liberar);
            }
        };
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            var escritura = ejecutor.submit(() -> {
                switch (transicion) {
                    case "asignación" -> entorno.administrativa.asignarCita(ID_SOLICITUD, "destino");
                    case "reprogramación" -> entorno.administrativa.reprogramarCita(CITA, "destino");
                    case "cancelación" -> entorno.administrativa.cancelarCita(CITA);
                    case "realización" -> entorno.registrar(null);
                    default -> throw new AssertionError(transicion);
                }
            });
            esperar(dentro);
            var lectura = ejecutor.submit(() -> {
                lector.set(Thread.currentThread());
                iniciado.countDown();
                return primera();
            });
            esperar(iniciado);
            comprobarEsperaEnAgendas(lector.get(), escritor.get());
            liberar.countDown();
            escritura.get(5, TimeUnit.SECONDS);
            var actual = lectura.get(5, TimeUnit.SECONDS);
            switch (transicion) {
                case "asignación", "reprogramación" -> {
                    var cita = actual.citaVigente().orElseThrow();
                    assertEquals(EstadoSolicitudSeguimientoDto.CITADA, actual.solicitud().orElseThrow().estado());
                    assertEquals(EstadoCitaDto.PROGRAMADA, cita.estado());
                    assertEquals(FECHA.plusHours(1), cita.fecha());
                    assertEquals(entorno.agendas.buscarPorId("destino").getIdCitaAsociada(), cita.idCita());
                    if (!asignacion) {
                        assertEquals(CITA, cita.idCita());
                    }
                    assertTrue(actual.fechaRealizacion().isEmpty());
                }
                case "cancelación" -> {
                    comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION, actual);
                    var nueva = entorno.administrativa.asignarCita(ID_SOLICITUD, "destino");
                    assertNotEquals(CITA, nueva.getIdCita());
                    assertEquals(nueva.getIdCita(), primera().citaVigente().orElseThrow().idCita());
                }
                case "realización" -> {
                    assertEquals(EstadoSolicitudSeguimientoDto.REALIZADA, actual.solicitud().orElseThrow().estado());
                    assertEquals(Optional.of(FECHA), actual.fechaRealizacion());
                    assertTrue(actual.citaVigente().isEmpty());
                }
                default -> throw new AssertionError(transicion);
            }
        } finally {
            liberar.countDown();
            cerrar(ejecutor);
        }
    }

    @Test
    @DisplayName("CON07 · ausencia de mutaciones en consultas consecutivas")
    void soloLectura() {
        guardarPlan(1);
        entorno.preparar(CITA, ID_SOLICITUD, HUECO, PACIENTE, MEDICO, EstadoCita.CONFIRMADA, FECHA);
        entorno.registrar(null);
        var datos = entorno.estado(CITA, ID_SOLICITUD, HUECO, PACIENTE);
        var resumen = servicio(1).consultarSeguimientos(PACIENTE);
        var prescripciones = planes.consultarTodas();
        var idsSolicitud = entorno.solicitudes.consultarPorMedico(OTRO_MEDICO).stream()
                .map(SolicitudPrueba::getIdSolicitud).toList();
        var idsCita = entorno.citas.consultarPorPaciente(PACIENTE).stream().map(Cita::getIdCita).toList();
        var pruebas = entorno.realizaciones.listarRealizaciones().stream().map(EntornoCu10::camposRealizacion).toList();
        var escrituras = entorno.escrituras.get();
        var primera = primera();
        assertEquals(primera, primera());
        assertEquals(Optional.of(FECHA), primera.fechaRealizacion());
        assertEquals(resumen, servicio(1).consultarSeguimientos(PACIENTE));
        assertEquals(prescripciones, planes.consultarTodas());
        assertEquals(idsSolicitud, entorno.solicitudes.consultarPorMedico(OTRO_MEDICO).stream()
                .map(SolicitudPrueba::getIdSolicitud).toList());
        assertEquals(idsCita, entorno.citas.consultarPorPaciente(PACIENTE).stream().map(Cita::getIdCita).toList());
        assertEquals(pruebas, entorno.realizaciones.listarRealizaciones().stream()
                .map(EntornoCu10::camposRealizacion).toList());
        assertEquals(datos, entorno.estado(CITA, ID_SOLICITUD, HUECO, PACIENTE));
        assertEquals(escrituras, entorno.escrituras.get());
    }

    @Test
    @DisplayName("PERF01 · accesos acotados por página para planes ordinarios y masivos")
    void accesosAcotados() {
        var contador = new SolicitudesObservadas(entorno.pacientes);
        for (int total : new int[]{100, 101, 10_001, Integer.MAX_VALUE}) {
            String id = "P-" + total;
            planes.guardar(plan(id, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, total));
            for (int maximo : new int[]{1, 100, 300}) {
                var consulta = servicio(maximo, contador);
                for (int desde : new int[]{1, total / 2, Math.max(1, total - 10), total}) {
                    int filas = Math.min(maximo, total - desde + 1);
                    long posterior = (long) desde + filas;
                    var pagina = consulta.consultarOcurrencias(PACIENTE, id, desde).orElseThrow();
                    comprobarPagina(pagina, desde, filas, posterior > total ? 0 : (int) posterior);
                    assertEquals(filas, contador.lecturas.getAndSet(0));
                    assertEquals(INICIO.plusDays(desde - 1L), pagina.ocurrencias().getFirst().fechaTeorica());
                    assertEquals(INICIO.plusDays(posterior - 2), pagina.ocurrencias().getLast().fechaTeorica());
                }
            }
        }
    }

    @Test
    @DisplayName("PERF02 · perfil de planes vacíos y enriquecidos")
    void medirCalendarios() {
        for (int total : new int[]{100, 101, 10_001, Integer.MAX_VALUE}) {
            String id = "P-" + total;
            planes.guardar(plan(id, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, total));
            for (int desde : new int[]{1, total / 2, Math.max(1, total - 99)}) {
                for (int maximo : new int[]{1, 100, 300}) {
                    var consulta = servicio(maximo);
                    int filas = Math.min(maximo, total - desde + 1);
                    medir("PERF02 vacío total=" + total + " desde=" + desde + " máximo=" + maximo,
                            () -> consulta.consultarOcurrencias(PACIENTE, id, desde).orElseThrow(), filas, 0, 0);
                }
            }
        }
        for (int total : new int[]{100, 101, 10_001, Integer.MAX_VALUE}) {
            String id = "P-" + total;
            for (int desde : new int[]{1, total / 2, Math.max(1, total - 99)}) {
                int filas = Math.min(300, total - desde + 1);
                for (int desplazamiento = 0; desplazamiento < filas; desplazamiento++) {
                    int ordinal = desde + desplazamiento;
                    String solicitud = "SOL-SEG-" + id + "-" + ordinal;
                    if (!entorno.solicitudes.existeSolicitud(solicitud)) {
                        entorno.guardarSolicitud(solicitud, PACIENTE, TIPO, SolicitudPrueba.CITADA);
                        guardarCita("C-" + id + "-" + ordinal, solicitud, PACIENTE, TIPO, EstadoCita.PROGRAMADA);
                    }
                }
                for (int maximo : new int[]{1, 100, 300}) {
                    var consulta = servicio(maximo);
                    int esperadas = Math.min(maximo, filas);
                    medir("PERF02 enriquecido total=" + total + " desde=" + desde + " máximo=" + maximo,
                            () -> consulta.consultarOcurrencias(PACIENTE, id, desde).orElseThrow(),
                            esperadas, esperadas, esperadas);
                }
            }
        }
    }

    @Test
    @DisplayName("PERF03 · escaneo de citas bajo el coordinador")
    void medirAlmacenDeCitas() {
        guardarPlan(100);
        planes.guardar(plan("vacio", PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, 100));
        var nanosDeEscaneo = new ArrayList<Long>();
        var diagnostico = new AtomicBoolean();
        var citas = new RepositorioCitas() {
            @Override public synchronized List<Cita> consultarNoCanceladasPorSolicitudes(String dni, Set<String> ids) {
                if (!diagnostico.get()) {
                    return super.consultarNoCanceladasPorSolicitudes(dni, ids);
                }
                assertTrue(Thread.holdsLock(entorno.agendas));
                assertTrue(Thread.holdsLock(entorno.solicitudes));
                assertTrue(Thread.holdsLock(entorno.realizaciones));
                long inicio = System.nanoTime();
                var resultado = super.consultarNoCanceladasPorSolicitudes(dni, ids);
                nanosDeEscaneo.add(System.nanoTime() - inicio);
                return resultado;
            }
        };
        for (int i = 1; i <= 100; i++) {
            String id = "SOL-SEG-P-1-" + i;
            entorno.guardarSolicitud(id, PACIENTE, TIPO, SolicitudPrueba.CITADA);
            citas.guardar(new Cita("propia-" + i, PACIENTE, FECHA, TIPO, id, HUECO));
        }
        var operaciones = new OperacionesCitas(citas, entorno.solicitudes, entorno.agendas);
        var consulta = new ServicioConsultaSeguimientoPaciente(planes, operaciones, entorno.realizaciones, 100);
        var esperado = pagina(consulta, 1);
        int cargadas = 0;
        for (int carga : new int[]{0, 1_000, 10_000, 100_000}) {
            for (; cargadas < carga; cargadas++) {
                String id = "ruido-" + cargadas;
                var cita = new Cita(id, cargadas % 2 == 0 ? PACIENTE : OTRO_PACIENTE, FECHA, TIPO,
                        "SOL-SEG-P-1-" + (cargadas % 100 + 1), HUECO);
                if (cargadas % 2 == 0) {
                    cita.setEstado(EstadoCita.CANCELADA);
                }
                citas.guardar(cita);
            }
            assertEquals(esperado, pagina(consulta, 1));
            medir("PERF03 ruido=" + carga, () -> pagina(consulta, 1), 100, 100, 100);
            diagnostico.set(true);
            nanosDeEscaneo.clear();
            for (int i = 0; i < 120; i++) {
                pagina(consulta, 1);
            }
            assertEquals(120, nanosDeEscaneo.size());
            var medidas = nanosDeEscaneo.subList(20, 120).stream().mapToLong(Long::longValue).sorted().toArray();
            System.out.printf(Locale.ROOT, "PERF03 escaneo ruido=%d p50_ns=%d p95_ns=%d%n",
                    carga, medidas[49], medidas[94]);
            nanosDeEscaneo.clear();
            consulta.consultarOcurrencias(PACIENTE, "vacio", 1).orElseThrow();
            assertTrue(nanosDeEscaneo.isEmpty());
            diagnostico.set(false);
            medir("PERF03 sin solicitudes ruido=" + carga,
                    () -> consulta.consultarOcurrencias(PACIENTE, "vacio", 1).orElseThrow(), 100, 0, 0);
        }
    }

    private static void medir(String etiqueta, java.util.function.Supplier<PaginaOcurrenciasSeguimientoDto> consulta,
            int filas, long solicitudes, long citas) {
        var bean = ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);
        boolean medirAsignacion = bean != null && bean.isThreadAllocatedMemorySupported()
                && bean.isThreadAllocatedMemoryEnabled();
        long hilo = Thread.currentThread().threadId();
        for (int i = 0; i < 20; i++) {
            consulta.get();
        }
        var tiempos = new long[100];
        long bytes = 0;
        for (int i = 0; i < tiempos.length; i++) {
            long asignado = medirAsignacion ? bean.getThreadAllocatedBytes(hilo) : 0;
            long inicio = System.nanoTime();
            var pagina = consulta.get();
            tiempos[i] = System.nanoTime() - inicio;
            if (medirAsignacion) {
                bytes += bean.getThreadAllocatedBytes(hilo) - asignado;
            }
            assertEquals(filas, pagina.ocurrencias().size());
            assertEquals(solicitudes, pagina.ocurrencias().stream().filter(o -> o.solicitud().isPresent()).count());
            assertEquals(citas, pagina.ocurrencias().stream().filter(o -> o.citaVigente().isPresent()).count());
        }
        Arrays.sort(tiempos);
        System.out.printf(Locale.ROOT, "%s filas=%d solicitudes=%d citas=%d p50_ns=%d p95_ns=%d bytes_por_consulta=%s%n",
                etiqueta, filas, solicitudes, citas, tiempos[49], tiempos[94],
                medirAsignacion ? Long.toString(bytes / tiempos.length) : "n/d");
    }

    private void comprobarEsperaEnAgendas(Thread lector, Thread escritor) {
        var hilos = ManagementFactory.getThreadMXBean();
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            var estado = hilos.getThreadInfo(lector.threadId());
            if (estado == null) {
                break;
            }
            var monitor = estado.getLockInfo();
            if (estado.getThreadState() == Thread.State.BLOCKED && estado.getLockOwnerId() == escritor.threadId()
                    && monitor != null && monitor.getIdentityHashCode() == System.identityHashCode(entorno.agendas)
                    && monitor.getClassName().equals(entorno.agendas.getClass().getName())) {
                return;
            }
            LockSupport.parkNanos(100_000);
        }
        fail("El lector no esperó el monitor de agendas del escritor.");
    }

    private static void cerrar(ExecutorService ejecutor) throws InterruptedException {
        ejecutor.shutdownNow();
        assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
    }

    private static void esperar(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Plazo de sincronización agotado");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private ServicioSeguimientoPeriodico seguimiento(Clock reloj) {
        return new ServicioSeguimientoPeriodico(planes, entorno.solicitudes, reloj,
                new ServicioSolicitudesMedico(entorno.solicitudes));
    }

    private ServicioConsultaSeguimientoPaciente servicio(int maximo) {
        return new ServicioConsultaSeguimientoPaciente(planes, entorno.operaciones, entorno.realizaciones, maximo);
    }

    private ServicioConsultaSeguimientoPaciente servicio(int maximo, RepositorioSolicitudesEnMemoria solicitudes) {
        return new ServicioConsultaSeguimientoPaciente(planes,
                new OperacionesCitas(entorno.citas, solicitudes, entorno.agendas), entorno.realizaciones, maximo);
    }

    private void guardarPlan(int total) {
        planes.guardar(plan(PLAN, PACIENTE, INICIO, 1, UnidadPeriodicidad.DIAS, total));
    }

    private static PrescripcionSeguimiento plan(String id, String dni, LocalDate inicio, int intervalo,
            UnidadPeriodicidad unidad, int cantidad) {
        return new PrescripcionSeguimiento(id, dni, OTRO_MEDICO, TIPO, "indicación", "justificación",
                Prioridad.ORDINARIO, inicio, intervalo, unidad, cantidad);
    }

    private static SeguimientoPacienteDto resumen(String id, String tipo, LocalDate fecha, int intervalo,
            UnidadPeriodicidadDto unidad, int cantidad) {
        return new SeguimientoPacienteDto(id, tipo, fecha, intervalo, unidad, cantidad);
    }

    private void guardarSolicitud(String estado) {
        entorno.guardarSolicitud(ID_SOLICITUD, PACIENTE, TIPO, estado);
    }

    private void guardarCita(String id, String solicitud, String paciente, String tipo, EstadoCita estado) {
        var cita = new Cita(id, paciente, FECHA, tipo, solicitud, HUECO);
        cita.setEstado(estado);
        entorno.citas.guardar(cita);
    }

    private void cadenaRealizada(boolean conPrueba) {
        guardarSolicitud(SolicitudPrueba.REALIZADA);
        guardarCita(CITA, ID_SOLICITUD, PACIENTE, TIPO, EstadoCita.REALIZADA);
        if (conPrueba) {
            entorno.realizaciones.insertar(prueba(CITA, ID_SOLICITUD, PACIENTE, TIPO, MEDICO));
        }
    }

    private static PruebaRealizada prueba(String cita, String solicitud, String paciente, String tipo, String medico) {
        return PruebaRealizada.registrar("PRUEBA", paciente, METADATOS.modalidad(), "Prueba de seguimiento", FECHA,
                cita, solicitud, medico, tipo, null);
    }

    private static PaginaOcurrenciasSeguimientoDto pagina(ServicioConsultaSeguimientoPaciente consulta, int desde) {
        return consulta.consultarOcurrencias(PACIENTE, PLAN, desde).orElseThrow();
    }

    private OcurrenciaSeguimientoDto primera() {
        return pagina(servicio(1), 1).ocurrencias().getFirst();
    }

    private static OcurrenciaSeguimientoDto ocurrencia(int ordinal) {
        return new OcurrenciaSeguimientoDto(ordinal, INICIO, Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static SolicitudSeguimientoDto solicitud(EstadoSolicitudSeguimientoDto estado) {
        return new SolicitudSeguimientoDto(ID_SOLICITUD, estado);
    }

    private static CitaPacienteDto citaDto(EstadoCitaDto estado) {
        return new CitaPacienteDto(CITA, FECHA, TIPO, estado);
    }

    private static OcurrenciaSeguimientoDto relacion(EstadoSolicitudSeguimientoDto estado,
            CitaPacienteDto cita, LocalDateTime fecha) {
        return new OcurrenciaSeguimientoDto(1, INICIO, Optional.ofNullable(estado).map(
                ServicioConsultaSeguimientoPacienteTest::solicitud), Optional.ofNullable(cita), Optional.ofNullable(fecha));
    }

    private static void comprobarPagina(PaginaOcurrenciasSeguimientoDto pagina, int desde, int filas, int siguiente) {
        assertEquals(filas, pagina.ocurrencias().size());
        for (int i = 0; i < filas; i++) {
            assertEquals(desde + i, pagina.ocurrencias().get(i).numeroOcurrencia());
        }
        assertEquals(siguiente == 0 ? OptionalInt.empty() : OptionalInt.of(siguiente), pagina.siguienteOcurrencia());
    }

    private static void comprobarAusenciaOperativa(OcurrenciaSeguimientoDto ocurrencia) {
        assertTrue(ocurrencia.solicitud().isEmpty());
        assertTrue(ocurrencia.citaVigente().isEmpty());
        assertTrue(ocurrencia.fechaRealizacion().isEmpty());
    }

    private static void comprobarSoloSolicitud(EstadoSolicitudSeguimientoDto estado, OcurrenciaSeguimientoDto actual) {
        assertEquals(INICIO, actual.fechaTeorica());
        assertEquals(solicitud(estado), actual.solicitud().orElseThrow());
        assertTrue(actual.citaVigente().isEmpty());
        assertTrue(actual.fechaRealizacion().isEmpty());
    }

    private static final class SolicitudesObservadas extends RepositorioSolicitudesEnMemoria {
        private final AtomicInteger lecturas = new AtomicInteger();
        private boolean idIncoherente;

        SolicitudesObservadas(RepositorioPacientes pacientes) {
            super(pacientes, TIPO::equals);
        }

        @Override public synchronized SolicitudPrueba buscarPorId(String id) {
            lecturas.incrementAndGet();
            var solicitud = super.buscarPorId(id);
            if (solicitud != null && idIncoherente) {
                solicitud.setIdSolicitud("OTRA-SOLICITUD");
            }
            return solicitud;
        }
    }
}
