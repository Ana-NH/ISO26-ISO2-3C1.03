package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones administrativas de citación.
 * Las consultas devuelven instantáneas y una lista vacía si no hay resultados.
 * Los rechazos funcionales producen IllegalArgumentException y los fallos internos
 * producen IllegalStateException.
 */
public interface GestionCitasAdministrativas {

    List<SolicitudPendienteDto> consultarSolicitudesPendientes(String dniPaciente);

    /** Incluye el histórico de citas canceladas. */
    List<CitaDto> consultarCitasPorPaciente(String dniPaciente);

    /** Devuelve huecos disponibles y sin cita asociada en el momento de la consulta. */
    List<HuecoAgendaDto> consultarHuecosDisponibles(String idMedico, LocalDate fecha);

    CitaDto asignarCita(String idSolicitud, String idHueco);

    CitaDto reprogramarCita(String idCita, String idNuevoHueco);

    CitaDto cancelarCita(String idCita);
}
