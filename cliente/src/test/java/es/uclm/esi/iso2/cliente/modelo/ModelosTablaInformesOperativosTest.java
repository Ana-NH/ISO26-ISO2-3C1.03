package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelEvent;
import javax.swing.table.AbstractTableModel;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.DetalleCancelacionTipoPruebaDto;
import es.uclm.esi.iso2.contratos.DetalleEsperaPrioridadDto;
import es.uclm.esi.iso2.contratos.DetalleOcupacionMedicoDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;

class ModelosTablaInformesOperativosTest {
    @Test
    void ocupacionProyectaMedicoYRecuentos() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var modelo = new ModeloTablaOcupacionAgendas();
            comprobar(modelo, modelo::reemplazar,
                    List.of("Médico", "Huecos disponibles", "Huecos ocupados", "Huecos bloqueados"),
                    List.of(String.class, Long.class, Long.class, Long.class),
                    new DetalleOcupacionMedicoDto("MED-B", 50, 0, 7), List.of("MED-B", 50L, 0L, 7L),
                    new DetalleOcupacionMedicoDto("MED-A", 0, 3, 0), List.of("MED-A", 0L, 3L, 0L));
        });
    }

    @Test
    void esperaProyectaPrioridadYDisponibilidadDeFechas() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var modelo = new ModeloTablaDisponibilidadEspera();
            comprobar(modelo, modelo::reemplazar,
                    List.of("Prioridad", "Solicitudes", "Con fecha de solicitud", "Con fecha programada",
                            "Con fecha de realización"),
                    List.of(PrioridadDto.class, Long.class, Long.class, Long.class, Long.class),
                    new DetalleEsperaPrioridadDto(PrioridadDto.ORDINARIO, 14, 12, 4, 0),
                    List.of(PrioridadDto.ORDINARIO, 14L, 12L, 4L, 0L),
                    new DetalleEsperaPrioridadDto(PrioridadDto.URGENTE, 1, 0, 0, 0),
                    List.of(PrioridadDto.URGENTE, 1L, 0L, 0L, 0L));
        });
    }

    @Test
    void esperaRepresentaPrioridadPreferente() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Preparar
            var modelo = new ModeloTablaDisponibilidadEspera();
            var tabla = new JTable(modelo);
            var fila = new DetalleEsperaPrioridadDto(PrioridadDto.PREFERENTE, 9, 7, 3, 1);

            // Ejecutar
            modelo.reemplazar(List.of(fila));
            var etiqueta = (JLabel) tabla.prepareRenderer(tabla.getCellRenderer(0, 0), 0, 0);

            // Comprobar
            assertEquals(1, tabla.getRowCount());
            assertEquals(PrioridadDto.PREFERENTE, tabla.getValueAt(0, 0));
            assertEquals(9L, tabla.getValueAt(0, 1));
            assertEquals(7L, tabla.getValueAt(0, 2));
            assertEquals(3L, tabla.getValueAt(0, 3));
            assertEquals(1L, tabla.getValueAt(0, 4));
            assertEquals("PREFERENTE", etiqueta.getText());
        });
    }

    @Test
    void cancelacionesProyectaTipoYRecuento() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var modelo = new ModeloTablaCancelaciones();
            comprobar(modelo, modelo::reemplazar, List.of("Tipo de prueba", "Citas canceladas"),
                    List.of(String.class, Long.class), new DetalleCancelacionTipoPruebaDto("TAC", 0),
                    List.of("TAC", 0L), new DetalleCancelacionTipoPruebaDto("ECO", 4), List.of("ECO", 4L));
        });
    }

    private static <T> void comprobar(AbstractTableModel modelo, Consumer<List<T>> reemplazar,
            List<String> encabezados, List<Class<?>> tipos, T primera, List<?> valoresPrimera,
            T segunda, List<?> valoresSegunda) {
        // Preparar
        var tabla = new JTable(modelo);
        var filas = new ArrayList<>(List.of(primera, segunda));
        var cambios = new ArrayList<Integer>();
        modelo.addTableModelListener(evento -> {
            assertEquals(TableModelEvent.UPDATE, evento.getType());
            cambios.add(modelo.getRowCount());
        });
        assertEquals(0, modelo.getRowCount());

        // Ejecutar
        reemplazar.accept(filas);
        filas.clear();

        // Comprobar
        assertEquals(encabezados.size(), modelo.getColumnCount());
        var columnas = IntStream.range(0, modelo.getColumnCount()).boxed().toList();
        assertEquals(encabezados, columnas.stream().map(tabla::getColumnName).toList());
        assertEquals(tipos, columnas.stream().map(modelo::getColumnClass).toList());
        assertEquals(2, tabla.getRowCount());
        for (int columna : columnas) {
            assertFalse(tabla.isCellEditable(0, columna));
            assertFalse(tabla.editCellAt(0, columna));
            modelo.setValueAt("Valor ajeno", 0, columna);
            assertEquals(valoresPrimera.get(columna), tabla.getValueAt(0, columna));
            assertEquals(valoresSegunda.get(columna), tabla.getValueAt(1, columna));
        }

        reemplazar.accept(List.of());
        assertEquals(0, tabla.getRowCount());
        assertEquals(List.of(2, 0), cambios);
    }
}
