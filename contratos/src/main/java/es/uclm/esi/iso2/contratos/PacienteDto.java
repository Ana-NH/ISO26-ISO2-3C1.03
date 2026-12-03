package es.uclm.esi.iso2.contratos;

/** Ficha de un paciente en el momento de la respuesta del servidor. */
public record PacienteDto(String dni, DatosPacienteDto datos, boolean activo) {
}
