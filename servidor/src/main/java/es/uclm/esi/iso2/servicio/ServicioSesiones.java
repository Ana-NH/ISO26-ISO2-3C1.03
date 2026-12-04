package es.uclm.esi.iso2.servicio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;

/** Registro en memoria. La admisión, la actividad y la revocación se ordenan sobre el mismo registro. */
public final class ServicioSesiones implements GestionSesiones {

    private static final Pattern FORMATO_REFERENCIA = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final AutenticacionSSO autenticacion;
    private final Clock reloj;
    private final SecureRandom aleatorio;
    private final Duration inactividad;
    private final Duration vidaAbsoluta;
    private final Map<String, Sesion> sesiones = new HashMap<>();

    public ServicioSesiones(AutenticacionSSO autenticacion) {
        this(autenticacion, Clock.systemUTC(), new SecureRandom(), Duration.ofMinutes(30), Duration.ofHours(8));
    }

    public ServicioSesiones(AutenticacionSSO autenticacion, Clock reloj, SecureRandom aleatorio,
            Duration inactividad, Duration vidaAbsoluta) {
        this.autenticacion = Objects.requireNonNull(autenticacion);
        this.reloj = Objects.requireNonNull(reloj);
        this.aleatorio = Objects.requireNonNull(aleatorio);
        this.inactividad = exigirDuracionPositiva(inactividad);
        this.vidaAbsoluta = exigirDuracionPositiva(vidaAbsoluta);
    }

    @Override
    public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
        Rol rol = autenticacion.autenticar(dni, contrasena);
        if (rol == null) {
            return Optional.empty();
        }

        synchronized (sesiones) {
            Instant ahora = reloj.instant();
            sesiones.values().removeIf(sesion -> expirada(sesion, ahora));
            String referencia;
            String clave;
            do {
                byte[] bytes = new byte[32];
                aleatorio.nextBytes(bytes);
                referencia = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                clave = huella(referencia);
            } while (sesiones.containsKey(clave));
            sesiones.put(clave, new Sesion(new Principal(dni, rol), ahora, ahora));
            return Optional.of(new SesionAutenticadaDto(referencia, rol));
        }
    }

    /**
     * Admite una operación de CU01 y devuelve su identidad. Una revocación posterior
     * afecta a llamadas nuevas. El monitor del registro se libera antes de acceder a citas.
     */
    public Optional<Principal> admitirPaciente(String referencia) {
        if (!formatoValido(referencia)) {
            return Optional.empty();
        }

        String clave = huella(referencia);
        synchronized (sesiones) {
            Sesion sesion = sesiones.get(clave);
            if (sesion == null) {
                return Optional.empty();
            }
            Instant ahora = reloj.instant();
            if (expirada(sesion, ahora)) {
                sesiones.remove(clave);
                return Optional.empty();
            }
            if (sesion.principal().rol() != Rol.PACIENTE) {
                return Optional.empty();
            }
            sesiones.put(clave, new Sesion(sesion.principal(), sesion.creada(), ahora));
            return Optional.of(sesion.principal());
        }
    }

    @Override
    public void cerrarSesion(String referencia) {
        if (formatoValido(referencia)) {
            String clave = huella(referencia);
            synchronized (sesiones) {
                sesiones.remove(clave);
            }
        }
    }

    private boolean expirada(Sesion sesion, Instant ahora) {
        return Duration.between(sesion.creada(), ahora).compareTo(vidaAbsoluta) >= 0
                || Duration.between(sesion.ultimaActividad(), ahora).compareTo(inactividad) >= 0;
    }

    private static boolean formatoValido(String referencia) {
        return referencia != null && FORMATO_REFERENCIA.matcher(referencia).matches();
    }

    private static String huella(String referencia) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(referencia.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException fallo) {
            throw new IllegalStateException("El entorno Java no dispone de SHA-256.", fallo);
        }
    }

    private static Duration exigirDuracionPositiva(Duration duracion) {
        Objects.requireNonNull(duracion);
        if (duracion.isNegative() || duracion.isZero()) {
            throw new IllegalArgumentException("La duración de sesión debe ser positiva.");
        }
        return duracion;
    }

    private record Sesion(Principal principal, Instant creada, Instant ultimaActividad) {
    }
}
