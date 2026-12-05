package es.uclm.esi.iso2.controlador;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.DatosPrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.PrescripcionSeguimientoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.UnidadPeriodicidadDto;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.UnidadPeriodicidad;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico;

public final class PrescripcionSeguimientoAdaptador implements GestionSeguimientoPeriodico {

    private final ServicioSeguimientoPeriodico servicio;
    private final IdentidadMedico identidadMedico;

    public PrescripcionSeguimientoAdaptador(ServicioSeguimientoPeriodico servicio, IdentidadMedico identidadMedico) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
        this.identidadMedico = Objects.requireNonNull(identidadMedico, "identidadMedico no puede ser nula");
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException si faltan los datos o el servidor rechaza la prescripción
     * @throws SecurityException si falta una identidad médica autorizada
     */
    @Override
    public PrescripcionSeguimientoDto prescribirSeguimientoPeriodico(DatosPrescripcionSeguimientoDto datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la prescripción son obligatorios.");
        }
        String idMedico = exigirIdentidadMedica();

        PrioridadDto prioridadDto = datos.prioridad();
        Prioridad prioridad = prioridadDto == null ? null : Prioridad.valueOf(prioridadDto.name());
        UnidadPeriodicidadDto unidadDto = datos.unidad();
        UnidadPeriodicidad unidad = unidadDto == null ? null : UnidadPeriodicidad.valueOf(unidadDto.name());

        var prescripcion = servicio.registrarPrescripcion(datos.dniPaciente(), idMedico, datos.codigoTipoPrueba(),
                datos.indicacionClinica(), datos.justificacion(), prioridad, datos.fechaInicio(),
                datos.intervalo(), unidad, datos.numeroPruebas());
        return new PrescripcionSeguimientoDto(prescripcion.getIdPrescripcion());
    }

    private String exigirIdentidadMedica() {
        try {
            return identidadMedico.obtenerIdMedicoAutenticado()
                    .filter(id -> !id.isBlank())
                    .orElseThrow(() -> new SecurityException("Se requiere una identidad médica autorizada."));
        } catch (IllegalStateException ex) {
            throw new SecurityException("Se requiere una identidad médica autorizada.", ex);
        }
    }
}
