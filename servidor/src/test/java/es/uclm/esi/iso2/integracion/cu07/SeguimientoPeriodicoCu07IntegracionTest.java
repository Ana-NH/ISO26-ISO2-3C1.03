package es.uclm.esi.iso2.integracion.cu07;

import static es.uclm.esi.iso2.integracion.cu07.DatosCu07.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.SolicitudPendienteDto;
import es.uclm.esi.iso2.controlador.PrescripcionSeguimientoAdaptador;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

class SeguimientoPeriodicoCu07IntegracionTest {
    private final AtomicLong nanos = new AtomicLong();
    private final ServicioSesiones sesiones = sesiones(nanos);
    private final AtomicBoolean observarRevisiones = new AtomicBoolean();
    private final CountDownLatch segundaRevision = new CountDownLatch(2);
    private final RelojCu07 reloj = new RelojCu07() {
        @Override
        public Instant instant() {
            if (observarRevisiones.get()) {
                segundaRevision.countDown();
            }
            return super.instant();
        }
    };

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"malformada", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
        PACIENTE, ADMIN, "22222222J"})
    void cp46_referenciaInvalidaOUOtroRol(String entrada) {
        String referencia = switch (entrada) {
            case PACIENTE, ADMIN, "22222222J" -> abrir(entrada);
            case null, default -> entrada;
        };
        try (var composicion = componer(this::resolver, TIPO::equals)) {
            assertTrue(sesiones.admitirMedico(referencia).isEmpty());
            assertThrows(SecurityException.class,
                    () -> composicion.seguimientoPeriodico(referencia).prescribirSeguimientoPeriodico(datos(HOY)));
            assertTrue(lista(composicion).isEmpty());
            var entorno = new EntornoServicioCu07();
            assertThrows(SecurityException.class, () -> adaptadorObservable(entorno, referencia, this::resolver)
                    .prescribirSeguimientoPeriodico(datos(HOY)));
            assertTrue(entorno.planes.consultarTodas().isEmpty());
            assertTrue(entorno.solicitudes.consultarPorMedico(MEDICO).isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"revocada", "inactividad", "vida absoluta"})
    void cp47_referenciaRevocadaOExpirada(String motivo) throws InterruptedException {
        try (var composicion = componer(this::resolver, TIPO::equals)) {
            String referencia = abrir(DNI_MEDICO);
            var adaptador = composicion.seguimientoPeriodico(referencia);
            var entorno = new EntornoServicioCu07();
            var observable = adaptadorObservable(entorno, referencia, this::resolver);
            var aceptada = adaptador.prescribirSeguimientoPeriodico(datos(MANANA));
            var aceptadaObservable = observable.prescribirSeguimientoPeriodico(datos(MANANA));
            assertFalse(aceptada.idPrescripcion().isBlank());
            var plan = entorno.planes.buscarPorId(aceptadaObservable.idPrescripcion());
            assertNotNull(plan);
            assertEquals(MEDICO, plan.getIdMedico());
            assertTrue(lista(composicion).isEmpty());
            switch (motivo) {
                case "revocada" -> sesiones.cerrarSesion(referencia);
                case "inactividad" -> nanos.set(INACTIVIDAD.toNanos());
                case "vida absoluta" -> {
                    long paso = INACTIVIDAD.toNanos() / 2;
                    for (long tiempo = paso; tiempo < VIDA.toNanos(); tiempo += paso) {
                        nanos.set(tiempo);
                        assertEquals(Optional.of(DNI_MEDICO), sesiones.admitirMedico(referencia));
                    }
                    nanos.set(VIDA.toNanos());
                }
                default -> throw new AssertionError(motivo);
            }
            assertThrows(SecurityException.class, () -> adaptador.prescribirSeguimientoPeriodico(datos(MANANA)));
            assertThrows(SecurityException.class, () -> observable.prescribirSeguimientoPeriodico(datos(MANANA)));
            assertTrue(sesiones.admitirMedico(referencia).isEmpty());
            assertEquals(List.of(plan), entorno.planes.consultarTodas());
            assertTrue(entorno.solicitudes.consultarPorMedico(MEDICO).isEmpty());
            assertTrue(lista(composicion).isEmpty());

            reloj.fijar(MANANA);
            observarRevisiones.set(true);
            composicion.iniciar();
            assertTrue(segundaRevision.await(5, TimeUnit.SECONDS));
            assertEquals(List.of(idSolicitud(aceptada.idPrescripcion(), 1)),
                    lista(composicion).stream().map(SolicitudPendienteDto::idSolicitud).toList());
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"   "})
    void cp48_sinIdentificadorProfesional(String resultado) {
        ResolutorIdentidadProfesional resolutor = dni -> {
            assertEquals(DNI_MEDICO, dni);
            return Optional.ofNullable(resultado);
        };
        try (var composicion = componer(resolutor, TIPO::equals)) {
            String referencia = abrir(DNI_MEDICO);
            var adaptador = composicion.seguimientoPeriodico(referencia);
            assertThrows(SecurityException.class, () -> adaptador.prescribirSeguimientoPeriodico(datos(HOY)));
            assertTrue(lista(composicion).isEmpty());
            var entorno = new EntornoServicioCu07();
            assertThrows(SecurityException.class, () -> adaptadorObservable(entorno, referencia, resolutor)
                    .prescribirSeguimientoPeriodico(datos(HOY)));
            assertTrue(entorno.planes.consultarTodas().isEmpty());
            assertTrue(entorno.solicitudes.consultarPendientes().isEmpty());
        }
    }

    @Test
    void cp49_cu06Cu13YCu15CompartenSolicitudes() {
        try (var composicion = componer(this::resolver, TIPO::equals)) {
            var registro = composicion.seguimientoPeriodico(abrir(DNI_MEDICO))
                    .prescribirSeguimientoPeriodico(datos(HOY));
            String id = idSolicitud(registro.idPrescripcion(), 1);
            var pendientes = lista(composicion);
            assertEquals(1, pendientes.size());
            assertEquals(id, pendientes.getFirst().idSolicitud());
            assertEquals(MEDICO, pendientes.getFirst().idMedicoSolicitante());

            var administrativa = composicion.citasConSesiones().administrativa();
            var ordinaria = administrativa.solicitudes().solicitarPruebaDiagnostica(
                    new DatosSolicitudPruebaDto(PACIENTE, TIPO, INDICACION, JUSTIFICACION, PrioridadDto.ORDINARIO));
            assertEquals(2, lista(composicion).size());
            assertTrue(lista(composicion).stream().anyMatch(solicitud -> ordinaria.idSolicitud().equals(solicitud.idSolicitud())));
            var hueco = administrativa.agendas().habilitarHuecoAgenda(
                    MEDICO, HOY, LocalTime.of(9, 0), LocalTime.of(9, 30));
            var cita = administrativa.citas().asignarCita(id, hueco.idHueco());
            assertEquals(id, cita.idSolicitud());
            assertEquals(EstadoCitaDto.PROGRAMADA, cita.estado());
            assertEquals(List.of(ordinaria.idSolicitud()),
                    lista(composicion).stream().map(SolicitudPendienteDto::idSolicitud).toList());
        }
    }

    @Test
    void cp50_programaSinSesionOriginal() throws InterruptedException {
        var emitiendo = new AtomicBoolean();
        var senal = new CountDownLatch(1);
        try (var composicion = componer(this::resolver, catalogoConSenal(emitiendo, senal))) {
            var referencia = abrir(DNI_MEDICO);
            var adaptador = composicion.seguimientoPeriodico(referencia);
            var registro = adaptador.prescribirSeguimientoPeriodico(datos(MANANA));
            assertTrue(lista(composicion).isEmpty());
            sesiones.cerrarSesion(referencia);
            reloj.fijar(MANANA);
            emitiendo.set(true);
            composicion.iniciar();
            assertTrue(senal.await(5, TimeUnit.SECONDS));
            var pendientes = lista(composicion);
            assertEquals(1, pendientes.size());
            assertEquals(idSolicitud(registro.idPrescripcion(), 1), pendientes.getFirst().idSolicitud());
            assertEquals(MEDICO, pendientes.getFirst().idMedicoSolicitante());
            assertThrows(SecurityException.class, () -> adaptador.prescribirSeguimientoPeriodico(datos(MANANA)));
        }
    }

    @Test
    void cp51_dosAdaptadoresCompartenPlanesYLista() throws InterruptedException {
        var emitiendo = new AtomicBoolean();
        var senal = new CountDownLatch(2);
        try (var composicion = componer(this::resolver, catalogoConSenal(emitiendo, senal))) {
            var primero = composicion.seguimientoPeriodico(abrir(DNI_MEDICO))
                    .prescribirSeguimientoPeriodico(datos(MANANA));
            var segundo = composicion.seguimientoPeriodico(abrir(DNI_MEDICO))
                    .prescribirSeguimientoPeriodico(datos(MANANA));
            assertNotEquals(primero.idPrescripcion(), segundo.idPrescripcion());
            assertTrue(lista(composicion).isEmpty());
            reloj.fijar(MANANA);
            emitiendo.set(true);
            composicion.iniciar();
            assertTrue(senal.await(5, TimeUnit.SECONDS));
            assertEquals(List.of(idSolicitud(primero.idPrescripcion(), 1), idSolicitud(segundo.idPrescripcion(), 1))
                            .stream().sorted().toList(),
                    lista(composicion).stream().map(SolicitudPendienteDto::idSolicitud).sorted().toList());
        }
    }

    private GestionSeguimientoPeriodico adaptadorObservable(EntornoServicioCu07 entorno, String referencia,
            ResolutorIdentidadProfesional resolutor) {
        return new PrescripcionSeguimientoAdaptador(entorno.servicio,
                () -> sesiones.admitirMedico(referencia).flatMap(resolutor::resolverIdMedicoAutorizado));
    }

    private ComposicionCitasAdministrativas.ConSeguimientoPeriodico componer(
            ResolutorIdentidadProfesional resolutor, Predicate<String> catalogo) {
        String referenciaCu06 = abrir(DNI_MEDICO);
        var composicion = ComposicionCitasAdministrativas.enMemoriaConSeguimientoPeriodico(
                () -> sesiones.admitirMedico(referenciaCu06).flatMap(resolutor::resolverIdMedicoAutorizado),
                catalogo, sesiones, resolutor, reloj, Duration.ofMillis(20));
        composicion.citasConSesiones().administrativa().pacientes().darAltaPaciente(PACIENTE,
                new DatosPacienteDto("Ana", "Prueba", LocalDate.of(1990, 1, 1), "600000001", "ana@example.test"));
        return composicion;
    }

    private static Predicate<String> catalogoConSenal(AtomicBoolean emitiendo, CountDownLatch senal) {
        return tipo -> {
            // Durante la emisión, CU06 consulta el catálogo bajo el monitor de solicitudes.
            // La posterior lectura de CU15 adquiere ese mismo monitor y observa la escritura completada.
            if (emitiendo.get()) {
                senal.countDown();
            }
            return TIPO.equals(tipo);
        };
    }

    private List<SolicitudPendienteDto> lista(ComposicionCitasAdministrativas.ConSeguimientoPeriodico composicion) {
        return composicion.citasConSesiones().listasEspera(abrir(ADMIN)).consultarListaEspera();
    }

    private String abrir(String dni) {
        return sesiones.abrirSesion(dni, CLAVE).orElseThrow().referencia();
    }

    private Optional<String> resolver(String dni) {
        assertEquals(DNI_MEDICO, dni);
        return Optional.of(MEDICO);
    }
}
