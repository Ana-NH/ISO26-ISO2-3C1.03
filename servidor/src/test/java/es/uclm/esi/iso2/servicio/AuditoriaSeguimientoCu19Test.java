package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.contratos.CertezaEfectoAuditoria.*;
import static es.uclm.esi.iso2.contratos.OperacionAuditoria.*;
import static es.uclm.esi.iso2.contratos.ResultadoAuditoria.*;
import static es.uclm.esi.iso2.contratos.TipoObjetoAuditoria.*;
import static es.uclm.esi.iso2.servicio.ApoyoAuditoriaCu19.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.contratos.*;
import es.uclm.esi.iso2.controlador.PrescripcionSeguimientoAdaptador;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

class AuditoriaSeguimientoCu19Test {
    static final LocalDate HOY = LocalDate.of(2026, 3, 20);
    static final String DNI = "DP01";
    static final String MEDICO = "PM01";
    static final String TIPO = "SEG-CU19";

    static final class Entorno {
        final MontajeAuditoriaCu19 seguridad = new MontajeAuditoriaCu19(true, true, FixtureCu18.dominioVacio());
        final Registro registro = seguridad.registro;
        final Reloj clinico = new Reloj();
        final Planes planes = new Planes();
        final Solicitudes solicitudes;
        final ServicioSolicitudesMedico servicioSolicitudes;
        final ServicioSeguimientoPeriodico seguimiento;
        final String medico = seguridad.abrir("m01");
        final RepositorioPacientes pacientes = new RepositorioPacientes();

        Entorno() {
            new GestionPacientesAdministrativoImpl(pacientes).darAltaPaciente(DNI, "Paciente", "Sintético",
                    LocalDate.of(1990, 1, 1), "600000001", "cu19@example.test");
            solicitudes = new Solicitudes(pacientes);
            servicioSolicitudes = new ServicioSolicitudesMedico(solicitudes);
            seguimiento = new ServicioSeguimientoPeriodico(planes, solicitudes, clinico, servicioSolicitudes,
                    seguridad.auditoria, seguridad.relojAuditoria);
        }

        GestionSeguimientoPeriodico contrato(String ref, boolean acreditar) {
            return new PrescripcionSeguimientoAdaptador(seguimiento, seguridad.sesiones,
                    login -> acreditar && "m01".equals(login) ? Optional.of(MEDICO) : Optional.empty(),
                    ref, seguridad.auditoria, seguridad.relojAuditoria);
        }

        String prescribir(LocalDate fecha) { return contrato(medico, true).prescribirSeguimientoPeriodico(datos(TIPO, fecha)).idPrescripcion(); }
        PrescripcionSeguimiento registrar(Consumer<ServicioSeguimientoPeriodico.FaseRegistro> observar) {
            return seguimiento.registrarPrescripcion(DNI, MEDICO, TIPO, "indicación", "justificación",
                    Prioridad.ORDINARIO, HOY.plusDays(1), 1, UnidadPeriodicidad.DIAS, 1, observar);
        }
    }

    private static final class Planes extends RepositorioPrescripcionesSeguimiento {
        int fallo;
        @Override public synchronized void guardar(PrescripcionSeguimiento plan) {
            if (fallo == 1) throw new IllegalStateException("antes de guardar");
            super.guardar(plan);
            if (fallo == 2) throw new IllegalStateException("después de guardar");
        }
    }

    static final class Solicitudes extends RepositorioSolicitudesEnMemoria {
        int fallo;
        int guardados;
        int consultasCatalogo;
        int fallarCatalogoEn;
        String idAsignado;

        Solicitudes(RepositorioPacientes pacientes) { super(pacientes, TIPO::equals); }

        @Override public boolean existeTipoPrueba(String codigo) {
            if (++consultasCatalogo == fallarCatalogoEn) throw new IllegalStateException("catálogo averiado");
            return super.existeTipoPrueba(codigo);
        }

        @Override public synchronized SolicitudPrueba guardar(SolicitudPrueba solicitud) {
            guardados++;
            if (fallo == 1) throw new IllegalStateException("antes de guardar solicitud");
            if (idAsignado != null) {
                solicitud = new SolicitudPrueba(solicitud);
                solicitud.setIdSolicitud(idAsignado);
            }
            var guardada = super.guardar(solicitud);
            if (fallo == 2) throw new IllegalStateException("después de guardar solicitud");
            return guardada;
        }
    }

