package es.uclm.esi.iso2.contratos;

import java.time.Instant;

public record ImagenMedicaDto(String idImagen, String idPrueba, String sopInstanceUid,
        long tamanoBytes, OrigenImagenDto origen, Instant fechaIncorporacion) {
    @Override public String toString() { return "ImagenMedicaDto"; }
}
