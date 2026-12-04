package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCitasPaciente.P;
import static org.junit.jupiter.api.Assertions.*;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadPaciente.Principal;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;

class ServicioSesionesTest {

    private static final String DNI = "12345678A";
    private static final String CLAVE = "paciente123";
    private static final Duration INACTIVIDAD = Duration.ofMinutes(30);
    private static final Duration VIDA = Duration.ofHours(8);
    private final RelojMutable reloj = new RelojMutable();
    private final AtomicLong nanoTiempo = new AtomicLong();
    private final ServicioSesiones sesiones = crearServicio(INACTIVIDAD, VIDA);

    @Test
    void ses01ReutilizaLaAutenticacionDeCu00() {
        var invocaciones = new AtomicInteger();
        var proveedor = new ProveedorSSOMock();
        var servicio = new ServicioSesiones(new AutenticacionSSOService((dni, contrasena) -> {
            invocaciones.incrementAndGet();
            if ("fallo SSO".equals(dni)) {
                throw new IllegalStateException("Proveedor indisponible");
            }
            return proveedor.autenticar(dni, contrasena);
        }));
        assertThrows(IllegalArgumentException.class, () -> servicio.abrirSesion(" ", CLAVE));
        assertThrows(IllegalArgumentException.class, () -> servicio.abrirSesion(DNI, null));
        assertEquals(0, invocaciones.get());
        assertTrue(servicio.abrirSesion(DNI, "incorrecta").isEmpty());
        assertEquals(1, invocaciones.get());
        assertThrows(IllegalStateException.class, () -> servicio.abrirSesion("fallo SSO", CLAVE));
        assertEquals(2, invocaciones.get());
        assertEquals(Rol.PACIENTE, servicio.abrirSesion(DNI, CLAVE).orElseThrow().rol());
        assertEquals(3, invocaciones.get());
    }

    @Test
    void ses02EmiteReferenciasOpacasDistintasAsociadasAlPrincipalVerificado() {
        var primera = sesiones.abrirSesion(DNI, CLAVE).orElseThrow();
        var segunda = sesiones.abrirSesion(DNI, CLAVE).orElseThrow();
        var medico = sesiones.abrirSesion("87654321B", "medico123").orElseThrow();
        assertNotEquals(primera.referencia(), segunda.referencia());
        assertNotEquals(primera.referencia(), medico.referencia());
        assertNotEquals(segunda.referencia(), medico.referencia());
        for (var sesion : List.of(primera, segunda, medico)) {
            assertEquals(32, Base64.getUrlDecoder().decode(sesion.referencia()).length);
            assertFalse(sesion.toString().contains(sesion.referencia()));
        }
        assertEquals(Rol.PACIENTE, primera.rol());
        assertEquals(Rol.MEDICO, medico.rol());
        assertEquals(Optional.of(new Principal(DNI, Rol.PACIENTE)), sesiones.admitirPaciente(primera.referencia()));
        assertEquals(Optional.of(new Principal(DNI, Rol.PACIENTE)), sesiones.admitirPaciente(segunda.referencia()));
    }

    @Test
    void ses03DeniegaReferenciasNulasMalFormadasDesconocidasYAlteradas() {
        var composicion = componer(sesiones);
        String valida = abrirPaciente();
        char primera = valida.charAt(0) == 'A' ? 'B' : 'A';
        String alterada = primera + valida.substring(1);
        String otraInstancia = crearServicio(INACTIVIDAD, VIDA)
                .abrirSesion(DNI, CLAVE).orElseThrow().referencia();

        comprobarDenegacion(composicion.citasPaciente(null));
        comprobarDenegacion(composicion.citasPaciente("inválida"));
        comprobarDenegacion(composicion.citasPaciente(otraInstancia));
        comprobarDenegacion(composicion.citasPaciente(alterada));
        assertTrue(composicion.citasPaciente(valida).consultarCitas().isEmpty());
    }

    static Stream<Arguments> limites() {
        return Stream.of(false, true).flatMap(absoluto -> Stream.of(-1, 0, 1)
                .map(nanos -> Arguments.of(absoluto, nanos)));
    }

    @ParameterizedTest(name = "SES-04 absoluto={0}, diferencia (ns)={1}")
    @MethodSource("limites")
    void ses04AplicaAmbosLimitesTemporales(boolean absoluto, int nanos) {
        var paciente = componer(sesiones).citasPaciente(abrirPaciente());
        if (absoluto) {
            for (int i = 0; i < 31; i++) {
                avanzarTiempo(Duration.ofMinutes(15));
                assertTrue(paciente.consultarCitas().isEmpty());
            }
            avanzarTiempo(Duration.ofMinutes(15).plusNanos(nanos));
        } else {
            avanzarTiempo(INACTIVIDAD.plusNanos(nanos));
        }
        if (nanos < 0) {
            assertTrue(paciente.consultarCitas().isEmpty());
        } else {
            comprobarDenegacion(paciente);
        }
    }

