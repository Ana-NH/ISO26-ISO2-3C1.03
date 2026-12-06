package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

/**
 * Servicio real del CU08: consultar estado de solicitudes
 * y agendas disponibles.
 *
 * Reutiliza los servicios existentes de solicitudes y agendas.
 * Todas sus operaciones son de solo lectura.
 */
public class ServicioConsultaSolicitudesAgendas {

    private final GestionSolicitudesMedico solicitudes;
    private final GestionAgendasMedicos agendas;

    /**
     * Construye el servicio mediante inyección de dependencias.
     *
     * @param solicitudes servicio de gestión de solicitudes
     * @param agendas servicio de gestión de agendas
     */
    public ServicioConsultaSolicitudesAgendas(
            GestionSolicitudesMedico solicitudes,
            GestionAgendasMedicos agendas) {

        this.solicitudes = Objects.requireNonNull(
                solicitudes,
                "El servicio de solicitudes es obligatorio.");

        this.agendas = Objects.requireNonNull(
                agendas,
                "El servicio de agendas es obligatorio.");
    }

    /**
     * Consulta las solicitudes correspondientes al médico.
     *
     * @param idMedico identificador autorizado del médico
     * @return lista de solicitudes del médico
     */
    public List<SolicitudPrueba> consultarSolicitudes(
            String idMedico) {

        validarIdMedico(idMedico);

        try {
            List<SolicitudPrueba> resultado =
                    solicitudes.consultarSolicitudesPorMedico(idMedico);

            return List.copyOf(resultado);

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "No se han podido consultar las solicitudes.", e);
        }
    }

    /**
     * Consulta los huecos disponibles de la agenda del médico
     * para una fecha determinada.
     *
     * @param idMedico identificador autorizado del médico
     * @param fecha fecha de consulta
     * @return lista de huecos disponibles
     */
    public List<HuecoAgenda> consultarAgendaDisponible(
            String idMedico, LocalDate fecha) {

        validarIdMedico(idMedico);

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha de consulta es obligatoria.");
        }

        try {
            List<HuecoAgenda> resultado =
                    agendas.consultarAgendaDiaria(idMedico, fecha);

            return resultado.stream()
                    .filter(hueco ->
                            hueco.getEstado() == EstadoHueco.DISPONIBLE)
                    .toList();

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "No se ha podido consultar la agenda.", e);
        }
    }

    /**
     * Valida el identificador del médico.
     *
     * @param idMedico identificador del médico
     */
    private void validarIdMedico(String idMedico) {

        if (idMedico == null || idMedico.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador del médico es obligatorio.");
        }
    }
}
