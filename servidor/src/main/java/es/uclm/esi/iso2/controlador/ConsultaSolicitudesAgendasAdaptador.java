package es.uclm.esi.iso2.controlador;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.servicio.ServicioConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Adaptador del contrato compartido del CU08.
 *
 * Comprueba la sesión y la autorización del médico antes
 * de acceder al servicio real de consultas.
 */
public class ConsultaSolicitudesAgendasAdaptador
        implements ConsultaSolicitudesAgendas {

    private final ServicioConsultaSolicitudesAgendas servicio;
    private final ServicioSesiones sesiones;
    private final ResolutorIdentidadConsulta resolutor;
    private final String referenciaSesion;

    /**
     * Construye el adaptador mediante inyección de dependencias.
     *
     * @param servicio servicio real de consultas
     * @param sesiones servicio de gestión de sesiones
     * @param resolutor resolutor de identidad autorizada
     * @param referenciaSesion referencia de la sesión autenticada
     */
    public ConsultaSolicitudesAgendasAdaptador(
            ServicioConsultaSolicitudesAgendas servicio,
            ServicioSesiones sesiones,
            ResolutorIdentidadConsulta resolutor,
            String referenciaSesion) {

        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.resolutor = Objects.requireNonNull(resolutor);
        this.referenciaSesion = referenciaSesion;
    }

    @Override
    public List<SolicitudPruebaDto> consultarSolicitudes() {

        String idMedico = resolverIdentidad(
                resolutor::resolverIdMedicoSolicitudes);

        try {
            return servicio.consultarSolicitudes(idMedico)
                    .stream()
                    .map(this::convertirSolicitud)
                    .toList();

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "No se han podido consultar las solicitudes.", e);
        }
    }

    @Override
    public List<HuecoAgendaDto> consultarAgendaDisponible(
            LocalDate fecha) {

        String idMedico = resolverIdentidad(
                resolutor::resolverIdMedicoAgenda);

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha de consulta es obligatoria.");
        }

        try {
            return servicio.consultarAgendaDisponible(idMedico, fecha)
                    .stream()
                    .map(this::convertirHueco)
                    .toList();

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "No se ha podido consultar la agenda.", e);
        }
    }

    /**
     * Comprueba la sesión médica y obtiene el identificador
     * autorizado para la operación solicitada.
     *
     * @param resolverOperacion resolución de identidad de la operación
     * @return identificador autorizado del médico
     */
    private String resolverIdentidad(
            Function<String, Optional<String>> resolverOperacion) {

        try {
            String dni = sesiones.admitirMedico(referenciaSesion)
                    .orElseThrow(() -> new IllegalStateException(
                            "La sesión médica no es válida."));

            return resolverOperacion.apply(dni)
                    .filter(id -> !id.isBlank())
                    .orElseThrow(() -> new IllegalStateException(
                            "El médico no está autorizado."));

        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "No se ha podido autorizar la consulta.", e);
        }
    }

    /**
     * Transforma una solicitud del dominio en su DTO.
     */
    private SolicitudPruebaDto convertirSolicitud(
            SolicitudPrueba solicitud) {

        return new SolicitudPruebaDto(
                solicitud.getIdSolicitud(),
                solicitud.getEstado());
    }

    /**
     * Transforma un hueco de agenda del dominio en su DTO.
     */
    private HuecoAgendaDto convertirHueco(HuecoAgenda hueco) {

        return new HuecoAgendaDto(
                hueco.getIdHueco(),
                hueco.getIdMedico(),
                hueco.getFecha(),
                hueco.getHoraInicio(),
                hueco.getHoraFin(),
                EstadoHuecoDto.valueOf(hueco.getEstado().name()));
    }
}