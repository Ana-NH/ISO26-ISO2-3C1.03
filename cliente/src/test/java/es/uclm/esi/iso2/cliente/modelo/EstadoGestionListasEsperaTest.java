package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionListasEspera.AgendaConsultada;
import es.uclm.esi.iso2.contratos.*;

class EstadoGestionListasEsperaTest {

    private static final LocalDate FECHA = LocalDate.of(2028, 2, 29);
    private static final String MEDICO = "MED-01";
    private final EstadoGestionListasEspera estado = new EstadoGestionListasEspera();

    @Test
    @DisplayName("MO-01")
    void conservaCopiasInmutablesYOrden() {
        var pendientes = List.of(solicitud("S02"), solicitud("S01"));
        var huecos = List.of(hueco("H02"), hueco("H01"));
        var solicitudesOriginales = new ArrayList<>(pendientes);
        var huecosOriginales = new ArrayList<>(huecos);
        estado.actualizarSolicitudes(solicitudesOriginales);
        estado.actualizarAgenda(new AgendaConsultada(MEDICO, FECHA, huecosOriginales));
        solicitudesOriginales.clear();
        huecosOriginales.removeFirst();

        assertEquals(pendientes, estado.solicitudes());
        assertEquals(new AgendaConsultada(MEDICO, FECHA, huecos), estado.agenda());
        assertThrows(UnsupportedOperationException.class, () -> estado.solicitudes().add(solicitud("S03")));
        assertThrows(UnsupportedOperationException.class, () -> estado.agenda().huecos().add(hueco("H03")));
    }

    @Test
    @DisplayName("MO-02")
    void distingueAgendaVaciaDeAusenteYLimpia() {
        var pendientes = List.of(solicitud("S01"));
        estado.actualizarSolicitudes(pendientes);
        var vacia = new AgendaConsultada(MEDICO, FECHA, List.of());
        estado.actualizarAgenda(vacia);
        assertEquals(vacia, estado.agenda());
        estado.actualizarAgenda(null);
        assertNull(estado.agenda());
        assertEquals(pendientes, estado.solicitudes());

        estado.actualizarAgenda(vacia);
        estado.limpiar();
        assertEquals(List.of(), estado.solicitudes());
        assertNull(estado.agenda());
    }

    @Test
    @DisplayName("MO-03")
    void rechazaColeccionesNulas() {
        var pendientes = List.of(solicitud("S01"));
        var agenda = new AgendaConsultada(MEDICO, FECHA, List.of(hueco("H01")));
        estado.actualizarSolicitudes(pendientes);
        estado.actualizarAgenda(agenda);

        assertThrows(NullPointerException.class, () -> estado.actualizarSolicitudes(null));
        assertThrows(NullPointerException.class, () -> new AgendaConsultada(MEDICO, FECHA, null));
        assertEquals(pendientes, estado.solicitudes());
        assertSame(agenda, estado.agenda());
    }

    private static SolicitudPendienteDto solicitud(String id) {
        return new SolicitudPendienteDto(id, "D01", MEDICO, "RX", PrioridadDto.ORDINARIO, FECHA.atStartOfDay());
    }

    private static HuecoAgendaDto hueco(String id) {
        return new HuecoAgendaDto(id, MEDICO, FECHA, LocalTime.NOON, LocalTime.of(12, 30), EstadoHuecoDto.DISPONIBLE);
    }
}
