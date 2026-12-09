
package es.uclm.esi.iso2.persistencia;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.EstadoIncidencia;
import es.uclm.esi.iso2.Incidencia;

@DisplayName("CU04 - Repositorio de incidencias en memoria")
class RepositorioIncidenciasEnMemoriaTest {

    private static final String PACIENTE = "12345678A";
    private static final String OTRO_PACIENTE = "99999999X";

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private RepositorioIncidenciasEnMemoria repositorio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioIncidenciasEnMemoria();
    }

    private Incidencia crearIncidencia(String id, String dni) {
        return new Incidencia(
                id, dni, "Retraso en recepción", FECHA);
    }

    @Test
    @DisplayName("RI-01 - Crear un repositorio inicialmente vacío")
    void repositorioInicialmenteVacio() {
        // Preparar
        String dni = PACIENTE;

        // Ejecutar
        List<Incidencia> resultado =
                repositorio.consultarPorPaciente(dni);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("RI-02 - Generar el primer identificador")
    void generarPrimerIdentificador() {
        // Preparar
        // Repositorio vacío inicializado en BeforeEach.

        // Ejecutar
        String resultado = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("INC-001", resultado);
    }

    @Test
    @DisplayName("RI-03 - Generar identificadores consecutivos")
    void generarIdentificadoresConsecutivos() {
        // Preparar
        // Repositorio vacío.

        // Ejecutar
        String primero = repositorio.siguienteIdentificador();
        String segundo = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("INC-001", primero);
        assertEquals("INC-002", segundo);
        assertNotEquals(primero, segundo);
    }

    @Test
    @DisplayName("RI-04 - Guardar una incidencia válida")
    void guardarIncidenciaValida() {
        // Preparar
        Incidencia incidencia =
                crearIncidencia("INC-001", PACIENTE);

        // Ejecutar
        Incidencia resultado = repositorio.guardar(incidencia);

        // Comprobar
        assertEquals(incidencia, resultado);
        assertEquals(PACIENTE, resultado.getDniPaciente());
        assertEquals(incidencia.getDescripcion(),
                resultado.getDescripcion());
        assertEquals(FECHA, resultado.getFechaRegistro());
        assertEquals(EstadoIncidencia.ABIERTA,
                resultado.getEstado());
        assertEquals(1,
                repositorio.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("RI-05 - Rechazar una incidencia nula")
    void guardarIncidenciaNula() {
        // Preparar
        Incidencia incidencia = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.guardar(incidencia));
    }

    @Test
    @DisplayName("RI-06 - Rechazar identificadores duplicados")
    void guardarIdentificadorDuplicado() {
        // Preparar
        Incidencia original =
                crearIncidencia("INC-001", PACIENTE);

        repositorio.guardar(original);

        Incidencia duplicada =
                crearIncidencia("INC-001", OTRO_PACIENTE);

        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.guardar(duplicada));

        // Comprobar
        assertEquals(List.of(original),
                repositorio.consultarPorPaciente(PACIENTE));

        assertTrue(repositorio
                .consultarPorPaciente(OTRO_PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("RI-07 - Rechazar una consulta con DNI nulo")
    void consultarDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RI-08 - Rechazar una consulta con DNI vacío")
    void consultarDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RI-09 - Rechazar una consulta con DNI en blanco")
    void consultarDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RI-10 - Aislar las incidencias de distintos pacientes")
    void consultarSoloIncidenciasPropias() {
        // Preparar
        Incidencia propia =
                crearIncidencia("INC-001", PACIENTE);

        Incidencia ajena =
                crearIncidencia("INC-002", OTRO_PACIENTE);

        repositorio.guardar(propia);
        repositorio.guardar(ajena);

        // Ejecutar
        List<Incidencia> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertEquals(List.of(propia), resultado);
        assertEquals(PACIENTE,
                resultado.getFirst().getDniPaciente());
        assertEquals(List.of(ajena),
                repositorio.consultarPorPaciente(OTRO_PACIENTE));
    }

    @Test
    @DisplayName("RI-11 - Consultar un paciente sin incidencias")
    void consultarPacienteSinIncidencias() {
        // Preparar
        repositorio.guardar(
                crearIncidencia("INC-001", OTRO_PACIENTE));

        // Ejecutar
        List<Incidencia> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("RI-12 - Proteger el registro frente a cambios en el original")
    void protegerIncidenciaOriginal() {
        // Preparar
        Incidencia original =
                crearIncidencia("INC-001", PACIENTE);

        repositorio.guardar(original);

        // Ejecutar
        original.actualizarEstado(EstadoIncidencia.RESUELTA);

        // Comprobar
        assertEquals(EstadoIncidencia.RESUELTA,
                original.getEstado());

        assertEquals(EstadoIncidencia.ABIERTA,
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst().getEstado());
    }

    @Test
    @DisplayName("RI-13 - Proteger el registro frente a cambios en el objeto devuelto")
    void protegerIncidenciaDevuelta() {
        // Preparar
        Incidencia original =
                crearIncidencia("INC-001", PACIENTE);

        Incidencia devuelta = repositorio.guardar(original);

        // Ejecutar
        devuelta.actualizarEstado(EstadoIncidencia.RESUELTA);

        // Comprobar
        assertEquals(EstadoIncidencia.RESUELTA,
                devuelta.getEstado());

        assertEquals(EstadoIncidencia.ABIERTA,
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst().getEstado());
    }

    @Test
    @DisplayName("RI-14 - Proteger el registro frente a cambios en una consulta")
    void protegerIncidenciaConsultada() {
        // Preparar
        repositorio.guardar(
                crearIncidencia("INC-001", PACIENTE));

        Incidencia consultada =
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst();

        // Ejecutar
        consultada.actualizarEstado(EstadoIncidencia.EN_REVISION);

        // Comprobar
        assertEquals(EstadoIncidencia.EN_REVISION,
                consultada.getEstado());

        assertEquals(EstadoIncidencia.ABIERTA,
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst().getEstado());
    }

    @Test
    @DisplayName("RI-15 - Devolver una lista de incidencias inmutable")
    void listaIncidenciasInmutable() {
        // Preparar
        repositorio.guardar(
                crearIncidencia("INC-001", PACIENTE));

        // Ejecutar
        List<Incidencia> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1,
                repositorio.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("RI-16 - Evitar generar un identificador ya almacenado")
    void evitarIdentificadorExistente() {
        // Preparar
        repositorio.guardar(
                crearIncidencia("INC-001", PACIENTE));

        // Ejecutar
        String resultado = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("INC-002", resultado);
    }

    @Test
    @DisplayName("RI-17 - Conservar el estado EN_REVISION")
    void conservarEstadoEnRevision() {
        // Preparar
        Incidencia incidencia =
                crearIncidencia("INC-001", PACIENTE);

        incidencia.actualizarEstado(EstadoIncidencia.EN_REVISION);

        // Ejecutar
        repositorio.guardar(incidencia);

        // Comprobar
        assertEquals(EstadoIncidencia.EN_REVISION,
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst().getEstado());
    }

    @Test
    @DisplayName("RI-18 - Conservar el estado RESUELTA")
    void conservarEstadoResuelta() {
        // Preparar
        Incidencia incidencia =
                crearIncidencia("INC-001", PACIENTE);

        incidencia.actualizarEstado(EstadoIncidencia.RESUELTA);

        // Ejecutar
        repositorio.guardar(incidencia);

        // Comprobar
        assertEquals(EstadoIncidencia.RESUELTA,
                repositorio.consultarPorPaciente(PACIENTE)
                        .getFirst().getEstado());
    }

    @Test
    @DisplayName("RI-19 - Generar identificadores únicos concurrentemente")
    void generarIdentificadoresConcurrentes() throws Exception {
        // Preparar
        int cantidad = 40;

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(8);

        CountDownLatch inicio = new CountDownLatch(1);

        List<Future<String>> tareas = new ArrayList<>();
        Set<String> identificadores = new HashSet<>();

        try {
            // Ejecutar
            for (int i = 0; i < cantidad; i++) {
                tareas.add(ejecutor.submit(() -> {
                    inicio.await();
                    return repositorio.siguienteIdentificador();
                }));
            }

            inicio.countDown();

            for (Future<String> tarea : tareas) {
                identificadores.add(
                        tarea.get(10, TimeUnit.SECONDS));
            }

            // Comprobar
            assertEquals(cantidad, identificadores.size());
            assertTrue(identificadores.contains("INC-001"));
            assertTrue(identificadores.contains("INC-040"));

        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }

    @Test
    @DisplayName("RI-20 - Guardar incidencias concurrentemente sin pérdidas")
    void guardarIncidenciasConcurrentes() throws Exception {
        // Preparar
        int cantidad = 40;

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(8);

        CountDownLatch inicio = new CountDownLatch(1);

        List<Future<Incidencia>> tareas = new ArrayList<>();
        Set<String> identificadores = new HashSet<>();

        try {
            // Ejecutar
            for (int i = 0; i < cantidad; i++) {
                tareas.add(ejecutor.submit(() -> {
                    inicio.await();

                    String id =
                            repositorio.siguienteIdentificador();

                    return repositorio.guardar(
                            crearIncidencia(id, PACIENTE));
                }));
            }

            inicio.countDown();

            for (Future<Incidencia> tarea : tareas) {
                Incidencia resultado =
                        tarea.get(10, TimeUnit.SECONDS);

                identificadores.add(
                        resultado.getIdIncidencia());
            }

            // Comprobar
            assertEquals(cantidad, identificadores.size());

            List<Incidencia> almacenadas =
                    repositorio.consultarPorPaciente(PACIENTE);

            assertEquals(cantidad, almacenadas.size());

            Set<String> idsAlmacenados = new HashSet<>();

            for (Incidencia incidencia : almacenadas) {
                idsAlmacenados.add(
                        incidencia.getIdIncidencia());

                assertEquals(PACIENTE,
                        incidencia.getDniPaciente());

                assertEquals(EstadoIncidencia.ABIERTA,
                        incidencia.getEstado());
            }

            assertEquals(identificadores, idsAlmacenados);

        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }
}
