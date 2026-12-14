package es.uclm.esi.iso2.contratos;

public record DetalleOcupacionMedicoDto(String idMedico, long disponibles, long ocupados, long bloqueados) {
}
