package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.GestionCitasPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.integracion.IdentidadPaciente;

public final class CitasPacienteAdaptador implements CitasPaciente {

    private final GestionCitasPaciente servicio;
    private final IdentidadPaciente identidad;

    public CitasPacienteAdaptador(GestionCitasPaciente servicio, IdentidadPaciente identidad) {
        this.servicio = Objects.requireNonNull(servicio);
        this.identidad = Objects.requireNonNull(identidad);
    }

    @Override
    public List<CitaPacienteDto> consultarCitas() {
        return servicio.consultarCitas(dniPacienteActual()).stream()
                .map(cita -> new CitaPacienteDto(cita.getIdCita(), cita.getFecha(), cita.getTipoPrueba(),
                        EstadoCitaDto.valueOf(cita.getEstado().name())))
                .toList();
    }

    @Override
    public boolean confirmarCita(String idCita) {
        return servicio.confirmarCita(dniPacienteActual(), idCita);
    }

    @Override
    public boolean solicitarCambioCita(String idCita, String motivo) {
        return servicio.solicitarCambioCita(dniPacienteActual(), idCita, motivo);
    }

    @Override
    public boolean cancelarCita(String idCita) {
        return servicio.cancelarCita(dniPacienteActual(), idCita);
    }

    private String dniPacienteActual() {
        return identidad.identidadActual()
                .filter(principal -> principal.rol() == Rol.PACIENTE)
                .map(IdentidadPaciente.Principal::dni)
                .filter(dni -> !dni.isBlank())
                .orElseThrow(() -> new SecurityException("No hay una identidad de paciente autorizada."));
    }
}
