package es.uclm.esi.iso2.cliente.modelo;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.contratos.HuecoAgendaDto;

/** Estado de presentación de la agenda, gestionado en el EDT. */
public final class EstadoGestionAgendas {

    private String idMedico;
    private LocalDate fecha;
    private List<HuecoAgendaDto> huecos = List.of();

    public void actualizarAgenda(
            String idMedico,
            LocalDate fecha,
            List<HuecoAgendaDto> huecos) {

        this.idMedico = idMedico;
        this.fecha = fecha;
        this.huecos = List.copyOf(huecos);
    }

    public String getIdMedico() {
        return idMedico;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<HuecoAgendaDto> getHuecos() {
        return huecos;
    }

    public void limpiar() {
        idMedico = null;
        fecha = null;
        huecos = List.of();
    }
}
