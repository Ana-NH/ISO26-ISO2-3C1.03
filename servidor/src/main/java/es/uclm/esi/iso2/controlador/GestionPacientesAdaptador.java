package es.uclm.esi.iso2.controlador;

import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativo;

public final class GestionPacientesAdaptador implements GestionPacientes {

    private final GestionPacientesAdministrativo servicio;

    public GestionPacientesAdaptador(GestionPacientesAdministrativo servicio) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
    }

    @Override
    public Optional<PacienteDto> consultarPaciente(String dni) {
        return Optional.ofNullable(servicio.consultarPaciente(dni))
                .map(GestionPacientesAdaptador::aDto);
    }

    @Override
    public PacienteDto darAltaPaciente(String dni, DatosPacienteDto datos) {
        Objects.requireNonNull(datos, "datos no puede ser nulo");
        return aDto(servicio.darAltaPaciente(
                dni, datos.nombre(), datos.apellidos(), datos.fechaNacimiento(), datos.telefono(), datos.email()));
    }

    @Override
    public PacienteDto modificarPaciente(String dni, DatosPacienteDto datos) {
        Objects.requireNonNull(datos, "datos no puede ser nulo");
        return aDto(servicio.modificarPaciente(
                dni, datos.nombre(), datos.apellidos(), datos.fechaNacimiento(), datos.telefono(), datos.email()));
    }

    @Override
    public PacienteDto darBajaPaciente(String dni) {
        return aDto(servicio.darBajaPaciente(dni));
    }

    private static PacienteDto aDto(Paciente paciente) {
        var datos = new DatosPacienteDto(
                paciente.getNombre(),
                paciente.getApellidos(),
                paciente.getFechaNacimiento(),
                paciente.getTelefono(),
                paciente.getEmail());
        return new PacienteDto(paciente.getDni(), datos, paciente.isActivo());
    }
}
