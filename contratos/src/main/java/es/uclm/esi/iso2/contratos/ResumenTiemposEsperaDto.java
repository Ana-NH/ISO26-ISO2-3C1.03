package es.uclm.esi.iso2.contratos;

import java.util.List;

/** Disponibilidad de fechas para medir esperas. La definición de la espera está pendiente. */
public record ResumenTiemposEsperaDto(List<DetalleEsperaPrioridadDto> porPrioridad) {
    public ResumenTiemposEsperaDto {
        porPrioridad = List.copyOf(porPrioridad);
    }
}
