package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;

public final class ModeloTablaCancelaciones extends AbstractTableModel {
    private static final String[] COLUMNAS = {"Tipo de prueba", "Citas canceladas"};
    private static final Class<?>[] TIPOS = {String.class, Long.class};

    private List<DetalleCancelacionTipoPruebaDto> filas = List.of();

    public void reemplazar(List<DetalleCancelacionTipoPruebaDto> filas) {
        this.filas = List.copyOf(filas);
        fireTableDataChanged();
    }

    @Override public int getRowCount() { return filas.size(); }
    @Override public int getColumnCount() { return COLUMNAS.length; }
    @Override public String getColumnName(int columna) { return COLUMNAS[columna]; }
    @Override public Class<?> getColumnClass(int columna) { return TIPOS[columna]; }

    @Override
    public Object getValueAt(int fila, int columna) {
        var detalle = filas.get(fila);
        return switch (columna) {
            case 0 -> detalle.tipoPrueba();
            case 1 -> detalle.canceladas();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
