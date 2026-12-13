package es.uclm.esi.iso2.contratos;

import java.util.List;

/** Citas conservadas en estado CANCELADA. El modelo no registra cuándo se cancelaron. */
public record ResumenCancelacionesDto(List<DetalleCancelacionTipoPruebaDto> porTipoPrueba) {
    public ResumenCancelacionesDto {
        porTipoPrueba = List.copyOf(porTipoPrueba);
    }
}
