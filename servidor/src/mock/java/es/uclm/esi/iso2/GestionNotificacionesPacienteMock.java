package es.uclm.esi.iso2;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;
import es.uclm.esi.iso2.servicio.GestionNotificacionesPaciente;

public class GestionNotificacionesPacienteMock implements GestionNotificacionesPaciente {

    private final List<Notificacion> notificaciones;

    public GestionNotificacionesPacienteMock() {
        notificaciones = new ArrayList<>();
        notificaciones.add(new Notificacion(
                "NOTIF-001",
                "12345678A",
                TipoNotificacion.RECORDATORIO_CITA,
                "Recuerde su cita de radiodiagnóstico",
                LocalDateTime.of(2026, 4, 14, 9, 0)));
        notificaciones.add(new Notificacion(
                "NOTIF-002",
                "12345678A",
                TipoNotificacion.PREPARACION_PREVIA,
                "Debe realizar ayuno antes de la prueba",
                LocalDateTime.of(2026, 4, 13, 18, 30)));
        notificaciones.add(new Notificacion(
                "NOTIF-003",
                "99999999X",
                TipoNotificacion.DISPONIBILIDAD_INFORME,
                "Ya está disponible su informe radiológico",
                LocalDateTime.of(2026, 4, 12, 12, 15)));
    }

    @Override
    public List<Notificacion> consultarNotificaciones(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return notificaciones.stream()
                .filter(notificacion -> notificacion.getDniPaciente().equals(dniPaciente))
                .toList();
    }

    @Override
    public List<Notificacion> consultarNotificacionesNoLeidas(String dniPaciente) {
        validarObligatorio(dniPaciente, "dniPaciente");

        return notificaciones.stream()
                .filter(notificacion -> notificacion.getDniPaciente().equals(dniPaciente))
                .filter(notificacion -> !notificacion.isLeida())
                .toList();
    }

    @Override
    public boolean marcarComoLeida(String dniPaciente, String idNotificacion) {
        validarObligatorio(dniPaciente, "dniPaciente");
        validarObligatorio(idNotificacion, "idNotificacion");

        Notificacion notificacion = notificaciones.stream()
                .filter(actual -> actual.getIdNotificacion().equals(idNotificacion))
                .filter(actual -> actual.getDniPaciente().equals(dniPaciente))
                .findFirst()
                .orElse(null);

        if (notificacion == null) {
            return false;
        }

        notificacion.marcarComoLeida();
        return true;
    }

    private void validarObligatorio(String valor, String nombreParametro) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + nombreParametro + " no puede ser nulo ni estar en blanco");
        }
    }
}
