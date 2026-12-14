package es.uclm.esi.iso2.controlador;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroInformeOperativoDto;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.InformeOperativoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.ResumenCancelacionesDto;
import es.uclm.esi.iso2.contratos.ResumenOcupacionAgendaDto;
import es.uclm.esi.iso2.contratos.ResumenTiemposEsperaDto;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Informe;

public final class GestionInformesOperativosAdaptador implements GestionInformesOperativos {
    private final Supplier<Informe> consultaProtegida;

    public GestionInformesOperativosAdaptador(Supplier<Informe> consultaProtegida) {
        this.consultaProtegida = Objects.requireNonNull(consultaProtegida);
    }

    @Override
    public InformeOperativoDto generarInforme(FiltroInformeOperativoDto filtro) {
        Objects.requireNonNull(filtro, "El filtro del informe es obligatorio.");
        var informe = consultaProtegida.get();
        return new InformeOperativoDto(
                new ResumenOcupacionAgendaDto(informe.ocupacion().stream()
                        .map(detalle -> new DetalleOcupacionMedicoDto(detalle.idMedico(), detalle.disponibles(),
                                detalle.ocupados(), detalle.bloqueados())).toList()),
                new ResumenTiemposEsperaDto(informe.esperas().stream()
                        .map(detalle -> new DetalleEsperaPrioridadDto(PrioridadDto.valueOf(detalle.prioridad().name()),
                                detalle.solicitudes(), detalle.conFechaSolicitud(), detalle.conFechaProgramada(),
                                detalle.conFechaRealizacion())).toList()),
                new ResumenCancelacionesDto(informe.cancelaciones().stream()
                        .map(detalle -> new DetalleCancelacionTipoPruebaDto(detalle.tipoPrueba(), detalle.canceladas()))
                        .toList()));
    }
}
