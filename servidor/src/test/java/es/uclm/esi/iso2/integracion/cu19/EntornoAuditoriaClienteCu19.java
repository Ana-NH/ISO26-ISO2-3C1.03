package es.uclm.esi.iso2.integracion.cu19;

import java.io.IOException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.SemillaSeguridad.Identidad;

final class EntornoAuditoriaClienteCu19 implements AutoCloseable {
    static final String CLAVE = "clave-cu19";
    static final String ADMIN = "00000000-0000-0000-0000-000000000001";
    static final String OBSERVADOR = "00000000-0000-0000-0000-000000000002";
    static final Instant INSTANTE = Instant.parse("2026-03-20T12:34:56.123456789Z");

    final AtomicBoolean fallarReloj = new AtomicBoolean();
    final AtomicReference<Retencion> retenerSiguiente = new AtomicReference<>();
    final AtomicReference<String> referenciaRoles = new AtomicReference<>();
    final AtomicReference<String> referenciaAuditoria = new AtomicReference<>();
    final AtomicInteger aperturasCliente = new AtomicInteger();
    final AtomicInteger consultasCliente = new AtomicInteger();
    final BlockingQueue<String> cierresCliente = new LinkedBlockingQueue<>();
    final AtomicReference<CodigoErrorAuditoria> ultimoError = new AtomicReference<>();
    final ComposicionCitasAdministrativas.ConAuditoria servidor;

    EntornoAuditoriaClienteCu19() {
        var reloj = Clock.fixed(INSTANTE, ZoneOffset.UTC);
        Clock relojAuditoria = new Clock() {
            @Override public ZoneId getZone() { return reloj.getZone(); }
            @Override public Clock withZone(ZoneId zona) { return reloj.withZone(zona); }
            @Override public Instant instant() {
                if (fallarReloj.getAndSet(false)) {
                    throw new IllegalStateException("Fallo sintético del reloj de auditoría");
                }
                return reloj.instant();
            }
        };
        var semilla = new SemillaSeguridad(List.of(
                new Identidad(ADMIN, "Administración sintética", "a01", true, true, Rol.ADMINISTRADOR, null, null, false),
                new Identidad(OBSERVADOR, "Observación sintética", "a02", true, true, Rol.ADMINISTRADOR, null, null, false)));
        servidor = ComposicionCitasAdministrativas.enMemoriaConAuditoria(
                (login, clave) -> CLAVE.equals(clave) && List.of("a01", "a02").contains(login)
                        ? Rol.ADMINISTRADOR : null,
                semilla, new DirectorioMedicoCu09(Map.of()), codigo -> Optional.empty(),
                new CatalogoImagenesSinteticas(Map.of()), ref -> { throw new IOException("Sin imágenes"); },
                reloj, relojAuditoria, Duration.ofMinutes(1));
    }

    String abrirObservador() {
        return servidor.sesiones().abrirSesion("a02", CLAVE).orElseThrow().referencia();
    }

    AplicacionCliente aplicar() {
        GestionSesiones sesiones = new GestionSesiones() {
            @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
                aperturasCliente.incrementAndGet();
                return servidor.sesiones().abrirSesion(dni, clave);
            }
            @Override public void cerrarSesion(String referencia) {
                servidor.sesiones().cerrarSesion(referencia);
                cierresCliente.add(referencia);
            }
        };
        return AplicacionCliente.conAuditoria(sesiones, servidor::citasPaciente, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                ref -> {
                    referenciaRoles.set(ref);
                    return servidor.rolesPermisos(ref);
                },
                ref -> {
                    referenciaAuditoria.set(ref);
                    GestionAuditoria real = servidor.auditoria(ref);
                    return () -> {
                        consultasCliente.incrementAndGet();
                        var retencion = retenerSiguiente.getAndSet(null);
                        try {
                            var eventos = real.consultarEventos();
                            if (retencion != null) {
                                retencion.retener();
                            }
                            return eventos;
                        } catch (ErrorAuditoria error) {
                            ultimoError.set(error.codigo());
                            throw error;
                        } finally {
                            if (retencion != null) {
                                retencion.finFisico.countDown();
                            }
                        }
                    };
                });
    }

    @Override public void close() {
        servidor.close();
    }

    static final class Retencion implements AutoCloseable {
        final CountDownLatch retenida = new CountDownLatch(1);
        final CountDownLatch finFisico = new CountDownLatch(1);
        private final CountDownLatch liberar = new CountDownLatch(1);

        private void retener() {
            retenida.countDown();
            long limite = System.nanoTime() + TimeUnit.MINUTES.toNanos(2);
            boolean interrumpida = false;
            try {
                while (true) {
                    try {
                        if (!liberar.await(Math.max(0, limite - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                            throw new IllegalStateException("Plazo agotado en la retención");
                        }
                        return;
                    } catch (InterruptedException cancelacionLocal) {
                        interrumpida = true;
                    }
                }
            } finally {
                if (interrumpida) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        @Override public void close() {
            liberar.countDown();
        }
    }
}
