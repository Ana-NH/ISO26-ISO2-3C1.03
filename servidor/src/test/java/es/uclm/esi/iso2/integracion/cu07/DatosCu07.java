package es.uclm.esi.iso2.integracion.cu07;

import java.security.SecureRandom;
import java.time.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

public final class DatosCu07 {
    public static final LocalDate HOY = LocalDate.of(2027, 1, 31);
    public static final LocalDate MANANA = HOY.plusDays(1);
    public static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    public static final String PACIENTE = "12345678Z";
    public static final String DNI_MEDICO = "87654321B";
    public static final String ADMIN = "11111111H";
    public static final String MEDICO = "MED-101";
    public static final String TIPO = "ECO";
    public static final String INDICACION = "Control de seguimiento";
    public static final String JUSTIFICACION = "Revisión periódica";
    public static final String CLAVE = "clave-ficticia";
    public static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    public static final Duration VIDA = Duration.ofHours(8);

    private DatosCu07() {
    }

    public static PrescripcionSeguimiento plan(String id) {
        return new PrescripcionSeguimiento(id, PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION,
                Prioridad.ORDINARIO, HOY, 1, UnidadPeriodicidad.MESES, 3);
    }

    public static DatosPrescripcionSeguimientoDto datos(LocalDate inicio) {
        return new DatosPrescripcionSeguimientoDto(PACIENTE, TIPO, INDICACION, JUSTIFICACION,
                PrioridadDto.ORDINARIO, inicio, 1, UnidadPeriodicidadDto.MESES, 3);
    }

    public static String idSolicitud(String idPlan, int numero) {
        return "SOL-SEG-" + idPlan + "-" + numero;
    }

    public static ServicioSesiones sesiones(AtomicLong nanos) {
        var sso = new AutenticacionSSOService((dni, clave) -> {
            if (!CLAVE.equals(clave)) {
                return null;
            }
            return switch (dni) {
                case DNI_MEDICO -> Rol.MEDICO;
                case ADMIN -> Rol.ADMINISTRATIVO;
                case PACIENTE -> Rol.PACIENTE;
                case "22222222J" -> Rol.ADMINISTRADOR;
                default -> null;
            };
        });
        return new ServicioSesiones(sso, Clock.fixed(HOY.atStartOfDay(ZONA).toInstant(), ZONA),
                nanos::get, new SecureRandom(), INACTIVIDAD, VIDA);
    }

    public static class RelojCu07 extends Clock {
        private final AtomicReference<Instant> instante;
        private final ZoneId zona;

        public RelojCu07() {
            this(new AtomicReference<>(HOY.atStartOfDay(ZONA).toInstant()), ZONA);
        }

        private RelojCu07(AtomicReference<Instant> instante, ZoneId zona) {
            this.instante = instante;
            this.zona = zona;
        }

        public void fijar(LocalDate fecha) {
            instante.set(fecha.atStartOfDay(zona).toInstant());
        }

        @Override public ZoneId getZone() {
            return zona;
        }

        @Override public Clock withZone(ZoneId zona) {
            return new RelojCu07(instante, zona);
        }

        @Override public Instant instant() {
            return instante.get();
        }
    }
}