    @Test
    void ses05RenuevaLaActividadYAdmitePlazosConfigurados() {
        var configurada = crearServicio(Duration.ofMinutes(2), Duration.ofMinutes(10));
        var paciente = componer(configurada).citasPaciente(configurada.abrirSesion(DNI, CLAVE).orElseThrow().referencia());
        avanzarTiempo(Duration.ofMinutes(1));
        assertTrue(paciente.consultarCitas().isEmpty());
        avanzarTiempo(Duration.ofMinutes(1).plusSeconds(59));
        assertTrue(paciente.consultarCitas().isEmpty());
        avanzarTiempo(Duration.ofMinutes(2));
        comprobarDenegacion(paciente);
        reloj.avanzar(Duration.ofSeconds(-1));
        comprobarDenegacion(paciente);
    }

    @Test
    void ses06CerrarRevocaLaReferenciaInclusoEnElContratoYaObtenido() {
        var composicion = componer(sesiones);
        String referencia = abrirPaciente();
        var antiguo = composicion.citasPaciente(referencia);
        var otraSesion = composicion.citasPaciente(abrirPaciente());
        assertTrue(antiguo.consultarCitas().isEmpty());

        composicion.sesiones().cerrarSesion(referencia);
        composicion.sesiones().cerrarSesion(referencia);
        composicion.sesiones().cerrarSesion(null);
        comprobarDenegacion(antiguo);
        comprobarDenegacion(composicion.citasPaciente(referencia));
        assertTrue(otraSesion.consultarCitas().isEmpty());
    }

    static Stream<Arguments> rolesNoPacientes() {
        return Stream.of(
                Arguments.of("87654321B", "medico123", Rol.MEDICO),
                Arguments.of("11223344C", "administrativo123", Rol.ADMINISTRATIVO),
                Arguments.of("44332211D", "administrador123", Rol.ADMINISTRADOR));
    }

    @ParameterizedTest(name = "SES-07 deniega rol {2}")
    @MethodSource("rolesNoPacientes")
    void ses07DeniegaRolesNoPacientesAunqueLasCredencialesSeanValidas(String dni, String clave, Rol rol) {
        var composicion = componer(sesiones);
        var sesion = composicion.sesiones().abrirSesion(dni, clave).orElseThrow();
        assertEquals(rol, sesion.rol());
        comprobarDenegacion(composicion.citasPaciente(sesion.referencia()));
    }

    @ParameterizedTest(name = "SES-08 revocación en curso={0}")
    @ValueSource(booleans = {false, true})
    void ses08SoloTerminaLaOperacionAdmitidaAntesDeExpirarORevocar(boolean revocar) throws Exception {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, true).getIdCita();
        var autenticacion = new AutenticacionSSOService((dni, clave) ->
                P.equals(dni) && CLAVE.equals(clave) ? Rol.PACIENTE : null);
        var registro = new ServicioSesiones(autenticacion, reloj, nanoTiempo::get, new SecureRandom(),
                INACTIVIDAD, VIDA);
        String referencia = registro.abrirSesion(P, CLAVE).orElseThrow().referencia();
        var contrato = new CitasPacienteAdaptador(entorno.paciente, () -> registro.admitirPaciente(referencia));
        var escribiendo = new CountDownLatch(1);
        var continuar = new CountDownLatch(1);
        entorno.escritura.pausaEnCita = () -> {
            escribiendo.countDown();
            try {
                assertTrue(continuar.await(15, TimeUnit.SECONDS));
            } catch (InterruptedException fallo) {
                Thread.currentThread().interrupt();
                throw new AssertionError(fallo);
            }
        };

