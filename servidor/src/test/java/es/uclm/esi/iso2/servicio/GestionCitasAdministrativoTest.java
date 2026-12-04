package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.*;
import es.uclm.esi.iso2.persistencia.*;

class GestionCitasAdministrativoTest {

    private static final LocalDate FECHA = LocalDate.of(2027, 1, 15);
    private static final String P = "P";
    private static final String S = "S";
    private static final String H = "H";
    private static final String D = "D";

    @Test
    @DisplayName("ASI-01 / ASI-06 / ASI-08")
    void asignaConIdentificadoresCortosYAceptaOtroMedico() {
        var entorno = new Entorno();
        entorno.agendas.guardar(new HuecoAgenda(D, "MED-2", FECHA.plusDays(1), LocalTime.of(11, 0), LocalTime.NOON));

        Cita cita = entorno.servicio.asignarCita(S, D);

        assertEquals("MED-1", entorno.solicitudes.buscarPorId(S).getIdMedico());
        assertEquals("MED-2", entorno.agendas.buscarPorId(D).getIdMedico());
        entorno.comprobarAsignacion(cita, S, D);
    }

    @ParameterizedTest(name = "ASI-02 {0}")
    @ValueSource(booleans = {false, true})
    void rechazaSolicitudAusenteOCitada(boolean citada) {
        var entorno = new Entorno();
        String id = citada ? S : "ausente";
        if (citada) {
            entorno.estadoSolicitud(S, SolicitudPrueba.CITADA);
        }

        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.asignarCita(id, H));
    }

    @ParameterizedTest(name = "ASI-03 / REP-03 {0}")
    @ValueSource(booleans = {false, true})
    void rechazaPacienteAusenteOInactivo(boolean inactivo) {
        var alta = new Entorno();
        var cambio = new Entorno();
        Cita cita = cambio.asignar();
        if (inactivo) {
            alta.bajaPaciente(P);
            cambio.bajaPaciente(P);
        } else {
            alta.solicitudes.guardar(solicitud("sin-paciente", "ausente"));
            cambio.citas.guardar(new Cita(cita.getIdCita(), "ausente", cita.getFecha(), cita.getTipoPrueba(), S, H));
            var original = cambio.solicitudes.buscarPorId(S);
            var ausente = solicitud(S, "ausente");
            ausente.setEstado(original.getEstado());
            cambio.solicitudes.actualizar(ausente);
        }

        alta.rechazar(IllegalArgumentException.class,
                () -> alta.servicio.asignarCita(inactivo ? S : "sin-paciente", H));
        cambio.rechazar(IllegalArgumentException.class,
                () -> cambio.servicio.reprogramarCita(cita.getIdCita(), D));
    }

    @ParameterizedTest(name = "ASI-04 / REP-02 destino={0}")
    @ValueSource(ints = {1, 2, 3, 4})
    void rechazaDestinoNoElegible(int clase) {
        var alta = new Entorno();
        String destinoAlta = alta.prepararDestino(clase);
        var cambio = new Entorno();
        var cita = cambio.asignar();
        String destinoCambio = cambio.prepararDestino(clase);

        alta.rechazar(IllegalArgumentException.class, () -> alta.servicio.asignarCita(S, destinoAlta));
        cambio.rechazar(IllegalArgumentException.class,
                () -> cambio.servicio.reprogramarCita(cita.getIdCita(), destinoCambio));
    }

    @ParameterizedTest(name = "ASI-05 {0}")
    @EnumSource(value = EstadoCita.class, names = "CANCELADA", mode = EnumSource.Mode.EXCLUDE)
    void rechazaSolicitudConCitaNoCancelada(EstadoCita estado) {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        entorno.estadoCita(cita, estado);
        entorno.estadoSolicitud(S, SolicitudPrueba.PENDIENTE_CITACION);

        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.asignarCita(S, D));
    }

    @ParameterizedTest(name = "ASI-07 / REP-07 / CAN-08 ID=[{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void rechazaCadaIdentificadorInvalido(String id) {
        var entorno = new Entorno();
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.asignarCita(id, D));
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.asignarCita(S, id));

        Cita cita = entorno.asignar();
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.reprogramarCita(id, D));
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.reprogramarCita(cita.getIdCita(), id));
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.cancelarCita(id));
    }

    @ParameterizedTest(name = "REP-01 {0}")
    @EnumSource(value = EstadoCita.class, names = {"PROGRAMADA", "CONFIRMADA", "CAMBIO_SOLICITADO"})
    void reprogramaDesdeCadaEstadoPermitido(EstadoCita estado) {
        var entorno = new Entorno();
        var original = entorno.asignar();
        entorno.estadoCita(original, estado);

        Cita cambiada = entorno.servicio.reprogramarCita(original.getIdCita(), D);

        entorno.comprobarReprogramacion(original, cambiada);
    }

    @Test
    @DisplayName("REP-02 mismo hueco")
    void rechazaReprogramarAlPropioHueco() {
        var entorno = new Entorno();
        var cita = entorno.asignar();

        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.reprogramarCita(cita.getIdCita(), H));
    }

    @ParameterizedTest(name = "REP-04 / CAN-04 {0}")
    @ValueSource(strings = {"ausente", "heredada", "REALIZADA", "CANCELADA"})
    void rechazaCitasAusentesHeredadasOTerminales(String variante) {
        var entorno = new Entorno();
        String id = variante;
        if ("heredada".equals(variante)) {
            entorno.citas.guardar(new Cita(id, P, FECHA.atStartOfDay(), "RX"));
        } else if (!"ausente".equals(variante)) {
            var cita = entorno.asignar();
            entorno.estadoCita(cita, EstadoCita.valueOf(variante));
            id = cita.getIdCita();
        }
        String idCita = id;

        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.reprogramarCita(idCita, D));
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.cancelarCita(idCita));
    }

    @ParameterizedTest(name = "REP-05 / CAN-05 origen={0}")
    @ValueSource(strings = {"ausente", "DISPONIBLE", "sin asociación", "otra cita"})
    void conservaDatosSiElOrigenEsIncoherente(String variante) {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        if ("ausente".equals(variante)) {
            entorno.citas.guardar(new Cita(cita.getIdCita(), P, cita.getFecha(), "RX", S, "ausente"));
        } else {
            var hueco = entorno.agendas.buscarPorId(H);
            switch (variante) {
                case "DISPONIBLE" -> hueco.setEstado(EstadoHueco.DISPONIBLE);
                case "sin asociación" -> hueco.setIdCitaAsociada(null);
                case "otra cita" -> hueco.setIdCitaAsociada("otra");
                default -> throw new AssertionError(variante);
            }
            entorno.agendas.guardar(hueco);
        }

        entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.reprogramarCita(cita.getIdCita(), D));
        entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.cancelarCita(cita.getIdCita()));
    }

    @ParameterizedTest(name = "REP-06 / CAN-06 solicitud={0}")
    @ValueSource(strings = {"ausente", "PENDIENTE_CITACION", "otro DNI"})
    void conservaDatosSiLaSolicitudVinculadaEsIncoherente(String variante) {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        switch (variante) {
            case "ausente" -> entorno.citas.guardar(new Cita(cita.getIdCita(), P, cita.getFecha(), "RX", "ausente", H));
            case "PENDIENTE_CITACION" -> entorno.estadoSolicitud(S, SolicitudPrueba.PENDIENTE_CITACION);
            case "otro DNI" -> {
                var solicitud = solicitud(S, "otro DNI");
                solicitud.setEstado(SolicitudPrueba.CITADA);
                entorno.solicitudes.actualizar(solicitud);
            }
            default -> throw new AssertionError(variante);
        }

        entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.reprogramarCita(cita.getIdCita(), D));
        entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.cancelarCita(cita.getIdCita()));
    }

    @ParameterizedTest(name = "CAN-01 {0}")
    @EnumSource(value = EstadoCita.class, names = {"PROGRAMADA", "CONFIRMADA", "CAMBIO_SOLICITADO"})
    void cancelaDesdeCadaEstadoPermitido(EstadoCita estado) {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        entorno.estadoCita(cita, estado);

        var cancelada = entorno.servicio.cancelarCita(cita.getIdCita());

        entorno.comprobarCancelacion(cita, cancelada);
    }

    @Test
    @DisplayName("CAN-02 / CAN-03 / CAN-07")
    void cancelaPacienteInactivoYConservaHistoricoAlVolverACitar() {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        entorno.bajaPaciente(P);

        var cancelada = entorno.servicio.cancelarCita(cita.getIdCita());
        entorno.comprobarCancelacion(cita, cancelada);
        entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.cancelarCita(cita.getIdCita()));
        // La nueva asignación se comprueba en un entorno con paciente activo.
        var activo = new Entorno();
        var primera = activo.asignar();
        var historica = activo.servicio.cancelarCita(primera.getIdCita());

        var siguiente = activo.servicio.asignarCita(S, H);

        assertNotEquals(primera.getIdCita(), siguiente.getIdCita());
        activo.comprobarAsignacion(siguiente, S, H);
        assertEquals(camposCita(historica), camposCita(activo.citas.buscarPorId(primera.getIdCita())));
        assertEquals(2, activo.citas.consultarPorPaciente(P).size());
        assertEquals(1, activo.citas.consultarPorPaciente(P).stream()
                .filter(c -> c.getEstado() != EstadoCita.CANCELADA).count());
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("filasAlta")
    void pairwiseAsignacion(String id, String fila) {
        var entorno = new Entorno();
        if (fila.charAt(0) == '1') {
            entorno.asignar();
            entorno.estadoSolicitud(S, SolicitudPrueba.PENDIENTE_CITACION);
        } else if (fila.charAt(0) == '2') {
            entorno.estadoSolicitud(S, SolicitudPrueba.CITADA);
        }
        entorno.prepararPaciente(fila.charAt(1));
        String destino = entorno.prepararDestino(fila.charAt(2) - '0');

        if ("000".equals(fila)) {
            entorno.comprobarAsignacion(entorno.servicio.asignarCita(S, destino), S, destino);
        } else {
            entorno.rechazar(IllegalArgumentException.class, () -> entorno.servicio.asignarCita(S, destino));
        }
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("filasReprogramacion")
    void pairwiseReprogramacion(String id, String fila) {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        EstadoCita estado = List.of(EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA, EstadoCita.CAMBIO_SOLICITADO)
                .get(fila.charAt(0) - '0');
        entorno.estadoCita(cita, estado);
        entorno.prepararPaciente(fila.charAt(1));
        String destino = entorno.prepararDestino(fila.charAt(2) - '0');

        if ("000".equals(fila)) {
            entorno.comprobarReprogramacion(cita, entorno.servicio.reprogramarCita(cita.getIdCita(), destino));
        } else {
            entorno.rechazar(IllegalArgumentException.class,
                    () -> entorno.servicio.reprogramarCita(cita.getIdCita(), destino));
        }
    }

    private static Stream<Arguments> filasAlta() {
        return matriz("PW-A", "000 110 220 011 121 201 022 102 212 003 113 223 014 124 204", 5);
    }

    private static Stream<Arguments> filasReprogramacion() {
        return matriz("PW-R", "000 110 220 011 121 201 022 102 212 003 113 223 014 124 204 025 105 215", 6);
    }

    private static Stream<Arguments> matriz(String id, String combinaciones, int clasesHueco) {
        String[] filas = combinaciones.split(" ");
        int[] clases = {3, 3, clasesHueco};
        assertEquals(3 * clasesHueco, filas.length);
        for (int izquierda = 0; izquierda < clases.length; izquierda++) {
            for (int derecha = izquierda + 1; derecha < clases.length; derecha++) {
                var pares = new HashSet<String>();
                for (String fila : filas) {
                    assertTrue(fila.charAt(izquierda) >= '0' && fila.charAt(izquierda) < '0' + clases[izquierda]);
                    assertTrue(fila.charAt(derecha) >= '0' && fila.charAt(derecha) < '0' + clases[derecha]);
                    pares.add("" + fila.charAt(izquierda) + fila.charAt(derecha));
                }
                assertEquals(clases[izquierda] * clases[derecha], pares.size(), id);
            }
        }
        return IntStream.range(0, filas.length)
                .mapToObj(i -> Arguments.of("%s-%02d".formatted(id, i + 1), filas[i]));
    }

    @Test
    @DisplayName("FAL-01")
    void restauraAsignacionTrasEscribirSolicitud() {
        var entorno = new Entorno();
        entorno.solicitudes.fallarAlActualizar = true;

        var fallo = entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.asignarCita(S, H));

        assertSame(entorno.solicitudes.fallo, fallo.getCause());
        assertTrue(entorno.citas.consultarPorPaciente(P).isEmpty());
    }

    @Test
    @DisplayName("FAL-02")
    void restauraReprogramacionDespuesDeLiberarOrigen() {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        entorno.estadoCita(cita, EstadoCita.CONFIRMADA);
        entorno.agendas.fallarAlGuardar = D;
        entorno.agendas.antesDelFallo = () -> assertEquals(EstadoHueco.DISPONIBLE,
                entorno.agendas.buscarPorId(H).getEstado());

        var fallo = entorno.rechazar(IllegalStateException.class,
                () -> entorno.servicio.reprogramarCita(cita.getIdCita(), D));

        assertSame(entorno.agendas.fallo, fallo.getCause());
    }

    @Test
    @DisplayName("FAL-03")
    void restauraCancelacionDespuesDeLiberarHueco() {
        var entorno = new Entorno();
        var cita = entorno.asignar();
        entorno.agendas.fallarAlGuardar = H;
        entorno.agendas.antesDelFallo = () -> {
            assertEquals(EstadoHueco.DISPONIBLE, entorno.agendas.buscarPorId(H).getEstado());
            assertEquals(EstadoCita.CANCELADA, entorno.citas.buscarPorId(cita.getIdCita()).getEstado());
            assertEquals(SolicitudPrueba.PENDIENTE_CITACION, entorno.solicitudes.buscarPorId(S).getEstado());
        };

        var fallo = entorno.rechazar(IllegalStateException.class, () -> entorno.servicio.cancelarCita(cita.getIdCita()));

        assertSame(entorno.agendas.fallo, fallo.getCause());
    }

    @Test
    @DisplayName("CON-01")
    void dosAsignacionesCompitenPorLaMismaSolicitud() throws Exception {
        var entorno = new Entorno();
        var otroServicio = entorno.nuevoServicio();

        Cita ganadora = competir(entorno, H, () -> entorno.servicio.asignarCita(S, H),
                () -> otroServicio.asignarCita(S, D));

        entorno.comprobarAsignacion(ganadora, S, H);
        assertEquals(1, entorno.citas.consultarPorPaciente(P).size());
        comprobarHueco(entorno.agendas.buscarPorId(D), EstadoHueco.DISPONIBLE, null);
    }

    @Test
    @DisplayName("CON-02")
    void dosSolicitudesCompitenPorElMismoHueco() throws Exception {
        var entorno = new Entorno();
        entorno.solicitudes.guardar(solicitud("S2", P));

        Cita ganadora = competir(entorno, H, () -> entorno.servicio.asignarCita(S, H),
                () -> entorno.nuevoServicio().asignarCita("S2", H));

        entorno.comprobarAsignacion(ganadora, S, H);
        assertEquals(1, entorno.citas.consultarPorPaciente(P).size());
        assertEquals(SolicitudPrueba.PENDIENTE_CITACION, entorno.solicitudes.buscarPorId("S2").getEstado());
    }

    @ParameterizedTest(name = "CON-03 asigna primero={0}")
    @ValueSource(booleans = {true, false})
    void compiteConBloqueoDeCu14(boolean asignaPrimero) throws Exception {
        var entorno = new Entorno();
        var cu14 = new GestionAgendasMedicosImpl(entorno.agendas);
        Supplier<Cita> asignacion = () -> entorno.servicio.asignarCita(S, H);
        Supplier<Boolean> bloqueo = () -> cu14.bloquearHuecoAgenda(H, "Mantenimiento");

        if (asignaPrimero) {
            entorno.comprobarAsignacion(competir(entorno, H, asignacion, bloqueo), S, H);
        } else {
            assertTrue(competir(entorno, H, bloqueo, asignacion));
            comprobarHueco(entorno.agendas.buscarPorId(H), EstadoHueco.BLOQUEADO, null);
            assertEquals(SolicitudPrueba.PENDIENTE_CITACION, entorno.solicitudes.buscarPorId(S).getEstado());
            assertTrue(entorno.citas.consultarPorPaciente(P).isEmpty());
        }
    }

    private static <T> T competir(Entorno entorno, String hueco, Supplier<T> primera, Supplier<?> segunda)
            throws Exception {
        var dentro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var hiloSegundo = new CompletableFuture<Thread>();
        entorno.agendas.pausarAlGuardar = hueco;
        entorno.agendas.pausa = () -> {
            dentro.countDown();
            esperar(liberar);
        };
        var hilos = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory());
        try {
            Future<T> ganador = hilos.submit(primera::get);
            esperar(dentro);
            Future<?> perdedor = hilos.submit(() -> {
                hiloSegundo.complete(Thread.currentThread());
                return segunda.get();
            });
            Thread competidor = hiloSegundo.get(5, TimeUnit.SECONDS);
            long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (competidor.getState() != Thread.State.BLOCKED && !perdedor.isDone()
                    && System.nanoTime() < limite) {
                Thread.yield();
            }
            assertEquals(Thread.State.BLOCKED, competidor.getState(),
                    "La segunda operación debe esperar el monitor retenido por la primera");
            liberar.countDown();

            T resultado = ganador.get(5, TimeUnit.SECONDS);
            var rechazo = assertThrows(ExecutionException.class, () -> perdedor.get(5, TimeUnit.SECONDS));
            assertInstanceOf(IllegalArgumentException.class, rechazo.getCause());
            return resultado;
        } finally {
            liberar.countDown();
            hilos.shutdownNow();
            assertTrue(hilos.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private static void esperar(CountDownLatch barrera) {
        try {
            assertTrue(barrera.await(5, TimeUnit.SECONDS), "Tiempo de espera agotado");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    private static SolicitudPrueba solicitud(String id, String dni) {
        return new SolicitudPrueba(id, dni, "MED-1", "RX", "Indicación", "Justificación", Prioridad.ORDINARIO);
    }

    private static List<Object> camposCita(Cita cita) {
        return Arrays.asList(cita.getIdCita(), cita.getDniPaciente(), cita.getFecha(), cita.getTipoPrueba(),
                cita.getEstado(), cita.getIdSolicitud(), cita.getIdHueco());
    }

    private static void comprobarHueco(HuecoAgenda hueco, EstadoHueco estado, String idCita) {
        assertEquals(estado, hueco.getEstado());
        assertEquals(idCita, hueco.getIdCitaAsociada());
    }

    private static final class Entorno {
        private final RepositorioCitas citas = new RepositorioCitas();
        private final RepositorioPacientes pacientes = new RepositorioPacientes();
        private final HuecosInstrumentados agendas = new HuecosInstrumentados();
        private final SolicitudesInstrumentadas solicitudes = new SolicitudesInstrumentadas(pacientes);
        private final GestionCitasAdministrativo servicio = nuevoServicio();

        Entorno() {
            pacientes.guardar(new Paciente(P, "Ana", "Prueba", FECHA.minusYears(30), "1", "correo"));
            solicitudes.guardar(solicitud(S, P));
            solicitudes.guardar(solicitud("TESTIGO", P));
            agendas.guardar(new HuecoAgenda(H, "MED-1", FECHA, LocalTime.of(9, 0), LocalTime.of(9, 30)));
            agendas.guardar(new HuecoAgenda(D, "MED-1", FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30)));
            agendas.guardar(new HuecoAgenda("TESTIGO", "MED-1", FECHA, LocalTime.NOON, LocalTime.of(12, 30)));
        }

        GestionCitasAdministrativo nuevoServicio() {
            return new GestionCitasAdministrativoImpl(citas, solicitudes, pacientes, agendas);
        }

        Cita asignar() {
            return servicio.asignarCita(S, H);
        }

        void bajaPaciente(String dni) {
            new GestionPacientesAdministrativoImpl(pacientes).darBajaPaciente(dni);
        }

        void estadoCita(Cita cita, EstadoCita estado) {
            cita.setEstado(estado);
            citas.guardar(cita);
        }

        void estadoSolicitud(String id, String estado) {
            var solicitud = solicitudes.buscarPorId(id);
            solicitud.setEstado(estado);
            solicitudes.actualizar(solicitud);
        }

        void prepararPaciente(char clase) {
            if (clase == '1') {
                bajaPaciente(P);
            } else if (clase == '2') {
                var original = solicitudes.buscarPorId(S);
                var sinPaciente = solicitud(S, "ausente");
                sinPaciente.setEstado(original.getEstado());
                solicitudes.actualizar(sinPaciente);
                citas.consultarPorPaciente(P).stream().filter(cita -> S.equals(cita.getIdSolicitud())).forEach(cita -> {
                    var copia = new Cita(cita.getIdCita(), "ausente", cita.getFecha(), cita.getTipoPrueba(),
                            cita.getIdSolicitud(), cita.getIdHueco());
                    estadoCita(copia, cita.getEstado());
                });
            }
        }

        String prepararDestino(int clase) {
            if (clase == 1) {
                return "ausente";
            }
            if (clase == 5) {
                return H;
            }
            var destino = agendas.buscarPorId(D);
            if (clase == 2 || clase == 4) {
                destino.setIdCitaAsociada("otra cita");
            }
            if (clase == 2) {
                destino.setEstado(EstadoHueco.OCUPADO);
            } else if (clase == 3) {
                destino.setEstado(EstadoHueco.BLOQUEADO);
            }
            agendas.guardar(destino);
            return D;
        }

        <T extends Throwable> T rechazar(Class<T> tipo, Runnable accion) {
            List<Object> antes = estadoCompleto();

            T fallo = assertThrows(tipo, accion::run);

            assertEquals(antes, estadoCompleto());
            return fallo;
        }

        private List<Object> estadoCompleto() {
            var estado = new ArrayList<Object>();
            for (String dni : List.of(P, "ausente")) {
                estado.add(citas.consultarPorPaciente(dni).stream().map(GestionCitasAdministrativoTest::camposCita)
                        .toList());
            }
            for (String id : List.of(S, "S2", "TESTIGO", "sin-paciente")) {
                var solicitud = solicitudes.buscarPorId(id);
                estado.add(solicitud == null ? List.of() : List.of(solicitud.getIdSolicitud(),
                        solicitud.getDniPaciente(), solicitud.getIdMedico(), solicitud.getCodigoTipoPrueba(),
                        solicitud.getIndicacionClinica(), solicitud.getJustificacion(), solicitud.getPrioridad(),
                        solicitud.getFechaSolicitud(), solicitud.getEstado()));
            }
            for (String medico : List.of("MED-1", "MED-2")) {
                for (LocalDate fecha : List.of(FECHA, FECHA.plusDays(1))) {
                    estado.add(agendas.consultarPorMedicoYFecha(medico, fecha).stream()
                            .map(hueco -> new EstadoHuecoPersistido(hueco.getIdHueco(), hueco.getIdMedico(),
                                    hueco.getFecha(), hueco.getHoraInicio(), hueco.getHoraFin(),
                                    hueco.getEstado(), hueco.getIdCitaAsociada())).toList());
                }
            }
            return estado;
        }

        void comprobarAsignacion(Cita cita, String idSolicitud, String idHueco) {
            var solicitud = solicitudes.buscarPorId(idSolicitud);
            var hueco = agendas.buscarPorId(idHueco);
            assertFalse(cita.getIdCita().isBlank());
            assertEquals(List.of(cita.getIdCita(), solicitud.getDniPaciente(),
                    hueco.getFecha().atTime(hueco.getHoraInicio()), solicitud.getCodigoTipoPrueba(),
                    EstadoCita.PROGRAMADA, idSolicitud, idHueco), camposCita(cita));
            assertEquals(camposCita(cita), camposCita(citas.buscarPorId(cita.getIdCita())));
            assertEquals(SolicitudPrueba.CITADA, solicitud.getEstado());
            comprobarHueco(hueco, EstadoHueco.OCUPADO, cita.getIdCita());
        }

        void comprobarReprogramacion(Cita original, Cita cambiada) {
            assertEquals(original.getIdCita(), cambiada.getIdCita());
            comprobarAsignacion(cambiada, S, D);
            comprobarHueco(agendas.buscarPorId(H), EstadoHueco.DISPONIBLE, null);
        }

        void comprobarCancelacion(Cita original, Cita cancelada) {
            var esperada = new Cita(original);
            esperada.setEstado(EstadoCita.CANCELADA);
            assertEquals(camposCita(esperada), camposCita(cancelada));
            assertEquals(camposCita(esperada), camposCita(citas.buscarPorId(original.getIdCita())));
            assertEquals(SolicitudPrueba.PENDIENTE_CITACION, solicitudes.buscarPorId(S).getEstado());
            comprobarHueco(agendas.buscarPorId(H), EstadoHueco.DISPONIBLE, null);
        }
    }

    private record EstadoHuecoPersistido(String id, String medico, LocalDate fecha, LocalTime inicio, LocalTime fin,
            EstadoHueco estado, String cita) {
    }

    private static final class HuecosInstrumentados extends RepositorioAgendasMedicos {
        private final IllegalStateException fallo = new IllegalStateException("Fallo de escritura de hueco");
        private String fallarAlGuardar;
        private Runnable antesDelFallo = () -> { };
        private String pausarAlGuardar;
        private Runnable pausa;

        @Override
        public synchronized void guardar(HuecoAgenda hueco) {
            super.guardar(hueco);
            if (hueco.getIdHueco().equals(pausarAlGuardar)) {
                pausarAlGuardar = null;
                pausa.run();
            }
            if (hueco.getIdHueco().equals(fallarAlGuardar)) {
                fallarAlGuardar = null;
                antesDelFallo.run();
                throw fallo;
            }
        }
    }

    private static final class SolicitudesInstrumentadas extends RepositorioSolicitudesEnMemoria {
        private final IllegalStateException fallo = new IllegalStateException("Fallo de escritura de solicitud");
        private boolean fallarAlActualizar;

        SolicitudesInstrumentadas(RepositorioPacientes pacientes) {
            super(pacientes, "RX"::equals);
        }

        @Override
        public synchronized void actualizar(SolicitudPrueba solicitud) {
            super.actualizar(solicitud);
            if (fallarAlActualizar) {
                fallarAlActualizar = false;
                throw fallo;
            }
        }
    }
}
