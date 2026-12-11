package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

import es.uclm.esi.iso2.cliente.modelo.ModeloTablaAuditoria;
import es.uclm.esi.iso2.contratos.EventoAuditoriaDto;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;

public final class VistaAuditoria extends JPanel {
    private final ModeloTablaAuditoria modelo = new ModeloTablaAuditoria();
    private final JTable tabla = new JTable(modelo);
    private final JButton actualizar = new JButton("Actualizar");
    private final JLabel estado = new JLabel(" ");

    public VistaAuditoria() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        var titulo = new JLabel("Auditar actividades y accesos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        var cabecera = new JPanel(new BorderLayout());
        cabecera.add(titulo, BorderLayout.WEST);
        var acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acciones.add(actualizar);
        cabecera.add(acciones, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.getTableHeader().setReorderingAllowed(false);
        var renderizador = new RenderizadorEvento();
        int[] anchos = {100, 245, 245, 155, 330, 125, 165, 330, 330, 120, 155, 215};
        for (int i = 0; i < anchos.length; i++) {
            var columna = tabla.getColumnModel().getColumn(i);
            columna.setPreferredWidth(anchos[i]);
            columna.setCellRenderer(renderizador);
        }
        add(new JScrollPane(tabla, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED), BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
        actualizar.setEnabled(false);
    }

    public void alActualizar(Runnable accion) {
        Objects.requireNonNull(accion);
        actualizar.addActionListener(evento -> accion.run());
    }

    public void mostrarCarga() {
        presentarSinFilas("Cargando el registro de auditoría…", false);
    }

    public void mostrarEventos(List<EventoAuditoriaDto> eventos) {
        modelo.reemplazar(eventos);
        estado.setText(modelo.getRowCount() == 0 ? "No hay eventos de auditoría disponibles." : " ");
        actualizar.setEnabled(true);
    }

    public void mostrarError(String mensaje, boolean permitirActualizar) {
        presentarSinFilas(mensaje, permitirActualizar);
    }

    public void limpiar() {
        presentarSinFilas(" ", false);
    }

    private void presentarSinFilas(String mensaje, boolean permitirActualizar) {
        modelo.limpiar();
        estado.setText(mensaje);
        actualizar.setEnabled(permitirActualizar);
    }

    private static final class RenderizadorEvento extends DefaultTableCellRenderer {
        RenderizadorEvento() {
            putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        protected void setValue(Object valor) {
            setToolTipText(null);
            switch (valor) {
                case null -> setText("—");
                case Instant instante -> {
                    setText(DateTimeFormatter.ISO_INSTANT.format(instante));
                    setToolTipText(getText());
                }
                case Enum<?> enumerado -> {
                    setText(etiqueta(enumerado));
                    setToolTipText(enumerado.name());
                }
                default -> {
                    setText(valor.toString());
                    setToolTipText(getText());
                }
            }
        }

        private static String etiqueta(Enum<?> valor) {
            String nombre = valor.name();
            if (valor instanceof OperacionAuditoria) {
                return nombre.substring(0, 4) + " · " + palabras(nombre.substring(5));
            }
            return palabras(nombre);
        }

        private static String palabras(String nombre) {
            String texto = switch (nombre) {
                case "DESCONOCIDO" -> "origen desconocido";
                case "EMITIR_SOLICITUD" -> "emitir solicitud";
                default -> nombre.toLowerCase(Locale.ROOT).replace('_', ' ');
            };
            texto = texto.replace("sesion", "sesión").replace("catalogo", "catálogo")
                    .replace("emision", "emisión").replace("tecnico", "técnico")
                    .replace("medico", "médico").replace("exito", "éxito")
                    .replace("prescripcion", "prescripción").replace("auditoria", "auditoría");
            return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
        }
    }
}
