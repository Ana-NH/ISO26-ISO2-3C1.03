package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato del CU08 para consultar el estado de las solicitudes
 * y los huecos disponibles de la agenda autorizada del médico
 * autenticado.
 *
 * Las operaciones son de solo lectura y requieren una sesión
 * médica válida y autorización en el servidor.
 */
public interface ConsultaSolicitudesAgendas {

    /**
     * Consulta las solicitudes propias del médico autenticado.
     *
     * @return lista no nula de solicitudes y sus estados,
     *         vacía si no existen solicitudes
     * @throws IllegalStateException si la sesión no es válida,
     *         el médico no está autorizado o falla la consulta
     */
    List<SolicitudPruebaDto> consultarSolicitudes();

    /**
     * Consulta los huecos disponibles de la agenda autorizada
     * del médico autenticado para una fecha determinada.
     *
     * No devuelve huecos ocupados ni bloqueados.
     *
     * @param fecha fecha de consulta, no nula
     * @return lista no nula de huecos disponibles,
     *         vacía si no existen huecos disponibles
     * @throws IllegalArgumentException si la fecha es nula
     * @throws IllegalStateException si la sesión no es válida,
     *         el médico no está autorizado o falla la consulta
     */
    List<HuecoAgendaDto> consultarAgendaDisponible(
            LocalDate fecha);
}