    private static DatosPrescripcionSeguimientoDto datos(String tipo, LocalDate fecha) {
        return new DatosPrescripcionSeguimientoDto(DNI, tipo, "indicación", "justificación", PrioridadDto.ORDINARIO,
                fecha, 1, UnidadPeriodicidadDto.DIAS, 1);
    }

    static HechoAuditoria alta(Integer cuenta, Rol rol, String plan, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, MotivoAuditoria motivo) {
        return hecho(CU07_PRESCRIBIR, cuenta, rol, PRESCRIPCION, plan, null, resultado, certeza, motivo);
    }

    static HechoAuditoria emision(String objeto, String relacionado, ResultadoAuditoria resultado,
            CertezaEfectoAuditoria certeza, MotivoAuditoria motivo) {
        return hecho(CU07_EMITIR_SOLICITUD, null, null, SOLICITUD, objeto, relacionado, resultado, certeza, motivo);
    }

    static String idSolicitud(String plan) { return "SOL-SEG-" + plan + "-1"; }

    @ParameterizedTest(name = "SE-01/{0}") @ValueSource(strings = {"nulo","fecha","tipo","paciente","referencia","vinculo"})
    void invalidaOSinMedico(String caso) {
        var e = new Entorno();
        String ref = switch (caso) {
            case "nulo", "referencia" -> "A".repeat(43);
            case "paciente" -> e.seguridad.abrir("p01");
            default -> e.medico;
        };
        var entrada = switch (caso) {
            case "nulo" -> null;
            case "fecha" -> datos(TIPO, HOY.minusDays(1));
            case "tipo" -> datos("Inexistente", HOY);
            default -> datos(TIPO, HOY);
        };
        long base = e.registro.corte();
        boolean invalida = Set.of("nulo","fecha","tipo").contains(caso);
        var contrato = e.contrato(ref, !"vinculo".equals(caso));
        if (invalida) assertThrows(IllegalArgumentException.class, () -> contrato.prescribirSeguimientoPeriodico(entrada));
        else assertThrows(SecurityException.class, () -> contrato.prescribirSeguimientoPeriodico(entrada));
        assertTrue(e.planes.consultarTodas().isEmpty());
        assertTrue(e.solicitudes.consultarPendientes().isEmpty());
        Integer id = switch (caso) {
            case "nulo", "referencia" -> null; case "paciente" -> 11; default -> 21;
        };
        Rol rol = switch (caso) {
            case "nulo", "referencia" -> null; case "paciente" -> Rol.PACIENTE; default -> Rol.MEDICO;
        };
        e.registro.comprobar(base, alta(id, rol, null, RECHAZO, SIN_EFECTO,
                invalida ? MotivoAuditoria.ENTRADA_INVALIDA : MotivoAuditoria.ACCESO_DENEGADO));
    }

    @ParameterizedTest(name = "SE-02/{0}") @ValueSource(ints = {0, 1, 2})
    void fronteraGuardadoPlan(int fallo) {
        var e = new Entorno();
        var gemelo = new Entorno();
        for (var escenario : List.of(e, gemelo)) {
            escenario.planes.fallo = fallo;
            if (fallo == 0) escenario.solicitudes.fallarCatalogoEn = 1;
        }
        var fases = new ArrayList<ServicioSeguimientoPeriodico.FaseRegistro>();
        assertThrows(IllegalStateException.class, () -> gemelo.registrar(fases::add));
        assertEquals(fallo == 0 ? List.of() : List.of(ServicioSeguimientoPeriodico.FaseRegistro.ESCRITURA_INICIADA), fases);
        long base = e.registro.corte();
        assertThrows(IllegalStateException.class, () -> e.prescribir(HOY.plusDays(1)));
        assertEquals(fallo == 2 ? 1 : 0, e.planes.consultarTodas().size());
        assertEquals(0, e.solicitudes.guardados);
        e.registro.comprobar(base, alta(21, Rol.MEDICO, null, FALLO, fallo == 0 ? SIN_EFECTO : INCIERTO,
                MotivoAuditoria.FALLO_TECNICO));
    }

