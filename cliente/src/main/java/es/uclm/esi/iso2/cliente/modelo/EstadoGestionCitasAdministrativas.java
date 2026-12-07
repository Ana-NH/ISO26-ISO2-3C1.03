package es.uclm.esi.iso2.cliente.modelo;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

/** Resultados de las consultas visibles, gestionados en el EDT. */
public final class EstadoGestionCitasAdministrativas {

    public record PacienteConsultado(String dni, List<SolicitudPendienteDto> solicitudes, List<CitaDto> citas) {
        public PacienteConsultado {
            solicitudes = List.copyOf(solicitudes);
            citas = List.copyOf(citas);
        }
    }

    public record AgendaConsultada(String idMedico, LocalDate fecha, List<HuecoAgendaDto> huecos) {
        public AgendaConsultada {
            huecos = List.copyOf(huecos);
        }
    }

    private PacienteConsultado paciente;
    private AgendaConsultada agenda;

    public PacienteConsultado paciente() {
        return paciente;
    }

    public AgendaConsultada agenda() {
        return agenda;
    }

    public void actualizarPaciente(PacienteConsultado resultado) {
        paciente = resultado;
    }

    public void actualizarAgenda(AgendaConsultada resultado) {
        agenda = resultado;
    }

    public void limpiar() {
        paciente = null;
        agenda = null;
    }
}
