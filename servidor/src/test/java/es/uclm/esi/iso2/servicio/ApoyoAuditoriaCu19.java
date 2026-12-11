package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

/** Datos sintéticos y observación compartida entre las pruebas de CU19. */
public final class ApoyoAuditoriaCu19 {
    public static final Instant INSTANTE = Instant.parse("2026-03-20T09:00:00Z");
    public static final String CLAVE = "clave-sintetica-CU19";

    private ApoyoAuditoriaCu19() { }

    public static String id(int numero) {
        return "00000000-0000-0000-0000-%012d".formatted(numero);
    }

    public static String abrir(GestionSesiones sesiones, String login) {
        return sesiones.abrirSesion(login, CLAVE).orElseThrow().referencia();
    }

    public static void esperar(CountDownLatch puerta) {
        try {
            assertTrue(puerta.await(5, TimeUnit.SECONDS), "No se alcanzó la fase esperada");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    public static HechoAuditoria hecho(OperacionAuditoria operacion, Integer cuenta, Rol rol,
            TipoObjetoAuditoria tipo, String objeto, String relacionado, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, MotivoAuditoria motivo) {
        var origen = cuenta != null ? OrigenAuditoria.USUARIO
                : operacion == OperacionAuditoria.CU07_EMITIR_SOLICITUD ? OrigenAuditoria.SISTEMA
                        : OrigenAuditoria.DESCONOCIDO;
        return new HechoAuditoria(INSTANTE, operacion, origen, cuenta == null ? null : id(cuenta), rol,
                tipo, objeto, relacionado, resultado, certeza, motivo);
    }


    public static void comprobarCierreSinSesionVigente(boolean caducada) {
        var m = new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio());
        var ref = m.abrir("a01");
        if (caducada) m.nanos.set(MontajeAuditoriaCu19.INACTIVIDAD.toNanos());
        else m.sesiones.cerrarSesion(ref);
        long base = m.registro.corte();
        m.sesiones.cerrarSesion(ref);
        m.registro.comprobar(base, hecho(OperacionAuditoria.CU00_CERRAR_SESION, null, null, TipoObjetoAuditoria.SESION,
                null, null, caducada ? ResultadoAuditoria.EXITO : ResultadoAuditoria.SIN_CAMBIO,
                caducada ? CertezaEfectoAuditoria.CONFIRMADO : CertezaEfectoAuditoria.SIN_EFECTO, null));
        assertTrue(m.observar().sesiones().isEmpty());
        if (caducada) {
            m.sesiones.cerrarSesion(ref);
            m.registro.comprobar(base + 1, hecho(OperacionAuditoria.CU00_CERRAR_SESION, null, null,
                    TipoObjetoAuditoria.SESION, null, null, ResultadoAuditoria.SIN_CAMBIO, CertezaEfectoAuditoria.SIN_EFECTO, null));
        }
    }

    public static void comprobarAperturaRechazada(String variante) {
        var proveedor = MontajeAuditoriaCu19.proveedor();
        var averia = new IllegalStateException("fallo-sintetico-SSO");
        var m = new MontajeAuditoriaCu19(true, true, dominioCitasVacio(), (login, clave) -> {
            if ("averia".equals(variante) && "a01".equals(login)) throw averia;
            return proveedor.autenticar(login, clave);
        });
        boolean tecnico = "averia".equals(variante);
        if (tecnico) assertSame(averia, assertThrows(IllegalStateException.class, () -> m.sesiones.abrirSesion("a01", CLAVE)));
        else assertTrue(m.sesiones.abrirSesion("login".equals(variante) ? "desconocido" : "a01",
                "clave".equals(variante) ? "incorrecta" : CLAVE).isEmpty());
        assertTrue(m.observar().sesiones().isEmpty());
        m.registro.comprobar(0, hecho(OperacionAuditoria.CU00_ABRIR_SESION, null, null, TipoObjetoAuditoria.SESION,
                null, null, tecnico ? ResultadoAuditoria.FALLO : ResultadoAuditoria.RECHAZO, CertezaEfectoAuditoria.SIN_EFECTO,
                tecnico ? MotivoAuditoria.FALLO_TECNICO : MotivoAuditoria.ACCESO_DENEGADO));
    }

    public static void comprobarDenegacionCitasSinRenovacion(boolean medico, boolean gestion) {
        var m = new MontajeAuditoriaCu19(true, true, dominioCitasVacio());
        if (!medico) {
            var admin = m.roles(m.abrir("a01"));
            admin.retirarPermiso(Rol.PACIENTE, gestion ? PermisoFuncional.CU01_GESTIONAR_CITAS
                    : PermisoFuncional.CU01_CONSULTAR_CITAS, 0);
        }
        var ref = m.abrir(medico ? "m01" : "p01");
        var antes = m.observar().sesiones();
        m.nanos.set(1);
        var contrato = m.citas(ref);
        var error = assertThrows(ErrorAccesoCitas.class, () -> {
            if (gestion) contrato.confirmarCita("CITA-TESTIGO"); else contrato.consultarCitas();
        });
        assertEquals(CodigoErrorAccesoCitas.ACCESO_DENEGADO, error.codigo());
        assertEquals(antes, m.observar().sesiones());
    }

    private static GestionCitasPacienteService dominioCitasVacio() {
        var solicitudes = new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), tipo -> false);
        return new GestionCitasPacienteService(new OperacionesCitas(new RepositorioCitas(),
                solicitudes, new RepositorioAgendasMedicos()));
    }
    public static final class Reloj extends Clock {
        public final AtomicReference<Instant> ahora = new AtomicReference<>(INSTANTE);
        public final AtomicBoolean fallar = new AtomicBoolean();
        public final AtomicInteger lecturas = new AtomicInteger();

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return fixed(ahora.get(), zona); }
        @Override public Instant instant() {
            lecturas.incrementAndGet();
            if (fallar.getAndSet(false)) throw new IllegalStateException("reloj-sintetico");
            return ahora.get();
        }
    }

    public static final class Registro implements RepositorioEventosAuditoria {
        public final RepositorioEventosAuditoriaEnMemoria real = new RepositorioEventosAuditoriaEnMemoria();
        public final AtomicInteger lecturas = new AtomicInteger();
        public final AtomicInteger intentos = new AtomicInteger();
        public Consumer<HechoAuditoria> antesDeAnexar = hecho -> { };
        public Consumer<EventoAuditoria> publicado = evento -> { };
        public Supplier<List<EventoAuditoria>> leer = real::instantanea;

        @Override public EventoAuditoria anexar(HechoAuditoria hecho) {
            intentos.incrementAndGet();
            antesDeAnexar.accept(hecho);
            var evento = real.anexar(hecho);
            publicado.accept(evento);
            return evento;
        }

        @Override public List<EventoAuditoria> instantanea() {
            lecturas.incrementAndGet();
            return leer.get();
        }

        public long corte() {
            var eventos = real.instantanea();
            return eventos.isEmpty() ? 0 : eventos.getLast().secuencia();
        }

        public List<HechoAuditoria> despues(long corte) {
            return real.instantanea().stream().filter(e -> e.secuencia() > corte).map(EventoAuditoria::hecho).toList();
        }

        public void comprobar(long corte, HechoAuditoria... esperados) {
            assertEquals(List.of(esperados), despues(corte));
        }
    }
}
