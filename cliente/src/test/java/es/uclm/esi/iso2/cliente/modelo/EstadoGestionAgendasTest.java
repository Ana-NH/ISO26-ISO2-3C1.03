
package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadoHuecoDto;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;

class EstadoGestionAgendasTest {

    private static final String ID_MEDICO = "MED-101";
    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 4);

    private EstadoGestionAgendas estado;
    private HuecoAgendaDto hueco;

    @BeforeEach
    void preparar() {
        estado = new EstadoGestionAgendas();

        hueco = new HuecoAgendaDto(
                "H-001",
                ID_MEDICO,
                FECHA,
                LocalTime.of(9, 0),
                LocalTime.of(9, 30),
                EstadoHuecoDto.DISPONIBLE);
    }

    @Test
    void cpe01EstadoInicialVacio() {
        assertNull(estado.getIdMedico());
        assertNull(estado.getFecha());
        assertTrue(estado.getHuecos().isEmpty());
    }

    @Test
    void cpe02ActualizaAgenda() {
        estado.actualizarAgenda(
                ID_MEDICO, FECHA, List.of(hueco));

        assertEquals(ID_MEDICO, estado.getIdMedico());
        assertEquals(FECHA, estado.getFecha());
        assertEquals(List.of(hueco), estado.getHuecos());
    }

    @Test
    void cpe03ConservaCopiaDeLaListaOriginal() {
        List<HuecoAgendaDto> lista = new ArrayList<>();
        lista.add(hueco);

        estado.actualizarAgenda(ID_MEDICO, FECHA, lista);

        lista.clear();

        assertEquals(List.of(hueco), estado.getHuecos());
    }

    @Test
    void cpe04ListaDevueltaNoModificable() {
        estado.actualizarAgenda(
                ID_MEDICO, FECHA, List.of(hueco));

        assertThrows(
                UnsupportedOperationException.class,
                () -> estado.getHuecos().clear());

        assertEquals(List.of(hueco), estado.getHuecos());
    }

    @Test
    void cpe05LimpiaEstado() {
        estado.actualizarAgenda(
                ID_MEDICO, FECHA, List.of(hueco));

        estado.limpiar();

        assertNull(estado.getIdMedico());
        assertNull(estado.getFecha());
        assertTrue(estado.getHuecos().isEmpty());
    }

    @Test
    void cpe06ActualizaAgendaSinHuecos() {
        estado.actualizarAgenda(
                ID_MEDICO, FECHA, List.of(hueco));

        estado.actualizarAgenda(
                ID_MEDICO, FECHA, List.of());

        assertEquals(ID_MEDICO, estado.getIdMedico());
        assertEquals(FECHA, estado.getFecha());
        assertTrue(estado.getHuecos().isEmpty());
    }
}
