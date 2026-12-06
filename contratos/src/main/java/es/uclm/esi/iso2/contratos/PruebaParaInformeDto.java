package es.uclm.esi.iso2.contratos;

import java.time.LocalDateTime;

public record PruebaParaInformeDto(String idPrueba, LocalDateTime fechaRealizacion,
        ModalidadPruebaDto modalidad, boolean informeDisponible, boolean puedeCrear, boolean puedeConsultar) { }
