package es.uclm.esi.iso2.cliente.modelo;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.*;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelEvent;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import es.uclm.esi.iso2.contratos.*;

class ModeloTablaAuditoriaTest implements CasoIdentificado {
    @Test @DisplayName("MO-01")
    void esquemaInicial() throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            assertEquals(0, m.getRowCount());
            var nombres = List.of("Secuencia","Fecha y hora (UTC)","Operación","Origen","ID del actor",
                    "Rol del actor","Tipo de objeto","ID del objeto","ID relacionado","Resultado",
                    "Certeza del efecto","Motivo");
            var tipos = List.of(Long.class, Instant.class, OperacionAuditoria.class, OrigenAuditoria.class,
                    String.class, Rol.class, TipoObjetoAuditoria.class, String.class, String.class,
                    ResultadoAuditoria.class, CertezaEfectoAuditoria.class, MotivoAuditoria.class);
            assertEquals(12, m.getColumnCount());
            for (int i = 0; i < 12; i++) {
                assertEquals(nombres.get(i), m.getColumnName(i));
                assertSame(tipos.get(i), m.getColumnClass(i));
            }
        });
    }

    @Test @DisplayName("MO-02")
    void correspondenciaDeColumnas() throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            m.reemplazar(List.of(A));
            var valores = List.of(40L, Instant.parse("2026-03-20T09:00:00.123456789Z"), OperacionAuditoria.CU09_CREAR_INFORME,
                    OrigenAuditoria.USUARIO, "ACT-CU19-7", Rol.MEDICO, TipoObjetoAuditoria.INFORME, "INF-CU19-8",
                    "REL-CU19-9", ResultadoAuditoria.SIN_CAMBIO, CertezaEfectoAuditoria.SIN_EFECTO, MotivoAuditoria.CAUSA_NO_DETERMINADA);
            for (int i = 0; i < valores.size(); i++) assertEquals(valores.get(i), m.getValueAt(0, i), "Columna " + i);
        });
    }

    @Test @DisplayName("MO-03")
    void conservaOrdenYCopia() throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            var entrada = new ArrayList<>(List.of(A, B));
            m.reemplazar(entrada);
            Collections.reverse(entrada);
            entrada.clear();
            assertEquals(2, m.getRowCount());
            assertEquals(40L, m.getValueAt(0, 0));
            assertEquals(3L, m.getValueAt(1, 0));
        });
    }

    @Test @DisplayName("MO-04")
    void notificaReemplazoYLimpieza() throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            var secuencias = new ArrayList<Long>();
            m.addTableModelListener(evento -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                assertEquals(TableModelEvent.UPDATE, evento.getType());
                assertEquals(TableModelEvent.ALL_COLUMNS, evento.getColumn());
                secuencias.add(m.getRowCount() == 0 ? 0L : (Long) m.getValueAt(0, 0));
            });
            m.reemplazar(List.of(A)); m.reemplazar(List.of(B)); m.limpiar();
            assertEquals(List.of(40L, 3L, 0L), secuencias);
            assertEquals(0, m.getRowCount());
        });
    }

    @Test @DisplayName("MO-05")
    void conservaNulosYSoloLectura() throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            m.reemplazar(List.of(B));
            assertNull(m.getValueAt(0, 4));
            assertNull(m.getValueAt(0, 5));
            assertNull(m.getValueAt(0, 7));
            assertEquals("PLAN-CU19-2", m.getValueAt(0, 8));
            for (int i = 0; i < 12; i++) assertFalse(m.isCellEditable(0, i));
            m.setValueAt("intruso", 0, 7);
            assertNull(m.getValueAt(0, 7));
        });
    }

    @ParameterizedTest(name = "MO-06 ({0},{1})") @CsvSource({"-1,0","1,0","0,-1","0,12"})
    void limitesDeCelda(int fila, int columna) throws Exception {
        edt(() -> {
            var m = new ModeloTablaAuditoria();
            m.reemplazar(List.of(A));
            assertThrows(IndexOutOfBoundsException.class, () -> m.getValueAt(fila, columna));
            assertEquals(40L, m.getValueAt(0, 0));
            assertEquals(MotivoAuditoria.CAUSA_NO_DETERMINADA, m.getValueAt(0, 11));
        });
    }
}
