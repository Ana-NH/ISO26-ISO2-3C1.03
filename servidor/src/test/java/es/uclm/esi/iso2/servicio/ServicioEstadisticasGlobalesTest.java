package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.EstadoCita.CANCELADA;
import static es.uclm.esi.iso2.EstadoCita.PROGRAMADA;
import static es.uclm.esi.iso2.EstadoCita.REALIZADA;
import static es.uclm.esi.iso2.modelo.EstadoHueco.BLOQUEADO;
import static es.uclm.esi.iso2.modelo.EstadoHueco.DISPONIBLE;
import static es.uclm.esi.iso2.modelo.EstadoHueco.OCUPADO;
import static es.uclm.esi.iso2.modelo.Prioridad.ORDINARIO;
import static es.uclm.esi.iso2.modelo.Prioridad.PREFERENTE;
import static es.uclm.esi.iso2.modelo.Prioridad.URGENTE;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.ModalidadPrueba;
import es.uclm.esi.iso2.PruebaRealizada;
import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;

/**
 * Pruebas del servicio de estadísticas globales
 * correspondiente al CU21 / RF21.
 */
class ServicioEstadisticasGlobalesTest {

    private static final LocalDate DIA =
            LocalDate.of(2030, 4, 16);

    private static final String PACIENTE = "PAC-01";
    private static final String MEDICO = "MED-01";

    private final RepositorioCitas citas =
            new RepositorioCitas();

    private final RepositorioAgendasMedicos agendas =
            new RepositorioAgendasMedicos();

    private final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(
                    new RepositorioPacientes(),
                    "TAC"::equals);

    private final RepositorioPruebasRealizadas realizaciones =
            new RepositorioPruebasRealizadas();

    private final ServicioEstadisticasGlobales servicio =
            new ServicioEstadisticasGlobales(
                    new OperacionesCitas(
                            citas, solicitudes, agendas),
                    realizaciones);

    @Test
    void cp01SinRegistros() {

        // Preparar: repositorios vacíos.

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(
                new EstadisticasGlobalesDto(
                        0, 0, 0, 0,
                        0, 0, 0,
                        0, 0, 0,
                        0.0, 0.0,
                        Map.of(), Map.of()),
                resultado);
    }

