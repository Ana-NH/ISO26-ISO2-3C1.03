package es.uclm.esi.iso2.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativo;

public final class GestionCitasAdministrativasAdaptador implements GestionCitasAdministrativas {

    private final GestionCitasAdministrativo servicio;

    public GestionCitasAdministrativasAdaptador(GestionCitasAdministrativo servicio) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
    }

    @Override
    public List<SolicitudPendienteDto> consultarSolicitudesPendientes(String dniPaciente) {
        return servicio.consultarSolicitudesPendientes(dniPaciente).stream()
                .map(GestionCitasAdministrativasAdaptador::aSolicitudDto)
                .toList();
    }

    @Override
    public List<CitaDto> consultarCitasPorPaciente(String dniPaciente) {
        return servicio.consultarCitasPorPaciente(dniPaciente).stream()
                .map(GestionCitasAdministrativasAdaptador::aCitaDto)
                .toList();
    }

    @Override
    public List<HuecoAgendaDto> consultarHuecosDisponibles(String idMedico, LocalDate fecha) {
        return servicio.consultarHuecosDisponibles(idMedico, fecha).stream()
                .map(GestionAgendasAdaptador::aDto)
                .toList();
    }

    @Override
    public CitaDto asignarCita(String idSolicitud, String idHueco) {
        return aCitaDto(servicio.asignarCita(idSolicitud, idHueco));
    }

    @Override
    public CitaDto reprogramarCita(String idCita, String idNuevoHueco) {
        return aCitaDto(servicio.reprogramarCita(idCita, idNuevoHueco));
    }

    @Override
    public CitaDto cancelarCita(String idCita) {
        return aCitaDto(servicio.cancelarCita(idCita));
    }

    private static CitaDto aCitaDto(Cita cita) {
        return new CitaDto(cita.getIdCita(), cita.getDniPaciente(), cita.getIdSolicitud(), cita.getIdHueco(),
                cita.getFecha(), cita.getTipoPrueba(), EstadoCitaDto.valueOf(cita.getEstado().name()));
    }

    private static SolicitudPendienteDto aSolicitudDto(SolicitudPrueba solicitud) {
        return new SolicitudPendienteDto(solicitud.getIdSolicitud(), solicitud.getDniPaciente(),
                solicitud.getIdMedico(), solicitud.getCodigoTipoPrueba(),
                PrioridadDto.valueOf(solicitud.getPrioridad().name()), solicitud.getFechaSolicitud());
    }
}
