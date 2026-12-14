package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasConPausaCu16;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioCitasConPausaCu16;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Cancelacion;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Espera;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Informe;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos.Ocupacion;

class CoherenciaInformesCu16Test {
    private static final List<Espera> FECHAS_DISPONIBLES = List.of(new Espera(Prioridad.ORDINARIO, 1, 1, 1, 0));
    private static final Informe ANTES_DE_CANCELAR =
            new Informe(List.of(new Ocupacion("MED-001", 0, 1, 0)), FECHAS_DISPONIBLES, List.of());
    private static final Informe DESPUES_DE_CANCELAR = new Informe(List.of(new Ocupacion("MED-001", 1, 0, 0)),
            FECHAS_DISPONIBLES, List.of(new Cancelacion("RADIOGRAFIA", 1)));

    @Test
    void cp16EsperaLaCancelacionCoordinadaAntesDeLeer() throws Exception {
        // Preparar
        var citas = new RepositorioCitasConPausaCu16();
        var agendas = new RepositorioAgendasMedicos();
        var altas = ComposicionClinicaPrueba.crear(citas, agendas);
        var informe = new ServicioInformesOperativos(altas.operaciones, new RepositorioPruebasRealizadas());
        var cancelacion = new FutureTask<>(() -> altas.operaciones.cancelarAdministrativa(altas.idCita));
        var consulta = new FutureTask<>(informe::generarInforme);
        Thread escritor = Thread.ofPlatform().daemon().start(cancelacion);

        // Ejecutar
        try {
            assertTrue(citas.esperarCancelacionGuardada(), "La cita debe estar cancelada con el hueco aún ocupado");
            Thread lector = Thread.ofPlatform().daemon().start(consulta);

            // Comprobar que la lectura espera al escritor en el primer monitor del flujo.
            ThreadInfo bloqueo = esperarBloqueo(lector);
            assertNotNull(bloqueo.getLockInfo());
            assertEquals(System.identityHashCode(agendas), bloqueo.getLockInfo().getIdentityHashCode());
            assertEquals(escritor.threadId(), bloqueo.getLockOwnerId());
        } finally {
            citas.liberarEscritura();
        }

        cancelacion.get(5, TimeUnit.SECONDS);
        assertEquals(DESPUES_DE_CANCELAR, consulta.get(5, TimeUnit.SECONDS));
    }

    @Test
    void cp16ImpideMezclarHuecosAnterioresConCitasPosterioresALaCancelacion() throws Exception {
        // Preparar
        var agendas = new RepositorioAgendasConPausaCu16();
        var altas = ComposicionClinicaPrueba.crear(new RepositorioCitas(), agendas);
        var informe = new ServicioInformesOperativos(altas.operaciones, new RepositorioPruebasRealizadas());
        var consulta = new FutureTask<>(informe::generarInforme);
        var cancelacion = new FutureTask<>(() -> altas.operaciones.cancelarAdministrativa(altas.idCita));

        // Ejecutar
        Thread lector = Thread.ofPlatform().daemon().start(consulta);
        try {
            assertTrue(agendas.esperarHuecosCapturados(), "El informe debe copiar los huecos antes de cancelar.");
            Thread escritor = Thread.ofPlatform().daemon().start(cancelacion);
            esperarCancelacionTerminadaOBloqueada(cancelacion, escritor, lector, agendas);
        } finally {
            agendas.liberarLectura();
        }

        // Comprobar
        var instantanea = consulta.get(5, TimeUnit.SECONDS);
        cancelacion.get(5, TimeUnit.SECONDS);
        assertEquals(ANTES_DE_CANCELAR, instantanea,
                "La consulta no debe mezclar el hueco ocupado con una cancelación posterior a su captura.");
        assertEquals(DESPUES_DE_CANCELAR, informe.generarInforme());
    }

    private static void esperarCancelacionTerminadaOBloqueada(FutureTask<?> cancelacion, Thread escritor,
            Thread lector, RepositorioAgendasMedicos agendas) throws InterruptedException {
        var hilos = ManagementFactory.getThreadMXBean();
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            if (cancelacion.isDone()) {
                return;
            }
            var estado = hilos.getThreadInfo(escritor.threadId());
            if (estado != null && estado.getThreadState() == Thread.State.BLOCKED
                    && estado.getLockOwnerId() == lector.threadId()
                    && estado.getLockInfo().getIdentityHashCode() == System.identityHashCode(agendas)) {
                return;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("La cancelación no terminó ni llegó a disputar el monitor de agendas.");
    }

    private static ThreadInfo esperarBloqueo(Thread lector) throws InterruptedException {
        var hilos = ManagementFactory.getThreadMXBean();
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            var estado = hilos.getThreadInfo(lector.threadId());
            if (estado == null || estado.getThreadState() == Thread.State.BLOCKED) {
                assertNotNull(estado, "El informe terminó mientras la escritura estaba a medias.");
                return estado;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("El informe no llegó a esperar en el monitor de agendas.");
    }

    private record ComposicionClinicaPrueba(OperacionesCitas operaciones, String idCita) {
        static ComposicionClinicaPrueba crear(RepositorioCitas citas, RepositorioAgendasMedicos agendas) {
            var solicitudes = new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "RADIOGRAFIA"::equals);
            var operaciones = new OperacionesCitas(citas, solicitudes, agendas);
            var solicitud = new SolicitudPrueba("SOL-16", "PAC-16", "MED-001", "RADIOGRAFIA",
                    "Indicación ficticia", "Justificación ficticia", Prioridad.ORDINARIO);
            solicitud.setEstado(SolicitudPrueba.CITADA);
            solicitudes.guardar(solicitud);
            var dia = LocalDate.of(2030, 4, 16);
            var hora = LocalTime.of(8, 0);
            var hueco = new HuecoAgenda("H-16", "MED-001", dia, hora, hora.plusMinutes(15));
            hueco.setEstado(es.uclm.esi.iso2.modelo.EstadoHueco.OCUPADO);
            hueco.setIdCitaAsociada("C-16");
            agendas.guardar(hueco);
            citas.guardar(new es.uclm.esi.iso2.Cita("C-16", "PAC-16", dia.atTime(hora),
                    "RADIOGRAFIA", "SOL-16", "H-16"));
            return new ComposicionClinicaPrueba(operaciones, "C-16");
        }
    }
}
