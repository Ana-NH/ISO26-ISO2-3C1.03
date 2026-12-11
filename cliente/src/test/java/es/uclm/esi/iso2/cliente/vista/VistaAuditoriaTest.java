package es.uclm.esi.iso2.cliente.vista;

import static es.uclm.esi.iso2.cliente.pruebas.ApoyoCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;
import javax.swing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import es.uclm.esi.iso2.contratos.*;

class VistaAuditoriaTest implements CasoIdentificado {
    private static JTable tabla(VistaAuditoria v) { return componentes(v, JTable.class).getFirst(); }
    private static JButton actualizar(VistaAuditoria v) { return boton(v, "Actualizar"); }

    private static JLabel render(JTable tabla, int columna, Object valor) {
        return (JLabel)tabla.getCellRenderer(0, columna)
                .getTableCellRendererComponent(tabla, valor, false, false, 0, columna);
    }

    @Test @DisplayName("VI-01")
    void estructuraInicial() throws Exception {
        edt(() -> {
            var v = new VistaAuditoria();
            var t = tabla(v);
            var s = componentes(v, JScrollPane.class).getFirst();
            assertTrue(componentes(v, JLabel.class).stream().anyMatch(l -> "Auditar actividades y accesos".equals(l.getText())));
            assertSame(t, s.getViewport().getView());
            assertEquals(12, t.getColumnCount());
            assertEquals(0, t.getRowCount());
            assertEquals("Secuencia", t.getColumnName(0));
            assertEquals("Motivo", t.getColumnName(11));
            assertFalse(t.getTableHeader().getReorderingAllowed());
            assertFalse(t.isCellEditable(0, 0));
            assertEquals(JTable.AUTO_RESIZE_OFF, t.getAutoResizeMode());
            assertEquals(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED, s.getHorizontalScrollBarPolicy());
            assertEquals(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, s.getVerticalScrollBarPolicy());
            v.mostrarEventos(Collections.nCopies(40,A));
            s.setSize(230,110);
            s.doLayout();
            assertTrue(s.getHorizontalScrollBar().isVisible());
            assertTrue(s.getVerticalScrollBar().isVisible());
            assertFalse(t.isCellEditable(0,11));
        });
        edt(() -> assertFalse(actualizar(new VistaAuditoria()).isEnabled()));
    }

