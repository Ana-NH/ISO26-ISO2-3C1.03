package es.uclm.esi.iso2.integracion.cu05;

import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas.ConSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.TipoPruebaCatalogo;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class ConsultaSeguimientoPacienteIntegracionTest {

    private static final String A = "A-CU05";
    private static final String B = "B-CU05";
    private static final String TIPO = "TC";
    private static final String PRESCRIPTOR = "MED-1";
    private static final String REALIZADOR = "MED-2";
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate DIA = LocalDate.of(2026, 2, 10);
    private static final LocalDateTime FECHA_CITA = DIA.atTime(10, 0);
    private static final Duration INACTIVIDAD = Duration.ofSeconds(10);
    private static final Duration VIDA = Duration.ofSeconds(30);
    private final AtomicLong nanos = new AtomicLong();
    private final RelojClinico reloj = new RelojClinico();
    private final ServicioSesiones sesiones = new ServicioSesiones((dni, clave) -> switch (dni) {
        case A, B -> Rol.PACIENTE;
        case "M1", "M2" -> Rol.MEDICO;
        case "ADM" -> Rol.ADMINISTRATIVO;
        case "ROOT" -> Rol.ADMINISTRADOR;
        default -> null;
    }, Clock.systemUTC(), nanos::get, new SecureRandom(), INACTIVIDAD, VIDA);

    @Test
    @DisplayName("INT01 · prescripción médica y consulta del titular")
    void prescripcionYCalendario() {
        try (var flujo = configurable(2, Duration.ofDays(1))) {
            alta(flujo, A);
            var inicio = DIA.plusDays(1);
            String id = prescribir(flujo, A, inicio, 3);
            var consulta = consulta(flujo, A);
            assertEquals(List.of(new SeguimientoPacienteDto(id, TIPO, inicio, 1, UnidadPeriodicidadDto.DIAS, 3)),
                    consulta.consultarSeguimientos());
            var primera = consulta.consultarOcurrencias(id, 1).orElseThrow();
            var segunda = consulta.consultarOcurrencias(id, primera.siguienteOcurrencia().orElseThrow()).orElseThrow();
            assertEquals(List.of(inicio, inicio.plusDays(1)), primera.ocurrencias().stream()
                    .map(OcurrenciaSeguimientoDto::fechaTeorica).toList());
            assertEquals(inicio.plusDays(2), segunda.ocurrencias().getFirst().fechaTeorica());
            assertTrue(segunda.siguienteOcurrencia().isEmpty());
            assertTrue(primera.ocurrencias().stream().allMatch(o -> o.solicitud().isEmpty()));
            assertTrue(segunda.ocurrencias().getFirst().solicitud().isEmpty());
        }
    }

    @Test
    @DisplayName("INT02 · CU05 lee la generación real de CU07")
    void solicitudesAlcanzadas() throws InterruptedException {
        var flujo = configurable(3, Duration.ofMillis(1));
        try {
            alta(flujo, A);
            String id = prescribir(flujo, A, DIA.plusDays(1), 3);
            var consulta = consulta(flujo, A);
            reloj.observar = true;
            flujo.iniciar();
            reloj.esperarPasada();
            assertTrue(consulta.consultarOcurrencias(id, 1).orElseThrow().ocurrencias().stream()
                    .allMatch(o -> o.solicitud().isEmpty()));

            reloj.fijar(DIA.plusDays(1).atStartOfDay());
            reloj.permitirPasada();
            reloj.esperarPasada();
            var primera = consulta.consultarOcurrencias(id, 1).orElseThrow().ocurrencias();
            assertEquals(new SolicitudSeguimientoDto("SOL-SEG-" + id + "-1",
                    EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION), primera.getFirst().solicitud().orElseThrow());
            assertTrue(primera.get(1).solicitud().isEmpty());

            reloj.fijar(DIA.plusDays(2).atStartOfDay());
            reloj.permitirPasada();
            reloj.esperarPasada();
            var segunda = consulta.consultarOcurrencias(id, 1).orElseThrow();
            assertEquals(List.of("SOL-SEG-" + id + "-1", "SOL-SEG-" + id + "-2"), segunda.ocurrencias().stream()
                    .flatMap(o -> o.solicitud().stream()).map(SolicitudSeguimientoDto::idSolicitud).toList());
            assertTrue(segunda.ocurrencias().stream().flatMap(o -> o.solicitud().stream())
                    .allMatch(s -> s.estado() == EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION));
            assertEquals(segunda, consulta.consultarOcurrencias(id, 1).orElseThrow());
        } finally {
            reloj.liberar();
            flujo.close();
        }
    }

    @Test
    @DisplayName("INT03 · asignación y reprogramación mediante CU13")
    void asignarYReprogramar() {
        try (var flujo = configurable(3, Duration.ofDays(1))) {
            String id = planDeHoy(flujo);
            var cita = asignar(flujo, id, FECHA_CITA);
            var consulta = consulta(flujo, A);
            assertEquals(new CitaPacienteDto(cita.idCita(), FECHA_CITA, TIPO, EstadoCitaDto.PROGRAMADA),
                    ocurrencia(consulta, id).citaVigente().orElseThrow());
            var destino = FECHA_CITA.plusHours(1);
            flujo.citasConSesiones().administrativa().citas().reprogramarCita(cita.idCita(), hueco(flujo, destino));
            var actual = ocurrencia(consulta, id);
            assertEquals(new CitaPacienteDto(cita.idCita(), destino, TIPO, EstadoCitaDto.PROGRAMADA),
                    actual.citaVigente().orElseThrow());
            assertEquals(EstadoSolicitudSeguimientoDto.CITADA, actual.solicitud().orElseThrow().estado());
            assertEquals(DIA, actual.fechaTeorica());
        }
    }

    @Test
    @DisplayName("INT04 · cancelación y nueva citación")
    void cancelarYVolverACitar() {
        try (var flujo = configurable(3, Duration.ofDays(1))) {
            String id = planDeHoy(flujo);
            var cita = asignar(flujo, id, FECHA_CITA);
            var consulta = consulta(flujo, A);
            var citas = flujo.citasConSesiones().administrativa().citas();
            citas.cancelarCita(cita.idCita());
            var cancelada = ocurrencia(consulta, id);
            assertEquals(EstadoSolicitudSeguimientoDto.PENDIENTE_CITACION, cancelada.solicitud().orElseThrow().estado());
            assertTrue(cancelada.citaVigente().isEmpty());
            var nueva = asignar(flujo, id, FECHA_CITA.plusHours(1));
            assertNotEquals(cita.idCita(), nueva.idCita());
            assertEquals(nueva.idCita(), ocurrencia(consulta, id).citaVigente().orElseThrow().idCita());
            assertEquals(EstadoSolicitudSeguimientoDto.CITADA, ocurrencia(consulta, id).solicitud().orElseThrow().estado());
            assertTrue(citas.consultarCitasPorPaciente(A).stream().anyMatch(
                    c -> c.idCita().equals(cita.idCita()) && c.estado() == EstadoCitaDto.CANCELADA));
        }
    }

    @Test
    @DisplayName("INT05 · realización vinculada mediante CU10")
    void realizarConOtroMedico() {
        try (var flujo = configurable(3, Duration.ofDays(1))) {
            String id = planDeHoy(flujo);
            var cita = asignar(flujo, id, FECHA_CITA);
            String paciente = abrir(A);
            assertTrue(flujo.citasConSesiones().citasPaciente(paciente).confirmarCita(cita.idCita()));
            reloj.fijar(FECHA_CITA.plusMinutes(5));
            var realizacion = flujo.citasConSesiones().conRealizacionPruebas(
                    dni -> "M2".equals(dni) ? Optional.of(REALIZADOR) : Optional.empty(),
                    codigo -> TIPO.equals(codigo)
                            ? Optional.of(new TipoPruebaCatalogo(ModalidadPrueba.TAC, "Tomografía"))
                            : Optional.empty(), reloj).realizacionPruebas(abrir("M2"));
            var candidata = realizacion.consultarCitas(DIA).getFirst();
            assertEquals(cita.idCita(), candidata.idCita());
            var registro = realizacion.registrarRealizacion(new DatosRealizacionPruebaDto(candidata.idCita(),
                    candidata.idHueco(), candidata.fechaProgramada(), null));
            var resultado = ocurrencia(flujo.consultaSeguimientoPaciente(paciente), id);
            assertEquals(FECHA_CITA.plusMinutes(5), registro.fechaRealizacion());
            assertEquals(Optional.of(registro.fechaRealizacion()), resultado.fechaRealizacion());
            assertEquals(EstadoSolicitudSeguimientoDto.REALIZADA, resultado.solicitud().orElseThrow().estado());
            assertTrue(resultado.citaVigente().isEmpty());
            assertEquals(EstadoCitaDto.REALIZADA, flujo.citasConSesiones().citasPaciente(paciente)
                    .consultarCitas().getFirst().estado());
        }
    }

    @Test
    @DisplayName("INT06 · planes y solicitudes de dos pacientes")
    void aislamiento() {
        try (var flujo = configurable(3, Duration.ofDays(1))) {
            String idA = planDeHoy(flujo);
            alta(flujo, B);
            String idB = prescribir(flujo, B, DIA, 1);
            var consultaA = consulta(flujo, A);
            var consultaB = consulta(flujo, B);
            assertEquals(idA, consultaA.consultarSeguimientos().getFirst().idPrescripcion());
            assertEquals(idB, consultaB.consultarSeguimientos().getFirst().idPrescripcion());
            assertEquals(1, consultaA.consultarSeguimientos().size());
            assertEquals(1, consultaB.consultarSeguimientos().size());
            assertEquals("SOL-SEG-" + idA + "-1", ocurrencia(consultaA, idA).solicitud().orElseThrow().idSolicitud());
            assertEquals("SOL-SEG-" + idB + "-1", ocurrencia(consultaB, idB).solicitud().orElseThrow().idSolicitud());
            assertEquals(Optional.empty(), consultaA.consultarOcurrencias(idB, 1));
            assertEquals(Optional.empty(), consultaB.consultarOcurrencias(idA, 1));
            assertEquals(Optional.empty(), consultaB.consultarOcurrencias("no-existe", 1));
        }
    }

    @ParameterizedTest(name = "INT07 · {0}")
    @ValueSource(strings = {"inexistente", "inactividad", "absoluta", "revocada", "M1", "ADM", "ROOT"})
    void sesionesDenegadas(String estado) {
        try (var flujo = configurable(3, Duration.ofDays(1))) {
            String id = planDeHoy(flujo);
            String referencia = switch (estado) {
                case "inexistente" -> "Z".repeat(43);
                case "inactividad" -> {
                    String ref = abrir(A);
                    nanos.set(INACTIVIDAD.toNanos());
                    yield ref;
                }
                case "absoluta" -> {
                    String ref = abrir(A);
                    for (int segundos = 5; segundos < VIDA.toSeconds(); segundos += 5) {
                        nanos.set(Duration.ofSeconds(segundos).toNanos());
                        assertTrue(sesiones.admitirPaciente(ref).isPresent());
                    }
                    nanos.set(VIDA.toNanos());
                    yield ref;
                }
                case "revocada" -> {
                    String ref = abrir(A);
                    sesiones.cerrarSesion(ref);
                    yield ref;
                }
                default -> abrir(estado);
            };
            var consulta = flujo.consultaSeguimientoPaciente(referencia);
            assertThrowsExactly(SecurityException.class, consulta::consultarSeguimientos);
            assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias(id, 1));
            assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias(null, 0));
            assertEquals(id, consulta(flujo, A).consultarSeguimientos().getFirst().idPrescripcion());
        }
    }

    @ParameterizedTest(name = "{0} · máximo {1}")
    @MethodSource("factorias")
    void ambasFactorias(String caso, int maximo) throws Exception {
        var frecuencia = Duration.ofMillis(1);
        ConSeguimientoPeriodico flujo = maximo == 100
                ? ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(() -> Optional.of(PRESCRIPTOR),
                        TIPO::equals, sesiones, this::resolverPrescriptor, reloj, frecuencia)
                : configurable(maximo, frecuencia);
        Thread programador;
        try {
            alta(flujo, A);
            String id = prescribir(flujo, A, DIA.plusDays(1), 101);
            var consulta = consulta(flujo, A);
            var primera = consulta.consultarOcurrencias(id, 1).orElseThrow();
            assertEquals(maximo, primera.ocurrencias().size());
            assertEquals(maximo + 1, primera.siguienteOcurrencia().orElseThrow());
            var ultima = consulta.consultarOcurrencias(id, 101).orElseThrow();
            assertEquals(1, ultima.ocurrencias().size());
            assertTrue(ultima.siguienteOcurrencia().isEmpty());
            reloj.observar = true;
            flujo.iniciar();
            programador = reloj.esperarPasada();
            flujo.iniciar();
            reloj.fijar(DIA.plusDays(1).atStartOfDay());
            reloj.permitirPasada();
            assertSame(programador, reloj.esperarPasada());
            assertEquals("SOL-SEG-" + id + "-1", ocurrencia(consulta, id).solicitud().orElseThrow().idSolicitud());
            assertTrue(consulta.consultarOcurrencias(id, 2).orElseThrow().ocurrencias().getFirst().solicitud().isEmpty());
        } finally {
            reloj.liberar();
            flujo.close();
        }
        programador.join(TimeUnit.SECONDS.toMillis(5));
        assertFalse(programador.isAlive());
        assertThrowsExactly(IllegalStateException.class, flujo::iniciar);
    }

    static Stream<Arguments> factorias() {
        return Stream.of(Arguments.of("INT08 / EU-D04", 100), Arguments.of("INT08", 3));
    }

    @ParameterizedTest(name = "EU-D05 · máximo {0}")
    @ValueSource(ints = {0, -1})
    void maximoInvalido(int maximo) {
        assertThrowsExactly(IllegalArgumentException.class, () -> configurable(maximo, Duration.ofDays(1)));
    }

    private ConSeguimientoPeriodico configurable(int maximo, Duration frecuencia) {
        return ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(() -> Optional.of(PRESCRIPTOR),
                TIPO::equals, sesiones, this::resolverPrescriptor, reloj, frecuencia, maximo);
    }

    private Optional<String> resolverPrescriptor(String dni) {
        return "M1".equals(dni) ? Optional.of(PRESCRIPTOR) : Optional.empty();
    }

    private String abrir(String dni) {
        return sesiones.abrirSesion(dni, "prueba").orElseThrow().referencia();
    }

    private void alta(ConSeguimientoPeriodico flujo, String dni) {
        flujo.citasConSesiones().administrativa().pacientes().darAltaPaciente(dni,
                new DatosPacienteDto("Nombre", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "cu05@example.test"));
    }

    private ConsultaSeguimientoPaciente consulta(ConSeguimientoPeriodico flujo, String dni) {
        return flujo.consultaSeguimientoPaciente(abrir(dni));
    }

    private String prescribir(ConSeguimientoPeriodico flujo, String dni, LocalDate inicio, int cantidad) {
        return flujo.seguimientoPeriodico(abrir("M1")).prescribirSeguimientoPeriodico(new DatosPrescripcionSeguimientoDto(
                dni, TIPO, "indicación", "justificación", PrioridadDto.ORDINARIO, inicio, 1, UnidadPeriodicidadDto.DIAS,
                cantidad)).idPrescripcion();
    }

    private String planDeHoy(ConSeguimientoPeriodico flujo) {
        alta(flujo, A);
        return prescribir(flujo, A, DIA, 1);
    }

    private static String hueco(ConSeguimientoPeriodico flujo, LocalDateTime fecha) {
        return flujo.citasConSesiones().administrativa().agendas().habilitarHuecoAgenda(REALIZADOR,
                fecha.toLocalDate(), fecha.toLocalTime(), fecha.plusMinutes(15).toLocalTime()).idHueco();
    }

    private static CitaDto asignar(ConSeguimientoPeriodico flujo, String id, LocalDateTime fecha) {
        return flujo.citasConSesiones().administrativa().citas().asignarCita("SOL-SEG-" + id + "-1", hueco(flujo, fecha));
    }

    private static OcurrenciaSeguimientoDto ocurrencia(ConsultaSeguimientoPaciente consulta, String id) {
        return consulta.consultarOcurrencias(id, 1).orElseThrow().ocurrencias().getFirst();
    }

    private static final class RelojClinico extends Clock {
        private volatile Instant instante = DIA.atStartOfDay(MADRID).toInstant();
        private volatile boolean observar;
        private final LinkedBlockingQueue<Thread> pasadas = new LinkedBlockingQueue<>();
        private final Semaphore permiso = new Semaphore(0);

        @Override public ZoneId getZone() {
            return MADRID;
        }

        @Override public Clock withZone(ZoneId zona) {
            return Clock.fixed(instante, zona);
        }

        @Override public Instant instant() {
            if (observar && Thread.currentThread().getName().equals("cu07-seguimiento-periodico")) {
                pasadas.add(Thread.currentThread());
                try {
                    assertTrue(permiso.tryAcquire(5, TimeUnit.SECONDS));
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                }
            }
            return instante;
        }

        void fijar(LocalDateTime fecha) {
            instante = fecha.atZone(MADRID).toInstant();
        }

        Thread esperarPasada() throws InterruptedException {
            Thread hilo = pasadas.poll(5, TimeUnit.SECONDS);
            assertNotNull(hilo, "El programador no inició la pasada esperada");
            return hilo;
        }

        void permitirPasada() {
            permiso.release();
        }

        void liberar() {
            observar = false;
            permitirPasada();
        }
    }
}
