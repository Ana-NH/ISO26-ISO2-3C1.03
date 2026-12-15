package es.uclm.esi.iso2.cliente.modelo;

import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;

public final class ModeloTablaOcupacionAgendas extends ModeloTablaInforme<DetalleOcupacionMedicoDto> {
    private static final String[] COLUMNAS = {"Médico", "Huecos disponibles", "Huecos ocupados", "Huecos bloqueados"};
    private static final Class<?>[] TIPOS = {String.class, Long.class, Long.class, Long.class};

    public ModeloTablaOcupacionAgendas() {
        super(COLUMNAS, TIPOS);
    }

    @Override
    Object valor(DetalleOcupacionMedicoDto detalle, int columna) {
        return switch (columna) {
            case 0 -> detalle.idMedico();
            case 1 -> detalle.disponibles();
            case 2 -> detalle.ocupados();
            case 3 -> detalle.bloqueados();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
