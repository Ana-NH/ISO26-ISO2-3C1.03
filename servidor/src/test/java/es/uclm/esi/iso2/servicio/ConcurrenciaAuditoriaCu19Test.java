package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.persistencia.*;

class ConcurrenciaAuditoriaCu19Test {
    @ParameterizedTest(name = "S-09 cambio-rol={0}") @ValueSource(booleans = {true, false})
    void falloAntesDePublicarCu18(boolean rol) {
        var m = new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio());
        var a = m.abrir("a01");
        var testigo = m.roles(m.abrir("a02"));
        m.abrir("p01");
        var usuarios = testigo.consultarUsuarios();
        var perfil = testigo.consultarPermisosRol(PACIENTE);
        long base = m.registro.corte();
        var antes = m.observar();
        m.relojSesion.fallar.set(true);
        var fallo = assertThrows(ErrorRolesPermisos.class, () -> {
            if (rol) m.roles(a).cambiarRolUsuario(id(11), MEDICO, 0);
            else m.roles(a).retirarPermiso(PACIENTE, PermisoFuncional.CU01_GESTIONAR_CITAS, 0);
        });
        assertEquals(CodigoErrorRolesPermisos.FALLO_PERSISTENCIA, fallo.codigo());
        assertEquals(antes, m.observar());
        m.registro.comprobar(base, hecho(rol ? CU18_CAMBIAR_ROL : CU18_RETIRAR_PERMISO, 1, ADMINISTRADOR,
                rol ? USUARIO : PERMISO_ROL, null, null, FALLO, SIN_EFECTO, MotivoAuditoria.FALLO_TECNICO));
        assertEquals(usuarios, testigo.consultarUsuarios());
        assertEquals(perfil, testigo.consultarPermisosRol(PACIENTE));
    }

    @ParameterizedTest(name = "PW-01 {0}/{1}")
    @CsvSource({"abrir,reloj","abrir,anexo","cerrar,reloj","cerrar,anexo","rol,reloj","rol,anexo",
        "informe,reloj","informe,anexo"})
    void falloPosconfirmacion(String operacion, String fallo) {
        var informes = "informe".equals(operacion) ? new AuditoriaInformesCu19Test.Entorno(null) : null;
        var m = informes == null ? new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio()) : informes.seguridad;
        var a = m.abrir("a01");
        var p = "rol".equals(operacion) ? m.abrir("p01") : null;
        long base = m.registro.corte();
        int intentos = m.registro.intentos.get();
        int lecturasReloj = m.relojAuditoria.lecturas.get();
        int sesiones = m.observar().sesiones().size();
        if ("reloj".equals(fallo)) m.relojAuditoria.fallar.set(true);
        else m.registro.antesDeAnexar = h -> { throw new IllegalStateException("anexado de prueba"); };
        switch (operacion) {
            case "abrir" -> {
                var nueva = m.abrir("a02");
                assertTrue(m.sesiones.admitir(nueva, ADMINISTRADOR, Set.of()).admitida());
                assertEquals(sesiones + 1, m.observar().sesiones().size());
            }
            case "cerrar" -> {
                m.sesiones.cerrarSesion(a);
                assertEquals(sesiones - 1, m.observar().sesiones().size());
                assertFalse(m.sesiones.admitir(a, ADMINISTRADOR, Set.of()).admitida());
            }
            case "rol" -> {
                var cambio = m.roles(a).cambiarRolUsuario(id(11), MEDICO, 0);
                assertEquals(EstadoModificacion.CAMBIO_APLICADO, cambio.estado());
                assertEquals(1, cambio.usuario().revision());
                assertEquals(1, m.observar().privilegios().usuario(id(11)).orElseThrow().revision());
                assertFalse(m.sesiones.admitir(p, PACIENTE, Set.of()).admitida());
            }
            case "informe" -> {
                var dto = informes.crear();
                assertEquals(dto.idInforme(), informes.informes.buscar(informes.prueba).orElseThrow().id());
                assertEquals(1, informes.informes.publicaciones);
            }
            default -> throw new AssertionError(operacion);
        }
        m.registro.comprobar(base);
        assertEquals("reloj".equals(fallo) ? 0 : 1, m.registro.intentos.get() - intentos);
        assertEquals(1, m.relojAuditoria.lecturas.get() - lecturasReloj);
        assertEquals(new EstadoAuditoria(1, 0), m.auditoria.estado());
    }

    @ParameterizedTest(name = "CF-01/{0}") @ValueSource(strings = {"rol", "emision"})
    void anexoFueraDeMonitores(String variante) {
        assertTimeout(Duration.ofSeconds(15), () -> {
            boolean rol = "rol".equals(variante);
            var seguimiento = rol ? null : new AuditoriaSeguimientoCu19Test.Entorno();
            var m = rol ? new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio()) : seguimiento.seguridad;
            var a = m.abrir("a01");
            var b = m.abrir("a02");
            long base = m.registro.corte();
            var op = rol ? CU18_CAMBIAR_ROL : CU07_EMITIR_SOLICITUD;
            var anexando = new CountDownLatch(1);
            var liberar = new CountDownLatch(1);
            m.registro.antesDeAnexar = h -> {
                if (h.operacion() == op) { anexando.countDown(); esperar(liberar); }
            };
            var ejecutor = Executors.newFixedThreadPool(2);
            try {
                Future<?> pendiente = rol
                        ? ejecutor.submit(() -> m.roles(a).cambiarRolUsuario(id(11), MEDICO, 0))
                        : ejecutor.submit(() -> seguimiento.prescribir(AuditoriaSeguimientoCu19Test.HOY));
                esperar(anexando);
                assertFalse(pendiente.isDone());
                if (rol) {
                    var observar = ejecutor.submit(() -> m.roles(b).consultarUsuarios());
                    var usuario = observar.get(5, TimeUnit.SECONDS).stream().filter(u -> u.idUsuario().equals(id(11)))
                            .findFirst().orElseThrow();
                    assertEquals(MEDICO, usuario.rol());
                    assertEquals(1, usuario.revision());
                    liberar.countDown();
                    assertEquals(EstadoModificacion.CAMBIO_APLICADO, ((ResultadoRolUsuarioDto) pendiente.get(5, TimeUnit.SECONDS)).estado());
                    m.registro.comprobar(base, hecho(CU18_CONSULTAR_USUARIOS, 2, ADMINISTRADOR, USUARIO,
                            null, null, EXITO, NO_APLICA, null), hecho(op, 1, ADMINISTRADOR, USUARIO,
                            id(11), null, EXITO, CONFIRMADO, null));
                } else {
                    var observar = ejecutor.submit(() -> {
                        synchronized (seguimiento.solicitudes) {
                            return seguimiento.solicitudes.consultarPendientes();
                        }
                    });
                    var solicitudes = observar.get(5, TimeUnit.SECONDS);
                    assertEquals(1, solicitudes.size());
                    liberar.countDown();
                    String plan = (String) pendiente.get(5, TimeUnit.SECONDS);
                    String id = AuditoriaSeguimientoCu19Test.idSolicitud(plan);
                    assertEquals(id, solicitudes.getFirst().getIdSolicitud());
                    m.registro.comprobar(base, AuditoriaSeguimientoCu19Test.emision(id, plan, EXITO, CONFIRMADO, null),
                            AuditoriaSeguimientoCu19Test.alta(21, MEDICO, plan, EXITO, CONFIRMADO, null));
                }
            } finally {
                liberar.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }

    @Test @DisplayName("CF-02")
    void revocacionDuranteAcceso() {
        assertTimeout(Duration.ofSeconds(15), () -> {
            var dentro = new CountDownLatch(1);
            var liberar = new CountDownLatch(1);
            var repo = new RepositorioCitas() {
                @Override public List<Cita> consultarPorPaciente(String dni) {
                    dentro.countDown();
                    esperar(liberar);
                    return super.consultarPorPaciente(dni);
                }
            };
            var solicitudes = new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), c -> false);
            var dominio = new GestionCitasPacienteService(new OperacionesCitas(repo, solicitudes, new RepositorioAgendasMedicos()));
            var m = new MontajeAuditoriaCu19(true, true, dominio);
            var p = m.abrir("p01");
            var a = m.abrir("a01");
            long base = m.registro.corte();
            var ejecutor = Executors.newFixedThreadPool(2);
            try {
                var admitida = ejecutor.submit(m.citas(p)::consultarCitas);
                esperar(dentro);
                var revocar = ejecutor.submit(() -> m.roles(a).cambiarRolUsuario(id(11), MEDICO, 0));
                assertEquals(EstadoModificacion.CAMBIO_APLICADO, revocar.get(5, TimeUnit.SECONDS).estado());
                assertEquals(CodigoErrorAccesoCitas.SESION_INVALIDA,
                        assertThrows(ErrorAccesoCitas.class, m.citas(p)::consultarCitas).codigo());
                assertFalse(admitida.isDone());
                liberar.countDown();
                assertTrue(admitida.get(5, TimeUnit.SECONDS).isEmpty());
                m.registro.comprobar(base, hecho(CU18_CAMBIAR_ROL, 1, ADMINISTRADOR, USUARIO, id(11), null,
                        EXITO, CONFIRMADO, null), hecho(CU01_CONSULTAR_CITAS, null, null, CITA, null, null,
                        RECHAZO, NO_APLICA, MotivoAuditoria.ACCESO_DENEGADO),
                        hecho(CU01_CONSULTAR_CITAS, 11, PACIENTE, CITA, null, null, EXITO, NO_APLICA, null));
                assertEquals(List.of(base + 1, base + 2, base + 3), m.registro.real.instantanea().stream()
                        .filter(e -> e.secuencia() > base).map(e -> e.secuencia()).toList());
            } finally {
                liberar.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }
}
