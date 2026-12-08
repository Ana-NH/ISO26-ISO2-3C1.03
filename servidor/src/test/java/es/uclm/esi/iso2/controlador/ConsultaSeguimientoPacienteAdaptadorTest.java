package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.cu05.MatricesCu05;
import es.uclm.esi.iso2.modelo.PrescripcionSeguimiento;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.persistencia.*;
import es.uclm.esi.iso2.servicio.*;

class ConsultaSeguimientoPacienteAdaptadorTest {

    private static final String A = "A-CU05";
    private static final String B = "B-CU05";
    private static final String SIN_SESION = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" + "AAAAAAAAAAA";
    private static final Duration INACTIVIDAD = Duration.ofSeconds(10);
    private static final Duration VIDA = Duration.ofSeconds(30);
    private final AtomicLong nanos = new AtomicLong();
    private final AtomicInteger lecturas = new AtomicInteger();
    private Runnable alLeer = () -> { };
    private final RepositorioPrescripcionesSeguimiento planes = new RepositorioPrescripcionesSeguimiento() {
        @Override public synchronized PrescripcionSeguimiento buscarPorId(String id) {
            lecturas.incrementAndGet();
            alLeer.run();
            return super.buscarPorId(id);
        }

        @Override public synchronized List<PrescripcionSeguimiento> consultarPorPaciente(String dni) {
            lecturas.incrementAndGet();
            alLeer.run();
            return super.consultarPorPaciente(dni);
        }
    };
    private final RepositorioPacientes pacientes = new RepositorioPacientes();
    private final ServicioConsultaSeguimientoPaciente servicio = new ServicioConsultaSeguimientoPaciente(planes,
            new OperacionesCitas(new RepositorioCitas(), new RepositorioSolicitudesEnMemoria(pacientes, t -> true),
                    new RepositorioAgendasMedicos()), new RepositorioPruebasRealizadas(), 3);
    private final ServicioSesiones sesiones = new ServicioSesiones((dni, clave) -> switch (dni) {
        case A, B -> Rol.PACIENTE;
        case "Médico" -> Rol.MEDICO;
        case "Administrativo" -> Rol.ADMINISTRATIVO;
        case "Administrador" -> Rol.ADMINISTRADOR;
        default -> null;
    }, Clock.systemUTC(), nanos::get, new SecureRandom(), INACTIVIDAD, VIDA);

    ConsultaSeguimientoPacienteAdaptadorTest() {
        planes.guardar(plan("P", A));
        planes.guardar(plan("Q", B));
    }

    @Test
    @DisplayName("EU-B01 · sesión válida y aislamiento")
    void sesionValida() {
        comprobarPropias(adaptador(abrir(A)));
    }

    @ParameterizedTest(name = "EU-B02 · referencia {0}")
    @NullSource
    @ValueSource(strings = {"malformada", SIN_SESION})
    void referenciaInvalida(String referencia) {
        comprobarRechazo(adaptador(referencia));
    }

    @ParameterizedTest(name = "{0} · límite de sesión {1}, antes={2}")
    @MethodSource("limites")
    void limitesDeSesion(String caso, String motivo, boolean antes) {
        String referencia = prepararCaducidad(motivo, antes);
        var consulta = adaptador(referencia);
        if (!antes) {
            comprobarRechazo(consulta);
        } else if (motivo.equals("Inactividad")) {
            assertEquals("P", consulta.consultarSeguimientos().getFirst().idPrescripcion());
        } else {
            assertEquals(3, consulta.consultarOcurrencias("P", 1).orElseThrow().ocurrencias().size());
        }
    }

    static Stream<Arguments> limites() {
        return Stream.of(Arguments.of("EU-B03", "Inactividad", true),
                Arguments.of("EU-B03", "Inactividad", false), Arguments.of("EU-B04", "Absoluta", true),
                Arguments.of("EU-B04", "Absoluta", false));
    }

    @Test
    @DisplayName("EU-B05 · revocación")
    void revocada() {
        comprobarRechazo(adaptador(referencia("Revocada")));
    }

    @ParameterizedTest(name = "EU-B06 · rol {0}")
    @ValueSource(strings = {"Médico", "Administrativo", "Administrador"})
    void rolAjeno(String rol) {
        comprobarRechazo(adaptador(abrir(rol)));
    }

    @Test
    @DisplayName("EU-B07 · baja lógica con sesión vigente")
    void bajaLogica() {
        comprobarPropias(adaptador(referencia("Baja válida")));
    }

