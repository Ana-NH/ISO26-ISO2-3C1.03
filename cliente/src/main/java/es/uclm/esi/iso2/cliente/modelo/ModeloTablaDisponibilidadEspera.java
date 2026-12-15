package es.uclm.esi.iso2.cliente.modelo;

import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;

public final class ModeloTablaDisponibilidadEspera extends ModeloTablaInforme<DetalleEsperaPrioridadDto> {
    private static final String[] COLUMNAS = {
        "Prioridad", "Solicitudes", "Con fecha de solicitud", "Con fecha programada", "Con fecha de realización"
    };
    private static final Class<?>[] TIPOS = {PrioridadDto.class, Long.class, Long.class, Long.class, Long.class};

    public ModeloTablaDisponibilidadEspera() {
        super(COLUMNAS, TIPOS);
    }

    @Override
    Object valor(DetalleEsperaPrioridadDto detalle, int columna) {
        return switch (columna) {
            case 0 -> detalle.prioridad();
            case 1 -> detalle.solicitudes();
            case 2 -> detalle.conFechaSolicitud();
            case 3 -> detalle.conFechaProgramada();
            case 4 -> detalle.conFechaRealizacion();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
