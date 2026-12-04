package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface GestionAgendas {

    List<HuecoAgendaDto> consultarAgendaDiaria(
            String idMedico,
            LocalDate fecha
    );

    HuecoAgendaDto habilitarHuecoAgenda(
            String idMedico,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin
    );

    boolean bloquearHuecoAgenda(
            String idHueco,
            String motivo
    );

    boolean desbloquearHuecoAgenda(
            String idHueco
    );
}