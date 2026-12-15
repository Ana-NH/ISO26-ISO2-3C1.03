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
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.MotivoAuditoria;
import es.uclm.esi.iso2.contratos.OperacionAuditoria;
import es.uclm.esi.iso2.contratos.OrigenAuditoria;
import es.uclm.esi.iso2.contratos.PermisoFuncional;
import es.uclm.esi.iso2.contratos.ResultadoAuditoria;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.contratos.TipoObjetoAuditoria;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.modelo.HechoAuditoria;
import es.uclm.esi.iso2.servicio.EstadoSeguridadEnMemoria.PlanSesiones;
import es.uclm.esi.iso2.servicio.PoliticaAutorizacion.DecisionAdmision;

/** Registro en memoria. La admisión, la actividad y la revocación se ordenan sobre el mismo registro. */
public final class ServicioSesiones implements GestionSesiones {

    private static final Pattern FORMATO_REFERENCIA = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final AutenticacionSSO autenticacion;
    private final Clock reloj;
    private final LongSupplier nanoTiempo;
    private final SecureRandom aleatorio;
    private final long inactividadNanos;
    private final long vidaAbsolutaNanos;
    private final Map<String, Sesion> sesiones;
    private final EstadoSeguridadEnMemoria estado;
    private final RegistradorAuditoria auditoria;
    private final Clock relojAuditoria;

    public ServicioSesiones(AutenticacionSSO autenticacion) {
        this(autenticacion, Clock.systemUTC(), new SecureRandom(), Duration.ofMinutes(30), Duration.ofHours(8));
    }

    public ServicioSesiones(AutenticacionSSO autenticacion, Clock reloj, SecureRandom aleatorio,
            Duration inactividad, Duration vidaAbsoluta) {
        this(autenticacion, reloj, System::nanoTime, aleatorio, inactividad, vidaAbsoluta);
    }

    /**
     * La fuente monotónica devuelve valores en nanosegundos con origen arbitrario,
     * como System.nanoTime. El reloj solo proporciona fechas de registro.
     */
    public ServicioSesiones(AutenticacionSSO autenticacion, Clock reloj, LongSupplier nanoTiempo,
            SecureRandom aleatorio, Duration inactividad, Duration vidaAbsoluta) {
        this(autenticacion, reloj, nanoTiempo, aleatorio, inactividad, vidaAbsoluta, null, null, null);
    }

    ServicioSesiones(AutenticacionSSO autenticacion, EstadoSeguridadEnMemoria estado) {
        this(estado, autenticacion, Clock.systemUTC(), System::nanoTime, new SecureRandom(),
                Duration.ofMinutes(30), Duration.ofHours(8));
    }

    ServicioSesiones(EstadoSeguridadEnMemoria estado, AutenticacionSSO autenticacion, Clock reloj,
            LongSupplier nanoTiempo, SecureRandom aleatorio, Duration inactividad, Duration vidaAbsoluta) {
        this(autenticacion, reloj, nanoTiempo, aleatorio, inactividad, vidaAbsoluta,
                Objects.requireNonNull(estado), null, null);
    }

    ServicioSesiones(AutenticacionSSO autenticacion, EstadoSeguridadEnMemoria estado,
            RegistradorAuditoria auditoria, Clock relojAuditoria) {
        this(estado, autenticacion, Clock.systemUTC(), System::nanoTime, new SecureRandom(),
                Duration.ofMinutes(30), Duration.ofHours(8), auditoria, relojAuditoria);
    }

    ServicioSesiones(EstadoSeguridadEnMemoria estado, AutenticacionSSO autenticacion, Clock reloj,
            LongSupplier nanoTiempo, SecureRandom aleatorio, Duration inactividad, Duration vidaAbsoluta,
            RegistradorAuditoria auditoria, Clock relojAuditoria) {
        this(autenticacion, reloj, nanoTiempo, aleatorio, inactividad, vidaAbsoluta,
                Objects.requireNonNull(estado), Objects.requireNonNull(auditoria),
                Objects.requireNonNull(relojAuditoria));
    }

    private ServicioSesiones(AutenticacionSSO autenticacion, Clock reloj, LongSupplier nanoTiempo,
            SecureRandom aleatorio, Duration inactividad, Duration vidaAbsoluta, EstadoSeguridadEnMemoria estado,
            RegistradorAuditoria auditoria, Clock relojAuditoria) {
        this.estado = estado;
        this.auditoria = auditoria;
        this.relojAuditoria = relojAuditoria;
        this.sesiones = estado == null ? new HashMap<>() : null;
        this.autenticacion = Objects.requireNonNull(autenticacion);
        this.reloj = Objects.requireNonNull(reloj);
        this.nanoTiempo = Objects.requireNonNull(nanoTiempo);
        this.aleatorio = Objects.requireNonNull(aleatorio);
        this.inactividadNanos = plazoEnNanos(inactividad);
        this.vidaAbsolutaNanos = plazoEnNanos(vidaAbsoluta);
    }

