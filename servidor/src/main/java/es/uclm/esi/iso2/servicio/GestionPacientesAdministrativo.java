package es.uclm.esi.iso2.servicio;

import java.time.LocalDate;

import es.uclm.esi.iso2.modelo.Paciente;

public interface GestionPacientesAdministrativo {

    /**
     * Da de alta un nuevo paciente en el sistema con estado activo.
     *
     * @param dni DNI único del paciente (no nulo ni en blanco).
     * @param nombre Nombre del paciente (no nulo ni en blanco).
     * @param apellidos Apellidos del paciente (no nulos ni en blanco).
     * @param fechaNacimiento Fecha de nacimiento del paciente (no nula).
     * @param telefono Teléfono de contacto (no nulo ni en blanco).
     * @param email Correo electrónico de contacto (no nulo ni en blanco).
     * @return El Paciente registrado.
     * @throws IllegalArgumentException si algún parámetro es nulo o está en blanco, o si ya existe un paciente con ese DNI.
     */
    Paciente darAltaPaciente(String dni, String nombre, String apellidos, LocalDate fechaNacimiento,
                             String telefono, String email);

    /**
     * Modifica los datos personales y de contacto de un paciente existente y activo.
     *
     * @param dni DNI del paciente a modificar (no nulo ni en blanco).
     * @param nombre Nuevo nombre del paciente (no nulo ni en blanco).
     * @param apellidos Nuevos apellidos del paciente (no nulos ni en blanco).
     * @param fechaNacimiento Nueva fecha de nacimiento (no nula).
     * @param telefono Nuevo teléfono de contacto (no nulo ni en blanco).
     * @param email Nuevo correo electrónico (no nulo ni en blanco).
     * @return El Paciente con sus datos actualizados.
     * @throws IllegalArgumentException si algún parámetro es nulo/blanco, si el paciente no existe o si está dado de baja.
     */
    Paciente modificarPaciente(String dni, String nombre, String apellidos, LocalDate fechaNacimiento,
                               String telefono, String email);

    /**
     * Da de baja lógica a un paciente existente en el sistema (marca activo = false).
     *
     * @param dni DNI del paciente a dar de baja (no nulo ni en blanco).
     * @return El Paciente actualizado con estado inactivo.
     * @throws IllegalArgumentException si el DNI es nulo o está en blanco, si el paciente no existe o si ya estaba dado de baja.
     */
    Paciente darBajaPaciente(String dni);

    /**
     * Consulta los datos de un paciente registrado a partir de su DNI.
     *
     * @param dni DNI del paciente a consultar (no nulo ni en blanco).
     * @return El Paciente correspondiente, o null si no existe ningún paciente con ese DNI.
     * @throws IllegalArgumentException si el DNI es nulo o está en blanco.
     */
    Paciente consultarPaciente(String dni);
}