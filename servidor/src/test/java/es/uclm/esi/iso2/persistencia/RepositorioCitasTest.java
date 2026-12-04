package es.uclm.esi.iso2.persistencia;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.Cita;
import es.uclm.esi.iso2.EstadoCita;

class RepositorioCitasTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2027, 1, 15, 9, 0);
    private final RepositorioCitas repositorio = new RepositorioCitas();

    @Test
    @DisplayName("PER-C-01")
    void guardaYConsultaCopiasIncluidoElHistorico() {
        var original = cita("C1", "P1");
        repositorio.guardar(original);
        var cancelada = cita("C2", "P1");
        cancelada.setEstado(EstadoCita.CANCELADA);
        repositorio.guardar(cancelada);
        repositorio.guardar(cita("C3", "P2"));

        original.setEstado(EstadoCita.REALIZADA);
        repositorio.buscarPorId("C1").setEstado(EstadoCita.CAMBIO_SOLICITADO);
        List<Cita> delPaciente = repositorio.consultarPorPaciente("P1");
        delPaciente.getFirst().setEstado(EstadoCita.CONFIRMADA);

        assertEquals(List.of("C1", "C2"), delPaciente.stream().map(Cita::getIdCita).toList());
        comprobar(cita("C1", "P1"), repositorio.buscarPorId("C1"));
        comprobar(cancelada, repositorio.buscarPorId("C2"));
        assertTrue(repositorio.consultarPorPaciente("ausente").isEmpty());
        assertNull(repositorio.buscarPorId("ausente"));
    }

    @ParameterizedTest(name = "PER-C-02 {0}")
    @EnumSource(EstadoCita.class)
    void distingueCitasCanceladasDeLasDemas(EstadoCita estado) {
        assertFalse(repositorio.existeNoCanceladaPorSolicitud("S1"));
        var cita = cita("C1", "P1");
        cita.setEstado(estado);
        repositorio.guardar(cita);

        assertEquals(estado != EstadoCita.CANCELADA, repositorio.existeNoCanceladaPorSolicitud("S1"));
        assertFalse(repositorio.existeNoCanceladaPorSolicitud("ausente"));
    }

    @Test
    @DisplayName("PER-C-03")
    void restauraLaCitaPreviaOEliminaElAltaFallida() {
        var previa = cita("C1", "P1");
        previa.setEstado(EstadoCita.CONFIRMADA);
        var cambiada = new Cita("C1", "P1", FECHA.plusDays(1), "RX", "S1", "H2");
        repositorio.guardar(cambiada);
        var altaFallida = cita("C2", "P2");
        repositorio.guardar(altaFallida);

        repositorio.restaurar("C1", previa);
        repositorio.restaurar("C2", null);
        previa.setEstado(EstadoCita.CANCELADA);

        var esperada = cita("C1", "P1");
        esperada.setEstado(EstadoCita.CONFIRMADA);
        comprobar(esperada, repositorio.buscarPorId("C1"));
        assertNull(repositorio.buscarPorId("C2"));
    }

    @Test
    @DisplayName("PER-C-04")
    void rechazaRestaurarBajoUnaClaveDistinta() {
        var primera = cita("C1", "P1");
        var segunda = cita("C2", "P2");
        repositorio.guardar(primera);
        repositorio.guardar(segunda);

        assertThrows(IllegalArgumentException.class, () -> repositorio.restaurar("C1", segunda));

        comprobar(primera, repositorio.buscarPorId("C1"));
        comprobar(segunda, repositorio.buscarPorId("C2"));
    }

    private static Cita cita(String id, String dni) {
        return new Cita(id, dni, FECHA, "RX", "S1", "H1");
    }

    private static void comprobar(Cita esperada, Cita actual) {
        assertNotNull(actual);
        assertAll(
                () -> assertEquals(esperada.getIdCita(), actual.getIdCita()),
                () -> assertEquals(esperada.getDniPaciente(), actual.getDniPaciente()),
                () -> assertEquals(esperada.getFecha(), actual.getFecha()),
                () -> assertEquals(esperada.getTipoPrueba(), actual.getTipoPrueba()),
                () -> assertEquals(esperada.getIdSolicitud(), actual.getIdSolicitud()),
                () -> assertEquals(esperada.getIdHueco(), actual.getIdHueco()),
                () -> assertEquals(esperada.getEstado(), actual.getEstado()));
    }
}
