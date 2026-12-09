package es.uclm.esi.iso2.contratos;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/** Página de ordinales consecutivos y posición desde la que continuar, si quedan ocurrencias. */
public record PaginaOcurrenciasSeguimientoDto(
        List<OcurrenciaSeguimientoDto> ocurrencias,
        OptionalInt siguienteOcurrencia) {

    public PaginaOcurrenciasSeguimientoDto {
        ocurrencias = List.copyOf(ocurrencias);
        Objects.requireNonNull(siguienteOcurrencia, "El indicador de continuación es obligatorio.");
        if (ocurrencias.isEmpty()) {
            throw new IllegalArgumentException("La página debe contener al menos una ocurrencia.");
        }

        long ordinalEsperado = ocurrencias.getFirst().numeroOcurrencia();
        for (OcurrenciaSeguimientoDto ocurrencia : ocurrencias) {
            if (ocurrencia.numeroOcurrencia() != ordinalEsperado) {
                throw new IllegalArgumentException("Los ordinales de la página deben ser consecutivos.");
            }
            ordinalEsperado++;
        }
        if (siguienteOcurrencia.isPresent() && siguienteOcurrencia.getAsInt() != ordinalEsperado) {
            throw new IllegalArgumentException("El siguiente ordinal debe continuar la página.");
        }
    }
}
