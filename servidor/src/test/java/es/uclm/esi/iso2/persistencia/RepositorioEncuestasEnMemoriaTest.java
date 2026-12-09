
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

import es.uclm.esi.iso2.EncuestaSatisfaccion;

@DisplayName("CU04 - Repositorio de encuestas en memoria")
class RepositorioEncuestasEnMemoriaTest {

    private static final String PACIENTE = "12345678A";
    private static final String OTRO_PACIENTE = "99999999X";

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private RepositorioEncuestasEnMemoria repositorio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioEncuestasEnMemoria();
    }

    private EncuestaSatisfaccion crearEncuesta(
            String id, String dni) {

        return new EncuestaSatisfaccion(
                id, dni, 3, "Servicio correcto", FECHA);
    }

    @Test
    @DisplayName("RE-01 - Crear un repositorio inicialmente vacío")
    void repositorioInicialmenteVacio() {
        // Preparar
        String dni = PACIENTE;

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                repositorio.consultarPorPaciente(dni);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("RE-02 - Generar el primer identificador")
    void generarPrimerIdentificador() {
        // Preparar
        // Repositorio vacío inicializado en BeforeEach.

        // Ejecutar
        String resultado = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("ENC-001", resultado);
    }

    @Test
    @DisplayName("RE-03 - Generar identificadores consecutivos")
    void generarIdentificadoresConsecutivos() {
        // Preparar
        // Repositorio vacío.

        // Ejecutar
        String primero = repositorio.siguienteIdentificador();
        String segundo = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("ENC-001", primero);
        assertEquals("ENC-002", segundo);
        assertNotEquals(primero, segundo);
    }

    @Test
    @DisplayName("RE-04 - Guardar una encuesta válida")
    void guardarEncuestaValida() {
        // Preparar
        EncuestaSatisfaccion encuesta =
                crearEncuesta("ENC-001", PACIENTE);

        // Ejecutar
        EncuestaSatisfaccion resultado =
                repositorio.guardar(encuesta);

        // Comprobar
        assertEquals(encuesta, resultado);
        assertEquals(PACIENTE, resultado.getDniPaciente());
        assertEquals(3, resultado.getPuntuacion());
        assertEquals("Servicio correcto",
                resultado.getComentario());
        assertEquals(FECHA, resultado.getFechaEnvio());

        assertEquals(1,
                repositorio.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("RE-05 - Rechazar una encuesta nula")
    void guardarEncuestaNula() {
        // Preparar
        EncuestaSatisfaccion encuesta = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.guardar(encuesta));
    }

    @Test
    @DisplayName("RE-06 - Rechazar identificadores duplicados")
    void guardarIdentificadorDuplicado() {
        // Preparar
        EncuestaSatisfaccion original =
                crearEncuesta("ENC-001", PACIENTE);

        repositorio.guardar(original);

        EncuestaSatisfaccion duplicada =
                crearEncuesta("ENC-001", OTRO_PACIENTE);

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
    @DisplayName("RE-07 - Rechazar una consulta con DNI nulo")
    void consultarDniNulo() {
        // Preparar
        String dni = null;

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RE-08 - Rechazar una consulta con DNI vacío")
    void consultarDniVacio() {
        // Preparar
        String dni = "";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RE-09 - Rechazar una consulta con DNI en blanco")
    void consultarDniBlanco() {
        // Preparar
        String dni = "   ";

        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> repositorio.consultarPorPaciente(dni));
    }

    @Test
    @DisplayName("RE-10 - Aislar las encuestas de distintos pacientes")
    void consultarSoloEncuestasPropias() {
        // Preparar
        EncuestaSatisfaccion propia =
                crearEncuesta("ENC-001", PACIENTE);

        EncuestaSatisfaccion ajena =
                crearEncuesta("ENC-002", OTRO_PACIENTE);

        repositorio.guardar(propia);
        repositorio.guardar(ajena);

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertEquals(List.of(propia), resultado);

        assertEquals(PACIENTE,
                resultado.getFirst().getDniPaciente());

        assertEquals(List.of(ajena),
                repositorio.consultarPorPaciente(OTRO_PACIENTE));
    }

    @Test
    @DisplayName("RE-11 - Consultar un paciente sin encuestas")
    void consultarPacienteSinEncuestas() {
        // Preparar
        repositorio.guardar(
                crearEncuesta("ENC-001", OTRO_PACIENTE));

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("RE-12 - Devolver una lista de encuestas inmutable")
    void listaEncuestasInmutable() {
        // Preparar
        repositorio.guardar(
                crearEncuesta("ENC-001", PACIENTE));

        // Ejecutar
        List<EncuestaSatisfaccion> resultado =
                repositorio.consultarPorPaciente(PACIENTE);

        // Comprobar
        assertThrows(UnsupportedOperationException.class,
                resultado::clear);

        assertEquals(1,
                repositorio.consultarPorPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("RE-13 - Evitar generar un identificador ya almacenado")
    void evitarIdentificadorExistente() {
        // Preparar
        repositorio.guardar(
                crearEncuesta("ENC-001", PACIENTE));

        // Ejecutar
        String resultado = repositorio.siguienteIdentificador();

        // Comprobar
        assertEquals("ENC-002", resultado);
    }

    @Test
    @DisplayName("RE-14 - Generar identificadores únicos concurrentemente")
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
            assertTrue(identificadores.contains("ENC-001"));
            assertTrue(identificadores.contains("ENC-040"));

        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }

    @Test
    @DisplayName("RE-15 - Guardar encuestas concurrentemente sin pérdidas")
    void guardarEncuestasConcurrentes() throws Exception {
        // Preparar
        int cantidad = 40;

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(8);

        CountDownLatch inicio = new CountDownLatch(1);

        List<Future<EncuestaSatisfaccion>> tareas =
                new ArrayList<>();

        Set<String> identificadores = new HashSet<>();

        try {
            // Ejecutar
            for (int i = 0; i < cantidad; i++) {
                tareas.add(ejecutor.submit(() -> {
                    inicio.await();

                    String id =
                            repositorio.siguienteIdentificador();

                    return repositorio.guardar(
                            crearEncuesta(id, PACIENTE));
                }));
            }

            inicio.countDown();

            for (Future<EncuestaSatisfaccion> tarea : tareas) {
                EncuestaSatisfaccion resultado =
                        tarea.get(10, TimeUnit.SECONDS);

                identificadores.add(
                        resultado.getIdEncuesta());
            }

            // Comprobar
            assertEquals(cantidad, identificadores.size());

            List<EncuestaSatisfaccion> almacenadas =
                    repositorio.consultarPorPaciente(PACIENTE);

            assertEquals(cantidad, almacenadas.size());

            Set<String> idsAlmacenados = new HashSet<>();

            for (EncuestaSatisfaccion encuesta : almacenadas) {
                idsAlmacenados.add(encuesta.getIdEncuesta());

                assertEquals(PACIENTE,
                        encuesta.getDniPaciente());

                assertEquals(3, encuesta.getPuntuacion());
            }

            assertEquals(identificadores, idsAlmacenados);

        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }
}
