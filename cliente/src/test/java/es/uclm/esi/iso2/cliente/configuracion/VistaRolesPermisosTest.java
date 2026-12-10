package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.Dimension;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VistaRolesPermisosTest {
    @Test
    @DisplayName("VIS-01")
    void componentesYAnchoDeEncabezados() {
        try (var e = new EntornoCu18()) {
            edt(() -> {
                var pestanas = componentes(e.vista, JTabbedPane.class, true).getFirst();
                assertEquals(List.of("Usuarios y roles", "Permisos por rol"),
                        List.of(pestanas.getTitleAt(0), pestanas.getTitleAt(1)));
                var tablas = componentes(e.vista, JTable.class, false);
                assertEquals(List.of(4, 5), tablas.stream().map(JTable::getColumnCount).toList());
                assertEquals(2, componentes(e.vista, JComboBox.class, false).size());
                assertTrue(tablas.stream().noneMatch(tabla -> tabla.getModel().isCellEditable(0, 0)));
                assertTrue(componentes(e.vista, JButton.class, false).stream().filter(b -> b.getText() != null && !b.getText().isBlank()).noneMatch(JButton::isEnabled));
                assertTrue(tablas.stream().allMatch(tabla -> tabla.getRowCount() == 0));
                var permisos = tablas.getLast();
                var compatibilidad = permisos.getColumn("Compatibilidad");
                var cabecera = permisos.getTableHeader();
                var rotulo = cabecera.getDefaultRenderer().getTableCellRendererComponent(
                        permisos, compatibilidad.getHeaderValue(), false, false, -1, 3);
                assertTrue(compatibilidad.getMinWidth() >= rotulo.getPreferredSize().width);
                for (JTable tabla : tablas) {
                    var viewport = (JViewport) tabla.getParent();
                    viewport.setSize(new Dimension(1000, 400));
                    assertTrue(tabla.getScrollableTracksViewportWidth());
                    viewport.setSize(new Dimension(490, 400));
                    assertFalse(tabla.getScrollableTracksViewportWidth());
                }
            });
        }
    }

    @Test
    @DisplayName("VIS-02")
    void ordenarYSeleccionar() {
        try (var e = new EntornoCu18()) {
            e.servicio.usuarios = List.of(usuario(ID, "Cuenta", PACIENTE, true, 0),
                    usuario(OTRO, "Cuenta", PACIENTE, true, 0));
            e.cargar();
            edt(() -> {
                var tabla = e.tabla();
                tabla.getRowSorter().toggleSortOrder(1);
                tabla.setRowSelectionInterval(1, 1);
                assertEquals(OTRO, e.vista.usuarioSeleccionado());
                tabla.getRowSorter().toggleSortOrder(1);
                assertEquals(OTRO, e.vista.usuarioSeleccionado());
                tabla.setRowSelectionInterval(1, 1);
                assertEquals(ID, e.vista.usuarioSeleccionado());
                tabla.clearSelection();
                assertNull(e.vista.usuarioSeleccionado());
            });
        }
    }

    @Test
    @DisplayName("VIS-03")
    void confirmacionLiteralYCancelada() {
        try (var e = new EntornoCu18()) {
            String etiqueta = "<html>Cuenta";
            e.servicio.usuarios = List.of(usuario(ID, etiqueta, PACIENTE, true, 0),
                    usuario(OTRO, etiqueta, PACIENTE, true, 0));
            e.aceptar = () -> false;
            e.cargar();
            e.seleccionarUsuario(MEDICO);
            e.click("Cambiar rol");
            e.cargarPerfil(PACIENTE);
            e.seleccionarFila(0);
            e.click("Retirar permiso");
            e.seleccionarFila(1);
            e.click("Conceder permiso");
            edt(() -> {
                assertEquals(3, e.confirmaciones.size());
                var texto = e.confirmaciones.getFirst();
                for (String parte : List.of(etiqueta, ID, "Paciente", "Médico", "revocará")) {
                    assertTrue(texto.contains(parte), parte);
                }
                assertTrue(e.confirmaciones.get(1).contains("Consultar citas"));
                assertTrue(e.confirmaciones.get(2).contains("Gestionar citas"));
                assertTrue(e.confirmaciones.subList(1, 3).stream()
                        .allMatch(m -> m.contains("Paciente") && m.contains("revocará")));
            });
            assertTrue(e.servicio.escrituras.isEmpty());
        }
    }

    @Test
    @DisplayName("VIS-04")
    void limpiarAlSalir() {
        try (var e = new EntornoCu18()) {
            e.cargar();
            e.seleccionarUsuario(MEDICO);
            e.cargarPerfil(PACIENTE);
            e.seleccionarFila(0);
            e.close();
            edt(() -> {
                assertTrue(componentes(e.vista, JTable.class, false).stream().allMatch(t -> t.getRowCount() == 0));
                assertTrue(componentes(e.vista, JComboBox.class, false).stream()
                        .allMatch(c -> c.getSelectedItem() == null));
                assertTrue(componentes(e.vista, JButton.class, false).stream().filter(b -> b.getText() != null && !b.getText().isBlank()).noneMatch(JButton::isEnabled));
                assertTrue(componentes(e.vista, JTextArea.class, false).stream().allMatch(t -> t.getText().isBlank()));
            });
        }
    }
}
