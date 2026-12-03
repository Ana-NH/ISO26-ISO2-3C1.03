package es.uclm.esi.iso2.controlador;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.servicio.GestionSolicitudesMedico;

public final class SolicitudPruebaDiagnosticaAdaptador implements SolicitudPruebaDiagnostica {

    private final GestionSolicitudesMedico servicio;
    private final IdentidadMedico identidadMedico;

    public SolicitudPruebaDiagnosticaAdaptador(
            GestionSolicitudesMedico servicio, IdentidadMedico identidadMedico) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.identidadMedico = Objects.requireNonNull(identidadMedico, "identidadMedico no puede ser nula");
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException si falta una identidad médica válida, la identidad
     *         carece de autorización o falla el registro en el servicio
     */
    @Override
    public SolicitudPruebaDto solicitarPruebaDiagnostica(DatosSolicitudPruebaDto datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la solicitud son obligatorios.");
        }

        String idMedico = identidadMedico.obtenerIdMedicoAutenticado()
                .filter(id -> !id.isBlank())
                .orElseThrow(() -> new IllegalStateException("No hay una identidad médica válida."));

        PrioridadDto prioridadDto = datos.prioridad();
        Prioridad prioridad = prioridadDto == null ? null : Prioridad.valueOf(prioridadDto.name());
        var solicitud = servicio.solicitarPruebaDiagnostica(
                datos.dniPaciente(), idMedico, datos.codigoTipoPrueba(),
                datos.indicacionClinica(), datos.justificacion(), prioridad);
        return new SolicitudPruebaDto(solicitud.getIdSolicitud(), solicitud.getEstado());
    }
}