    @Override
    public Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena) {
        if (auditoria == null) {
            return abrirSesion(dni, contrasena, null);
        }
        var actor = new AtomicReference<PrincipalAutenticado>();
        Optional<SesionAutenticadaDto> sesion;
        try {
            sesion = abrirSesion(dni, contrasena, actor::set);
        } catch (RuntimeException fallo) {
            registrarSesion(OperacionAuditoria.CU00_ABRIR_SESION, actor.get(), false, fallo);
            throw fallo;
        }
        registrarSesion(OperacionAuditoria.CU00_ABRIR_SESION, actor.get(), sesion.isPresent(), null);
        return sesion;
    }

    private Optional<SesionAutenticadaDto> abrirSesion(String dni, String contrasena,
            Consumer<PrincipalAutenticado> observar) {
        Rol rol = autenticacion.autenticar(dni, contrasena);
        if (rol == null || (estado != null && dni == null)) {
            return Optional.empty();
        }

        if (estado != null) {
            return abrirProtegida(dni, observar);
        }

        synchronized (sesiones) {
            long ahoraNanos = nanoTiempo.getAsLong();
            sesiones.values().removeIf(sesion -> expirada(sesion, ahoraNanos));
            String referencia;
            String clave;
            do {
                referencia = nuevaReferencia();
                clave = huella(referencia);
            } while (sesiones.containsKey(clave));
            Instant ahora = reloj.instant();
            sesiones.put(clave, new Sesion(new Principal(dni, rol), ahora, ahora, ahoraNanos, ahoraNanos));
            return Optional.of(new SesionAutenticadaDto(referencia, rol));
        }
    }

    /**
     * Admite una operación de CU01 y devuelve su identidad. Una revocación posterior
     * afecta a llamadas nuevas. El monitor del registro se libera antes de acceder a citas.
     */
    public Optional<Principal> admitirPaciente(String referencia) {
        return admitir(referencia, Rol.PACIENTE);
    }

    /** Admite operaciones administrativas mientras la sesión siga vigente. */
    public boolean admitirAdministrativo(String referencia) {
        return admitir(referencia, Rol.ADMINISTRATIVO).isPresent();
    }

    /** Devuelve el DNI autenticado de una sesión médica vigente. */
    public Optional<String> admitirMedico(String referencia) {
        return admitir(referencia, Rol.MEDICO).map(Principal::dni);
    }

    /** Comprueba también caducidad y revocación en los contratos sin referencia propia. */
    public boolean admiteRol(String referencia, Rol rol) {
        return admitir(referencia, Objects.requireNonNull(rol)).isPresent();
    }

    private Optional<Principal> admitir(String referencia, Rol rolRequerido) {
        if (estado != null) {
            var decision = admitir(referencia, rolRequerido, Set.of());
            if (!decision.admitida()) {
                return Optional.empty();
            }
            String identidad = rolRequerido == Rol.PACIENTE ? decision.dniPaciente()
                    : decision.principal().loginCanonico();
            return Optional.of(new Principal(identidad, rolRequerido));
        }
        if (!formatoValido(referencia)) {
            return Optional.empty();
        }

        String clave = huella(referencia);
        synchronized (sesiones) {
            Sesion sesion = sesiones.get(clave);
            if (sesion == null) {
                return Optional.empty();
            }
            long ahoraNanos = nanoTiempo.getAsLong();
            if (expirada(sesion, ahoraNanos)) {
                sesiones.remove(clave);
                return Optional.empty();
            }
            if (sesion.principal().rol() != rolRequerido) {
                return Optional.empty();
            }
            sesiones.put(clave, new Sesion(sesion.principal(), sesion.creada(), reloj.instant(),
                    sesion.creadaNanos(), ahoraNanos));
            return Optional.of(sesion.principal());
        }
    }

    @Override
    public void cerrarSesion(String referencia) {
        if (auditoria == null) {
            cerrarSesion(referencia, null);
            return;
        }
        var actor = new AtomicReference<PrincipalAutenticado>();
        boolean retirada;
        try {
            retirada = cerrarSesion(referencia, actor::set);
        } catch (RuntimeException fallo) {
            registrarSesion(OperacionAuditoria.CU00_CERRAR_SESION, actor.get(), false, fallo);
            throw fallo;
        }
        registrarSesion(OperacionAuditoria.CU00_CERRAR_SESION, actor.get(), retirada, null);
    }

    private boolean cerrarSesion(String referencia, Consumer<PrincipalAutenticado> observar) {
        if (formatoValido(referencia)) {
            String clave = huella(referencia);
            if (estado != null) {
                return estado.operarSesiones(actual -> {
                    var sesion = actual.sesiones().get(clave);
                    if (sesion == null) {
                        return PlanSesiones.sinCambios(Boolean.FALSE);
                    }
                    if (observar != null) {
                        observar.accept(actorDelCierre(actual, sesion));
                    }
                    var candidatas = new HashMap<>(actual.sesiones());
                    candidatas.remove(clave);
                    return new PlanSesiones<>(candidatas, Boolean.TRUE);
                });
            } else {
                synchronized (sesiones) {
                    return sesiones.remove(clave) != null;
                }
            }
        }
        return false;
    }

    private PrincipalAutenticado actorDelCierre(InstantaneaSeguridad actual, InstantaneaSeguridad.Sesion sesion) {
        try {
            return PoliticaAutorizacion.expirada(sesion, nanoTiempo.getAsLong(), inactividadNanos, vidaAbsolutaNanos)
                    || PoliticaAutorizacion.revalidar(actual, sesion) == null ? null : sesion.principal();
        } catch (RuntimeException fallo) {
            // La retirada sigue siendo válida aunque no pueda atribuirse a una cuenta.
            return null;
        }
    }

    private void registrarSesion(OperacionAuditoria operacion, PrincipalAutenticado actor,
            boolean confirmada, RuntimeException fallo) {
        auditoria.registrar(() -> {
            ResultadoAuditoria resultado;
            MotivoAuditoria motivo = null;
            if (fallo != null) {
                resultado = ResultadoAuditoria.FALLO;
                motivo = MotivoAuditoria.FALLO_TECNICO;
            } else if (confirmada) {
                resultado = ResultadoAuditoria.EXITO;
            } else if (operacion == OperacionAuditoria.CU00_ABRIR_SESION) {
                resultado = ResultadoAuditoria.RECHAZO;
                motivo = MotivoAuditoria.ACCESO_DENEGADO;
            } else {
                resultado = ResultadoAuditoria.SIN_CAMBIO;
            }
            return new HechoAuditoria(relojAuditoria.instant(), operacion,
                    actor == null ? OrigenAuditoria.DESCONOCIDO : OrigenAuditoria.USUARIO,
                    actor == null ? null : actor.idUsuario(), actor == null ? null : actor.rol(),
                    TipoObjetoAuditoria.SESION, null, null, resultado,
                    confirmada ? CertezaEfectoAuditoria.CONFIRMADO : CertezaEfectoAuditoria.SIN_EFECTO, motivo);
        });
    }

    private Optional<SesionAutenticadaDto> abrirProtegida(String loginCanonico,
            Consumer<PrincipalAutenticado> observar) {
        while (true) {
            String referencia = nuevaReferencia();
            String clave = huella(referencia);
            var apertura = estado.operarSesiones(actual -> {
                var usuario = actual.privilegios().porLogin(loginCanonico).orElse(null);
                if (usuario == null || !usuario.admiteRol(usuario.rol())) {
                    return PlanSesiones.sinCambios(new Apertura(Optional.empty(), false));
                }

                long ahoraNanos = nanoTiempo.getAsLong();
                var registro = new HashMap<>(actual.sesiones());
                registro.values().removeIf(sesion -> PoliticaAutorizacion.expirada(
                        sesion, ahoraNanos, inactividadNanos, vidaAbsolutaNanos));
                if (registro.containsKey(clave)) {
                    return PlanSesiones.sinCambios(new Apertura(Optional.empty(), true));
                }
                var principal = new PrincipalAutenticado(usuario.idUsuario(), usuario.loginCanonico(), usuario.rol());
                if (observar != null) {
                    observar.accept(principal);
                }
                Instant ahora = reloj.instant();
                registro.put(clave, new InstantaneaSeguridad.Sesion(principal, ahora, ahora, ahoraNanos, ahoraNanos));
                var dto = new SesionAutenticadaDto(referencia, usuario.rol());
                return new PlanSesiones<>(registro, new Apertura(Optional.of(dto), false));
            });
            if (!apertura.colision()) {
                return apertura.sesion();
            }
        }
    }

    DecisionAdmision admitir(String referencia, Rol rol, Set<PermisoFuncional> permisos) {
        return conAdmision(referencia, rol, permisos, AccesoEvaluado::decision);
    }

    DecisionAdmision admitirAuditada(String referencia, Rol rol, Set<PermisoFuncional> permisos,
            Consumer<DecisionAdmision> observar) {
        return conAdmision(referencia, rol, permisos, acceso -> {
            observar.accept(acceso.decision());
            return acceso.decision();
        });
    }

    public AdmisionMedicaAuditada admitirMedicoAuditado(String referencia, Consumer<AdmisionMedicaAuditada> observar) {
        var decision = admitirAuditada(referencia, Rol.MEDICO, Set.of(),
                evaluada -> observar.accept(contextoMedico(evaluada.actorAuditoria(), null)));
        var principal = decision.principal();
        MedicoAdmitido medico = principal == null ? null
                : new MedicoAdmitido(principal.idUsuario(), principal.loginCanonico());
        return contextoMedico(decision.actorAuditoria(), medico);
    }

    private static AdmisionMedicaAuditada contextoMedico(PrincipalAutenticado actor, MedicoAdmitido medico) {
        return new AdmisionMedicaAuditada(medico, actor == null ? null : actor.idUsuario(),
                actor == null ? null : actor.rol());
    }

    public record MedicoAdmitido(String idUsuario, String loginCanonico) {
    }

    public record AdmisionMedicaAuditada(MedicoAdmitido medico, String idActor, Rol rolActor) {
    }

    <T> T conAdmision(String referencia, Rol rol, Set<PermisoFuncional> permisos,
            Function<AccesoEvaluado, T> consultar) {
        String clave = claveDe(referencia);
        return estado.operarSesiones(actual -> {
            long ahora = nanoTiempo.getAsLong();
            var decision = evaluar(actual, clave, rol, permisos, ahora);
            T resultado = consultar.apply(new AccesoEvaluado(actual.privilegios(), decision));
            if (!decision.admitida()) {
                return PlanSesiones.sinCambios(resultado);
            }

            var candidatas = new HashMap<>(actual.sesiones());
            candidatas.put(clave, candidatas.get(clave).renovar(reloj.instant(), ahora));
            return new PlanSesiones<>(candidatas, resultado);
        });
    }

    DecisionAdmision evaluar(InstantaneaSeguridad actual, String clave, RutaProtegida ruta) {
        return evaluar(actual, clave, ruta.rol(), ruta.permisos(), nanoTiempo.getAsLong());
    }

    private DecisionAdmision evaluar(InstantaneaSeguridad actual, String clave, Rol rol,
            Set<PermisoFuncional> permisos, long ahora) {
        return PoliticaAutorizacion.comprobar(actual, clave, rol, permisos, ahora,
                inactividadNanos, vidaAbsolutaNanos);
    }

    /** Renueva al actor únicamente si el plan confirmado conserva su referencia. */
    InstantaneaSeguridad renovarEnCambio(InstantaneaSeguridad candidata, String clave) {
        var sesion = candidata.sesiones().get(clave);
        if (sesion == null) {
            return candidata;
        }
        var registro = new HashMap<>(candidata.sesiones());
        registro.put(clave, sesion.renovar(reloj.instant(), nanoTiempo.getAsLong()));
        return new InstantaneaSeguridad(candidata.privilegios(), registro);
    }

    Map<String, InstantaneaSeguridad.Sesion> sinSesionesDeUsuario(InstantaneaSeguridad actual, String idUsuario) {
        var candidatas = new HashMap<>(actual.sesiones());
        candidatas.values().removeIf(sesion -> sesion.principal().idUsuario().equals(idUsuario));
        return candidatas;
    }

    Map<String, InstantaneaSeguridad.Sesion> sinSesionesDeRol(InstantaneaSeguridad actual, Rol rol) {
        var candidatas = new HashMap<>(actual.sesiones());
        candidatas.values().removeIf(sesion -> sesion.principal().rol() == rol);
        return candidatas;
    }

    static String claveDe(String referencia) {
        return formatoValido(referencia) ? huella(referencia) : null;
    }

    private String nuevaReferencia() {
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    record AccesoEvaluado(InstantaneaPrivilegios privilegios, DecisionAdmision decision) {
    }

    private record Apertura(Optional<SesionAutenticadaDto> sesion, boolean colision) {
    }

    private boolean expirada(Sesion sesion, long ahoraNanos) {
        // La diferencia modular sigue siendo válida al cruzar el límite del contador.
        // La comparación sin signo también expira intervalos mayores que Long.MAX_VALUE.
        return Long.compareUnsigned(ahoraNanos - sesion.creadaNanos(), vidaAbsolutaNanos) >= 0
                || Long.compareUnsigned(ahoraNanos - sesion.ultimaActividadNanos(), inactividadNanos) >= 0;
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

    private static long plazoEnNanos(Duration duracion) {
        Objects.requireNonNull(duracion);
        if (duracion.isNegative() || duracion.isZero()) {
            throw new IllegalArgumentException("La duración de sesión debe ser positiva.");
        }
        try {
            return duracion.toNanos();
        } catch (ArithmeticException fallo) {
            throw new IllegalArgumentException("La duración de sesión excede el rango en nanosegundos.", fallo);
        }
    }

    private record Sesion(Principal principal, Instant creada, Instant ultimaActividad,
            long creadaNanos, long ultimaActividadNanos) {
    }
}
