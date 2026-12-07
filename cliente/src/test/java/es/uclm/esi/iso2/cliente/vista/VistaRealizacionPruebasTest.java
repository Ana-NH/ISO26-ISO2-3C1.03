package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.*;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.enEdt;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import javax.swing.*;
import javax.swing.plaf.basic.BasicHTML;

import es.uclm.esi.iso2.cliente.modelo.EstadoRealizacionPruebas;
import es.uclm.esi.iso2.contratos.CitaRealizacionDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VistaRealizacionPruebasTest {
    @Test
    @DisplayName("CP-S-01 · columnas, extremos y selección única")
    void presentaTablaSeleccionable() {
        enEdt(() -> {
            var vista = presentar(List.of(C1, C2));
            var tabla = tabla(vista);
            assertEquals(List.of("ID de cita", "DNI del paciente", "Código de prueba", "Fecha", "Hora", "Estado"),
                    java.util.stream.IntStream.range(0, tabla.getColumnCount()).mapToObj(tabla::getColumnName).toList());
            tabla.setRowSelectionInterval(0, 0);
            assertEquals(0, vista.filaSeleccionada());
            tabla.addRowSelectionInterval(1, 1);
            assertArrayEquals(new int[] {1}, tabla.getSelectedRows());
            assertEquals(C2.idCita(), tabla.getValueAt(1, 0));
            for (int col = 0; col < tabla.getColumnCount(); col++) {
                assertFalse(tabla.isCellEditable(1, col));
            }
        });
    }

    @Test
    @DisplayName("CP-S-05 · traduce el índice reordenado")
    void traduceIndiceVisible() {
        enEdt(() -> {
            var vista = presentar(List.of(C2, C1));
            var tabla = tabla(vista);
            tabla.setAutoCreateRowSorter(true);
            tabla.getRowSorter().toggleSortOrder(0);
            tabla.setRowSelectionInterval(0, 0);
            assertEquals(C1.idCita(), tabla.getValueAt(0, 0));
            assertEquals(1, vista.filaSeleccionada());
        });
    }

    @Test
    @DisplayName("CP-S-06 · tabla de texto plano")
    void presentaTextoPlano() {
        enEdt(() -> {
            String literal = "<html><b>Texto inerte</b></html>";
            var vista = presentar(List.of(new CitaRealizacionDto(literal, C1.idHueco(), literal,
                    literal, C1.fechaProgramada(), C1.estado())));
            var tabla = tabla(vista);
            for (int columna = 0; columna < 3; columna++) {
                var celda = assertInstanceOf(JLabel.class, tabla.prepareRenderer(tabla.getCellRenderer(0, columna),
                        0, columna));
                assertEquals(literal, celda.getText());
                assertNull(celda.getClientProperty(BasicHTML.propertyKey));
            }
        });
    }

    private static VistaRealizacionPruebas presentar(List<CitaRealizacionDto> filas) {
        var vista = new VistaRealizacionPruebas();
        var estado = new EstadoRealizacionPruebas();
        estado.iniciar(DIA);
        estado.instalarCitas(DIA, filas);
        vista.renderizar(estado);
        return vista;
    }
}
