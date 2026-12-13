package es.uclm.esi.iso2.cliente.modelo;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;

public final class ModeloTablaDisponibilidadEspera extends AbstractTableModel {
    private static final String[] COLUMNAS = {
        "Prioridad", "Solicitudes", "Con fecha de solicitud", "Con fecha programada", "Con fecha de realización"
    };
    private static final Class<?>[] TIPOS = {PrioridadDto.class, Long.class, Long.class, Long.class, Long.class};

    private List<DetalleEsperaPrioridadDto> filas = List.of();

    public void reemplazar(List<DetalleEsperaPrioridadDto> filas) {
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
            case 0 -> detalle.prioridad();
            case 1 -> detalle.solicitudes();
            case 2 -> detalle.conFechaSolicitud();
            case 3 -> detalle.conFechaProgramada();
            case 4 -> detalle.conFechaRealizacion();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
