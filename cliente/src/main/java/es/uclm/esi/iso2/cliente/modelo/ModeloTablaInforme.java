package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;

import javax.swing.table.AbstractTableModel;

/** Instantánea de solo lectura de una tabla del informe operativo. */
abstract class ModeloTablaInforme<T> extends AbstractTableModel {
    private final String[] columnas;
    private final Class<?>[] tipos;
    private List<T> filas = List.of();

    ModeloTablaInforme(String[] columnas, Class<?>[] tipos) {
        this.columnas = columnas.clone();
        this.tipos = tipos.clone();
    }

    public final void reemplazar(List<T> filas) {
        this.filas = List.copyOf(filas);
        fireTableDataChanged();
    }

    @Override public final int getRowCount() { return filas.size(); }
    @Override public final int getColumnCount() { return columnas.length; }
    @Override public final String getColumnName(int columna) { return columnas[columna]; }
    @Override public final Class<?> getColumnClass(int columna) { return tipos[columna]; }

    @Override
    public final Object getValueAt(int fila, int columna) {
        return valor(filas.get(fila), columna);
    }

    abstract Object valor(T detalle, int columna);
}
