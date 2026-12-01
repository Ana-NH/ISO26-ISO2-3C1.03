package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;

public class GestionPacientesAdministrativoImpl implements GestionPacientesAdministrativo {

    private final RepositorioPacientes repositorio;

    public GestionPacientesAdministrativoImpl(RepositorioPacientes repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Paciente darAltaPaciente(String dni, String nombre, String apellidos,
                                    LocalDate fechaNacimiento, String telefono, String email) {
        validarObligatorio(dni, "DNI");
        validarObligatorio(nombre, "nombre");
        validarObligatorio(apellidos, "apellidos");
        validarFechaNacimiento(fechaNacimiento);
        validarObligatorio(telefono, "teléfono");
        validarObligatorio(email, "email");

        if (repositorio.existePorDni(dni)) {
            throw new IllegalArgumentException("Ya existe un paciente con ese DNI");
        }

        Paciente paciente = new Paciente(dni, nombre, apellidos, fechaNacimiento, telefono, email);
        repositorio.guardar(paciente);
        return paciente;
    }

    @Override
    public Paciente modificarPaciente(String dni, String nombre, String apellidos,
                                      LocalDate fechaNacimiento, String telefono, String email) {
        validarObligatorio(dni, "DNI");
        validarObligatorio(nombre, "nombre");
        validarObligatorio(apellidos, "apellidos");
        validarFechaNacimiento(fechaNacimiento);
        validarObligatorio(telefono, "teléfono");
        validarObligatorio(email, "email");

        Paciente paciente = buscarPacienteExistente(dni);
        if (!paciente.isActivo()) {
            throw new IllegalArgumentException("El paciente está dado de baja");
        }

        paciente.setNombre(nombre);
        paciente.setApellidos(apellidos);
        paciente.setFechaNacimiento(fechaNacimiento);
        paciente.setTelefono(telefono);
        paciente.setEmail(email);
        return paciente;
    }

    @Override
    public Paciente darBajaPaciente(String dni) {
        validarObligatorio(dni, "DNI");

        Paciente paciente = buscarPacienteExistente(dni);
        if (!paciente.isActivo()) {
            throw new IllegalArgumentException("El paciente ya está dado de baja");
        }

        paciente.darDeBaja();
        return paciente;
    }

    @Override
    public Paciente consultarPaciente(String dni) {
        validarObligatorio(dni, "DNI");
        return repositorio.buscarPorDni(dni);
    }

    private Paciente buscarPacienteExistente(String dni) {
        Paciente paciente = repositorio.buscarPorDni(dni);
        if (paciente == null) {
            throw new IllegalArgumentException("No existe un paciente con ese DNI");
        }
        return paciente;
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }

    private void validarFechaNacimiento(LocalDate fechaNacimiento) {
        if (fechaNacimiento == null) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser nula");
        }
    }
}
