package es.uclm.esi.iso2.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.contratos.CitaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.ServicioListasEspera;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

public final class GestionListasEsperaAdaptador implements GestionListasEspera {

    private final ServicioListasEspera servicio;
    private final ServicioSesiones sesiones;
    private final String referenciaSesion;

    public GestionListasEsperaAdaptador(
            ServicioListasEspera servicio, ServicioSesiones sesiones, String referenciaSesion) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.sesiones = Objects.requireNonNull(sesiones, "sesiones no puede ser nulo");
        this.referenciaSesion = referenciaSesion;
    }

    @Override
    public List<SolicitudPendienteDto> consultarListaEspera() {
        exigirSesionAdministrativa();
        return servicio.consultarListaEspera().stream()
                .map(GestionListasEsperaAdaptador::aSolicitudDto)
                .toList();
    }

    @Override
    public void cambiarPrioridad(String idSolicitud, PrioridadDto prioridad) {
        exigirSesionAdministrativa();
        Prioridad prioridadDominio = prioridad == null ? null : Prioridad.valueOf(prioridad.name());
        servicio.cambiarPrioridad(idSolicitud, prioridadDominio);
    }

    @Override
    public List<HuecoAgendaDto> consultarHuecosDisponibles(String idMedico, LocalDate fecha) {
        exigirSesionAdministrativa();
        return servicio.consultarHuecosDisponibles(idMedico, fecha).stream()
                .map(GestionAgendasAdaptador::aDto)
                .toList();
    }

    @Override
    public CitaDto asignarHueco(String idSolicitud, String idHueco) {
        exigirSesionAdministrativa();
        return aCitaDto(servicio.asignarHueco(idSolicitud, idHueco));
    }

    private void exigirSesionAdministrativa() {
        if (!sesiones.admitirAdministrativo(referenciaSesion)) {
            throw new SecurityException("Se requiere una sesión administrativa válida.");
        }
    }

    private static SolicitudPendienteDto aSolicitudDto(SolicitudPrueba solicitud) {
        return new SolicitudPendienteDto(
                solicitud.getIdSolicitud(),
                solicitud.getDniPaciente(),
                solicitud.getIdMedico(),
                solicitud.getCodigoTipoPrueba(),
                PrioridadDto.valueOf(solicitud.getPrioridad().name()),
                solicitud.getFechaSolicitud());
    }

    private static CitaDto aCitaDto(Cita cita) {
        return new CitaDto(
                cita.getIdCita(),
                cita.getDniPaciente(),
                cita.getIdSolicitud(),
                cita.getIdHueco(),
                cita.getFecha(),
                cita.getTipoPrueba(),
                EstadoCitaDto.valueOf(cita.getEstado().name()));
    }
}
