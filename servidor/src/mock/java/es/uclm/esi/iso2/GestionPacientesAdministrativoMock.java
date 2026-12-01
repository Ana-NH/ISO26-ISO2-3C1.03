package es.uclm.esi.iso2;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativo;

public class GestionPacientesAdministrativoMock implements GestionPacientesAdministrativo {

    private final Map<String, Paciente> pacientes;

    public GestionPacientesAdministrativoMock() {
        pacientes = new LinkedHashMap<>();
        registrarPacienteInicial(new Paciente(
                "12345678A", "Ana", "García López",
                LocalDate.of(1985, 4, 12), "600123456", "ana.garcia@example.com"));
        registrarPacienteInicial(new Paciente(
                "87654321B", "Carlos", "Martínez Ruiz",
                LocalDate.of(1978, 9, 23), "611234567", "carlos.martinez@example.com"));
        registrarPacienteInicial(new Paciente(
                "34567890C", "Lucía", "Fernández Sánchez",
                LocalDate.of(1992, 1, 8), "622345678", "lucia.fernandez@example.com"));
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

        if (pacientes.containsKey(dni)) {
            throw new IllegalArgumentException("Ya existe un paciente con ese DNI");
        }

        Paciente paciente = new Paciente(dni, nombre, apellidos, fechaNacimiento, telefono, email);
        pacientes.put(dni, paciente);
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
        return pacientes.get(dni);
    }

    private void registrarPacienteInicial(Paciente paciente) {
        pacientes.put(paciente.getDni(), paciente);
    }

    private Paciente buscarPacienteExistente(String dni) {
        Paciente paciente = pacientes.get(dni);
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
