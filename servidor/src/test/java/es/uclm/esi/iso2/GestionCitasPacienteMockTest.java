package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionCitasPacienteMockTest {

    private GestionCitasPaciente gestionCitas;

    @BeforeEach
    void prepararGestion() {
        gestionCitas = new GestionCitasPacienteMock();
    }

    @Test
    @DisplayName("Consulta las dos citas del primer paciente")
    void pacienteRecuperaSusCitas() {
        // Preparar
        // Ejecutar
        List<Cita> citas = gestionCitas.consultarCitas("12345678A");
        // Comprobar
        assertEquals(2, citas.size());
        assertTrue(citas.stream().allMatch(cita -> "12345678A".equals(cita.getDniPaciente())));
    }

    @Test
    @DisplayName("Consulta la cita del segundo paciente")
    void segundoPacienteRecuperaSuCita() {
        // Preparar
        // Ejecutar
        List<Cita> citas = gestionCitas.consultarCitas("99999999X");
        // Comprobar
        assertEquals(1, citas.size());
        assertTrue(citas.stream().allMatch(cita -> "99999999X".equals(cita.getDniPaciente())));
    }

    @Test
    @DisplayName("Devuelve una lista vacía para un paciente sin citas")
    void pacienteSinCitasRecibeListaVacia() {
        // Preparar
        // Ejecutar
        List<Cita> citas = gestionCitas.consultarCitas("99999999Z");
        // Comprobar
        assertTrue(citas.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar citas con DNI nulo")
    void rechazaConsultarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.consultarCitas(null));
    }

    @Test
    @DisplayName("Rechaza consultar citas con DNI vacío")
    void rechazaConsultarDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.consultarCitas(""));
    }

    @Test
    @DisplayName("Rechaza consultar citas con DNI compuesto por espacios")
    void rechazaConsultarDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.consultarCitas("   "));
    }

    @Test
    @DisplayName("Confirma una cita existente del primer paciente")
    void confirmaCitaExistentePrimerPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.confirmarCita("12345678A", "CITA-001");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CONFIRMADA,
                gestionCitas.consultarCitas("12345678A").get(0).getEstado());
    }

    @Test
    @DisplayName("Confirma una cita existente del segundo paciente")
    void confirmaCitaExistenteSegundoPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.confirmarCita("99999999X", "CITA-003");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CONFIRMADA,
                gestionCitas.consultarCitas("99999999X").get(0).getEstado());
    }

    @Test
    @DisplayName("No confirma una cita con identificador inexistente")
    void confirmaCitaInexistente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.confirmarCita("12345678A", "CITA-INEXISTENTE");
        // Comprobar
        assertFalse(resultado);
    }

    @Test
    @DisplayName("Impide confirmar una cita perteneciente a otro paciente")
    void confirmaCitaDeOtroPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.confirmarCita("99999999X", "CITA-001");
        // Comprobar
        assertFalse(resultado);
        assertEquals(EstadoCita.PROGRAMADA,
                gestionCitas.consultarCitas("12345678A").get(0).getEstado());
    }

    @Test
    @DisplayName("Rechaza confirmar con DNI nulo")
    void rechazaConfirmarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.confirmarCita(null, "CITA-001"));
    }

    @Test
    @DisplayName("Rechaza confirmar con identificador nulo")
    void rechazaConfirmarIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.confirmarCita("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza confirmar con DNI vacío")
    void rechazaConfirmarDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.confirmarCita("", "CITA-001"));
    }

    @Test
    @DisplayName("Rechaza confirmar con identificador compuesto por espacios")
    void rechazaConfirmarIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.confirmarCita("12345678A", "   "));
    }

    @Test
    @DisplayName("Rechaza confirmar con DNI e identificador inválidos")
    void rechazaConfirmarParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.confirmarCita(null, ""));
    }

    @Test
    @DisplayName("Solicita un cambio válido para una cita del primer paciente")
    void solicitaCambioPrimerPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.solicitarCambioCita(
                "12345678A", "CITA-002", "Preferencia por la mañana");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CAMBIO_SOLICITADO,
                gestionCitas.consultarCitas("12345678A").get(1).getEstado());
    }

    @Test
    @DisplayName("Solicita un cambio válido para una cita del segundo paciente")
    void solicitaCambioSegundoPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.solicitarCambioCita(
                "99999999X", "CITA-003", "Cambio de turno");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CAMBIO_SOLICITADO,
                gestionCitas.consultarCitas("99999999X").get(0).getEstado());
    }

    @Test
    @DisplayName("No solicita cambio para una cita inexistente")
    void solicitaCambioCitaInexistente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.solicitarCambioCita(
                "12345678A", "CITA-INEXISTENTE", "Motivo válido");
        // Comprobar
        assertFalse(resultado);
    }

    @Test
    @DisplayName("Impide solicitar cambio sobre una cita de otro paciente")
    void solicitaCambioCitaDeOtroPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.solicitarCambioCita(
                "99999999X", "CITA-002", "Motivo válido");
        // Comprobar
        assertFalse(resultado);
        assertEquals(EstadoCita.PROGRAMADA,
                gestionCitas.consultarCitas("12345678A").get(1).getEstado());
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con DNI nulo")
    void rechazaCambioDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita(null, "CITA-001", "Motivo válido"));
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con identificador nulo")
    void rechazaCambioIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita("12345678A", null, "Motivo válido"));
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con motivo nulo")
    void rechazaCambioMotivoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita("12345678A", "CITA-001", null));
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con motivo vacío")
    void rechazaCambioMotivoVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita("12345678A", "CITA-001", ""));
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con motivo compuesto por espacios")
    void rechazaCambioMotivoEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita("12345678A", "CITA-001", "   "));
    }

    @Test
    @DisplayName("Rechaza solicitar cambio con varios parámetros inválidos")
    void rechazaCambioParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.solicitarCambioCita(null, "", null));
    }

    @Test
    @DisplayName("Cancela una cita existente del primer paciente")
    void cancelaCitaPrimerPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.cancelarCita("12345678A", "CITA-001");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CANCELADA,
                gestionCitas.consultarCitas("12345678A").get(0).getEstado());
    }

    @Test
    @DisplayName("Cancela una cita existente del segundo paciente")
    void cancelaCitaSegundoPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.cancelarCita("99999999X", "CITA-003");
        // Comprobar
        assertTrue(resultado);
        assertEquals(EstadoCita.CANCELADA,
                gestionCitas.consultarCitas("99999999X").get(0).getEstado());
    }

    @Test
    @DisplayName("No cancela una cita con identificador inexistente")
    void cancelaCitaInexistente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.cancelarCita("12345678A", "CITA-INEXISTENTE");
        // Comprobar
        assertFalse(resultado);
    }

    @Test
    @DisplayName("Impide cancelar una cita perteneciente a otro paciente")
    void cancelaCitaDeOtroPaciente() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionCitas.cancelarCita("99999999X", "CITA-001");
        // Comprobar
        assertFalse(resultado);
        assertEquals(EstadoCita.PROGRAMADA,
                gestionCitas.consultarCitas("12345678A").get(0).getEstado());
    }

    @Test
    @DisplayName("Rechaza cancelar con DNI nulo")
    void rechazaCancelarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita(null, "CITA-001"));
    }

    @Test
    @DisplayName("Rechaza cancelar con identificador nulo")
    void rechazaCancelarIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza cancelar con DNI vacío")
    void rechazaCancelarDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita("", "CITA-001"));
    }

    @Test
    @DisplayName("Rechaza cancelar con identificador compuesto por espacios")
    void rechazaCancelarIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita("12345678A", "   "));
    }

    @Test
    @DisplayName("Rechaza cancelar con DNI e identificador inválidos")
    void rechazaCancelarParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionCitas.cancelarCita(null, ""));
    }
}
