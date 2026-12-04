package es.uclm.esi.iso2.persistencia;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.modelo.Prioridad;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;

class RepositorioSolicitudesEnMemoriaTest {

    private final RepositorioSolicitudesEnMemoria repositorio =
            new RepositorioSolicitudesEnMemoria(new RepositorioPacientes(), "RX"::equals);

    @Test
    @DisplayName("PER-S-01")
    void buscaActualizaYFiltraPorMedico() {
        var primera = solicitud("S1", "M1");
        var segunda = solicitud("S2", "M2");
        repositorio.guardar(primera);
        repositorio.guardar(segunda);
        primera.setEstado(SolicitudPrueba.CITADA);

        repositorio.actualizar(primera);
        assertThrows(IllegalArgumentException.class, () -> repositorio.actualizar(solicitud("ausente", "M1")));

        assertTrue(repositorio.existeSolicitud("S1"));
        assertFalse(repositorio.existeSolicitud("ausente"));
        assertNull(repositorio.buscarPorId("ausente"));
        assertEquals(List.of("S1"), repositorio.consultarPorMedico("M1").stream()
                .map(SolicitudPrueba::getIdSolicitud).toList());
        comprobar(primera, repositorio.buscarPorId("S1"));
        comprobar(segunda, repositorio.buscarPorId("S2"));
    }

    @ParameterizedTest(name = "PER-S-02 ID=[{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "S1"})
    void rechazaClavesInvalidasODuplicadas(String id) {
        var original = solicitud("S1", "M1");
        repositorio.guardar(original);

        assertThrows(IllegalArgumentException.class, () -> repositorio.guardar(solicitud(id, "M2")));

        comprobar(original, repositorio.buscarPorId("S1"));
        assertTrue(repositorio.consultarPorMedico("M2").isEmpty());
    }

    @Test
    @DisplayName("PER-S-03")
    void protegeLasCopiasAlGuardarConsultarActualizarYRestaurar() {
        var original = solicitud("S1", "M1");
        var pendiente = new SolicitudPrueba(original);
        var devuelta = repositorio.guardar(original);

        mutar(original);
        mutar(devuelta);
        mutar(repositorio.buscarPorId("S1"));
        mutar(repositorio.consultarPorMedico("M1").getFirst());
        comprobar(pendiente, repositorio.buscarPorId("S1"));

        var actualizada = new SolicitudPrueba(pendiente);
        actualizada.setEstado(SolicitudPrueba.CITADA);
        repositorio.actualizar(actualizada);
        var citada = new SolicitudPrueba(actualizada);
        mutar(actualizada);
        comprobar(citada, repositorio.buscarPorId("S1"));

        var anterior = new SolicitudPrueba(pendiente);
        repositorio.restaurar(anterior);
        mutar(anterior);
        comprobar(pendiente, repositorio.buscarPorId("S1"));
        assertFalse(repositorio.existeSolicitud("mutada"));
    }

    private static SolicitudPrueba solicitud(String id, String medico) {
        return new SolicitudPrueba(id, "P1", medico, "RX", "Indicación", "Justificación", Prioridad.ORDINARIO);
    }

    private static void mutar(SolicitudPrueba solicitud) {
        solicitud.setIdSolicitud("mutada");
        solicitud.setEstado("OTRO");
    }

    private static void comprobar(SolicitudPrueba esperada, SolicitudPrueba actual) {
        assertNotNull(actual);
        assertAll(
                () -> assertEquals(esperada.getIdSolicitud(), actual.getIdSolicitud()),
                () -> assertEquals(esperada.getDniPaciente(), actual.getDniPaciente()),
                () -> assertEquals(esperada.getIdMedico(), actual.getIdMedico()),
                () -> assertEquals(esperada.getCodigoTipoPrueba(), actual.getCodigoTipoPrueba()),
                () -> assertEquals(esperada.getIndicacionClinica(), actual.getIndicacionClinica()),
                () -> assertEquals(esperada.getJustificacion(), actual.getJustificacion()),
                () -> assertEquals(esperada.getPrioridad(), actual.getPrioridad()),
                () -> assertEquals(esperada.getFechaSolicitud(), actual.getFechaSolicitud()),
                () -> assertEquals(esperada.getEstado(), actual.getEstado()));
    }
}
