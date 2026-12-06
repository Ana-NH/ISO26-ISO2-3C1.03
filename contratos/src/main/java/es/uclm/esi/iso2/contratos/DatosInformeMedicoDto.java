package es.uclm.esi.iso2.contratos;

public record DatosInformeMedicoDto(String hallazgos, String conclusiones) {
    @Override public String toString() { return "DatosInformeMedicoDto"; }
}
