package es.uclm.esi.iso2.cliente;

import static es.uclm.esi.iso2.cliente.SwingCu12.componentes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.TitledBorder;

import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.TipoNotificacionDto;

public final class NotificacionesCu02Prueba {

    public static final String MENSAJE_LARGO = "Mensaje ficticio de preparación.\n"
            + "Detalle de ejemplo. ".repeat(20) + "FIN-CU02";
    public static final NotificacionDto A1 = new NotificacionDto("NOTIF-001",
            TipoNotificacionDto.RECORDATORIO_CITA, "Recordatorio ficticio de cita",
            LocalDateTime.of(2026, 4, 14, 9, 0), false);
    public static final NotificacionDto A1_LEIDA = new NotificacionDto(A1.idNotificacion(),
            A1.tipo(), A1.mensaje(), A1.fechaEnvio(), true);
    public static final NotificacionDto A2 = new NotificacionDto("NOTIF-002",
            TipoNotificacionDto.PREPARACION_PREVIA, MENSAJE_LARGO,
            LocalDateTime.of(2026, 4, 13, 18, 30), false);
    public static final NotificacionDto A3 = new NotificacionDto("NOTIF-003",
            TipoNotificacionDto.DISPONIBILIDAD_INFORME, "Informe de prueba disponible",
            LocalDateTime.of(2026, 4, 12, 12, 15), true);
    public static final NotificacionDto B1 = new NotificacionDto("NOTIF-004",
            TipoNotificacionDto.DISPONIBILIDAD_INFORME, "Aviso exclusivo de B",
            LocalDateTime.of(2026, 4, 15, 8, 20), false);

    private NotificacionesCu02Prueba() { }

    public static JTable tabla(VistaNotificacionesPaciente vista) {
        return componentes(vista).filter(JTable.class::isInstance).map(JTable.class::cast)
                .findFirst().orElseThrow();
    }

    public static JComboBox<?> selector(VistaNotificacionesPaciente vista) {
        return componentes(vista).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                .findFirst().orElseThrow();
    }

    public static JTextArea detalle(VistaNotificacionesPaciente vista) {
        return componentes(vista).filter(JScrollPane.class::isInstance).map(JScrollPane.class::cast)
                .filter(pane -> pane.getBorder() instanceof TitledBorder borde
                        && "Mensaje seleccionado".equals(borde.getTitle()))
                .map(pane -> (JTextArea) pane.getViewport().getView()).findFirst().orElseThrow();
    }

    public static JTextArea estado(VistaNotificacionesPaciente vista) {
        JTextArea detalle = detalle(vista);
        return componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                .filter(area -> area != detalle).findFirst().orElseThrow();
    }

    public static List<String> mensajesTabla(VistaNotificacionesPaciente vista) {
        JTable tabla = tabla(vista);
        return IntStream.range(0, tabla.getRowCount()).mapToObj(fila -> (String) tabla.getValueAt(fila, 1)).toList();
    }
}
