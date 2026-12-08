package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.PaginaOcurrenciasSeguimientoDto;
import es.uclm.esi.iso2.contratos.SeguimientoPacienteDto;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.servicio.ServicioConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Vincula la consulta de seguimientos a una referencia de sesión del servidor. */
public final class ConsultaSeguimientoPacienteAdaptador implements ConsultaSeguimientoPaciente {

    private final ServicioConsultaSeguimientoPaciente servicio;
    private final ServicioSesiones sesiones;
    private final String referenciaSesion;

    public ConsultaSeguimientoPacienteAdaptador(ServicioConsultaSeguimientoPaciente servicio,
            ServicioSesiones sesiones, String referenciaSesion) {
        this.servicio = Objects.requireNonNull(servicio);
        this.sesiones = Objects.requireNonNull(sesiones);
        this.referenciaSesion = referenciaSesion;
    }

    @Override
    public List<SeguimientoPacienteDto> consultarSeguimientos() {
        return servicio.consultarSeguimientos(dniPacienteActual());
    }

    @Override
    public Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String idPrescripcion, int desdeOcurrencia) {
        return servicio.consultarOcurrencias(dniPacienteActual(), idPrescripcion, desdeOcurrencia);
    }

    private String dniPacienteActual() {
        return sesiones.admitirPaciente(referenciaSesion)
                .map(Principal::dni)
                .filter(dni -> !dni.isBlank())
                .orElseThrow(() -> new SecurityException("No hay una identidad de paciente autorizada."));
    }
}
