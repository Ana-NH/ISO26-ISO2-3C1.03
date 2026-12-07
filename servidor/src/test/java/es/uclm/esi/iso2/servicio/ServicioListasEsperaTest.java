package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

class ServicioListasEsperaTest {

    private static final String DNI = "12345678A";
    private static final String MEDICO = "MED-01";
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 10);

    @Test
    @DisplayName("CP-01: lista vacía")
    void cp01_listaSinPendientesDevuelveListaVacia() {
        Entorno entorno = new Entorno();

        List<SolicitudPrueba> resultado = entorno.servicio.consultarListaEspera();

        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("CP-02: una solicitud")
    void cp02_listaConUnaSolicitudDevuelveEsaSolicitud() {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.URGENTE);

        List<SolicitudPrueba> resultado = entorno.servicio.consultarListaEspera();

        assertEquals(List.of("S01"), ids(resultado));
    }

    @Test
    @DisplayName("CP-03: prioridad")
    void cp03_ordenaPorPrioridadUrgentePreferenteOrdinaria() {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.ORDINARIO);
        entorno.guardarSolicitud("S02", Prioridad.URGENTE);
        entorno.guardarSolicitud("S03", Prioridad.PREFERENTE);

        List<SolicitudPrueba> resultado = entorno.servicio.consultarListaEspera();

        assertEquals(List.of("S02", "S03", "S01"), ids(resultado));
    }

    @Test
    @DisplayName("CP-04: antigüedad")
    void cp04_aIgualPrioridadOrdenaPorFechaAscendente() throws ReflectiveOperationException {
        Entorno entorno = new Entorno();
        SolicitudPrueba posterior = entorno.guardarSolicitud("S02", Prioridad.URGENTE);
        SolicitudPrueba anterior = entorno.guardarSolicitud("S01", Prioridad.URGENTE);
        establecerFechaSolicitud(posterior, LocalDateTime.of(2026, 12, 2, 9, 0));
        establecerFechaSolicitud(anterior, LocalDateTime.of(2026, 12, 1, 9, 0));
        entorno.solicitudes.actualizar(posterior);
        entorno.solicitudes.actualizar(anterior);

        List<SolicitudPrueba> resultado = entorno.servicio.consultarListaEspera();

        assertEquals(List.of("S01", "S02"), ids(resultado));
    }

    @Test
    @DisplayName("CP-05: solo pendientes")
    void cp05_excluyeSolicitudesCitadas() {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.URGENTE);
        SolicitudPrueba citada = entorno.guardarSolicitud("S02", Prioridad.PREFERENTE);
        citada.setEstado(SolicitudPrueba.CITADA);
        entorno.solicitudes.actualizar(citada);

        List<SolicitudPrueba> resultado = entorno.servicio.consultarListaEspera();

        assertEquals(List.of("S01"), ids(resultado));
    }

    static Stream<Arguments> prioridadesValidas() {
        return Stream.of(
                Arguments.of("CP-06", Prioridad.URGENTE),
                Arguments.of("CP-07", Prioridad.PREFERENTE),
                Arguments.of("CP-08", Prioridad.ORDINARIO));
    }

    @ParameterizedTest(name = "{0}: persiste prioridad {1}")
    @MethodSource("prioridadesValidas")
    void cp06_a_cp08_cambiaYPersistePrioridad(String caso, Prioridad prioridad) {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.ORDINARIO);

        entorno.servicio.cambiarPrioridad("S01", prioridad);

        assertEquals(prioridad, entorno.solicitudes.buscarPorId("S01").getPrioridad());
        assertEquals(SolicitudPrueba.PENDIENTE_CITACION,
                entorno.solicitudes.buscarPorId("S01").getEstado());
    }

    @Test
    @DisplayName("CP-09: prioridad nula")
    void cp09_rechazaPrioridadNulaSinCambiarSolicitud() {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.ORDINARIO);

        assertThrows(IllegalArgumentException.class, () -> entorno.servicio.cambiarPrioridad("S01", null));

        assertEquals(Prioridad.ORDINARIO, entorno.solicitudes.buscarPorId("S01").getPrioridad());
    }

    static Stream<Arguments> solicitudesNoPendientes() {
        return Stream.of(
                Arguments.of("CP-10", Prioridad.URGENTE),
                Arguments.of("CP-11", Prioridad.PREFERENTE),
                Arguments.of("CP-12", Prioridad.ORDINARIO),
                Arguments.of("CP-13", null));
    }

    @ParameterizedTest(name = "{0}: no modifica solicitud citada")
    @MethodSource("solicitudesNoPendientes")
    void cp10_a_cp13_rechazaCambiarPrioridadDeSolicitudCitada(String caso, Prioridad prioridad) {
        Entorno entorno = new Entorno();
        SolicitudPrueba citada = entorno.guardarSolicitud("S02", Prioridad.PREFERENTE);
        citada.setEstado(SolicitudPrueba.CITADA);
        entorno.solicitudes.actualizar(citada);

        assertThrows(IllegalArgumentException.class, () -> entorno.servicio.cambiarPrioridad("S02", prioridad));

        SolicitudPrueba persistida = entorno.solicitudes.buscarPorId("S02");
        assertEquals(Prioridad.PREFERENTE, persistida.getPrioridad());
        assertEquals(SolicitudPrueba.CITADA, persistida.getEstado());
    }

    static Stream<Arguments> solicitudesInexistentes() {
        return Stream.of(
                Arguments.of("CP-14", Prioridad.URGENTE),
                Arguments.of("CP-15", Prioridad.PREFERENTE),
                Arguments.of("CP-16", Prioridad.ORDINARIO),
                Arguments.of("CP-17", null));
    }

    @ParameterizedTest(name = "{0}: solicitud inexistente")
    @MethodSource("solicitudesInexistentes")
    void cp14_a_cp17_rechazaSolicitudInexistente(String caso, Prioridad prioridad) {
        Entorno entorno = new Entorno();

        assertThrows(IllegalArgumentException.class, () -> entorno.servicio.cambiarPrioridad("S99", prioridad));

        assertTrue(entorno.solicitudes.consultarPendientes().isEmpty());
    }

    @Test
    @DisplayName("CP-18: identificador nulo")
    void cp18_rechazaIdentificadorNulo() {
        Entorno entorno = new Entorno();

        assertThrows(IllegalArgumentException.class,
                () -> entorno.servicio.cambiarPrioridad(null, Prioridad.URGENTE));
    }

    @ParameterizedTest(name = "CP-19: identificador [{0}]")
    @ValueSource(strings = {"", " ", "   "})
    void cp19_rechazaIdentificadorVacioOEnBlanco(String idSolicitud) {
        Entorno entorno = new Entorno();

        assertThrows(IllegalArgumentException.class,
                () -> entorno.servicio.cambiarPrioridad(idSolicitud, Prioridad.URGENTE));
    }

    @Test
    @DisplayName("CP-30: fallo de infraestructura del repositorio")
    void cp30_propagaFalloDelRepositorio() {
        RepositorioPacientes pacientes = new RepositorioPacientes();
        RepositorioSolicitudesEnMemoria repositorio = new RepositorioSolicitudesEnMemoria(
                pacientes, "RX"::equals) {
            @Override
            public synchronized List<SolicitudPrueba> consultarPendientes() {
                throw new IllegalStateException("Repositorio no disponible.");
            }
        };
        ServicioListasEspera servicio = crearServicio(repositorio, pacientes);

        assertThrows(IllegalStateException.class, servicio::consultarListaEspera);
    }

    @Test
    @DisplayName("CP-31: nueva prioridad cambia la posición")
    void cp31_cambiarPrioridadReordenaLaListaDeEspera() {
        Entorno entorno = new Entorno();
        entorno.guardarSolicitud("S01", Prioridad.ORDINARIO);
        entorno.guardarSolicitud("S02", Prioridad.PREFERENTE);

        assertEquals(List.of("S02", "S01"), ids(entorno.servicio.consultarListaEspera()));

        entorno.servicio.cambiarPrioridad("S01", Prioridad.URGENTE);

        assertEquals(List.of("S01", "S02"), ids(entorno.servicio.consultarListaEspera()));
    }

    @Test
    @DisplayName("CP-33: fechas iguales")
    void cp33_conservaSolicitudesConIgualPrioridadYFecha() throws ReflectiveOperationException {
        Entorno entorno = new Entorno();
        SolicitudPrueba primera = entorno.guardarSolicitud("S01", Prioridad.PREFERENTE);
        SolicitudPrueba segunda = entorno.guardarSolicitud("S02", Prioridad.PREFERENTE);
        LocalDateTime fechaIgual = LocalDateTime.of(2026, 12, 1, 9, 0);
        establecerFechaSolicitud(primera, fechaIgual);
        establecerFechaSolicitud(segunda, fechaIgual);
        entorno.solicitudes.actualizar(primera);
        entorno.solicitudes.actualizar(segunda);

        List<String> resultado = ids(entorno.servicio.consultarListaEspera());

        assertEquals(2, resultado.size());
        assertTrue(resultado.containsAll(List.of("S01", "S02")));
        assertEquals(2L, resultado.stream().distinct().count());
    }

    @Test
    @DisplayName("CP-34: repositorio devuelve nulo")
    void cp34_rechazaRespuestaNulaDelRepositorio() {
        RepositorioPacientes pacientes = new RepositorioPacientes();
        RepositorioSolicitudesEnMemoria repositorio =
                new RepositorioSolicitudesEnMemoria(pacientes, "RX"::equals) {
            @Override
            public synchronized List<SolicitudPrueba> consultarPendientes() {
                return null;
            }
        };
        ServicioListasEspera servicio = crearServicio(repositorio, pacientes);

        assertThrows(IllegalStateException.class, servicio::consultarListaEspera);
    }

    private static List<String> ids(List<SolicitudPrueba> solicitudes) {
        return solicitudes.stream().map(SolicitudPrueba::getIdSolicitud).toList();
    }

    private static void establecerFechaSolicitud(SolicitudPrueba solicitud, LocalDateTime fecha)
            throws ReflectiveOperationException {
        // El modelo asigna la hora actual al crear; fijar el campo solo prepara datos históricos deterministas.
        Field campoFecha = SolicitudPrueba.class.getDeclaredField("fechaSolicitud");
        campoFecha.setAccessible(true);
        campoFecha.set(solicitud, fecha);
    }

    private static ServicioListasEspera crearServicio(
            RepositorioSolicitudesEnMemoria repositorio, RepositorioPacientes pacientes) {
        return new ServicioListasEspera(
                repositorio,
                new GestionCitasAdministrativoImpl(
                        new RepositorioCitas(), repositorio, pacientes, new RepositorioAgendasMedicos()));
    }

    private static final class Entorno {
        private final RepositorioPacientes pacientes = new RepositorioPacientes();
        private final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos();
        private final RepositorioCitas citas = new RepositorioCitas();
        private final RepositorioSolicitudesEnMemoria solicitudes =
                new RepositorioSolicitudesEnMemoria(pacientes, "RX"::equals);
        private final ServicioListasEspera servicio =
                new ServicioListasEspera(solicitudes,
                        new GestionCitasAdministrativoImpl(citas, solicitudes, pacientes, agendas));

        private Entorno() {
            pacientes.guardar(new Paciente(
                    DNI, "Ana", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "ana@example.test"));
        }

        private SolicitudPrueba guardarSolicitud(String id, Prioridad prioridad) {
            SolicitudPrueba solicitud = new SolicitudPrueba(
                    id, DNI, MEDICO, "RX", "Indicación", "Justificación", prioridad);
            return solicitudes.guardar(solicitud);
        }

    }
}
