package es.uclm.esi.iso2.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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

import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

@DisplayName("CU04 - Integración y composición del servidor")
class ComposicionIncidenciasEncuestasPacienteTest {

    private static final String PACIENTE_A = "12345678A";
    private static final String PACIENTE_B = "99999999X";
    private static final String CONTRASENA = "clave-prueba";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-08T10:00:00Z"),
            ZoneOffset.UTC);

    private ServicioSesiones sesiones;
    private ComposicionIncidenciasEncuestasPaciente composicion;

    @BeforeEach
    void preparar() {
        sesiones = new ServicioSesiones(
                (dni, contrasena) ->
                        CONTRASENA.equals(contrasena)
                                ? Rol.PACIENTE : null);

        composicion =
                ComposicionIncidenciasEncuestasPaciente.enMemoria(
                        sesiones, RELOJ);
    }

    private String abrirSesion(String dni) {
        return sesiones.abrirSesion(dni, CONTRASENA)
                .orElseThrow()
                .referencia();
    }

    private IncidenciasEncuestasPaciente obtenerContrato(String dni) {
        return composicion.incidenciasEncuestasPaciente(
                abrirSesion(dni));
    }

    @Test
    @DisplayName("INT-01 - Registrar y consultar una incidencia")
    void registrarYConsultarIncidencia() {
        // Preparar
        IncidenciasEncuestasPaciente contrato =
                obtenerContrato(PACIENTE_A);

        // Ejecutar
        IncidenciaDto registrada =
                contrato.registrarIncidencia("Retraso en la consulta");

        List<IncidenciaDto> resultado =
                contrato.consultarIncidencias();

        // Comprobar
        assertAll(
                () -> assertEquals(1, resultado.size()),
                () -> assertEquals(registrada, resultado.get(0)),
                () -> assertEquals(
                        EstadoIncidenciaDto.ABIERTA,
                        registrada.estado()),
                () -> assertEquals(
                        "Retraso en la consulta",
                        registrada.descripcion())
        );
    }

    @Test
    @DisplayName("INT-02 - Registrar y consultar una encuesta")
    void registrarYConsultarEncuesta() {
        // Preparar
        IncidenciasEncuestasPaciente contrato =
                obtenerContrato(PACIENTE_A);

        // Ejecutar
        EncuestaSatisfaccionDto registrada =
                contrato.registrarEncuesta(5, "Buena atención");

        List<EncuestaSatisfaccionDto> resultado =
                contrato.consultarEncuestas();

        // Comprobar
        assertAll(
                () -> assertEquals(1, resultado.size()),
                () -> assertEquals(registrada, resultado.get(0)),
                () -> assertEquals(5, registrada.puntuacion()),
                () -> assertEquals(
                        "Buena atención", registrada.comentario())
        );
    }

    @Test
    @DisplayName("INT-03 - Mantener aislamiento entre pacientes")
    void mantenerAislamientoEntrePacientes() {
        // Preparar
        IncidenciasEncuestasPaciente contratoA =
                obtenerContrato(PACIENTE_A);

        IncidenciasEncuestasPaciente contratoB =
                obtenerContrato(PACIENTE_B);

        // Ejecutar
        IncidenciaDto incidenciaA =
                contratoA.registrarIncidencia("Incidencia A");

        IncidenciaDto incidenciaB =
                contratoB.registrarIncidencia("Incidencia B");

        EncuestaSatisfaccionDto encuestaA =
                contratoA.registrarEncuesta(5, "Encuesta A");

        EncuestaSatisfaccionDto encuestaB =
                contratoB.registrarEncuesta(2, "Encuesta B");

        // Comprobar
        assertAll(
                () -> assertEquals(
                        List.of(incidenciaA),
                        contratoA.consultarIncidencias()),
                () -> assertEquals(
                        List.of(incidenciaB),
                        contratoB.consultarIncidencias()),
                () -> assertEquals(
                        List.of(encuestaA),
                        contratoA.consultarEncuestas()),
                () -> assertEquals(
                        List.of(encuestaB),
                        contratoB.consultarEncuestas()),
                () -> assertNotEquals(
                        incidenciaA.idIncidencia(),
                        incidenciaB.idIncidencia()),
                () -> assertNotEquals(
                        encuestaA.idEncuesta(),
                        encuestaB.idEncuesta())
        );
    }

    @Test
    @DisplayName("INT-04 - Conservar registros al reabrir sesión")
    void conservarRegistrosAlReabrirSesion() {
        // Preparar
        String referenciaInicial = abrirSesion(PACIENTE_A);

        IncidenciasEncuestasPaciente contratoInicial =
                composicion.incidenciasEncuestasPaciente(
                        referenciaInicial);

        IncidenciaDto incidencia =
                contratoInicial.registrarIncidencia("Incidencia previa");

        EncuestaSatisfaccionDto encuesta =
                contratoInicial.registrarEncuesta(4, "Encuesta previa");

        // Ejecutar
        sesiones.cerrarSesion(referenciaInicial);

        String nuevaReferencia = abrirSesion(PACIENTE_A);

        IncidenciasEncuestasPaciente nuevoContrato =
                composicion.incidenciasEncuestasPaciente(
                        nuevaReferencia);

        // Comprobar
        assertAll(
                () -> assertNotEquals(
                        referenciaInicial, nuevaReferencia),
                () -> assertEquals(
                        List.of(incidencia),
                        nuevoContrato.consultarIncidencias()),
                () -> assertEquals(
                        List.of(encuesta),
                        nuevoContrato.consultarEncuestas())
        );
    }

    @Test
    @DisplayName("INT-05 - Rechazar adaptador de una sesión cerrada")
    void rechazarAdaptadorDeSesionCerrada() {
        // Preparar
        String referencia = abrirSesion(PACIENTE_A);

        IncidenciasEncuestasPaciente contrato =
                composicion.incidenciasEncuestasPaciente(referencia);

        // Ejecutar
        sesiones.cerrarSesion(referencia);

        // Comprobar
        assertAll(
                () -> assertThrows(SecurityException.class,
                        () -> contrato.registrarIncidencia("Incidencia")),
                () -> assertThrows(SecurityException.class,
                        contrato::consultarIncidencias),
                () -> assertThrows(SecurityException.class,
                        () -> contrato.registrarEncuesta(5, "Comentario")),
                () -> assertThrows(SecurityException.class,
                        contrato::consultarEncuestas)
        );
    }

    @Test
    @DisplayName("INT-06 - Mantener composiciones independientes")
    void mantenerComposicionesIndependientes() {
        // Preparar
        String referencia = abrirSesion(PACIENTE_A);

        ComposicionIncidenciasEncuestasPaciente otraComposicion =
                ComposicionIncidenciasEncuestasPaciente.enMemoria(
                        sesiones, RELOJ);

        IncidenciasEncuestasPaciente contratoOriginal =
                composicion.incidenciasEncuestasPaciente(referencia);

        IncidenciasEncuestasPaciente otroContrato =
                otraComposicion.incidenciasEncuestasPaciente(referencia);

        // Ejecutar
        contratoOriginal.registrarIncidencia("Incidencia original");
        contratoOriginal.registrarEncuesta(5, "Encuesta original");

        // Comprobar
        assertAll(
                () -> assertEquals(
                        1, contratoOriginal.consultarIncidencias().size()),
                () -> assertEquals(
                        1, contratoOriginal.consultarEncuestas().size()),
                () -> assertTrue(
                        otroContrato.consultarIncidencias().isEmpty()),
                () -> assertTrue(
                        otroContrato.consultarEncuestas().isEmpty())
        );
    }

    @Test
    @DisplayName("INT-07 - Rechazar servicio de sesiones nulo")
    void rechazarServicioSesionesNulo() {
        assertThrows(NullPointerException.class,
                () -> ComposicionIncidenciasEncuestasPaciente.enMemoria(
                        null, RELOJ));
    }

    @Test
    @DisplayName("INT-08 - Rechazar reloj nulo")
    void rechazarRelojNulo() {
        assertThrows(NullPointerException.class,
                () -> ComposicionIncidenciasEncuestasPaciente.enMemoria(
                        sesiones, null));
    }

    @Test
    @DisplayName("INT-09 - Registrar incidencias y encuestas concurrentes")
    void registrarDatosConcurrentemente() throws Exception {
        // Preparar
        int numeroRegistros = 40;

        IncidenciasEncuestasPaciente contratoA =
                obtenerContrato(PACIENTE_A);

        IncidenciasEncuestasPaciente contratoB =
                obtenerContrato(PACIENTE_B);

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(8);

        CountDownLatch inicio = new CountDownLatch(1);

        List<Future<Registro>> futuros = new ArrayList<>();

        Set<String> idsIncidencias = new HashSet<>();
        Set<String> idsEncuestas = new HashSet<>();

        try {
            // Ejecutar
            for (int i = 0; i < numeroRegistros; i++) {
                final int numero = i;

                IncidenciasEncuestasPaciente contrato =
                        i % 2 == 0 ? contratoA : contratoB;

                futuros.add(ejecutor.submit(() -> {
                    inicio.await();

                    IncidenciaDto incidencia =
                            contrato.registrarIncidencia(
                                    "Incidencia " + numero);

                    EncuestaSatisfaccionDto encuesta =
                            contrato.registrarEncuesta(
                                    5, "Encuesta " + numero);

                    return new Registro(incidencia, encuesta);
                }));
            }

            inicio.countDown();

            for (Future<Registro> futuro : futuros) {
                Registro registro = futuro.get(10, TimeUnit.SECONDS);

                assertTrue(idsIncidencias.add(
                        registro.incidencia().idIncidencia()));

                assertTrue(idsEncuestas.add(
                        registro.encuesta().idEncuesta()));

                IncidenciasEncuestasPaciente propietario =
                        futuros.indexOf(futuro) % 2 == 0
                                ? contratoA : contratoB;

                assertTrue(propietario.consultarIncidencias()
                        .contains(registro.incidencia()));

                assertTrue(propietario.consultarEncuestas()
                        .contains(registro.encuesta()));
            }

            // Comprobar
            assertAll(
                    () -> assertEquals(
                            numeroRegistros, idsIncidencias.size()),
                    () -> assertEquals(
                            numeroRegistros, idsEncuestas.size()),
                    () -> assertEquals(
                            20, contratoA.consultarIncidencias().size()),
                    () -> assertEquals(
                            20, contratoB.consultarIncidencias().size()),
                    () -> assertEquals(
                            20, contratoA.consultarEncuestas().size()),
                    () -> assertEquals(
                            20, contratoB.consultarEncuestas().size())
            );

        } finally {
            inicio.countDown();
            ejecutor.shutdownNow();
        }
    }

    private record Registro(
            IncidenciaDto incidencia,
            EncuestaSatisfaccionDto encuesta) {
    }
}