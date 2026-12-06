package es.uclm.esi.iso2.contratos;

import java.time.Instant;

public record InformeMedicoDto(String idInforme, String idPrueba, String idAutor,
        Instant fechaCreacion, String hallazgos, String conclusiones) {
    @Override public String toString() { return "InformeMedicoDto"; }
}
