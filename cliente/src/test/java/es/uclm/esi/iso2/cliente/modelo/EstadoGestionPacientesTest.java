package es.uclm.esi.iso2.cliente.modelo;

import static es.uclm.esi.iso2.cliente.modelo.EstadoGestionPacientes.Modo.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.PacienteDto;

class EstadoGestionPacientesTest {

    private final EstadoGestionPacientes estado = new EstadoGestionPacientes();

    @Test
    @DisplayName("MOD-01")
    void iniciaVacioYSinOperacion() {
        assertEquals(VACIO, estado.modo());
        assertNull(estado.pacienteSeleccionado());
        assertFalse(estado.operacionEnCurso());
    }

    @ParameterizedTest(name = "MOD-02 ficha previa={0}")
    @ValueSource(booleans = {false, true})
    void preparaAltaYDescartaSeleccion(boolean fichaPrevia) {
        if (fichaPrevia) {
            estado.seleccionar(ficha(true));
        }

        estado.prepararAlta();

        assertEquals(ALTA, estado.modo());
        assertNull(estado.pacienteSeleccionado());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"MOD-03,true", "MOD-04,false"})
    void seleccionaFicha(String caso, boolean activa) {
        var paciente = ficha(activa);

        estado.seleccionar(paciente);

        assertEquals(FICHA, estado.modo());
        assertSame(paciente, estado.pacienteSeleccionado());
        assertEquals(activa, estado.pacienteSeleccionado().activo());
    }

    @ParameterizedTest(name = "MOD-05 {0}")
    @ValueSource(strings = {"ALTA", "ACTIVA", "INACTIVA"})
    void limpiaDesdeCadaModo(String origen) {
        if ("ALTA".equals(origen)) {
            estado.prepararAlta();
        } else {
            estado.seleccionar(ficha("ACTIVA".equals(origen)));
        }

        estado.limpiar();

        assertEquals(VACIO, estado.modo());
        assertNull(estado.pacienteSeleccionado());
    }

    @Test
    @DisplayName("MOD-06")
    void mantieneOperacionEnCursoAlCambiarModo() {
        estado.establecerOperacionEnCurso(true);
        assertTrue(estado.operacionEnCurso());

        estado.prepararAlta();
        assertTrue(estado.operacionEnCurso());
        estado.limpiar();
        assertTrue(estado.operacionEnCurso());
        estado.establecerOperacionEnCurso(false);

        assertFalse(estado.operacionEnCurso());
    }

    @Test
    @DisplayName("MOD-07")
    void recorreTransicionesDelFormulario() {
        assertEquals(VACIO, estado.modo());
        estado.prepararAlta();
        assertEquals(ALTA, estado.modo());
        var activa = ficha(true);
        estado.seleccionar(activa);
        assertEquals(FICHA, estado.modo());
        assertSame(activa, estado.pacienteSeleccionado());
        var inactiva = ficha(false);
        estado.seleccionar(inactiva);
        assertEquals(FICHA, estado.modo());
        assertSame(inactiva, estado.pacienteSeleccionado());
        estado.limpiar();
        assertEquals(VACIO, estado.modo());
        assertNull(estado.pacienteSeleccionado());
    }

    @Test
    @DisplayName("MOD-08")
    void rechazaSeleccionNula() {
        var paciente = ficha(true);
        estado.seleccionar(paciente);

        assertThrows(NullPointerException.class, () -> estado.seleccionar(null));

        assertSame(paciente, estado.pacienteSeleccionado());
        assertEquals(FICHA, estado.modo());
    }

    private static PacienteDto ficha(boolean activa) {
        return new PacienteDto("TEST001", new DatosPacienteDto(
                "Ana", "Prueba Uno", LocalDate.of(1990, 5, 14), "600000001", "ana@example.test"), activa);
    }
}