    @Test @DisplayName("VI-02")
    void actualizarMedianteCallback() throws Exception {
        edt(() -> {
            var v = new VistaAuditoria();
            var contador = new java.util.concurrent.atomic.AtomicInteger();
            v.alActualizar(() -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                contador.incrementAndGet();
            });
            v.mostrarEventos(List.of());
            actualizar(v).doClick(0);
            v.mostrarCarga();
            actualizar(v).doClick(0);
            assertEquals(1, contador.get());
        });
    }

    @ParameterizedTest(name="VI-03 {0}")
    @CsvSource({"carga,false,0,Cargando el registro de auditoría…",
        "vacio,true,0,No hay eventos de auditoría disponibles.",
        "filas,true,1,' '","error-reintento,true,0,Aviso seguro",
        "error-bloqueado,false,0,Aviso seguro","limpieza,false,0,' '"})
    void estadosDePresentacion(String caso, boolean habilitado, int filas, String mensaje) throws Exception {
        edt(() -> {
            var v = new VistaAuditoria();
            v.mostrarEventos(List.of(A));
            switch (caso) {
                case "carga" -> v.mostrarCarga();
                case "vacio" -> v.mostrarEventos(List.of());
                case "filas" -> v.mostrarEventos(List.of(B));
                case "error-reintento", "error-bloqueado" -> v.mostrarError("Aviso seguro", habilitado);
                case "limpieza" -> v.limpiar();
                default -> throw new AssertionError(caso);
            }
            assertEquals(filas, tabla(v).getRowCount());
            if (filas > 0) assertEquals(3L, tabla(v).getValueAt(0, 0));
            assertEquals(habilitado, actualizar(v).isEnabled());
            var estado = (JLabel)((java.awt.BorderLayout)v.getLayout()).getLayoutComponent(java.awt.BorderLayout.SOUTH);
            assertEquals(mensaje, estado.getText());
        });
    }

    @ParameterizedTest(name="VI-04 {0}")
    @ValueSource(strings={"2026-03-20T09:00:00Z","2026-03-20T09:00:00.123Z",
        "2026-03-20T09:00:00.123456Z","2026-03-20T09:00:00.123456789Z"})
    void instantesYTextoCompleto(String instante) throws Exception {
        edt(() -> {
            var vista = new VistaAuditoria();
            String id = "ID".repeat(64);
            vista.mostrarEventos(List.of(new EventoAuditoriaDto(A.secuencia(), Instant.parse(instante),
                    A.operacion(), A.origen(), A.idActor(), A.rolActor(), A.tipoObjeto(), id,
                    A.idRelacionado(), A.resultado(), A.certeza(), A.motivo())));
            var t = tabla(vista);
            assertEquals(instante, render(t, 1, t.getValueAt(0, 1)).getText());
            var celda = render(t, 7, t.getValueAt(0, 7));
            assertEquals(id, celda.getText());
            assertEquals(id, celda.getToolTipText());
            var scroll = componentes(vista, JScrollPane.class).getFirst();
            scroll.setSize(300, 110);
            scroll.doLayout();
            scroll.getViewport().doLayout();
            var ultima = t.getCellRect(0, 11, true);
            assertFalse(scroll.getViewport().getViewRect().contains(ultima));
            t.scrollRectToVisible(ultima);
            assertTrue(scroll.getViewport().getViewRect().contains(ultima));
        });
    }

    @ParameterizedTest(name="VI-05 {0}")
    @CsvSource({"PRE-01,USUARIO,false,false,false","PRE-02,USUARIO,true,true,true",
        "PRE-03,SISTEMA,false,false,true","PRE-04,SISTEMA,true,true,false",
        "PRE-05,DESCONOCIDO,false,true,false","PRE-06,DESCONOCIDO,true,false,true"})
    void opcionalesPorOrigen(String fila, OrigenAuditoria origen, boolean objeto, boolean relacionado, boolean motivo)
            throws Exception {
        edt(() -> {
            boolean usuario = origen == OrigenAuditoria.USUARIO;
            var dato = new EventoAuditoriaDto(7,A.instante(),A.operacion(),origen,usuario ? "ACT" : null,
                    usuario ? Rol.MEDICO : null,A.tipoObjeto(),objeto ? "OBJ" : null,relacionado ? "REL" : null,
                    A.resultado(),A.certeza(),motivo ? MotivoAuditoria.CONFLICTO : null);
            var v = new VistaAuditoria();
            v.mostrarEventos(List.of(dato));
            var t = tabla(v);
            int[] cols = {4,5,7,8,11};
            String[] textos = {usuario ? "ACT" : "—",usuario ? "Médico" : "—",objeto ? "OBJ" : "—",
                relacionado ? "REL" : "—",motivo ? "Conflicto" : "—"};
            String[] ayudas = {usuario ? "ACT":null,usuario ? "MEDICO":null,objeto ? "OBJ":null,
                relacionado ? "REL":null,motivo ? "CONFLICTO":null};
            for (int i=0;i<cols.length;i++) {
                int col=cols[i];
                render(t,col,OperacionAuditoria.CU19_CONSULTAR_EVENTOS);
                render(t,col,"ID-ANTERIOR");
                var c=render(t,col,t.getValueAt(0,col));
                assertEquals(textos[i],c.getText(),fila);
                assertEquals(ayudas[i],c.getToolTipText(),fila);
            }
        });
    }

    @ParameterizedTest(name="VI-06 {0}")
    @MethodSource("constantes")
    void etiquetasContractuales(Enum<?> constante, int columna) throws Exception {
        edt(() -> {
            var tabla = tabla(new VistaAuditoria());
            var celda = render(tabla,columna,constante);
            String texto = celda.getText();
            assertFalse(texto.isBlank());
            assertFalse(texto.contains("_"));
            assertEquals(constante.name(),celda.getToolTipText());
            if (constante instanceof OperacionAuditoria) assertTrue(texto.startsWith(constante.name().substring(0,4)+" · "));
            assertEquals(1, Arrays.stream(constante.getDeclaringClass().getEnumConstants())
                    .filter(e -> texto.equals(render(tabla,columna,e).getText())).count());
        });
    }

    private static Stream<Arguments> constantes() {
        return Stream.of(grupo(OperacionAuditoria.values(),2),grupo(OrigenAuditoria.values(),3),grupo(Rol.values(),5),
                grupo(TipoObjetoAuditoria.values(),6),grupo(ResultadoAuditoria.values(),9),
                grupo(CertezaEfectoAuditoria.values(),10),grupo(MotivoAuditoria.values(),11)).flatMap(s -> s);
    }

    private static Stream<Arguments> grupo(Enum<?>[] valores, int columna) {
        return Arrays.stream(valores).map(v -> Arguments.of(v,columna));
    }
}
