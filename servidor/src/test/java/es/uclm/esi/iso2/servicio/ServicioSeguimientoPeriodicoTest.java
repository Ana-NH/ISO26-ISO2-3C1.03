package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.integracion.cu07.EntornoServicioCu07;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

class ServicioSeguimientoPeriodicoTest {
    private final EntornoServicioCu07 entorno = new EntornoServicioCu07();
    private final RepositorioAgendasMedicos agendas = new RepositorioAgendasMedicos();
    private final GestionCitasAdministrativo citas = new GestionCitasAdministrativoImpl(
            new RepositorioCitas(), entorno.solicitudes, entorno.pacientes, agendas);

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "CP-01,DIAS,URGENTE,2027-01-31,2027-02-01,2027-02-02,1",
        "CP-02,DIAS,PREFERENTE,2027-02-01,2027-02-02,2027-02-03,0",
        "CP-03,DIAS,ORDINARIO,2027-01-31,2027-02-01,2027-02-02,1",
        "CP-04,SEMANAS,URGENTE,2027-02-01,2027-02-08,2027-02-15,0",
        "CP-05,SEMANAS,PREFERENTE,2027-01-31,2027-02-07,2027-02-14,1",
        "CP-06,SEMANAS,ORDINARIO,2027-02-01,2027-02-08,2027-02-15,0",
        "CP-07,MESES,URGENTE,2027-01-31,2027-02-28,2027-03-31,1",
        "CP-08,MESES,PREFERENTE,2027-02-01,2027-03-01,2027-04-01,0",
        "CP-09,MESES,ORDINARIO,2027-01-31,2027-02-28,2027-03-31,1"
    })
    void matrizPairwise(String caso, UnidadPeriodicidad unidad, Prioridad prioridad, LocalDate inicio,
            LocalDate segunda, LocalDate tercera, int iniciales) {
        var plan = entorno.servicio.registrarPrescripcion(PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION,
                prioridad, inicio, 1, unidad, 3);
        assertFalse(plan.getIdPrescripcion().isBlank(), caso);
        assertSame(plan, entorno.planes.buscarPorId(plan.getIdPrescripcion()));
        assertEquals(iniciales, solicitudes().size());
        if (iniciales == 1) {
            comprobarSolicitud(plan, 1, prioridad);
        }

        List<LocalDate> fechas = List.of(inicio, segunda, tercera);
        for (int indice = 0; indice < fechas.size(); indice++) {
            LocalDate fecha = fechas.get(indice);
            if (fecha.isAfter(HOY)) {
                entorno.reloj.fijar(fecha.minusDays(1));
                entorno.servicio.procesarOcurrenciasPendientes();
                assertEquals(indice, solicitudes().size());
                assertNull(entorno.solicitudes.buscarPorId(id(plan, indice + 1)));
            }
            entorno.reloj.fijar(fecha);
            entorno.servicio.procesarOcurrenciasPendientes();
            assertEquals(indice + 1, solicitudes().size());
            comprobarSolicitud(plan, indice + 1, prioridad);
        }
        assertEquals(3L, solicitudes().stream().map(SolicitudPrueba::getIdSolicitud).distinct().count());
        assertTrue(citas.consultarCitasPorPaciente(PACIENTE).isEmpty());
    }

    @Test
    void cp24_fechaAnterior() {
        assertThrows(IllegalArgumentException.class, () -> entorno.registrar(HOY.minusDays(1)));
        comprobarSinAltas();
    }

    @ParameterizedTest
    @CsvSource({"00000000T,ECO", "12345678Z,NO-EXISTE"})
    void cp25_referenciasInexistentes(String dni, String tipo) {
        assertThrows(IllegalArgumentException.class, () -> entorno.servicio.registrarPrescripcion(
                dni, MEDICO, tipo, INDICACION, JUSTIFICACION, Prioridad.ORDINARIO, HOY, 1, UnidadPeriodicidad.MESES, 3));
        comprobarSinAltas();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void cp26_dependenciaNula(int indice) {
        assertThrows(NullPointerException.class, () -> new ServicioSeguimientoPeriodico(
                indice == 0 ? null : entorno.planes, indice == 1 ? null : entorno.solicitudes,
                indice == 2 ? null : entorno.reloj, indice == 3 ? null : entorno.medico));
    }

    @Test
    void cp27_recuperaAtrasos() {
        var plan = entorno.registrar(HOY);
        assertEquals(1, solicitudes().size());
        entorno.reloj.fijar(LocalDate.of(2027, 4, 1));
        entorno.servicio.procesarOcurrenciasPendientes();
        assertEquals(List.of(id(plan, 1), id(plan, 2), id(plan, 3)),
                solicitudes().stream().map(SolicitudPrueba::getIdSolicitud).toList());
    }

    @Test
    void cp28_planFuturo() {
        var plan = entorno.registrar(MANANA);
        entorno.servicio.procesarOcurrenciasPendientes();
        entorno.servicio.procesarOcurrenciasPendientes();
        assertTrue(solicitudes().isEmpty());
        assertEquals(List.of(plan), entorno.planes.consultarTodas());
    }

    @Test
    void cp29_idempotencia() {
        entorno.registrar(HOY);
        entorno.reloj.fijar(LocalDate.of(2027, 4, 1));
        entorno.servicio.procesarOcurrenciasPendientes();
        assertEquals(3, solicitudes().size());
        var antes = solicitudes().stream().map(Instantanea::de).toList();
        for (int ronda = 0; ronda < 3; ronda++) {
            entorno.servicio.procesarOcurrenciasPendientes();
        }
        assertEquals(antes, solicitudes().stream().map(Instantanea::de).toList());
    }

    @Test
    void cp30_conservaPrioridadYFecha() {
        String id = id(entorno.registrar(HOY), 1);
        var original = entorno.solicitudes.buscarPorId(id);
        new ServicioListasEspera(entorno.solicitudes, citas).cambiarPrioridad(id, Prioridad.URGENTE);
        entorno.servicio.procesarOcurrenciasPendientes();
        var actual = solicitudes().getFirst();
        assertEquals(1, solicitudes().size());
        assertEquals(id, actual.getIdSolicitud());
        assertEquals(Prioridad.URGENTE, actual.getPrioridad());
        assertEquals(original.getFechaSolicitud(), actual.getFechaSolicitud());
    }

    @Test
    void cp31_conservaEstadoYCancelaSinDuplicar() {
        String id = id(entorno.registrar(HOY), 1);
        crearHueco();
        var cita = citas.asignarCita(id, "H01");
        entorno.servicio.procesarOcurrenciasPendientes();
        comprobarEstadoUnico(id, SolicitudPrueba.CITADA);
        citas.cancelarCita(cita.getIdCita());
        entorno.servicio.procesarOcurrenciasPendientes();
        comprobarEstadoUnico(id, SolicitudPrueba.PENDIENTE_CITACION);
    }

    @Test
    void cp32_revisionesConcurrentes() throws Exception {
        var busquedas = new AtomicInteger();
        var ausencias = new AtomicInteger();
        var intentos = new AtomicInteger();
        var escrituras = new AtomicInteger();
        var repositorio = new RepositorioSolicitudesEnMemoria(entorno.pacientes, TIPO::equals) {
            @Override
            public SolicitudPrueba buscarPorId(String idSolicitud) {
                assertTrue(Thread.holdsLock(this), "La búsqueda debe entrar con el monitor compartido adquirido");
                busquedas.incrementAndGet();
                var encontrada = super.buscarPorId(idSolicitud);
                if (encontrada == null) {
                    ausencias.incrementAndGet();
                }
                return encontrada;
            }

            @Override
            public boolean existePaciente(String dniPaciente) {
                if (ausencias.get() > 0) {
                    assertTrue(Thread.holdsLock(this), "La validación del alta debe mantener el monitor");
                }
                return super.existePaciente(dniPaciente);
            }

            @Override
            public boolean existeTipoPrueba(String codigoTipoPrueba) {
                if (ausencias.get() > 0) {
                    assertTrue(Thread.holdsLock(this), "La validación del alta debe mantener el monitor");
                }
                return super.existeTipoPrueba(codigoTipoPrueba);
            }

            @Override
            public SolicitudPrueba guardar(SolicitudPrueba solicitud) {
                assertTrue(Thread.holdsLock(this), "La escritura debe entrar con el monitor compartido adquirido");
                assertEquals(1, intentos.incrementAndGet(), "Se intentó una segunda escritura");
                var guardada = super.guardar(solicitud);
                escrituras.incrementAndGet();
                return guardada;
            }
        };
        var servicio = new ServicioSeguimientoPeriodico(entorno.planes, repositorio,
                entorno.reloj, new ServicioSolicitudesMedico(repositorio));
        var plan = EntornoServicioCu07.registrar(servicio, MANANA);
        entorno.reloj.fijar(MANANA);
        var barrera = new CyclicBarrier(2);
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Void> revisar = () -> {
                barrera.await(3, TimeUnit.SECONDS);
                servicio.procesarOcurrenciasPendientes();
                return null;
            };
            var primera = ejecutor.submit(revisar);
            var segunda = ejecutor.submit(revisar);
            primera.get(5, TimeUnit.SECONDS);
            segunda.get(5, TimeUnit.SECONDS);
            assertEquals(2, busquedas.get());
            assertEquals(1, ausencias.get());
            assertEquals(1, intentos.get());
            assertEquals(1, escrituras.get());
            var solicitudes = repositorio.consultarPorMedico(MEDICO);
            assertEquals(1, solicitudes.size());
            assertEquals(id(plan, 1), solicitudes.getFirst().getIdSolicitud());
            assertEquals(SolicitudPrueba.PENDIENTE_CITACION, solicitudes.getFirst().getEstado());
        } finally {
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @ParameterizedTest
    @CsvSource({"CP-33,false", "CP-34,true"})
    void fallosAntesYDespuesDeGuardar(String caso, boolean despuesDeGuardar) {
        var solicitudes = new RepositorioSolicitudesEnMemoria(entorno.pacientes, TIPO::equals) {
            private boolean fallar = true;

            @Override
            public synchronized SolicitudPrueba guardar(SolicitudPrueba solicitud) {
                if (fallar) {
                    fallar = false;
                    if (despuesDeGuardar) {
                        super.guardar(solicitud);
                    }
                    throw new IllegalStateException("Fallo de persistencia controlado");
                }
                return super.guardar(solicitud);
            }
        };
        var servicio = new ServicioSeguimientoPeriodico(entorno.planes, solicitudes,
                entorno.reloj, new ServicioSolicitudesMedico(solicitudes));
        var plan = EntornoServicioCu07.registrar(servicio, HOY);
        String id = id(plan, 1);
        assertSame(plan, entorno.planes.buscarPorId(plan.getIdPrescripcion()), caso);
        assertEquals(despuesDeGuardar ? 1 : 0, solicitudes.consultarPorMedico(MEDICO).size());
        var anterior = solicitudes.buscarPorId(id);
        if (despuesDeGuardar) {
            assertNotNull(anterior);
        } else {
            assertNull(anterior);
        }
        servicio.procesarOcurrenciasPendientes();
        assertEquals(1, solicitudes.consultarPorMedico(MEDICO).size());
        var recuperada = solicitudes.buscarPorId(id);
        assertNotNull(recuperada);
        if (despuesDeGuardar) {
            assertEquals(Instantanea.de(anterior), Instantanea.de(recuperada));
        }
        servicio.procesarOcurrenciasPendientes();
        var trasReintento = solicitudes.consultarPorMedico(MEDICO);
        assertEquals(1, trasReintento.size());
        assertEquals(Instantanea.de(recuperada), Instantanea.de(trasReintento.getFirst()));
    }

    @Test
    void cp35_falloDeGuardadoDelPlan() {
        var fallo = new IllegalStateException("Fallo al guardar el plan");
        var planes = new RepositorioPrescripcionesSeguimiento() {
            @Override
            public synchronized void guardar(PrescripcionSeguimiento plan) {
                throw fallo;
            }
        };
        var servicio = new ServicioSeguimientoPeriodico(planes, entorno.solicitudes, entorno.reloj, entorno.medico);
        assertSame(fallo, assertThrows(IllegalStateException.class, () -> EntornoServicioCu07.registrar(servicio, HOY)));
        assertTrue(planes.consultarTodas().isEmpty());
        assertTrue(solicitudes().isEmpty());
    }

    @Test
    void cp36_aislaFalloEntrePlanes() {
        var disponible = new java.util.concurrent.atomic.AtomicBoolean(true);
        var solicitudes = new RepositorioSolicitudesEnMemoria(entorno.pacientes,
                codigo -> TIPO.equals(codigo) || ("RX".equals(codigo) && disponible.get()));
        var servicio = new ServicioSeguimientoPeriodico(entorno.planes, solicitudes,
                entorno.reloj, new ServicioSolicitudesMedico(solicitudes));
        var fallido = servicio.registrarPrescripcion(PACIENTE, MEDICO, "RX", INDICACION, JUSTIFICACION,
                Prioridad.ORDINARIO, MANANA, 1, UnidadPeriodicidad.MESES, 3);
        var correcto = EntornoServicioCu07.registrar(servicio, MANANA);
        disponible.set(false);
        entorno.reloj.fijar(MANANA);
        servicio.procesarOcurrenciasPendientes();
        assertEquals(List.of(id(correcto, 1)), solicitudes.consultarPorMedico(MEDICO).stream()
                .map(SolicitudPrueba::getIdSolicitud).toList());
        disponible.set(true);
        servicio.procesarOcurrenciasPendientes();
        assertNotNull(solicitudes.buscarPorId(id(fallido, 1)));
        assertEquals(2, solicitudes.consultarPorMedico(MEDICO).size());
    }

    @Test
    void cp39_planesIdenticosSonIndependientes() {
        var primero = entorno.registrar(HOY);
        var segundo = entorno.registrar(HOY);
        assertNotEquals(primero.getIdPrescripcion(), segundo.getIdPrescripcion());
        assertEquals(List.of(primero, segundo), entorno.planes.consultarTodas());
        assertEquals(List.of(id(primero, 1), id(segundo, 1)),
                solicitudes().stream().map(SolicitudPrueba::getIdSolicitud).toList());
    }

    @Test
    void cp40_pacienteInactivo() {
        new GestionPacientesAdministrativoImpl(entorno.pacientes).darBajaPaciente(PACIENTE);
        String id = id(entorno.registrar(HOY), 1);
        comprobarEstadoUnico(id, SolicitudPrueba.PENDIENTE_CITACION);
        crearHueco();
        assertThrows(IllegalArgumentException.class, () -> citas.asignarCita(id, "H01"));
        assertTrue(citas.consultarCitasPorPaciente(PACIENTE).isEmpty());
        comprobarEstadoUnico(id, SolicitudPrueba.PENDIENTE_CITACION);
    }

    private void crearHueco() {
        agendas.guardar(new HuecoAgenda("H01", MEDICO, HOY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    private void comprobarSinAltas() {
        assertTrue(entorno.planes.consultarTodas().isEmpty());
        assertTrue(solicitudes().isEmpty());
    }

    private void comprobarEstadoUnico(String id, String estado) {
        assertEquals(1, solicitudes().size());
        assertEquals(id, solicitudes().getFirst().getIdSolicitud());
        assertEquals(estado, solicitudes().getFirst().getEstado());
    }

    private void comprobarSolicitud(PrescripcionSeguimiento plan, int numero, Prioridad prioridad) {
        var solicitud = entorno.solicitudes.buscarPorId(id(plan, numero));
        assertNotNull(solicitud);
        assertEquals(List.of(PACIENTE, MEDICO, TIPO, INDICACION, JUSTIFICACION, prioridad,
                        SolicitudPrueba.PENDIENTE_CITACION),
                List.of(solicitud.getDniPaciente(), solicitud.getIdMedico(), solicitud.getCodigoTipoPrueba(),
                        solicitud.getIndicacionClinica(), solicitud.getJustificacion(), solicitud.getPrioridad(),
                        solicitud.getEstado()));
    }

    private List<SolicitudPrueba> solicitudes() {
        return entorno.solicitudes.consultarPorMedico(MEDICO);
    }

    private static String id(PrescripcionSeguimiento plan, int numero) {
        return idSolicitud(plan.getIdPrescripcion(), numero);
    }

    private record Instantanea(String id, String paciente, String medico, String tipo, String indicacion,
            String justificacion, Prioridad prioridad, String estado, java.time.LocalDateTime fecha) {
        static Instantanea de(SolicitudPrueba solicitud) {
            return new Instantanea(solicitud.getIdSolicitud(), solicitud.getDniPaciente(), solicitud.getIdMedico(),
                    solicitud.getCodigoTipoPrueba(), solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                    solicitud.getPrioridad(), solicitud.getEstado(), solicitud.getFechaSolicitud());
        }
    }
}