    @ParameterizedTest(name = "CP-02 {0}")
    @CsvSource({
        "PENDIENTE_CITACION, 1, 0, 0",
        "CITADA, 0, 1, 0",
        "REALIZADA, 0, 0, 1"
    })
    void cp02SolicitudesPorEstado(
            String estado,
            long pendientes,
            long citadas,
            long realizadas) {

        // Preparar
        guardarSolicitud("SOL-01", URGENTE, estado);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.totalSolicitudes());
        assertEquals(pendientes, resultado.solicitudesPendientes());
        assertEquals(citadas, resultado.solicitudesCitadas());
        assertEquals(realizadas, resultado.solicitudesRealizadas());
    }

    @ParameterizedTest(name = "CP-03 {0}")
    @EnumSource(Prioridad.class)
    void cp03SolicitudesPorPrioridad(Prioridad prioridad) {

        // Preparar
        guardarSolicitud(
                "SOL-01",
                prioridad,
                SolicitudPrueba.PENDIENTE_CITACION);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(
                Map.of(prioridad.name(), 1L),
                resultado.solicitudesPorPrioridad());
    }

    @ParameterizedTest(name = "CP-04 {0}")
    @EnumSource(EstadoHueco.class)
    void cp04HuecosPorEstado(EstadoHueco estado) {

        // Preparar
        guardarHueco("H-01", MEDICO, 8, estado);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(
                estado == DISPONIBLE ? 1 : 0,
                resultado.huecosDisponibles());

        assertEquals(
                estado == OCUPADO ? 1 : 0,
                resultado.huecosOcupados());

        assertEquals(
                estado == BLOQUEADO ? 1 : 0,
                resultado.huecosBloqueados());
    }

    @Test
    void cp05PorcentajeOcupacion() {

        // Preparar
        guardarHueco("H-01", MEDICO, 8, DISPONIBLE);
        guardarHueco("H-02", MEDICO, 9, OCUPADO);
        guardarHueco("H-03", MEDICO, 10, BLOQUEADO);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.huecosDisponibles());
        assertEquals(1, resultado.huecosOcupados());
        assertEquals(1, resultado.huecosBloqueados());

        assertEquals(
                50.0,
                resultado.porcentajeOcupacion(),
                0.001);
    }

    @Test
    void cp06SoloHuecosBloqueados() {

        // Preparar
        guardarHueco("H-01", MEDICO, 8, BLOQUEADO);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.huecosBloqueados());
        assertEquals(0.0, resultado.porcentajeOcupacion());
    }

    @ParameterizedTest(name = "CP-07 {0}")
    @EnumSource(EstadoCita.class)
    void cp07CitasPorEstado(EstadoCita estado) {

        // Preparar
        guardarCita("C-01", estado);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.totalCitas());

        assertEquals(
                estado == CANCELADA ? 1 : 0,
                resultado.citasCanceladas());

        assertEquals(
                estado == CANCELADA ? 100.0 : 0.0,
                resultado.tasaCancelacion(),
                0.001);
    }

    @Test
    void cp08TasaCancelacion() {

        // Preparar
        guardarCita("C-01", CANCELADA);
        guardarCita("C-02", PROGRAMADA);
        guardarCita("C-03", REALIZADA);
        guardarCita("C-04", PROGRAMADA);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(4, resultado.totalCitas());
        assertEquals(1, resultado.citasCanceladas());
        assertEquals(25.0, resultado.tasaCancelacion(), 0.001);
    }

    @Test
    void cp09PruebasRealizadasPorTipo() {

        // Preparar
        guardarRealizacion("R-01", "C-01", "SOL-01", "TAC");
        guardarRealizacion("R-02", "C-02", "SOL-02", "TAC");
        guardarRealizacion("R-03", "C-03", "SOL-03", "TAC-02");

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(3, resultado.totalPruebasRealizadas());

        assertEquals(
                Map.of("TAC", 2L, "TAC-02", 1L),
                resultado.pruebasPorTipo());
    }

    @Test
    void cp10EstadisticasGlobalesCompletas() {

        // Preparar
        guardarSolicitud(
                "SOL-01", URGENTE,
                SolicitudPrueba.PENDIENTE_CITACION);

        guardarSolicitud(
                "SOL-02", PREFERENTE,
                SolicitudPrueba.CITADA);

        guardarSolicitud(
                "SOL-03", ORDINARIO,
                SolicitudPrueba.REALIZADA);

        guardarSolicitud(
                "SOL-04", URGENTE,
                SolicitudPrueba.PENDIENTE_CITACION);

        guardarCita("C-01", CANCELADA);
        guardarCita("C-02", PROGRAMADA);
        guardarCita("C-03", REALIZADA);

        guardarRealizacion(
                "R-01", "C-03", "SOL-03", "TAC");

        guardarHueco("H-01", "MED-01", 8, DISPONIBLE);
        guardarHueco("H-02", "MED-01", 9, OCUPADO);
        guardarHueco("H-03", "MED-02", 8, OCUPADO);
        guardarHueco("H-04", "MED-02", 9, BLOQUEADO);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(4, resultado.totalSolicitudes());
        assertEquals(2, resultado.solicitudesPendientes());
        assertEquals(1, resultado.solicitudesCitadas());
        assertEquals(1, resultado.solicitudesRealizadas());

        assertEquals(3, resultado.totalCitas());
        assertEquals(1, resultado.citasCanceladas());
        assertEquals(1, resultado.totalPruebasRealizadas());

        assertEquals(1, resultado.huecosDisponibles());
        assertEquals(2, resultado.huecosOcupados());
        assertEquals(1, resultado.huecosBloqueados());

        assertEquals(
                200.0 / 3,
                resultado.porcentajeOcupacion(),
                0.001);

        assertEquals(
                100.0 / 3,
                resultado.tasaCancelacion(),
                0.001);

        assertEquals(
                Map.of(
                        "URGENTE", 2L,
                        "PREFERENTE", 1L,
                        "ORDINARIO", 1L),
                resultado.solicitudesPorPrioridad());

        assertEquals(
                Map.of("TAC", 1L),
                resultado.pruebasPorTipo());
    }

    @Test
    void cp11ActualizacionDeEstadisticas() {

        // Preparar
        assertEquals(
                0,
                servicio.generarEstadisticas().totalSolicitudes());

        guardarSolicitud(
                "SOL-01",
                URGENTE,
                SolicitudPrueba.PENDIENTE_CITACION);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.totalSolicitudes());
        assertEquals(1, resultado.solicitudesPendientes());
    }

    @Test
    void cp12ConsultaSinModificarDatos() {

        // Preparar
        guardarSolicitud(
                "SOL-01",
                URGENTE,
                SolicitudPrueba.PENDIENTE_CITACION);

        guardarCita("C-01", PROGRAMADA);
        guardarHueco("H-01", MEDICO, 8, DISPONIBLE);

        // Ejecutar
        var primera = servicio.generarEstadisticas();
        var segunda = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(primera, segunda);
        assertEquals(1, solicitudes.listarSolicitudes().size());
        assertEquals(1, citas.listarCitas().size());
        assertEquals(1, agendas.listarHuecos().size());
    }

    @ParameterizedTest(name = "CP-13 {0}, {1}, {2}")
    @CsvSource({
        "DISPONIBLE, ORDINARIO, PENDIENTE_CITACION",
        "DISPONIBLE, PREFERENTE, CITADA",
        "DISPONIBLE, URGENTE, REALIZADA",
        "OCUPADO, ORDINARIO, CITADA",
        "OCUPADO, PREFERENTE, REALIZADA",
        "OCUPADO, URGENTE, PENDIENTE_CITACION",
        "BLOQUEADO, ORDINARIO, REALIZADA",
        "BLOQUEADO, PREFERENTE, PENDIENTE_CITACION",
        "BLOQUEADO, URGENTE, CITADA"
    })
    void cp13CombinacionesPorPares(
            EstadoHueco estadoHueco,
            Prioridad prioridad,
            String estadoSolicitud) {

        // Preparar
        guardarHueco(
                "H-01", MEDICO, 8, estadoHueco);

        guardarSolicitud(
                "SOL-01", prioridad, estadoSolicitud);

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertEquals(1, resultado.totalSolicitudes());

        assertEquals(
                SolicitudPrueba.PENDIENTE_CITACION
                        .equals(estadoSolicitud) ? 1 : 0,
                resultado.solicitudesPendientes());

        assertEquals(
                SolicitudPrueba.CITADA
                        .equals(estadoSolicitud) ? 1 : 0,
                resultado.solicitudesCitadas());

        assertEquals(
                SolicitudPrueba.REALIZADA
                        .equals(estadoSolicitud) ? 1 : 0,
                resultado.solicitudesRealizadas());

        assertEquals(
                Map.of(prioridad.name(), 1L),
                resultado.solicitudesPorPrioridad());

        assertEquals(
                estadoHueco == DISPONIBLE ? 1 : 0,
                resultado.huecosDisponibles());

        assertEquals(
                estadoHueco == OCUPADO ? 1 : 0,
                resultado.huecosOcupados());

        assertEquals(
                estadoHueco == BLOQUEADO ? 1 : 0,
                resultado.huecosBloqueados());

        assertEquals(
                estadoHueco == OCUPADO ? 100.0 : 0.0,
                resultado.porcentajeOcupacion(),
                0.001);
    }

    @Test
    void cp14MapasInmutables() {

        // Preparar
        guardarSolicitud(
                "SOL-01",
                URGENTE,
                SolicitudPrueba.PENDIENTE_CITACION);

        guardarRealizacion(
                "R-01", "C-01", "SOL-01", "TAC");

        // Ejecutar
        var resultado = servicio.generarEstadisticas();

        // Comprobar
        assertThrows(
                UnsupportedOperationException.class,
                () -> resultado.solicitudesPorPrioridad()
                        .put("OTRA", 10L));

        assertThrows(
                UnsupportedOperationException.class,
                () -> resultado.pruebasPorTipo()
                        .put("OTRA", 10L));
    }

    @Test
    void cp15DependenciasNulas() {

        var operaciones =
                new OperacionesCitas(
                        citas, solicitudes, agendas);

        assertThrows(
                NullPointerException.class,
                () -> new ServicioEstadisticasGlobales(
                        null, realizaciones));

        assertThrows(
                NullPointerException.class,
                () -> new ServicioEstadisticasGlobales(
                        operaciones, null));
    }

    private void guardarHueco(
            String id,
            String medico,
            int hora,
            EstadoHueco estado) {

        var hueco = new HuecoAgenda(
                id,
                medico,
                DIA,
                LocalTime.of(hora, 0),
                LocalTime.of(hora, 15));

        hueco.setEstado(estado);
        agendas.guardar(hueco);
    }

    private void guardarSolicitud(
            String id,
            Prioridad prioridad,
            String estado) {

        solicitudes.guardar(
                new SolicitudPrueba(
                        id,
                        PACIENTE,
                        MEDICO,
                        "TAC",
                        "Control ficticio",
                        "Preparación CU21",
                        prioridad));

        var solicitud = solicitudes.buscarPorId(id);
        solicitud.setEstado(estado);
        solicitudes.actualizar(solicitud);
    }

    private void guardarCita(
            String id,
            EstadoCita estado) {

        var cita = new Cita(
                id,
                PACIENTE,
                DIA.atTime(8, 0),
                "TAC");

        cita.setEstado(estado);
        citas.guardar(cita);
    }

    private void guardarRealizacion(
            String id,
            String cita,
            String solicitud,
            String tipo) {

        realizaciones.insertar(
                PruebaRealizada.registrar(
                        id,
                        PACIENTE,
                        ModalidadPrueba.TAC,
                        "Prueba ficticia",
                        DIA.atTime(8, 30),
                        cita,
                        solicitud,
                        MEDICO,
                        tipo,
                        null));
    }
}