        var ejecutor = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory());
        try {
            var admitida = ejecutor.submit(() -> contrato.confirmarCita(id));
            assertTrue(escribiendo.await(5, TimeUnit.SECONDS));

            var denegada = ejecutor.submit(() -> {
                if (revocar) {
                    registro.cerrarSesion(referencia);
                } else {
                    avanzarTiempo(INACTIVIDAD);
                }
                comprobarDenegacion(contrato);
            });
            denegada.get(5, TimeUnit.SECONDS);
            assertFalse(admitida.isDone());
            continuar.countDown();
            assertTrue(admitida.get(5, TimeUnit.SECONDS));
            assertEquals(EstadoCita.CONFIRMADA, entorno.citas.buscarPorId(id).getEstado());
        } finally {
            continuar.countDown();
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    static Stream<Arguments> plazosConSaltosDePared() {
        return Stream.of(false, true).flatMap(absoluto -> Stream.of(-1, 1)
                .map(dias -> Arguments.of(absoluto, dias)));
    }

    @ParameterizedTest(name = "SES-10 absoluto={0}, salto de pared (días)={1}")
    @MethodSource("plazosConSaltosDePared")
    void ses10ExpiraEnElLimiteMonotonicoConRelojDeParedAlterado(boolean absoluto, int dias) {
        var paciente = componer(sesiones).citasPaciente(abrirPaciente());
        reloj.avanzar(Duration.ofDays(dias));
        assertTrue(paciente.consultarCitas().isEmpty());

        if (absoluto) {
            for (int i = 0; i < 31; i++) {
                avanzarTiempo(Duration.ofMinutes(15));
                assertTrue(paciente.consultarCitas().isEmpty());
            }
            avanzarTiempo(Duration.ofMinutes(15).minusNanos(1));
        } else {
            avanzarTiempo(INACTIVIDAD.minusNanos(1));
        }
        assertTrue(paciente.consultarCitas().isEmpty());
        // La consulta anterior renueva la inactividad. Para comprobar ese límite,
        // debe transcurrir el plazo completo desde la nueva última actividad.
        avanzarTiempo(absoluto ? Duration.ofNanos(1) : INACTIVIDAD);
        comprobarDenegacion(paciente);
    }

    @ParameterizedTest(name = "SES-11 salto de pared tras revocación (días)={0}")
    @ValueSource(ints = {-1, 1})
    void ses11NoRecuperaUnaReferenciaRevocadaTrasUnSaltoDePared(int dias) {
        var composicion = componer(sesiones);
        String referencia = abrirPaciente();
        var paciente = composicion.citasPaciente(referencia);
        assertTrue(paciente.consultarCitas().isEmpty());
        composicion.sesiones().cerrarSesion(referencia);
        reloj.avanzar(Duration.ofDays(dias));
        comprobarDenegacion(paciente);
        comprobarDenegacion(composicion.citasPaciente(referencia));
    }

    @Test
    void ses12AplicaElLimiteAlCruzarElMaximoDelContador() {
        nanoTiempo.set(Long.MAX_VALUE - 1);
        var configurada = crearServicio(Duration.ofNanos(3), Duration.ofNanos(3));
        var paciente = componer(configurada).citasPaciente(configurada.abrirSesion(DNI, CLAVE).orElseThrow().referencia());
        avanzarTiempo(Duration.ofNanos(2));
        assertEquals(Long.MIN_VALUE, nanoTiempo.get());
        assertTrue(paciente.consultarCitas().isEmpty());
        avanzarTiempo(Duration.ofNanos(1));
        comprobarDenegacion(paciente);
    }

    @Test
    void ses13RechazaPlazosQueNoCabenEnNanosegundos() {
        Duration excesivo = Duration.ofNanos(Long.MAX_VALUE).plusNanos(1);
        assertThrows(IllegalArgumentException.class, () -> crearServicio(excesivo, VIDA));
        assertThrows(IllegalArgumentException.class, () -> crearServicio(INACTIVIDAD, excesivo));
    }

    private void avanzarTiempo(Duration duracion) {
        nanoTiempo.addAndGet(duracion.toNanos());
    }

    private String abrirPaciente() {
        return sesiones.abrirSesion(DNI, CLAVE).orElseThrow().referencia();
    }

    private static void comprobarDenegacion(CitasPaciente contrato) {
        assertAll(
                () -> assertThrows(SecurityException.class, contrato::consultarCitas),
                () -> assertThrows(SecurityException.class, () -> contrato.confirmarCita(null)),
                () -> assertThrows(SecurityException.class, () -> contrato.solicitarCambioCita(null, null)),
                () -> assertThrows(SecurityException.class, () -> contrato.cancelarCita(null)));
    }

    private static ComposicionCitasAdministrativas.ConCitasPaciente componer(ServicioSesiones registro) {
        return ComposicionCitasAdministrativas.enMemoriaConCitasPaciente(() -> Optional.of("M"), "RX"::equals,
                registro);
    }

    private ServicioSesiones crearServicio(Duration inactividad, Duration vida) {
        return new ServicioSesiones(new AutenticacionSSOService(new ProveedorSSOMock()), reloj, nanoTiempo::get,
                new SecureRandom(),
                inactividad, vida);
    }

    private static final class RelojMutable extends Clock {
        private final AtomicReference<Instant> instante;
        private final ZoneId zona;

        RelojMutable() {
            this(new AtomicReference<>(Instant.parse("2026-12-04T00:00:00Z")), ZoneOffset.UTC);
        }

        private RelojMutable(AtomicReference<Instant> instante, ZoneId zona) {
            this.instante = instante;
            this.zona = zona;
        }

        void avanzar(Duration salto) {
            instante.updateAndGet(actual -> actual.plus(salto));
        }

        @Override public ZoneId getZone() {
            return zona;
        }

        @Override public Clock withZone(ZoneId otraZona) {
            return new RelojMutable(instante, otraZona);
        }

        @Override public Instant instant() {
            return instante.get();
        }
    }
}
