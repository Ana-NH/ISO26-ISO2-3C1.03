package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.NO_APLICA;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.CU19_CONSULTAR_EVENTOS;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.REGISTRO_AUDITORIA;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.modelo.HechoAuditoria;

class ConsultaAuditoriaCu19Test {
    private static MontajeAuditoriaCu19 montaje(boolean permiso) {
        return new MontajeAuditoriaCu19(permiso, false, FixtureCu18.dominioVacio());
    }

    private static HechoAuditoria evento(Integer cuenta, Rol rol, ResultadoAuditoria resultado, MotivoAuditoria motivo) {
        return hecho(CU19_CONSULTAR_EVENTOS, cuenta, rol, REGISTRO_AUDITORIA, null, null, resultado, NO_APLICA, motivo);
    }

    private static void error(CodigoErrorAuditoria codigo, GestionAuditoria consulta) {
        var fallo = assertThrows(ErrorAuditoria.class, consulta::consultarEventos);
        assertEquals(codigo, fallo.codigo());
        assertEquals(codigo.name(), fallo.getMessage());
        assertNull(fallo.getCause());
    }

    @ParameterizedTest(name = "AU-01/{0} {1}")
    @CsvSource({"1,administrador", "2,paciente", "3,medico", "4,administrativo", "5,sin-permiso",
        "6,inexistente", "7,nula", "8,malformada", "9,inactiva", "10,vida-absoluta", "11,revocada",
        "12,fallo-monotono", "13,fallo-renovacion", "14,identidad-incoherente"})
    void decisionConsulta(int variante, String descripcion) {
        var m = montaje(variante != 5);
        var ref = m.abrir(switch (variante) {
            case 2 -> "p01"; case 3 -> "m01"; case 4 -> "t01"; default -> "a01";
        });
        String consultada = switch (variante) {
            case 6 -> "A".repeat(43); case 7 -> null; case 8 -> "mal formada"; default -> ref;
        };
        m.nanos.set(1);
        switch (variante) {
            case 9 -> m.nanos.set(MontajeAuditoriaCu19.INACTIVIDAD.toNanos());
            case 10 -> llevarAlBordeDeVida(m, ref, 0);
            case 11 -> m.sesiones.cerrarSesion(ref);
            case 12 -> m.monotono = () -> { throw new IllegalStateException("fuente sintética"); };
            case 13 -> m.relojSesion.fallar.set(true);
            case 14 -> m.invalidarIdentidad(1);
            default -> { }
        }
        var antes = m.observar().sesiones();
        boolean admite = variante == 1;
        boolean tecnico = variante == 12 || variante == 13;
        Integer cuenta = switch (variante) {
            case 1, 5, 13 -> 1; case 2 -> 11; case 3 -> 21; case 4 -> 31; default -> null;
        };
        Rol rol = switch (variante) {
            case 1, 5, 13 -> ADMINISTRADOR; case 2 -> PACIENTE; case 3 -> MEDICO; case 4 -> ADMINISTRATIVO;
            default -> null;
        };
        if (admite) assertEquals(List.of(), m.consulta(consultada).consultarEventos());
        else error(tecnico ? CodigoErrorAuditoria.ADMISION_NO_DISPONIBLE : CodigoErrorAuditoria.ACCESO_DENEGADO,
                m.consulta(consultada));
        assertEquals(admite ? 1 : 0, m.registro.lecturas.get());
        assertEquals(1, m.registro.intentos.get());
        if (admite) assertEquals(1, m.observar().sesiones().get(ServicioSesiones.claveDe(ref)).ultimaActividadNanos());
        else assertEquals(antes, m.observar().sesiones());
        m.registro.comprobar(0, evento(cuenta, rol, admite ? EXITO : tecnico ? FALLO : RECHAZO,
                admite ? null : tecnico ? MotivoAuditoria.FALLO_TECNICO : MotivoAuditoria.ACCESO_DENEGADO));
    }

