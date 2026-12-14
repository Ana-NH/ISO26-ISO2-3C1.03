package es.uclm.esi.iso2.contratos;

import java.util.List;

/** Huecos por su estado registrado en el momento de la consulta. */
public record ResumenOcupacionAgendaDto(List<DetalleOcupacionMedicoDto> porMedico) {
    public ResumenOcupacionAgendaDto {
        porMedico = List.copyOf(porMedico);
    }
}
