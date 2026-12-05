package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.util.List;

/** Operaciones administrativas de gestión de listas de espera y huecos. */
public interface GestionListasEspera {

    List<SolicitudPendienteDto> consultarListaEspera();

    void cambiarPrioridad(String idSolicitud, PrioridadDto prioridad);

    List<HuecoAgendaDto> consultarHuecosDisponibles(String idMedico, LocalDate fecha);

    CitaDto asignarHueco(String idSolicitud, String idHueco);
}
