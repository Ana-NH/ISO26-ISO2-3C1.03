package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class GestionCitasPacienteMockTest {

    private final GestionCitasPaciente gestionCitas = new GestionCitasPacienteMock();

    @Test
    void pacienteRecuperaSusCitas() {
        List<Cita> citas = gestionCitas.consultarCitas("12345678A");

        assertEquals(2, citas.size());
        assertTrue(citas.stream().allMatch(cita -> "12345678A".equals(cita.getDniPaciente())));
    }

    @Test
    void pacienteSinCitasRecibeListaVacia() {
        assertTrue(gestionCitas.consultarCitas("99999999Z").isEmpty());
    }

    @Test
    void cancelaUnaCitaExistente() {
        assertTrue(gestionCitas.cancelarCita("CITA-001"));
    }

    @Test
    void cancelarUnaCitaInexistenteDevuelveFalse() {
        assertFalse(gestionCitas.cancelarCita("CITA-INEXISTENTE"));
    }

    @Test
    void alCancelarSeEliminaDeLasCitasDelPaciente() {
        assertTrue(gestionCitas.cancelarCita("CITA-001"));
        assertEquals(1, gestionCitas.consultarCitas("12345678A").size());
    }

    @Test
    void rechazaDniNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.consultarCitas(null));
    }

    @Test
    void rechazaIdentificadorNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita(null));
    }
}
