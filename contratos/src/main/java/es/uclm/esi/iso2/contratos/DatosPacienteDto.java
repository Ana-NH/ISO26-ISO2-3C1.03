package es.uclm.esi.iso2.contratos;

import java.time.LocalDate;

/** Datos editables de un paciente. */
public record DatosPacienteDto(
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String email) {
}
