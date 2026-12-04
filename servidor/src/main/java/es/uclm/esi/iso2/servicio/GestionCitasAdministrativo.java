package es.uclm.esi.iso2.servicio;

import es.uclm.esi.iso2.Cita;

/**
 * Operaciones administrativas de citación. Devuelven una copia de la cita resultante.
 * Los rechazos funcionales producen IllegalArgumentException y los fallos internos
 * producen IllegalStateException.
 */
public interface GestionCitasAdministrativo {

    Cita asignarCita(String idSolicitud, String idHueco);

    Cita reprogramarCita(String idCita, String idNuevoHueco);

    Cita cancelarCita(String idCita);
}
