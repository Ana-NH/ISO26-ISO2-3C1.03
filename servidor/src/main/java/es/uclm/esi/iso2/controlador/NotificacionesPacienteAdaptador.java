package es.uclm.esi.iso2.controlador;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
import es.uclm.esi.iso2.contratos.TipoNotificacionDto;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificaciones;
import es.uclm.esi.iso2.servicio.GestionNotificacionesPacienteService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Expone las operaciones de CU02 mediante el contrato compartido. */
public final class NotificacionesPacienteAdaptador implements NotificacionesPaciente {

    private final GestionNotificacionesPacienteService servicio;

    public NotificacionesPacienteAdaptador(GestionNotificacionesPacienteService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "servicio no puede ser nulo");
    }

    /** Compone el servicio con la referencia de sesión emitida por el servidor. */
    public static NotificacionesPaciente paraSesion(ServicioSesiones sesiones, String referencia,
            AlmacenNotificaciones almacen) {
        Objects.requireNonNull(sesiones, "sesiones no puede ser nulo");
        var servicio = new GestionNotificacionesPacienteService(() -> sesiones.admitirPaciente(referencia), almacen);
        return new NotificacionesPacienteAdaptador(servicio);
    }

    @Override
    public List<NotificacionDto> consultarNotificaciones() {
        return servicio.consultarNotificaciones().stream().map(NotificacionesPacienteAdaptador::aDto).toList();
    }

    @Override
    public List<NotificacionDto> consultarNotificacionesNoLeidas() {
        return servicio.consultarNotificacionesNoLeidas().stream().map(NotificacionesPacienteAdaptador::aDto).toList();
    }

    @Override
    public boolean marcarComoLeida(String idNotificacion) {
        return servicio.marcarComoLeida(idNotificacion);
    }

    private static NotificacionDto aDto(Notificacion notificacion) {
        return new NotificacionDto(notificacion.getIdNotificacion(),
                TipoNotificacionDto.valueOf(notificacion.getTipo().name()), notificacion.getMensaje(),
                notificacion.getFechaEnvio(), notificacion.isLeida());
    }
}
