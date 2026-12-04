package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

class ConsultasGestionCitasAdministrativoTest {
    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private final RepositorioPacientes pacientes = new RepositorioPacientes();
    private final RepositorioCitas citas = new RepositorioCitas();
    private final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos();
    private final RepositorioSolicitudesEnMemoria solicitudes =
            new RepositorioSolicitudesEnMemoria(pacientes, "RX"::equals);
    private final GestionCitasAdministrativo servicio =
            new GestionCitasAdministrativoImpl(citas, solicitudes, pacientes, agendas);

    @Test
    void srv01FiltraSolicitudesYCopia() {
        guardarSolicitud("S1", "D", SolicitudPrueba.PENDIENTE_CITACION);
        guardarSolicitud("S2", "D", SolicitudPrueba.CITADA);
        guardarSolicitud("S3", "OTRO", SolicitudPrueba.PENDIENTE_CITACION);
        var pendientes = servicio.consultarSolicitudesPendientes("D");
        assertEquals(List.of("S1"), pendientes.stream().map(SolicitudPrueba::getIdSolicitud).toList());
        pendientes.getFirst().setEstado(SolicitudPrueba.CITADA);
        assertEquals(SolicitudPrueba.PENDIENTE_CITACION, solicitudes.buscarPorId("S1").getEstado());
        assertTrue(servicio.consultarSolicitudesPendientes("SIN").isEmpty());
    }

    @Test
    void srv02DevuelveTodosLosEstadosYCopia() {
        for (EstadoCita estado : EstadoCita.values()) {
            var cita = new Cita(estado.name(), "D", FECHA.atStartOfDay(), "RX");
            cita.setEstado(estado);
            citas.guardar(cita);
        }
        citas.guardar(new Cita("OTRA", "OTRO", FECHA.atStartOfDay(), "RX"));
        var historico = servicio.consultarCitasPorPaciente("D");
        assertEquals(EstadoCita.values().length, historico.size());
        assertEquals(List.of(EstadoCita.values()).stream().sorted().toList(),
                historico.stream().map(Cita::getEstado).sorted().toList());
        var cancelada = historico.stream().filter(c -> c.getEstado() == EstadoCita.CANCELADA).findFirst().orElseThrow();
        cancelada.setEstado(EstadoCita.PROGRAMADA);
        assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CANCELADA").getEstado());
        assertTrue(servicio.consultarCitasPorPaciente("SIN").isEmpty());
    }

    @Test
    void srv03FiltraPorAgendaYDisponibilidadYCopia() {
        guardarHueco("H1", "M", FECHA, EstadoHueco.DISPONIBLE, null);
        guardarHueco("H2", "M", FECHA, EstadoHueco.OCUPADO, "C");
        guardarHueco("H3", "M", FECHA, EstadoHueco.BLOQUEADO, null);
        guardarHueco("H4", "M", FECHA, EstadoHueco.DISPONIBLE, "C");
        guardarHueco("H5", "OTRO", FECHA, EstadoHueco.DISPONIBLE, null);
        guardarHueco("H6", "M", FECHA.plusDays(1), EstadoHueco.DISPONIBLE, null);
        var libres = servicio.consultarHuecosDisponibles("M", FECHA);
        assertEquals(List.of("H1"), libres.stream().map(HuecoAgenda::getIdHueco).toList());
        libres.getFirst().setEstado(EstadoHueco.BLOQUEADO);
        assertEquals(EstadoHueco.DISPONIBLE, agendas.buscarPorId("H1").getEstado());
        assertTrue(servicio.consultarHuecosDisponibles("M", FECHA.minusDays(1)).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void srv04RechazaIdentificadoresInvalidos(String id) {
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarSolicitudesPendientes(id));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarCitasPorPaciente(id));
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarHuecosDisponibles(id, FECHA));
    }

    @Test
    void srv04RechazaFechaNula() {
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarHuecosDisponibles("M", null));
    }

    private void guardarSolicitud(String id, String dni, String estado) {
        var solicitud = new SolicitudPrueba(id, dni, "M", "RX", "Indicación", "Justificación", Prioridad.ORDINARIO);
        solicitud.setEstado(estado);
        solicitudes.guardar(solicitud);
    }

    private void guardarHueco(String id, String medico, LocalDate fecha, EstadoHueco estado, String cita) {
        var hueco = new HuecoAgenda(id, medico, fecha, LocalTime.of(9, 0), LocalTime.of(9, 30));
        hueco.setEstado(estado);
        hueco.setIdCitaAsociada(cita);
        agendas.guardar(hueco);
    }
}