    @Test @DisplayName("SE-03")
    void emisionProgramadaYRecuperada() {
        var e = new Entorno();
        var plan = e.prescribir(HOY.plusDays(1));
        e.seguridad.sesiones.cerrarSesion(e.medico);
        e.clinico.ahora.set(INSTANTE.plus(Duration.ofDays(1)));
        long base = e.registro.corte();
        var publicada = new CountDownLatch(1);
        e.registro.publicado = evento -> publicada.countDown();
        try (var programa = new ProgramadorSeguimientoPeriodico(e.seguimiento, Duration.ofMillis(20))) {
            programa.iniciar();
            esperar(publicada);
        }
        e.seguimiento.procesarOcurrenciasPendientes();
        assertCreacionUnica(e, plan, base);
    }

    @Test @DisplayName("SE-04")
    void emisionConcurrente() {
        assertTimeout(Duration.ofSeconds(15), () -> {
            var e = new Entorno();
            var plan = e.prescribir(HOY.plusDays(1));
            e.clinico.ahora.set(INSTANTE.plus(Duration.ofDays(1)));
            long base = e.registro.corte();
            var arranque = new CyclicBarrier(2);
            var ejecutor = Executors.newFixedThreadPool(2);
            Callable<Void> llamada = () -> {
                arranque.await(5, TimeUnit.SECONDS);
                e.seguimiento.procesarOcurrenciasPendientes();
                return null;
            };
            try {
                var a = ejecutor.submit(llamada);
                var b = ejecutor.submit(llamada);
                a.get(5, TimeUnit.SECONDS);
                b.get(5, TimeUnit.SECONDS);
                assertCreacionUnica(e, plan, base);
            } finally {
                ejecutor.shutdownNow();
                assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
            }
        });
    }

    private static void assertCreacionUnica(Entorno e, String plan, long base) {
        assertEquals(1, e.solicitudes.guardados);
        assertEquals(1, e.solicitudes.consultarPendientes().size());
        assertNotNull(e.solicitudes.buscarPorId(idSolicitud(plan)));
        assertNotNull(e.planes.buscarPorId(plan));
        e.registro.comprobar(base, emision(idSolicitud(plan), plan, EXITO, CONFIRMADO, null));
    }

    @ParameterizedTest(name = "SE-05/{0}") @ValueSource(ints = {0, 1, 2})
    void falloYReintentoDeEmision(int fallo) {
        var e = new Entorno();
        if (fallo == 0) e.solicitudes.fallarCatalogoEn = 2;
        else e.solicitudes.fallo = fallo;
        long base = e.registro.corte();
        var plan = e.prescribir(HOY);
        e.registro.comprobar(base, emision(null, plan, FALLO, fallo == 0 ? SIN_EFECTO : INCIERTO, MotivoAuditoria.FALLO_TECNICO),
                alta(21, Rol.MEDICO, plan, EXITO, CONFIRMADO, null));
        assertEquals(fallo == 2, e.solicitudes.buscarPorId(idSolicitud(plan)) != null);
        long siguiente = e.registro.corte();
        e.solicitudes.fallo = 0;
        e.seguimiento.procesarOcurrenciasPendientes();
        e.seguimiento.procesarOcurrenciasPendientes();
        if (fallo == 2) e.registro.comprobar(siguiente);
        else e.registro.comprobar(siguiente, emision(idSolicitud(plan), plan, EXITO, CONFIRMADO, null));
        assertEquals(1, e.solicitudes.consultarPendientes().size());
        assertNotNull(e.solicitudes.buscarPorId(idSolicitud(plan)));
    }

    @Test @DisplayName("SE-06")
    void perdidaDeAnexadoDeCreacion() {
        var e = new Entorno();
        e.registro.antesDeAnexar = h -> {
            if (h.operacion() == CU07_EMITIR_SOLICITUD) throw new IllegalStateException("anexado de emisión");
        };
        long base = e.registro.corte();
        int intentos = e.registro.intentos.get();
        var plan = e.prescribir(HOY);
        assertNotNull(e.solicitudes.buscarPorId(idSolicitud(plan)));
        assertEquals(2, e.registro.intentos.get() - intentos);
        assertEquals(new EstadoAuditoria(1, 0), e.seguridad.auditoria.estado());
        e.registro.comprobar(base, alta(21, Rol.MEDICO, plan, EXITO, CONFIRMADO, null));
        e.seguimiento.procesarOcurrenciasPendientes();
        assertEquals(2, e.registro.intentos.get() - intentos);
        assertEquals(1, e.solicitudes.guardados);
    }

