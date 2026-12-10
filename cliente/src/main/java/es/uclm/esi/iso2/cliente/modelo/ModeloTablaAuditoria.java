package es.uclm.esi.iso2.cliente.modelo;

import java.time.Instant;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;

public final class ModeloTablaAuditoria extends AbstractTableModel {
    private static final String[] COLUMNAS = {
        "Secuencia", "Fecha y hora (UTC)", "Operación", "Origen", "ID del actor", "Rol del actor",
        "Tipo de objeto", "ID del objeto", "ID relacionado", "Resultado", "Certeza del efecto", "Motivo"
    };
    private static final Class<?>[] TIPOS = {
        Long.class, Instant.class, OperacionAuditoria.class, OrigenAuditoria.class, String.class, Rol.class,
        TipoObjetoAuditoria.class, String.class, String.class, ResultadoAuditoria.class,
        CertezaEfectoAuditoria.class, MotivoAuditoria.class
    };

    private List<EventoAuditoriaDto> eventos = List.of();

    public ModeloTablaAuditoria() { }

    public void reemplazar(List<EventoAuditoriaDto> eventos) {
        this.eventos = List.copyOf(eventos);
        fireTableDataChanged();
    }

    public void limpiar() {
        reemplazar(List.of());
    }

    @Override public int getRowCount() { return eventos.size(); }
    @Override public int getColumnCount() { return COLUMNAS.length; }
    @Override public String getColumnName(int columna) { return COLUMNAS[columna]; }
    @Override public Class<?> getColumnClass(int columna) { return TIPOS[columna]; }
    @Override public boolean isCellEditable(int fila, int columna) { return false; }

    @Override
    public Object getValueAt(int fila, int columna) {
        var evento = eventos.get(fila);
        return switch (columna) {
            case 0 -> evento.secuencia();
            case 1 -> evento.instante();
            case 2 -> evento.operacion();
            case 3 -> evento.origen();
            case 4 -> evento.idActor();
            case 5 -> evento.rolActor();
            case 6 -> evento.tipoObjeto();
            case 7 -> evento.idObjeto();
            case 8 -> evento.idRelacionado();
            case 9 -> evento.resultado();
            case 10 -> evento.certeza();
            case 11 -> evento.motivo();
            default -> throw new IndexOutOfBoundsException(columna);
        };
    }
}
