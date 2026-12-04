package es.uclm.esi.iso2.controlador;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicos;

public final class GestionAgendasAdaptador implements GestionAgendas {

    private final GestionAgendasMedicos servicio;

    public GestionAgendasAdaptador(GestionAgendasMedicos servicio) {
        this.servicio = Objects.requireNonNull(
                servicio, "servicio no puede ser nulo");
    }

    @Override
    public List<HuecoAgendaDto> consultarAgendaDiaria(
            String idMedico, LocalDate fecha) {

        return servicio.consultarAgendaDiaria(idMedico, fecha)
                .stream()
                .map(GestionAgendasAdaptador::aDto)
                .toList();
    }

    @Override
    public HuecoAgendaDto habilitarHuecoAgenda(
            String idMedico, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin) {

        return aDto(servicio.habilitarHuecoAgenda(
                idMedico, fecha, horaInicio, horaFin));
    }

    @Override
    public boolean bloquearHuecoAgenda(
            String idHueco, String motivo) {

        return servicio.bloquearHuecoAgenda(idHueco, motivo);
    }

    @Override
    public boolean desbloquearHuecoAgenda(String idHueco) {

        return servicio.desbloquearHuecoAgenda(idHueco);
    }

    private static HuecoAgendaDto aDto(HuecoAgenda hueco) {

        EstadoHuecoDto estado = switch (hueco.getEstado()) {
            case DISPONIBLE -> EstadoHuecoDto.DISPONIBLE;
            case OCUPADO -> EstadoHuecoDto.OCUPADO;
            case BLOQUEADO -> EstadoHuecoDto.BLOQUEADO;
        };

        return new HuecoAgendaDto(
                hueco.getIdHueco(),
                hueco.getIdMedico(),
                hueco.getFecha(),
                hueco.getHoraInicio(),
                hueco.getHoraFin(),
                estado
        );
    }
}
