package es.uclm.esi.iso2.servicio;

import static es.uclm.esi.iso2.servicio.EntornoCitasPaciente.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;
import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class GestionCitasPacienteServiceTest {

    enum Accion {
        CONFIRMAR, CAMBIAR, CANCELAR;

        boolean ejecutar(GestionCitasPacienteService servicio, String dni, String id, String motivo) {
            return switch (this) {
                case CONFIRMAR -> servicio.confirmarCita(dni, id);
                case CAMBIAR -> servicio.solicitarCambioCita(dni, id, motivo);
                case CANCELAR -> servicio.cancelarCita(dni, id);
            };
        }
    }

    enum Titularidad { PROPIA, AJENA, AUSENTE }

    record Fila(String caso, Accion accion, Titularidad titularidad, EstadoCita estado, Boolean vinculada) {
        List<Object> niveles() {
            return List.of(accion, titularidad, estado == null ? "No aplica" : estado,
                    vinculada == null ? "No aplica" : vinculada);
        }
    }

    private static final List<Fila> MATRIZ = crearMatriz();

    private static List<Fila> crearMatriz() {
        var filas = new ArrayList<Fila>();
        var estados = EstadoCita.values();
        var acciones = Accion.values();
        for (int estado = 0; estado < estados.length; estado++) {
            for (int accion = 0; accion < acciones.length; accion++) {
                filas.add(new Fila("TR-%02d".formatted(estado * 3 + accion + 1), acciones[accion],
                        Titularidad.PROPIA, estados[estado], (estado + accion) % 2 == 1));
            }
        }
        for (int estado = 0; estado < estados.length; estado++) {
            filas.add(new Fila("PW-0" + (estado + 1), acciones[estado % acciones.length],
                    Titularidad.AJENA, estados[estado], estado % 2 == 1));
        }
        for (int accion = 0; accion < acciones.length; accion++) {
            filas.add(new Fila("PW-0" + (6 + accion), acciones[accion], Titularidad.AUSENTE, null, null));
        }
        return List.copyOf(filas);
    }

    static Stream<Fila> filas() {
        return MATRIZ.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("filas")
    void ejerceMatrizYTransiciones(Fila fila) {
        var entorno = new EntornoCitasPaciente();
        String id = "ausente";
        if (fila.titularidad() != Titularidad.AUSENTE) {
            String dni = fila.titularidad() == Titularidad.PROPIA ? P : OTRO;
            id = entorno.prepararCita(dni, fila.estado(), fila.vinculada()).getIdCita();
        }
        Cita original = entorno.citas.buscarPorId(id);
        var antes = entorno.instantanea(id);
        int escrituras = entorno.escritura.llamadas;
        boolean aplicada = fila.accion().ejecutar(entorno.paciente, P, id, MOTIVO);
        if (fila.titularidad() != Titularidad.PROPIA || !permitida(fila.accion(), fila.estado())) {
            assertFalse(aplicada);
            assertEquals(antes, entorno.instantanea(id));
            assertEquals(escrituras, entorno.escritura.llamadas);
            return;
        }

        assertTrue(aplicada);
        Cita actual = entorno.citas.buscarPorId(id);
        EstadoCita estadoEsperado = switch (fila.accion()) {
            case CONFIRMAR -> EstadoCita.CONFIRMADA;
            case CAMBIAR -> EstadoCita.CAMBIO_SOLICITADO;
            case CANCELAR -> EstadoCita.CANCELADA;
        };
        assertEquals(estadoEsperado, actual.getEstado());
        assertEquals(fila.accion() == Accion.CAMBIAR ? MOTIVO : null, actual.getMotivoCambioPendiente());
        assertEquals(id, actual.getIdCita());
        assertEquals(P, actual.getDniPaciente());
        assertEquals(original.getFecha(), actual.getFecha());
        assertEquals(original.getTipoPrueba(), actual.getTipoPrueba());
        assertEquals(original.getIdSolicitud(), actual.getIdSolicitud());
        assertEquals(original.getIdHueco(), actual.getIdHueco());
        assertEquals(antes.get(1), entorno.instantanea(id).get(1));
        if (fila.accion() == Accion.CANCELAR && fila.vinculada()) {
            assertEquals(SolicitudPrueba.PENDIENTE_CITACION, entorno.solicitudes.buscarPorId(S).getEstado());
            assertTrue(entorno.huecoLibre(H));
        } else {
            assertEquals(antes.subList(2, 5), entorno.instantanea(id).subList(2, 5));
        }
        var despues = entorno.instantanea(id);
        assertFalse(fila.accion().ejecutar(entorno.paciente, P, id, "Otro motivo"));
        assertEquals(despues, entorno.instantanea(id));
    }

    private static boolean permitida(Accion accion, EstadoCita estado) {
        return switch (estado) {
            case PROGRAMADA -> true;
            case CONFIRMADA -> accion != Accion.CONFIRMAR;
            case CAMBIO_SOLICITADO -> accion == Accion.CANCELAR;
            case CANCELADA, REALIZADA -> false;
        };
    }

    @Test
    void verificaLosParesAplicablesSobreLasFilasEjecutadas() {
        var universo = new ArrayList<Fila>();
        for (Accion accion : Accion.values()) {
            universo.add(new Fila("", accion, Titularidad.AUSENTE, null, null));
            for (EstadoCita estado : EstadoCita.values()) {
                for (boolean vinculada : new boolean[] {false, true}) {
                    universo.add(new Fila("", accion, Titularidad.PROPIA, estado, vinculada));
                    universo.add(new Fila("", accion, Titularidad.AJENA, estado, vinculada));
                }
            }
        }
        assertEquals(23, MATRIZ.size());
        assertEquals(63, universo.size());
        assertTrue(universo.stream().map(Fila::niveles).toList().containsAll(
                MATRIZ.stream().map(Fila::niveles).toList()));
        int pares = 0;
        for (int i = 0; i < 4; i++) {
            for (int j = i + 1; j < 4; j++) {
                var esperados = proyectar(universo, i, j);
                assertEquals(esperados, proyectar(MATRIZ, i, j));
                pares += esperados.size();
            }
        }
        assertEquals(63, pares);
    }

    private static Set<List<Object>> proyectar(List<Fila> filas, int i, int j) {
        var resultado = new HashSet<List<Object>>();
        filas.forEach(fila -> resultado.add(List.of(fila.niveles().get(i), fila.niveles().get(j))));
        return resultado;
    }

    @Test
    void consultaSoloPropiasIncluidoElHistoricoYDevuelveCopias() {
        var entorno = new EntornoCitasPaciente();
        for (EstadoCita estado : EstadoCita.values()) {
            var cita = new Cita(estado.name(), P, FECHA.atStartOfDay(), "RX");
            cita.setEstado(estado);
            entorno.citas.guardar(cita);
        }
        entorno.prepararCita(OTRO, EstadoCita.PROGRAMADA, false);
        var propias = entorno.paciente.consultarCitas(P);
        assertEquals(Set.of(EstadoCita.values()), Set.copyOf(propias.stream().map(Cita::getEstado).toList()));
        assertEquals(5, propias.size());
        assertTrue(propias.stream().allMatch(cita -> P.equals(cita.getDniPaciente())));
        assertEquals(List.of("C"), entorno.paciente.consultarCitas(OTRO).stream().map(Cita::getIdCita).toList());
        assertTrue(entorno.paciente.consultarCitas("sin citas").isEmpty());
        propias.getFirst().setEstado(EstadoCita.CANCELADA);
        assertEquals(EstadoCita.PROGRAMADA, entorno.citas.buscarPorId("PROGRAMADA").getEstado());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void validaLosCamposObligatoriosSinEscribir(String invalido) {
        var entorno = new EntornoCitasPaciente();
        var cita = entorno.prepararCita(P, EstadoCita.PROGRAMADA, false);
        String id = cita.getIdCita();
        int escrituras = entorno.escritura.llamadas;
        assertThrows(IllegalArgumentException.class, () -> entorno.paciente.consultarCitas(invalido));
        for (Accion accion : Accion.values()) {
            assertThrows(IllegalArgumentException.class, () -> accion.ejecutar(entorno.paciente, invalido, id, MOTIVO));
            assertThrows(IllegalArgumentException.class, () -> accion.ejecutar(entorno.paciente, P, invalido, MOTIVO));
        }
        assertThrows(IllegalArgumentException.class, () -> entorno.paciente.solicitarCambioCita(P, id, invalido));
        assertEquals(escrituras, entorno.escritura.llamadas);
    }

    @ParameterizedTest
    @EnumSource(Accion.class)
    void conservaEscenariosHistoricosDeIdentidadYEntradasCombinadas(Accion accion) {
        var entorno = new EntornoCitasPaciente();
        var cita = entorno.prepararCita(OTRO, EstadoCita.PROGRAMADA, false);
        String id = cita.getIdCita();
        assertFalse(accion.ejecutar(entorno.paciente, P, id, MOTIVO));
        assertFalse(accion.ejecutar(entorno.paciente, P, "ausente", MOTIVO));
        assertThrows(IllegalArgumentException.class, () -> accion.ejecutar(entorno.paciente, null, "", null));
        assertTrue(accion.ejecutar(entorno.paciente, OTRO, id, "X"));
        Cita persistida = entorno.paciente.consultarCitas(OTRO).stream()
                .filter(propia -> id.equals(propia.getIdCita()))
                .findFirst().orElseThrow();
        EstadoCita estadoEsperado = switch (accion) {
            case CONFIRMAR -> EstadoCita.CONFIRMADA;
            case CAMBIAR -> EstadoCita.CAMBIO_SOLICITADO;
            case CANCELAR -> EstadoCita.CANCELADA;
        };
        assertEquals(estadoEsperado, persistida.getEstado());
        assertEquals(accion == Accion.CAMBIAR ? "X" : null, persistida.getMotivoCambioPendiente());
    }

    @Test
    void resuelveUnaCitaHeredadaEnCambioSolicitadoSinInventarMotivo() {
        var entorno = new EntornoCitasPaciente();
        var cita = new Cita("C", P, FECHA.atStartOfDay(), "RX");
        cita.setEstado(EstadoCita.CAMBIO_SOLICITADO);
        entorno.citas.guardar(cita);
        assertNull(entorno.paciente.consultarCitas(P).getFirst().getMotivoCambioPendiente());
        assertTrue(entorno.paciente.cancelarCita(P, "C"));
        assertNull(entorno.citas.buscarPorId("C").getMotivoCambioPendiente());
    }

    static Stream<Arguments> fallos() {
        return Stream.of("cita", "solicitud", H, D)
                .flatMap(punto -> Stream.of(false, true).map(despues -> Arguments.of(punto, despues)));
    }

    @ParameterizedTest
    @MethodSource("fallos")
    void restauraCancelacionYReprogramacionEnCadaPunto(String punto, boolean despues) {
        if (!D.equals(punto)) {
            comprobarRestauracionCancelacion(punto, despues);
        }
        if (!"solicitud".equals(punto)) {
            comprobarRestauracionReprogramacion(punto, despues);
        }
    }

    private static void comprobarRestauracionCancelacion(String punto, boolean despues) {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        var antes = entorno.instantanea(id);
        entorno.escritura.fallar(punto, despues);
        assertThrows(IllegalStateException.class, () -> entorno.paciente.cancelarCita(P, id));
        assertEquals(antes, entorno.instantanea(id));
        assertTrue(entorno.paciente.cancelarCita(P, id));
        assertNull(entorno.citas.buscarPorId(id).getMotivoCambioPendiente());
    }

    private static void comprobarRestauracionReprogramacion(String punto, boolean despues) {
        var entorno = new EntornoCitasPaciente();
        String id = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true).getIdCita();
        var antes = entorno.instantanea(id);
        entorno.escritura.fallar(punto, despues);
        assertThrows(IllegalStateException.class, () -> entorno.administrativo.reprogramarCita(id, D));
        assertEquals(antes, entorno.instantanea(id));
        assertNull(entorno.administrativo.reprogramarCita(id, D).getMotivoCambioPendiente());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void restauraCadaMutacionQueEscribeSoloLaCita(boolean despues) {
        for (Accion accion : Accion.values()) {
            var entorno = new EntornoCitasPaciente();
            String id = entorno.prepararCita(P, EstadoCita.PROGRAMADA, false).getIdCita();
            var antes = entorno.instantanea(id);
            entorno.escritura.fallar("cita", despues);
            assertThrows(IllegalStateException.class, () -> accion.ejecutar(entorno.paciente, P, id, MOTIVO));
            assertEquals(antes, entorno.instantanea(id));
            assertTrue(accion.ejecutar(entorno.paciente, P, id, MOTIVO));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"solicitud ausente", "solicitud pendiente", "solicitud ajena",
            "hueco ausente", "hueco disponible", "hueco ajeno"})
    void rechazaVinculosIncoherentesSinEscribir(String variante) {
        var entorno = new EntornoCitasPaciente();
        Cita cita = entorno.prepararCita(P, EstadoCita.CAMBIO_SOLICITADO, true);
        String id = cita.getIdCita();
        switch (variante) {
            case "solicitud ausente" -> entorno.citas.guardar(new Cita(id, P, cita.getFecha(), "RX", "ausente", H));
            case "solicitud pendiente" -> {
                var solicitud = entorno.solicitudes.buscarPorId(S);
                solicitud.setEstado(SolicitudPrueba.PENDIENTE_CITACION);
                entorno.solicitudes.actualizar(solicitud);
            }
            case "solicitud ajena" -> entorno.citas.guardar(new Cita(id, OTRO, cita.getFecha(), "RX", S, H));
            case "hueco ausente" -> entorno.citas.guardar(new Cita(id, P, cita.getFecha(), "RX", S, "ausente"));
            case "hueco disponible" -> {
                var hueco = entorno.agendas.buscarPorId(H);
                hueco.setEstado(EstadoHueco.DISPONIBLE);
                hueco.setIdCitaAsociada(null);
                entorno.agendas.guardar(hueco);
            }
            case "hueco ajeno" -> {
                var hueco = entorno.agendas.buscarPorId(H);
                hueco.setIdCitaAsociada("testigo");
                entorno.agendas.guardar(hueco);
            }
            default -> throw new AssertionError(variante);
        }
        var antes = entorno.instantanea(id);
        int escrituras = entorno.escritura.llamadas;
        String dni = entorno.citas.buscarPorId(id).getDniPaciente();
        assertThrows(IllegalStateException.class, () -> entorno.paciente.cancelarCita(dni, id));
        assertEquals(antes, entorno.instantanea(id));
        assertEquals(escrituras, entorno.escritura.llamadas);
    }
}
