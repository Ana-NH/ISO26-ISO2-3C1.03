package es.uclm.esi.iso2.contratos;

import java.util.Optional;

/** Operaciones de gestión de pacientes disponibles para el cliente. */
public interface GestionPacientes {

    /**
     * Consulta un paciente por DNI, incluido si está dado de baja.
     * Devuelve un Optional vacío cuando el DNI no está registrado.
     *
     * @throws IllegalArgumentException si el DNI es nulo o está en blanco
     */
    Optional<PacienteDto> consultarPaciente(String dni);

    /**
     * Registra un paciente activo con los datos indicados.
     *
     * @throws IllegalArgumentException si el DNI ya existe o algún campo es inválido
     * @throws NullPointerException si el objeto datos es nulo
     */
    PacienteDto darAltaPaciente(String dni, DatosPacienteDto datos);

    /**
     * Actualiza los datos editables de un paciente activo, conservando su DNI.
     *
     * @throws IllegalArgumentException si algún campo es inválido o el paciente no existe o está inactivo
     * @throws NullPointerException si el objeto datos es nulo
     */
    PacienteDto modificarPaciente(String dni, DatosPacienteDto datos);

    /**
     * Da de baja a un paciente activo y devuelve su ficha con el estado actualizado.
     *
     * @throws IllegalArgumentException si el DNI es nulo o está en blanco, o el paciente no existe o está inactivo
     */
    PacienteDto darBajaPaciente(String dni);
}
