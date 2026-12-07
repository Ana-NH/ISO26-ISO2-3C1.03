package es.uclm.esi.iso2.servicio;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import java.util.List;

/**
 * Contrato de servicio para la gestión de solicitudes de pruebas diagnósticas
 * por parte del personal médico (CU06).
 */
public interface GestionSolicitudesMedico {

    SolicitudPrueba solicitarPruebaDiagnostica(String dniPaciente, String idMedico,
                                               String codigoTipoPrueba, String indicacionClinica,
                                               String justificacion, Prioridad prioridad);

    List<SolicitudPrueba> consultarSolicitudesPorMedico(String idMedico);
}