    private static void llevarAlBordeDeVida(MontajeAuditoriaCu19 m, String ref, long delta) {
        long paso = Duration.ofSeconds(8).toNanos();
        for (int i = 1; i <= 3; i++) {
            m.nanos.set(i * paso);
            assertTrue(m.sesiones.admitir(ref, ADMINISTRADOR, Set.of()).admitida());
        }
        m.nanos.set(MontajeAuditoriaCu19.VIDA.toNanos() + delta);
    }

    @ParameterizedTest(name = "AU-02 {0} delta={1} ns")
    @CsvSource({"inactividad,-1","inactividad,0","inactividad,1","vida,-1","vida,0","vida,1"})
    void bordesDeVigencia(String criterio, long delta) {
        var m = montaje(true);
        var ref = m.abrir("a01");
        if ("vida".equals(criterio)) llevarAlBordeDeVida(m, ref, delta);
        else m.nanos.set(MontajeAuditoriaCu19.INACTIVIDAD.toNanos() + delta);
        var antes = m.observar().sesiones();
        if (delta < 0) {
            assertEquals(List.of(), m.consulta(ref).consultarEventos());
            assertEquals(m.nanos.get(), m.observar().sesiones().get(ServicioSesiones.claveDe(ref)).ultimaActividadNanos());
            m.registro.comprobar(0, evento(1, ADMINISTRADOR, EXITO, null));
        } else {
            error(CodigoErrorAuditoria.ACCESO_DENEGADO, m.consulta(ref));
            assertEquals(antes, m.observar().sesiones());
            m.registro.comprobar(0, evento(null, null, RECHAZO, MotivoAuditoria.ACCESO_DENEGADO));
        }
        assertEquals(delta < 0 ? 1 : 0, m.registro.lecturas.get());
        assertEquals(1, m.registro.intentos.get());
    }