    @ParameterizedTest(name = "EU-B08 · precedencia con {0}")
    @ValueSource(strings = {"Revocada", "Médico"})
    void precedencia(String estado) {
        var consulta = adaptador(referencia(estado));
        assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias(null, 0));
        assertEquals(0, lecturas.get());
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}")
    @MethodSource("matrizP1")
    void matrizAutorizacion(String caso, String sesion, String operacion, String titularidad, String argumentos) {
        var consulta = adaptador(referencia(sesion));
        if (operacion.equals("Listado")) {
            if (admitida(sesion)) {
                assertEquals(List.of("P"), consulta.consultarSeguimientos().stream()
                        .map(plan -> plan.idPrescripcion()).toList());
            } else {
                assertThrowsExactly(SecurityException.class, consulta::consultarSeguimientos);
                assertEquals(0, lecturas.get());
            }
            return;
        }

        String id = switch (titularidad) {
            case "Ajena" -> "Q";
            case "Inexistente" -> "desconocido";
            default -> argumentos.equals("ID inválido") ? " " : "P";
        };
        int ordinal = switch (argumentos) {
            case "Ordinal ≤ 0" -> 0;
            case "Ordinal > total propio" -> 4;
            default -> 1;
        };
        if (!admitida(sesion)) {
            assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias(id, ordinal));
            assertEquals(0, lecturas.get());
        } else if (!argumentos.equals("Válidos")) {
            assertThrowsExactly(IllegalArgumentException.class, () -> consulta.consultarOcurrencias(id, ordinal));
        } else if (titularidad.equals("Propia")) {
            assertEquals(3, consulta.consultarOcurrencias(id, ordinal).orElseThrow().ocurrencias().size());
        } else {
            assertEquals(Optional.empty(), consulta.consultarOcurrencias(id, ordinal));
        }
    }

    static Stream<Arguments> matrizP1() throws IOException {
        return MatricesCu05.filas("P1", 41, 89,
                List.of(List.of("Válida", "Inexistente", "Inactividad", "Absoluta", "Revocada", "Médico",
                        "Administrativo", "Administrador", "Baja válida"),
                        List.of("Listado", "Página"), List.of("Propia", "Ajena", "Inexistente", "—"),
                        List.of("Válidos", "ID inválido", "Ordinal ≤ 0", "Ordinal > total propio", "—")),
                fila -> {
                    String sesion = fila.get(0);
                    String operacion = fila.get(1);
                    String titularidad = fila.get(2);
                    String argumentos = fila.get(3);
                    if (operacion.equals("Listado")) {
                        return titularidad.equals("—") && argumentos.equals("—");
                    }
                    return switch (argumentos) {
                        case "Válidos" -> admitida(sesion) != titularidad.equals("—");
                        case "ID inválido", "Ordinal ≤ 0" -> titularidad.equals("—");
                        case "Ordinal > total propio" -> admitida(sesion) && titularidad.equals("Propia");
                        default -> false;
                    };
                });
    }

    @Test
    @DisplayName("CON06 · revocación después de la admisión")
    void terminaLaLlamadaAdmitida() throws Exception {
        String referencia = abrir(A);
        var consulta = adaptador(referencia);
        var dentro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        alLeer = () -> {
            dentro.countDown();
            try {
                assertTrue(liberar.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new AssertionError(error);
            }
        };
        var ejecutor = Executors.newSingleThreadExecutor();
        try {
            var llamada = ejecutor.submit(() -> consulta.consultarOcurrencias("P", 1));
            assertTrue(dentro.await(5, TimeUnit.SECONDS));
            sesiones.cerrarSesion(referencia);
            assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias("P", 1));
            liberar.countDown();
            assertEquals(3, llamada.get(5, TimeUnit.SECONDS).orElseThrow().ocurrencias().size());
            assertEquals(1, lecturas.get());
        } finally {
            liberar.countDown();
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private static PrescripcionSeguimiento plan(String id, String dni) {
        return new PrescripcionSeguimiento(id, dni, "MED", "TC", "indicación", "justificación",
                Prioridad.ORDINARIO, LocalDate.of(2026, 1, 1), 1, UnidadPeriodicidad.DIAS, 3);
    }

    private ConsultaSeguimientoPacienteAdaptador adaptador(String referencia) {
        return new ConsultaSeguimientoPacienteAdaptador(servicio, sesiones, referencia);
    }

    private String abrir(String dni) {
        return sesiones.abrirSesion(dni, "prueba").orElseThrow().referencia();
    }

    private static boolean admitida(String sesion) {
        return sesion.equals("Válida") || sesion.equals("Baja válida");
    }

    private String referencia(String estado) {
        return switch (estado) {
            case "Válida" -> abrir(A);
            case "Inexistente" -> SIN_SESION;
            case "Inactividad", "Absoluta" -> prepararCaducidad(estado, false);
            case "Revocada" -> {
                String referencia = abrir(A);
                sesiones.cerrarSesion(referencia);
                yield referencia;
            }
            case "Baja válida" -> {
                var gestion = new GestionPacientesAdministrativoImpl(pacientes);
                gestion.darAltaPaciente(A, "Nombre", "Prueba", LocalDate.of(1990, 1, 1),
                        "600000001", "cu05@example.test");
                String referencia = abrir(A);
                gestion.darBajaPaciente(A);
                yield referencia;
            }
            default -> abrir(estado);
        };
    }

    private String prepararCaducidad(String motivo, boolean antes) {
        String referencia = abrir(A);
        if (motivo.equals("Absoluta")) {
            for (int segundos = 5; segundos < VIDA.toSeconds(); segundos += 5) {
                nanos.set(Duration.ofSeconds(segundos).toNanos());
                assertTrue(sesiones.admitirPaciente(referencia).isPresent());
            }
        }
        long limite = motivo.equals("Absoluta") ? VIDA.toNanos() : INACTIVIDAD.toNanos();
        nanos.set(limite - (antes ? 1 : 0));
        return referencia;
    }

    private void comprobarRechazo(ConsultaSeguimientoPacienteAdaptador consulta) {
        assertThrowsExactly(SecurityException.class, consulta::consultarSeguimientos);
        assertThrowsExactly(SecurityException.class, () -> consulta.consultarOcurrencias("P", 1));
        assertEquals(0, lecturas.get());
    }

    private static void comprobarPropias(ConsultaSeguimientoPacienteAdaptador consulta) {
        assertEquals(List.of("P"), consulta.consultarSeguimientos().stream().map(p -> p.idPrescripcion()).toList());
        assertEquals(3, consulta.consultarOcurrencias("P", 1).orElseThrow().ocurrencias().size());
        assertEquals(Optional.empty(), consulta.consultarOcurrencias("Q", 1));
    }
}
