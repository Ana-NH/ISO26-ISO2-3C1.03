package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

/**
 * Operaciones administrativas de citación. Devuelven una copia de la cita resultante.
 * Los rechazos funcionales producen IllegalArgumentException y los fallos internos
 * producen IllegalStateException.
 */
public interface GestionCitasAdministrativo {

    List<SolicitudPrueba> consultarSolicitudesPendientes(String dniPaciente);

    List<Cita> consultarCitasPorPaciente(String dniPaciente);

    List<HuecoAgenda> consultarHuecosDisponibles(String idMedico, LocalDate fecha);

    Cita asignarCita(String idSolicitud, String idHueco);

    Cita reprogramarCita(String idCita, String idNuevoHueco);

    Cita cancelarCita(String idCita);
}
