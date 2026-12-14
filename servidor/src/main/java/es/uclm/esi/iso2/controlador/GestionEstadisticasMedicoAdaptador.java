package es.uclm.esi.iso2.controlador;

import java.util.Objects;

import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasMedico;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/**
 * Adaptador del contrato compartido del CU11.
 * Valida la sesion medica activa y la identidad profesional del medico
 * antes de delegar en el servicio real (DECISIONS.md D-0013, D-0014).
 */
public class GestionEstadisticasMedicoAdaptador implements GestionEstadisticasMedico {

    private final ServicioEstadisticasMedico servicioEstadisticas;
    private final ServicioSesiones servicioSesiones;
    private final ResolutorIdentidadProfesional resolutorIdentidad;

    public GestionEstadisticasMedicoAdaptador(
            ServicioEstadisticasMedico servicioEstadisticas,
            ServicioSesiones servicioSesiones,
            ResolutorIdentidadProfesional resolutorIdentidad) {
        this.servicioEstadisticas = Objects.requireNonNull(
                servicioEstadisticas, "El servicio de estadisticas es obligatorio.");
        this.servicioSesiones = Objects.requireNonNull(
                servicioSesiones, "El servicio de sesiones es obligatorio.");
        this.resolutorIdentidad = Objects.requireNonNull(
                resolutorIdentidad, "El resolutor de identidad profesional es obligatorio.");
    }

    @Override
    public EstadisticasSolicitudesMedicoDto consultarEstadisticasMedico(
            String referenciaSesion,
            FiltroEstadisticasMedicoDto filtro) {
        if (filtro == null) {
            throw new IllegalArgumentException("El filtro de estadisticas es obligatorio.");
        }

        String dniAutenticado = servicioSesiones.admitirMedico(referenciaSesion)
                .orElseThrow(() -> new SecurityException(
                        "La sesion medica no es valida o no tiene permisos suficientes."));

        String idMedicoAutorizado = resolutorIdentidad.resolverIdMedicoAutorizado(dniAutenticado)
                .filter(id -> !id.isBlank())
                .orElseThrow(() -> new SecurityException(
                        "El usuario autenticado no corresponde a un medico autorizado."));

        if (filtro.idMedico() != null && !filtro.idMedico().isBlank()
                && !idMedicoAutorizado.equals(filtro.idMedico().strip())) {
            throw new SecurityException(
                    "No esta autorizado a consultar las estadisticas de otro medico.");
        }

        FiltroEstadisticasMedicoDto filtroEfectivo = new FiltroEstadisticasMedicoDto(
                idMedicoAutorizado,
                filtro.fechaDesde(),
                filtro.fechaHasta(),
                filtro.modalidad(),
                filtro.prioridad());

        return servicioEstadisticas.calcularEstadisticas(filtroEfectivo);
    }
}