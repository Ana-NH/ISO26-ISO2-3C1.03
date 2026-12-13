package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;

public final class ModeloTablaOcupacionAgendas extends AbstractTableModel {
    private static final String[] COLUMNAS = {"Médico", "Huecos disponibles", "Huecos ocupados", "Huecos bloqueados"};
    private static final Class<?>[] TIPOS = {String.class, Long.class, Long.class, Long.class};

    private List<DetalleOcupacionMedicoDto> filas = List.of();

    public void reemplazar(List<DetalleOcupacionMedicoDto> filas) {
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
            case 0 -> detalle.idMedico();
            case 1 -> detalle.disponibles();
            case 2 -> detalle.ocupados();
            case 3 -> detalle.bloqueados();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
