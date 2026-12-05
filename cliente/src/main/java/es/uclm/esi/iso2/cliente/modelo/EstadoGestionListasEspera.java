package es.uclm.esi.iso2.cliente.modelo;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;

/** Resultados visibles de CU15, gestionados en el EDT. */
public final class EstadoGestionListasEspera {

    public record AgendaConsultada(String idMedico, LocalDate fecha, List<HuecoAgendaDto> huecos) {
        public AgendaConsultada {
            huecos = List.copyOf(huecos);
        }
    }

    private List<SolicitudPendienteDto> solicitudes = List.of();
    private AgendaConsultada agenda;

    public List<SolicitudPendienteDto> solicitudes() {
        return solicitudes;
    }

    public AgendaConsultada agenda() {
        return agenda;
    }

    public void actualizarSolicitudes(List<SolicitudPendienteDto> resultado) {
        solicitudes = List.copyOf(resultado);
    }

    public void actualizarAgenda(AgendaConsultada resultado) {
        agenda = resultado;
    }

    public void limpiar() {
        solicitudes = List.of();
        agenda = null;
    }
}
