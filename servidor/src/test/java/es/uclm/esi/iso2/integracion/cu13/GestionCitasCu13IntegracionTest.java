package es.uclm.esi.iso2.integracion.cu13;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.*;
import es.uclm.esi.iso2.servicio.*;

class GestionCitasCu13IntegracionTest {

    private static final String DNI = "PAC-13";
    private static final LocalDate FECHA = LocalDate.of(2027, 2, 1);

    private final RepositorioPacientes pacientes = new RepositorioPacientes();
    private final RepositorioSolicitudesEnMemoria solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, "RX"::equals);
    private final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos();
    private final RepositorioCitas citas = new RepositorioCitas();
    private final GestionPacientesAdministrativo cu12 = new GestionPacientesAdministrativoImpl(pacientes);
    private final GestionAgendasMedicos cu14 = new GestionAgendasMedicosImpl(agendas);
    private final GestionSolicitudesMedico cu06 = new ServicioSolicitudesMedico(solicitudes);
    private final GestionCitasAdministrativo cu13 = new GestionCitasAdministrativoImpl(citas, solicitudes, pacientes, agendas);

    @Test
    @DisplayName("INT-01")
    void conectaSolicitudMedicaPacienteYAgendaConLaAsignacion() {
        var inicial = preparar();

        var cita = cu13.asignarCita(inicial.solicitud(), inicial.origen());

        assertEquals(SolicitudPrueba.CITADA, estadoSolicitud());
        comprobarAgenda("AGENDA-1", EstadoHueco.OCUPADO, cita.getIdCita());
        var almacenada = citas.buscarPorId(cita.getIdCita());
        assertEquals(cita.getIdCita(), almacenada.getIdCita());
        assertEquals(DNI, almacenada.getDniPaciente());
        assertEquals(FECHA.atTime(9, 0), almacenada.getFecha());
        assertEquals("RX", almacenada.getTipoPrueba());
        assertEquals(EstadoCita.PROGRAMADA, almacenada.getEstado());
        assertEquals(inicial.solicitud(), almacenada.getIdSolicitud());
        assertEquals(inicial.origen(), almacenada.getIdHueco());
    }

    @Test
    @DisplayName("INT-02")
    void reprogramaYCancelaEnLosAlmacenesCompartidos() {
        var inicial = preparar();
        var original = cu13.asignarCita(inicial.solicitud(), inicial.origen());

        var cambiada = cu13.reprogramarCita(original.getIdCita(), inicial.destino());
        assertEquals(original.getIdCita(), cambiada.getIdCita());
        assertEquals(FECHA.atTime(10, 0), cambiada.getFecha());
        assertEquals(EstadoCita.PROGRAMADA, cambiada.getEstado());
        assertEquals(SolicitudPrueba.CITADA, estadoSolicitud());
        comprobarAgenda("AGENDA-1", EstadoHueco.DISPONIBLE, null);
        comprobarAgenda("AGENDA-2", EstadoHueco.OCUPADO, cambiada.getIdCita());

        var cancelada = cu13.cancelarCita(cambiada.getIdCita());

        var historica = citas.consultarPorPaciente(DNI).getFirst();
        assertEquals(cancelada.getIdCita(), historica.getIdCita());
        assertEquals(EstadoCita.CANCELADA, historica.getEstado());
        assertEquals(inicial.solicitud(), historica.getIdSolicitud());
        assertEquals(inicial.destino(), historica.getIdHueco());
        assertEquals(FECHA.atTime(10, 0), historica.getFecha());
        assertEquals(SolicitudPrueba.PENDIENTE_CITACION, estadoSolicitud());
        comprobarAgenda("AGENDA-2", EstadoHueco.DISPONIBLE, null);
        assertTrue(cu14.bloquearHuecoAgenda(inicial.destino(), "Mantenimiento"));
        comprobarAgenda("AGENDA-2", EstadoHueco.BLOQUEADO, null);
    }

    @ParameterizedTest(name = "INT-03 {0}")
    @ValueSource(strings = {"asignar", "reprogramar", "cancelar"})
    void respetaLaBajaPreviaDeCu12(String operacion) {
        var inicial = preparar();
        var cita = "asignar".equals(operacion) ? null : cu13.asignarCita(inicial.solicitud(), inicial.origen());
        cu12.darBajaPaciente(DNI);

        switch (operacion) {
            case "asignar" -> {
                assertThrows(IllegalArgumentException.class,
                        () -> cu13.asignarCita(inicial.solicitud(), inicial.origen()));
                assertTrue(citas.consultarPorPaciente(DNI).isEmpty());
                assertEquals(SolicitudPrueba.PENDIENTE_CITACION, estadoSolicitud());
                comprobarAgenda("AGENDA-1", EstadoHueco.DISPONIBLE, null);
            }
            case "reprogramar" -> {
                assertThrows(IllegalArgumentException.class,
                        () -> cu13.reprogramarCita(cita.getIdCita(), inicial.destino()));
                assertEquals(inicial.origen(), citas.buscarPorId(cita.getIdCita()).getIdHueco());
                assertEquals(SolicitudPrueba.CITADA, estadoSolicitud());
                comprobarAgenda("AGENDA-1", EstadoHueco.OCUPADO, cita.getIdCita());
                comprobarAgenda("AGENDA-2", EstadoHueco.DISPONIBLE, null);
            }
            case "cancelar" -> {
                assertEquals(EstadoCita.CANCELADA, cu13.cancelarCita(cita.getIdCita()).getEstado());
                assertEquals(EstadoCita.CANCELADA, citas.buscarPorId(cita.getIdCita()).getEstado());
                assertEquals(SolicitudPrueba.PENDIENTE_CITACION, estadoSolicitud());
                comprobarAgenda("AGENDA-1", EstadoHueco.DISPONIBLE, null);
            }
            default -> throw new AssertionError(operacion);
        }
    }

    private Datos preparar() {
        cu12.darAltaPaciente(DNI, "Ana", "Prueba", FECHA.minusYears(30), "1", "correo");
        var origen = cu14.habilitarHuecoAgenda("AGENDA-1", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30));
        var destino = cu14.habilitarHuecoAgenda("AGENDA-2", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30));
        var solicitud = cu06.solicitarPruebaDiagnostica(DNI, "SOLICITANTE", "RX", "Indicación",
                "Justificación", Prioridad.ORDINARIO);
        return new Datos(solicitud.getIdSolicitud(), origen.getIdHueco(), destino.getIdHueco());
    }

    private String estadoSolicitud() {
        return cu06.consultarSolicitudesPorMedico("SOLICITANTE").getFirst().getEstado();
    }

    private void comprobarAgenda(String medico, EstadoHueco estado, String idCita) {
        var hueco = cu14.consultarAgendaDiaria(medico, FECHA).getFirst();
        assertEquals(estado, hueco.getEstado());
        assertEquals(idCita, hueco.getIdCitaAsociada());
    }

    private record Datos(String solicitud, String origen, String destino) {
    }
}
