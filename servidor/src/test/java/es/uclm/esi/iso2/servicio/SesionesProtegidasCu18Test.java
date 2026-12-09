package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU01_CONSULTAR_CITAS;
import static es.uclm.esi.iso2.contratos.PermisoFuncional.CU18_GESTIONAR;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.EstadoModificacion.*;
import static es.uclm.esi.iso2.contratos.CodigoErrorRolesPermisos.*;
import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.servicio.EstadoSeguridadEnMemoria.PlanSesiones;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

/** AU-01 a AU-09. Reloj monotónico controlado, sin esperas ni cambios de producción. */
class SesionesProtegidasCu18Test {
    private static final long I = FixtureCu18.INACTIVIDAD.toNanos();
    private static final long A = FixtureCu18.VIDA.toNanos();
    private static final String CLAVE = FixtureCu18.CLAVE;

    /** Reloj de registro independiente de la fuente monotónica; fallo de una sola llamada. */
    private static final class Reloj extends Clock {
        private Instant fecha = Instant.parse("2026-12-09T00:00:00Z");
        private boolean fallar;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return Clock.fixed(fecha, zona); }
        @Override public Instant instant() {
            if (fallar) {
                fallar = false;
                throw new IllegalStateException("Fallo sintético de registro");
            }
            return fecha;
        }
    }

    /** Mismo ensamblaje protegido con dependencias de paquete controladas. */
    private static final class Montaje {
        final AtomicLong nanos = new AtomicLong();
        final Reloj reloj = new Reloj();
        final EstadoSeguridadEnMemoria estado;
        final ServicioSesiones sesiones;
        final ServicioRolesPermisos roles;
        final CitasPacienteProtegida.Operaciones citas;

        Montaje() { this(FixtureCu18.semilla(), FixtureCu18.proveedor(), new SecureRandom()); }
        Montaje(SemillaSeguridad semilla, ProveedorSSO proveedor, SecureRandom aleatorio) {
            var repo = new RepositorioPrivilegiosEnMemoria();
            estado = new EstadoSeguridadEnMemoria(repo.inicial(semilla));
            sesiones = new ServicioSesiones(estado, new AutenticacionSSOService(proveedor), reloj,
                    nanos::get, aleatorio, FixtureCu18.INACTIVIDAD, FixtureCu18.VIDA);
            var despacho = new DespachoProtegido();
            roles = new ServicioRolesPermisos(estado, repo, sesiones, despacho);
            citas = new CitasPacienteProtegida.Operaciones(FixtureCu18.dominioVacio(), sesiones, despacho);
            despacho.cerrar();
        }
        String abrir(String login) { return FixtureCu18.abrir(sesiones, login); }
        GestionRolesPermisos contrato(String ref) { return new GestionRolesPermisosAdaptador(roles, ref); }
        CitasPaciente citas(String ref) { return new CitasPacienteProtegida(citas, ref); }
        InstantaneaSeguridad observar() {
            return estado.operarSesiones(PlanSesiones::sinCambios);
        }
    }

    private static void denegada(GestionRolesPermisos contrato) {
        assertEquals(ACCESO_DENEGADO, assertThrows(ErrorRolesPermisos.class,
                contrato::consultarRoles).codigo());
    }

    private static void errorCitas(CitasPaciente citas, CodigoErrorAccesoCitas codigo) {
        assertEquals(codigo, assertThrows(ErrorAccesoCitas.class, citas::consultarCitas).codigo());
    }

    enum Apertura {
        VALIDA("a01", CLAVE), INCORRECTA("a01", "incorrecta"), LOGIN_NULO(null, CLAVE),
        VACIO("", CLAVE), BLANCO(" ", CLAVE), MAYUSCULAS("P01", CLAVE),
        DESCONOCIDA("p09", CLAVE), EXTERNA("externa", CLAVE), DESHABILITADA("d01", CLAVE),
        CLAVE_NULA("a01", null);
        final String login;
        final String clave;
        Apertura(String login, String clave) { this.login = login; this.clave = clave; }
    }

    @ParameterizedTest(name = "AU-01 {0}")
    @EnumSource(Apertura.class)
    void au01Apertura(Apertura caso) {
        // SSO acepta también P01 en mayúsculas: se acredita el rechazo local de un alias.
        var proveedor = FixtureCu18.proveedor();
        var m = new Montaje(FixtureCu18.semilla(), (login, clave) ->
                proveedor.autenticar("P01".equals(login) ? "p01" : login, clave), new SecureRandom());
        var antes = m.observar();
        switch (caso) {
            case VALIDA -> {
                var sesion = m.sesiones.abrirSesion(caso.login, caso.clave).orElseThrow();
                assertEquals(ADMINISTRADOR, sesion.rol());
                assertEquals(FixtureCu18.ROLES, m.contrato(sesion.referencia()).consultarRoles());
                assertEquals(1, m.observar().sesiones().size());
            }
            case LOGIN_NULO, VACIO, BLANCO, CLAVE_NULA -> {
                assertThrows(IllegalArgumentException.class,
                        () -> m.sesiones.abrirSesion(caso.login, caso.clave));
                assertEquals(antes, m.observar());
            }
            default -> {
                assertTrue(m.sesiones.abrirSesion(caso.login, caso.clave).isEmpty());
                assertEquals(antes, m.observar());
            }
        }
        assertEquals(FixtureCu18.USUARIOS, m.contrato(m.abrir("a02")).consultarUsuarios());
    }

    @Test
    void au02RolLocalPrevaleceSobreSso() {
        var semilla = new SemillaSeguridad(FixtureCu18.semilla().identidades().stream()
                .map(u -> u.loginCanonico().equals("p01") ? new Identidad(u.idUsuario(), u.etiqueta(),
                        u.loginCanonico(), u.habilitado(), u.vinculoSsoVerificado(), u.rol(),
                        u.dniPaciente(), "PM-P01", u.vinculoAdministrativo()) : u).toList());
        var m = new Montaje(semilla, FixtureCu18.proveedor(), new SecureRandom());
        String antigua = m.abrir("p01");
        var admin = m.contrato(m.abrir("a01"));
        assertEquals(PACIENTE, FixtureCu18.proveedor().autenticar("p01", CLAVE));
        assertEquals(List.of(), m.citas(antigua).consultarCitas());
        var cambio = admin.cambiarRolUsuario(FixtureCu18.id(11), MEDICO, 0);
        assertEquals(CAMBIO_APLICADO, cambio.estado());
        errorCitas(m.citas(antigua), CodigoErrorAccesoCitas.SESION_INVALIDA);
        var nueva = m.sesiones.abrirSesion("p01", CLAVE).orElseThrow();
        assertEquals(MEDICO, nueva.rol());
        errorCitas(m.citas(nueva.referencia()), CodigoErrorAccesoCitas.ACCESO_DENEGADO);
        assertEquals("p01", m.sesiones.admitirMedico(nueva.referencia()).orElseThrow());
        var esperados = FixtureCu18.USUARIOS.stream().map(u -> u.idUsuario().equals(FixtureCu18.id(11))
                ? new UsuarioAutenticableDto(u.idUsuario(), u.etiqueta(), MEDICO, true, 1) : u).toList();
        assertEquals(esperados, admin.consultarUsuarios());
    }

    enum Referencia { NULA, MALFORMADA, CORTA, LARGA, DESCONOCIDA, ALTERADA, REVOCADA, AJENA }

    @ParameterizedTest(name = "AU-03 {0}")
    @EnumSource(Referencia.class)
    void au03ReferenciasYCierre(Referencia caso) {
        var m = new Montaje();
        var otro = new Montaje();
        String a = m.abrir("a01");
        String b = m.abrir("a02");
        String externa = otro.abrir("a01");
        String ref = switch (caso) {
            case NULA -> null;
            case MALFORMADA -> "!".repeat(43);
            case CORTA -> "A".repeat(42);
            case LARGA -> "A".repeat(44);
            case DESCONOCIDA -> "A".repeat(43);
            case ALTERADA -> (a.charAt(0) == 'A' ? "B" : "A") + a.substring(1);
            case REVOCADA -> {
                String cerrada = m.abrir("a01");
                m.sesiones.cerrarSesion(cerrada);
                yield cerrada;
            }
            case AJENA -> externa;
        };
        var antes = m.observar();
        denegada(m.contrato(ref));
        m.sesiones.cerrarSesion(ref);
        assertEquals(antes, m.observar());
        assertEquals(FixtureCu18.ROLES, otro.contrato(externa).consultarRoles());
        m.sesiones.cerrarSesion(a);
        var cerrado = m.observar();
        m.sesiones.cerrarSesion(a);
        assertEquals(cerrado, m.observar());
        denegada(m.contrato(a));
        assertEquals(FixtureCu18.ROLES, m.contrato(b).consultarRoles());
        assertEquals(FixtureCu18.ROLES, otro.contrato(externa).consultarRoles());
    }

    private static final class AleatorioColision extends SecureRandom {
        private static final long serialVersionUID = 1L;
        int llamadas;
        @Override public void nextBytes(byte[] bytes) {
            if (llamadas >= 3) throw new AssertionError("Reintento de colisión inesperado");
            Arrays.fill(bytes, (byte) (++llamadas == 3 ? 2 : 1));
        }
    }

    @Test
    void au04ColisionActiva() {
        var aleatorio = new AleatorioColision();
        var m = new Montaje(FixtureCu18.semilla(), FixtureCu18.proveedor(), aleatorio);
        String a = m.abrir("a01"), b = m.abrir("a02");
        assertEquals(3, aleatorio.llamadas);
        assertNotEquals(a, b);
        for (String ref : List.of(a, b)) {
            assertTrue(ref.matches("[A-Za-z0-9_-]{43}"));
            assertEquals(32, Base64.getUrlDecoder().decode(ref).length);
            assertEquals(FixtureCu18.ROLES, m.contrato(ref).consultarRoles());
        }
        m.sesiones.cerrarSesion(a);
        denegada(m.contrato(a));
        assertEquals(FixtureCu18.ROLES, m.contrato(b).consultarRoles());
    }

    @Test
    void au05MontajesSeparados() {
        var historico = new ServicioSesiones(new AutenticacionSSOService(FixtureCu18.proveedor()));
        var protegido = FixtureCu18.composicion();
        assertFalse(protegido.sesiones() instanceof ServicioSesiones);
        String h = FixtureCu18.abrir(historico, "p01");
        String p = FixtureCu18.abrir(protegido.sesiones(), "p01");
        assertEquals("p01", historico.admitirPaciente(h).orElseThrow().dni());
        assertEquals(List.of(), protegido.citasPaciente(p).consultarCitas());
        assertTrue(historico.admitirPaciente(p).isEmpty());
        errorCitas(protegido.citasPaciente(h), CodigoErrorAccesoCitas.SESION_INVALIDA);
        denegada(protegido.rolesPermisos(h));
        historico.cerrarSesion(p);
        protegido.sesiones().cerrarSesion(h);
        assertTrue(historico.admitirPaciente(h).isPresent());
        assertEquals(List.of(), protegido.citasPaciente(p).consultarCitas());
        historico.cerrarSesion(h);
        assertTrue(historico.admitirPaciente(h).isEmpty());
        assertEquals(List.of(), protegido.citasPaciente(p).consultarCitas());
        protegido.sesiones().cerrarSesion(p);
        errorCitas(protegido.citasPaciente(p), CodigoErrorAccesoCitas.SESION_INVALIDA);
    }

    @ParameterizedTest(name = "AU-06 I {0} ns")
    @ValueSource(longs = {-1, 0, 1})
    void au06Inactividad(long borde) {
        var m = new Montaje();
        String ref = m.abrir("a01");
        var privilegios = m.observar().privilegios();
        m.nanos.set(I + borde);
        if (borde < 0) {
            assertEquals(FixtureCu18.ROLES, m.contrato(ref).consultarRoles());
            m.nanos.set(I); // el uso anterior renovó la sesión
            assertEquals(FixtureCu18.ROLES, m.contrato(ref).consultarRoles());
        } else denegada(m.contrato(ref));
        assertEquals(privilegios, m.observar().privilegios());
        assertEquals(FixtureCu18.esperada(), FixtureCu18.configuracion(m.contrato(m.abrir("a02"))));
    }

    @ParameterizedTest(name = "AU-07 A {0} ns")
    @ValueSource(longs = {-1, 0, 1})
    void au07VidaAbsoluta(long borde) {
        var m = new Montaje();
        String ref = m.abrir("a01");
        var contrato = m.contrato(ref);
        for (int minuto = 29; minuto <= 464; minuto += 29) {
            m.nanos.set(Duration.ofMinutes(minuto).toNanos());
            assertEquals(FixtureCu18.USUARIOS, contrato.consultarUsuarios());
        }
        m.nanos.set(Duration.ofMinutes(479).toNanos());
        m.reloj.fecha = m.reloj.fecha.minus(Duration.ofDays(10));
        assertEquals(FixtureCu18.USUARIOS, contrato.consultarUsuarios());
        m.reloj.fecha = m.reloj.fecha.plus(Duration.ofDays(100));
        m.nanos.set(A + borde);
        if (borde < 0) assertEquals(FixtureCu18.USUARIOS, contrato.consultarUsuarios());
        else denegada(contrato);
        assertEquals(FixtureCu18.esperada(), FixtureCu18.configuracion(m.contrato(m.abrir("a02"))));
    }

    enum Actividad { CONSULTA, CAMBIO, REPETICION, AUTORIZACION, DOMINIO, ENTRADA, REVISION, FALLO }

    @ParameterizedTest(name = "AU-08 {0}")
    @EnumSource(Actividad.class)
    void au08ActividadAdministrativa(Actividad caso) {
        var m = new Montaje();
        String actor = m.abrir(caso == Actividad.AUTORIZACION ? "p01" : "a01");
        String paciente = m.abrir("p02");
        var contrato = m.contrato(actor);
        var antes = m.observar();
        m.nanos.set(I - 1);
        switch (caso) {
            case CONSULTA -> assertEquals(FixtureCu18.ROLES, contrato.consultarRoles());
            case CAMBIO -> {
                var resultado = contrato.retirarPermiso(PACIENTE, CU01_CONSULTAR_CITAS, 0);
                assertEquals(CAMBIO_APLICADO, resultado.estado());
                assertEquals(1L, resultado.perfil().revision());
                assertFalse(resultado.perfil().permisos().contains(CU01_CONSULTAR_CITAS));
            }
            case REPETICION -> {
                var resultado = contrato.concederPermiso(PACIENTE, CU01_CONSULTAR_CITAS, 0);
                assertEquals(SIN_CAMBIO, resultado.estado());
                assertEquals(FixtureCu18.perfil(PACIENTE), resultado.perfil());
            }
            default -> {
                CodigoErrorRolesPermisos codigo = switch (caso) {
                    case AUTORIZACION -> ACCESO_DENEGADO;
                    case DOMINIO -> CAMBIO_NO_PERMITIDO;
                    case ENTRADA -> ENTRADA_INVALIDA;
                    case REVISION -> CONFLICTO;
                    case FALLO -> FALLO_PERSISTENCIA;
                    default -> throw new AssertionError(caso);
                };
                if (caso == Actividad.FALLO) m.reloj.fallar = true;
                assertEquals(codigo, assertThrows(ErrorRolesPermisos.class, () -> {
                    switch (caso) {
                        case DOMINIO -> contrato.retirarPermiso(ADMINISTRADOR, CU18_GESTIONAR, 0);
                        case ENTRADA -> contrato.retirarPermiso(null, CU01_CONSULTAR_CITAS, 0);
                        case REVISION -> contrato.retirarPermiso(PACIENTE, CU01_CONSULTAR_CITAS, 1);
                        default -> contrato.retirarPermiso(PACIENTE, CU01_CONSULTAR_CITAS, 0);
                    }
                }).codigo());
                assertEquals(antes, m.observar());
            }
        }
        boolean renueva = caso == Actividad.CONSULTA || caso == Actividad.CAMBIO || caso == Actividad.REPETICION;
        var despues = m.observar();
        if (caso != Actividad.CAMBIO) {
            assertEquals(antes.privilegios(), despues.privilegios());
            assertEquals(antes.sesiones().keySet(), despues.sesiones().keySet());
            assertEquals(List.of(), m.citas(paciente).consultarCitas()); // antes del límite, testigo distinto
        } else {
            errorCitas(m.citas(paciente), CodigoErrorAccesoCitas.SESION_INVALIDA);
            assertEquals(antes.privilegios().porId(), despues.privilegios().porId());
        }
        m.nanos.set(I);
        if (renueva) assertEquals(FixtureCu18.ROLES, contrato.consultarRoles());
        else if (caso == Actividad.AUTORIZACION) errorCitas(m.citas(actor), CodigoErrorAccesoCitas.SESION_INVALIDA);
        else denegada(contrato);
        var observador = m.contrato(m.abrir("a02"));
        assertEquals(FixtureCu18.USUARIOS, observador.consultarUsuarios());
        var perfil = observador.consultarPermisosRol(PACIENTE);
        assertEquals(caso == Actividad.CAMBIO ? 1L : 0L, perfil.revision());
        assertEquals(caso != Actividad.CAMBIO, perfil.permisos().contains(CU01_CONSULTAR_CITAS));
    }

    @ParameterizedTest(name = "AU-09 desbordamiento {0} ns")
    @ValueSource(longs = {-1, 0})
    void au09CruceContador(long borde) {
        var m = new Montaje();
        m.nanos.set(Long.MAX_VALUE - 1);
        String ref = m.abrir("a01");
        m.nanos.addAndGet(I + borde);
        assertTrue(m.nanos.get() < 0);
        if (borde < 0) assertEquals(FixtureCu18.ROLES, m.contrato(ref).consultarRoles());
        else denegada(m.contrato(ref));
    }
}