    @ParameterizedTest(name = "Q-01 prefijo={0}")
    @ValueSource(ints = {0, 3})
    void ordenEntregaYVista(int previos) {
        assertTimeout(Duration.ofSeconds(15), () -> {
            var m = montaje(true);
            var ref = m.abrir("a01");
            for (int i = 0; i < previos; i++) m.registro.real.anexar(evento(2, ADMINISTRADOR, EXITO, null));
            var traza = new ConcurrentLinkedQueue<String>();
            var dentro = new CountDownLatch(1);
            var salir = new CountDownLatch(1);
            m.monotono = () -> { traza.add("admitir"); return 0; };
            m.registro.leer = () -> { traza.add("leer"); return m.registro.real.instantanea(); };
            m.registro.antesDeAnexar = h -> { traza.add("anexar"); dentro.countDown(); esperar(salir); };
            var ejecutor = Executors.newSingleThreadExecutor();
            try {
                var pendiente = ejecutor.submit(() -> {
                    var vista = m.consulta(ref).consultarEventos();
                    traza.add("entregar");
                    return vista;
                });
                esperar(dentro);
                assertFalse(pendiente.isDone());
                assertEquals(List.of("admitir", "leer", "anexar"), List.copyOf(traza));
                salir.countDown();
                var vista = pendiente.get(5, TimeUnit.SECONDS);
                assertEquals(previos, vista.size());
                assertThrows(UnsupportedOperationException.class, () -> vista.add(null));
                assertEquals(List.of("admitir", "leer", "anexar", "entregar"), List.copyOf(traza));
                var segunda = m.consulta(ref).consultarEventos();
                assertEquals(vista, segunda.subList(0, previos));
                assertEquals(previos + 1, segunda.getLast().secuencia());
                assertEquals(id(1), segunda.getLast().idActor());
                assertEquals(2, m.registro.lecturas.get());
                assertEquals(2, m.registro.intentos.get());
                m.registro.comprobar(previos, evento(1, ADMINISTRADOR, EXITO, null), evento(1, ADMINISTRADOR, EXITO, null));
            } finally {
                salir.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }

    @ParameterizedTest(name = "Q-02/{0}")
    @ValueSource(strings = {"L", "P", "A", "C", "R", "LA", "TA"})
    void erroresYPrecedencia(String variante) {
        var m = montaje(true);
        var ref = m.abrir("a01");
        if (variante.startsWith("L")) m.registro.leer = () -> { throw new IllegalStateException("lectura sintética"); };
        if ("P".equals(variante)) m.registro.leer = () -> Collections.singletonList(null);
        if (Set.of("A", "R", "LA", "TA").contains(variante)) {
            m.registro.antesDeAnexar = h -> { throw new IllegalStateException("anexado sintético"); };
        }
        if ("C".equals(variante)) m.relojAuditoria.fallar.set(true);
        if ("TA".equals(variante)) m.monotono = () -> { throw new IllegalStateException("admisión sintética"); };
        boolean leer = !Set.of("R", "TA").contains(variante);
        boolean fallaLectura = Set.of("L", "P", "LA").contains(variante);
        boolean publica = Set.of("L", "P").contains(variante);
        var codigo = switch (variante) {
            case "R" -> CodigoErrorAuditoria.ACCESO_DENEGADO;
            case "TA" -> CodigoErrorAuditoria.ADMISION_NO_DISPONIBLE;
            case "L", "P", "LA" -> CodigoErrorAuditoria.LECTURA_NO_DISPONIBLE;
            default -> CodigoErrorAuditoria.REGISTRO_NO_DISPONIBLE;
        };
        error(codigo, m.consulta("R".equals(variante) ? null : ref));
        assertEquals(leer ? 1 : 0, m.registro.lecturas.get());
        assertEquals("C".equals(variante) ? 0 : 1, m.registro.intentos.get());
        assertEquals(1, m.relojAuditoria.lecturas.get());
        assertEquals(new EstadoAuditoria(publica ? 0 : 1, fallaLectura ? 1 : 0), m.auditoria.estado());
        if (publica) m.registro.comprobar(0, evento(1, ADMINISTRADOR, FALLO, MotivoAuditoria.LECTURA_NO_DISPONIBLE));
        else m.registro.comprobar(0);
    }

    @Test
    @DisplayName("Q-03 consultasEnParalelo")
    void consultasEnParalelo() {
        assertTimeout(Duration.ofSeconds(15), () -> {
            var m = montaje(true);
            var a = m.abrir("a01");
            var b = m.abrir("a02");
            m.registro.real.anexar(evento(1, ADMINISTRADOR, EXITO, null));
            var lecturas = new CountDownLatch(2);
            var anexados = new CountDownLatch(2);
            var liberar = new CountDownLatch(1);
            m.registro.leer = () -> {
                var vista = m.registro.real.instantanea();
                lecturas.countDown();
                esperar(lecturas);
                return vista;
            };
            m.registro.antesDeAnexar = h -> { anexados.countDown(); esperar(liberar); };
            var ejecutor = Executors.newFixedThreadPool(2);
            try {
                var primera = ejecutor.submit(m.consulta(a)::consultarEventos);
                var segunda = ejecutor.submit(m.consulta(b)::consultarEventos);
                esperar(anexados);
                assertFalse(primera.isDone());
                assertFalse(segunda.isDone());
                liberar.countDown();
                var prefijo = primera.get(5, TimeUnit.SECONDS);
                assertEquals(prefijo, segunda.get(5, TimeUnit.SECONDS));
                assertEquals(1, prefijo.size());
                var tercera = m.consulta(a).consultarEventos();
                assertEquals(List.of(1L, 2L, 3L), tercera.stream().map(EventoAuditoriaDto::secuencia).toList());
                assertEquals(Set.of(evento(1, ADMINISTRADOR, EXITO, null), evento(2, ADMINISTRADOR, EXITO, null)),
                        Set.copyOf(m.registro.despues(1).subList(0, 2)));
                assertEquals(3, m.registro.intentos.get());
                assertEquals(3, m.registro.lecturas.get());
                m.registro.comprobar(3, evento(1, ADMINISTRADOR, EXITO, null));
            } finally {
                liberar.countDown();
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }
}
