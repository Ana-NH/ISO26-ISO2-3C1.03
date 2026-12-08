package es.uclm.esi.iso2.integracion.cu02;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import es.uclm.esi.iso2.contratos.NotificacionDto;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.TipoNotificacionDto;
import es.uclm.esi.iso2.controlador.NotificacionesPacienteAdaptador;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble.Clave;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

final class EntornoNotificacionesCu02 {

    static final String A = "12345678A";
    static final String B = "99999999X";
    static final String C = "99999999Z";
    static final String CLAVE_PACIENTE = "paciente123";
    static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    static final String M2 = "Mensaje ficticio de preparación.\n" + "Detalle de ejemplo. ".repeat(20) + "FIN-CU02";

    static final Aviso A1 = new Aviso(A, new NotificacionDto("NOTIF-001",
            TipoNotificacionDto.RECORDATORIO_CITA, "Recordatorio ficticio de cita",
            LocalDateTime.of(2026, 4, 14, 9, 0), false));
    static final Aviso A2 = new Aviso(A, new NotificacionDto("NOTIF-002",
            TipoNotificacionDto.PREPARACION_PREVIA, M2, LocalDateTime.of(2026, 4, 13, 18, 30), false));
    static final Aviso A3 = new Aviso(A, new NotificacionDto("NOTIF-003",
            TipoNotificacionDto.DISPONIBILIDAD_INFORME, "Informe de prueba disponible",
            LocalDateTime.of(2026, 4, 12, 12, 15), true));
    static final Aviso B1 = new Aviso(B, new NotificacionDto("NOTIF-004",
            TipoNotificacionDto.DISPONIBILIDAD_INFORME, "Aviso exclusivo de B",
            LocalDateTime.of(2026, 4, 15, 8, 20), false));
    static final List<Aviso> AVISOS_BASE = List.of(A1, A2, A3, B1);

    final AtomicLong nanos = new AtomicLong();
    final ServicioSesiones sesiones;
    final AlmacenNotificacionesDoble almacen;

    EntornoNotificacionesCu02() {
        this(AVISOS_BASE);
    }

    EntornoNotificacionesCu02(List<Aviso> avisos) {
        var proveedor = new ProveedorSSOMock();
        var autenticacion = new AutenticacionSSOService((dni, contrasena) -> {
            if (B.equals(dni) || C.equals(dni)) {
                return CLAVE_PACIENTE.equals(contrasena) ? Rol.PACIENTE : null;
            }
            return proveedor.autenticar(dni, contrasena);
        });
        var reloj = Clock.fixed(Instant.parse("2026-04-15T12:00:00Z"), ZoneOffset.UTC);
        sesiones = new ServicioSesiones(autenticacion, reloj, nanos::get, new SecureRandom(),
                INACTIVIDAD, Duration.ofHours(8));
        almacen = new AlmacenNotificacionesDoble(avisos.stream().map(Aviso::entidad).toList());
    }

    NotificacionesPaciente enlazar(String referencia) {
        return NotificacionesPacienteAdaptador.paraSesion(sesiones, referencia, almacen);
    }

    NotificacionesPaciente abrirPaciente(String dni) {
        return enlazar(sesiones.abrirSesion(dni, CLAVE_PACIENTE).orElseThrow().referencia());
    }

    List<String> consultas() {
        synchronized (almacen) {
            return almacen.consultas();
        }
    }

    List<Clave> actualizaciones() {
        synchronized (almacen) {
            return almacen.actualizaciones();
        }
    }

    List<Aviso> estado() {
        synchronized (almacen) {
            return almacen.estado().stream().map(aviso -> new Aviso(aviso.getDniPaciente(),
                    new NotificacionDto(aviso.getIdNotificacion(), TipoNotificacionDto.valueOf(aviso.getTipo().name()),
                            aviso.getMensaje(), aviso.getFechaEnvio(), aviso.isLeida()))).toList();
        }
    }

    record Aviso(String titular, NotificacionDto dto) {

        Notificacion entidad() {
            var aviso = new Notificacion(dto.idNotificacion(), titular, TipoNotificacion.valueOf(dto.tipo().name()),
                    dto.mensaje(), dto.fechaEnvio());
            if (dto.leida()) {
                aviso.marcarComoLeida();
            }
            return aviso;
        }

        Aviso leido() {
            return new Aviso(titular,
                    new NotificacionDto(dto.idNotificacion(), dto.tipo(), dto.mensaje(), dto.fechaEnvio(), true));
        }

        Clave clave() {
            return new Clave(titular, dto.idNotificacion());
        }
    }
}