    @Test @DisplayName("SE-07")
    void decisionSolicitud() {
        var e = new Entorno();
        var fases = new java.util.concurrent.atomic.AtomicInteger();
        var servicio = e.servicioSolicitudes;
        var primera = servicio.registrarORecuperarConResultado("SOL-CU19", DNI, MEDICO, TIPO, "i", "j",
                Prioridad.ORDINARIO, fases::incrementAndGet);
        var repetida = servicio.registrarORecuperarConResultado("SOL-CU19", DNI, MEDICO, TIPO, "i", "j",
                Prioridad.ORDINARIO, fases::incrementAndGet);
        var sinObservador = servicio.registrarORecuperarConResultado("SOL-CU19", DNI, MEDICO, TIPO, "i", "j", Prioridad.ORDINARIO);
        var historica = servicio.registrarORecuperarSolicitud("SOL-CU19", DNI, MEDICO, TIPO, "i", "j", Prioridad.ORDINARIO);
        assertTrue(primera.creada());
        assertFalse(repetida.creada());
        assertFalse(sinObservador.creada());
        for (var solicitud : List.of(primera.solicitud(), repetida.solicitud(), sinObservador.solicitud(), historica)) {
            assertEquals(List.of("SOL-CU19", DNI, MEDICO, TIPO, "i", "j", Prioridad.ORDINARIO),
                    List.of(solicitud.getIdSolicitud(), solicitud.getDniPaciente(), solicitud.getIdMedico(),
                            solicitud.getCodigoTipoPrueba(), solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                            solicitud.getPrioridad()));
        }
        assertEquals(1, fases.get());
        assertEquals(1, e.solicitudes.guardados);
    }

    @ParameterizedTest(name = "SE-08 D-01/{0}")
    @ValueSource(strings = {"validos", "objeto-invalido", "relacionado-invalido", "ambos-invalidos", "fallo-preescritura"})
    void identificadoresOpcionalesEmision(String variante) {
        var e = new Entorno();
        String plan = switch (variante) {
            case "validos" -> "PLAN-01";
            case "objeto-invalido" -> "A".repeat(128);
            default -> "PLAN invalido";
        };
        boolean fallo = "fallo-preescritura".equals(variante);
        if (fallo) e.solicitudes.fallarCatalogoEn = 1;
        if ("relacionado-invalido".equals(variante)) e.solicitudes.idAsignado = "SOL-VALIDA";
        String persistido = e.solicitudes.idAsignado == null ? idSolicitud(plan) : e.solicitudes.idAsignado;
        e.planes.guardar(new PrescripcionSeguimiento(plan, DNI, MEDICO, TIPO, "i", "j", Prioridad.ORDINARIO,
                HOY, 1, UnidadPeriodicidad.DIAS, 1));
        long base = e.registro.corte();
        e.seguimiento.procesarOcurrenciasPendientes();
        assertEquals(new EstadoAuditoria(0, 0), e.seguridad.auditoria.estado());
        assertEquals(plan, e.planes.buscarPorId(plan).getIdPrescripcion());
        if (fallo) {
            assertTrue(e.solicitudes.consultarPendientes().isEmpty());
            e.registro.comprobar(base, emision(null, null, FALLO, SIN_EFECTO, MotivoAuditoria.FALLO_TECNICO));
        } else {
            assertEquals(persistido, e.solicitudes.buscarPorId(persistido).getIdSolicitud());
            assertEquals(1, e.solicitudes.consultarPendientes().size());
            e.registro.comprobar(base, emision(Set.of("validos","relacionado-invalido").contains(variante) ? persistido : null,
                    Set.of("validos","objeto-invalido").contains(variante) ? plan : null, EXITO, CONFIRMADO, null));
        }
    }
}
