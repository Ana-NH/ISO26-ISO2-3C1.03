package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.AgendaConsultada;
import es.uclm.esi.iso2.cliente.modelo.EstadoGestionCitasAdministrativas.PacienteConsultado;
import es.uclm.esi.iso2.contratos.*;

class EstadoGestionCitasAdministrativasTest {
    @Test
    void mod01ConservaInstantaneasYLimpiaEstado() {
        var fecha = LocalDate.of(2028, 2, 29);
        var cita = new CitaDto("C", "D", "S", "H", fecha.atStartOfDay(), "RX", EstadoCitaDto.CANCELADA);
        var solicitud = new SolicitudPendienteDto("S", "D", "M", "RX", PrioridadDto.ORDINARIO, fecha.atStartOfDay());
        var hueco = new HuecoAgendaDto("H", "M", fecha, fecha.atStartOfDay().toLocalTime(),
                fecha.atTime(1, 0).toLocalTime(), EstadoHuecoDto.DISPONIBLE);
        var citas = new ArrayList<>(List.of(cita));
        var solicitudes = new ArrayList<>(List.of(solicitud));
        var huecos = new ArrayList<>(List.of(hueco));
        var estado = new EstadoGestionCitasAdministrativas();
        estado.actualizarPaciente(new PacienteConsultado("D", solicitudes, citas));
        estado.actualizarAgenda(new AgendaConsultada("M", fecha, huecos));
        citas.clear();
        solicitudes.clear();
        huecos.clear();
        assertEquals(new PacienteConsultado("D", List.of(solicitud), List.of(cita)), estado.paciente());
        assertEquals(new AgendaConsultada("M", fecha, List.of(hueco)), estado.agenda());
        assertThrows(UnsupportedOperationException.class, () -> estado.paciente().citas().clear());
        assertThrows(UnsupportedOperationException.class, () -> estado.agenda().huecos().clear());
        estado.limpiar();
        assertNull(estado.paciente());
        assertNull(estado.agenda());
    }
}
