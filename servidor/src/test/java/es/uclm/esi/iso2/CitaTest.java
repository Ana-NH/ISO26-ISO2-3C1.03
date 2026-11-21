package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CitaTest {

    @Test
    void creaUnaCitaProgramadaConSusDatos() {
        Cita cita = new Cita("CITA-001", "12345678A", "2026-01-15", "Radiografía");

        assertEquals("CITA-001", cita.getIdCita());
        assertEquals("12345678A", cita.getDniPaciente());
        assertEquals("2026-01-15", cita.getFecha());
        assertEquals("Radiografía", cita.getTipoPrueba());
        assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
    }

    @Test
    void permiteCancelarUnaCita() {
        Cita cita = new Cita("CITA-001", "12345678A", "2026-01-15", "Radiografía");

        cita.cancelar();

        assertEquals(EstadoCita.CANCELADA, cita.getEstado());
    }
}
