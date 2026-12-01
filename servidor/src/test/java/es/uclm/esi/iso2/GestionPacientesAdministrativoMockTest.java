package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativo;

class GestionPacientesAdministrativoMockTest {

    private GestionPacientesAdministrativo gestionPacientes;

    @BeforeEach
    void prepararGestion() {
        gestionPacientes = new GestionPacientesAdministrativoMock();
    }

    @Test
    void inicializaPacientesDePruebaActivos() {
        assertTrue(gestionPacientes.consultarPaciente("12345678A").isActivo());
        assertTrue(gestionPacientes.consultarPaciente("87654321B").isActivo());
        assertTrue(gestionPacientes.consultarPaciente("34567890C").isActivo());
    }

    @Test
    void daAltaYModificaPaciente() {
        LocalDate fechaNacimiento = LocalDate.of(1990, 5, 14);
        Paciente paciente = gestionPacientes.darAltaPaciente(
                "11223344D", "Elena", "Navarro Ruiz",
                fechaNacimiento, "633456789", "elena@example.com");

        assertSame(paciente, gestionPacientes.consultarPaciente("11223344D"));
        assertTrue(paciente.isActivo());

        Paciente actualizado = gestionPacientes.modificarPaciente(
                "11223344D", "Elena María", "Navarro Ruiz",
                fechaNacimiento, "644567890", "elena.navarro@example.com");

        assertSame(paciente, actualizado);
        assertEquals("Elena María", actualizado.getNombre());
        assertEquals("644567890", actualizado.getTelefono());
        assertEquals("elena.navarro@example.com", actualizado.getEmail());
    }

    @Test
    void rechazaAltaDuplicadaYDatosObligatoriosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.darAltaPaciente(
                "12345678A", "Nombre", "Apellidos",
                LocalDate.of(1990, 1, 1), "600000000", "persona@example.com"));
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.darAltaPaciente(
                "   ", "Nombre", "Apellidos",
                LocalDate.of(1990, 1, 1), "600000000", "persona@example.com"));
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.darAltaPaciente(
                "11223344D", "Nombre", "Apellidos", null,
                "600000000", "persona@example.com"));
    }

    @Test
    void daDeBajaUnaVezYRechazaOperacionesSobrePacienteInactivo() {
        Paciente paciente = gestionPacientes.darBajaPaciente("12345678A");

        assertFalse(paciente.isActivo());
        assertSame(paciente, gestionPacientes.consultarPaciente("12345678A"));
        assertThrows(IllegalArgumentException.class,
                () -> gestionPacientes.darBajaPaciente("12345678A"));
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.modificarPaciente(
                "12345678A", "Nombre", "Apellidos",
                LocalDate.of(1990, 1, 1), "600000000", "persona@example.com"));
    }

    @Test
    void consultaInexistentesYRechazaDniInvalido() {
        assertNull(gestionPacientes.consultarPaciente("00000000Z"));
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.consultarPaciente(null));
        assertThrows(IllegalArgumentException.class, () -> gestionPacientes.modificarPaciente(
                "00000000Z", "Nombre", "Apellidos",
                LocalDate.of(1990, 1, 1), "600000000", "persona@example.com"));
    }
}
