package es.uclm.esi.iso2.cliente.modelo;

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;

public final class ModeloTablaCancelaciones extends ModeloTablaInforme<DetalleCancelacionTipoPruebaDto> {
    private static final String[] COLUMNAS = {"Tipo de prueba", "Citas canceladas"};
    private static final Class<?>[] TIPOS = {String.class, Long.class};

    public ModeloTablaCancelaciones() {
        super(COLUMNAS, TIPOS);
    }

    @Override
    Object valor(DetalleCancelacionTipoPruebaDto detalle, int columna) {
        return switch (columna) {
            case 0 -> detalle.tipoPrueba();
            case 1 -> detalle.canceladas();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
