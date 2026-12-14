package es.uclm.esi.iso2.contratos;

public record InformeOperativoDto(ResumenOcupacionAgendaDto ocupacion,
        ResumenTiemposEsperaDto tiemposEspera, ResumenCancelacionesDto cancelaciones) {
}
