package es.uclm.esi.iso2.cliente.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstandarInteroperabilidadDto;
import es.uclm.esi.iso2.contratos.EstadoIntegracionDto;
import es.uclm.esi.iso2.contratos.IntegracionDto;
import es.uclm.esi.iso2.contratos.TipoSistemaHospitalarioDto;

class EstadoGestionIntegracionesTest {

    @Test
    @DisplayName("MOD-01")
    void iniciaVacioInmutableSinSeleccionNiOperacion() {
        var estado = new EstadoGestionIntegraciones();

        assertAll(
                () -> assertTrue(estado.integraciones().isEmpty()),
                () -> assertThrows(
                        UnsupportedOperationException.class,
                        () -> estado.integraciones().add(integracion("TEST-01", EstadoIntegracionDto.PENDIENTE))),
                () -> assertNull(estado.integracionSeleccionada()),
                () -> assertFalse(estado.operacionEnCurso()));
    }

    @Test
    @DisplayName("MOD-02")
    void actualizaDefensivamenteYConservaSeleccionPorIdentificador() {
        var estado = new EstadoGestionIntegraciones();
        IntegracionDto anterior = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
        estado.actualizarIntegraciones(List.of(anterior));
        estado.seleccionar(anterior);

        IntegracionDto actualizada = integracion("TEST-01", EstadoIntegracionDto.ACTIVA);
        var entrada = new java.util.ArrayList<>(List.of(actualizada));
        estado.actualizarIntegraciones(entrada);
        entrada.clear();

        assertEquals(List.of(actualizada), estado.integraciones());
        assertSame(actualizada, estado.integracionSeleccionada());
        assertThrows(
                UnsupportedOperationException.class,
                () -> estado.integraciones().add(integracion("TEST-02", EstadoIntegracionDto.PENDIENTE)));
    }

    @Test
    @DisplayName("MOD-03")
    void limpiaSeleccionCuandoYaNoExisteEnElListadoActualizado() {
        var estado = new EstadoGestionIntegraciones();
        IntegracionDto seleccionada = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
        estado.actualizarIntegraciones(List.of(seleccionada));
        estado.seleccionar(seleccionada);

        estado.actualizarIntegraciones(List.of(integracion("TEST-02", EstadoIntegracionDto.PENDIENTE)));

        assertEquals("TEST-02", estado.integraciones().getFirst().idIntegracion());
        assertNull(estado.integracionSeleccionada());
    }

    @Test
    @DisplayName("MOD-04")
    void limpiaSeleccionSinAlterarListadoNiOperacion() {
        var estado = new EstadoGestionIntegraciones();
        IntegracionDto seleccionada = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
        estado.actualizarIntegraciones(List.of(seleccionada));
        estado.seleccionar(seleccionada);
        estado.establecerOperacionEnCurso(true);

        estado.limpiarSeleccion();

        assertEquals(List.of(seleccionada), estado.integraciones());
        assertNull(estado.integracionSeleccionada());
        assertTrue(estado.operacionEnCurso());

        estado.seleccionar(seleccionada);
        estado.limpiar();

        assertTrue(estado.integraciones().isEmpty());
        assertNull(estado.integracionSeleccionada());
        assertTrue(estado.operacionEnCurso());
    }

    @Test
    @DisplayName("MOD-05")
    void rechazaSeleccionNulaODtoAjenoAlListado() {
        var estado = new EstadoGestionIntegraciones();
        IntegracionDto seleccionada = integracion("TEST-01", EstadoIntegracionDto.PENDIENTE);
        estado.actualizarIntegraciones(List.of(seleccionada));
        estado.seleccionar(seleccionada);

        assertThrows(NullPointerException.class, () -> estado.seleccionar(null));
        assertThrows(
                IllegalArgumentException.class,
                () -> estado.seleccionar(integracion("TEST-02", EstadoIntegracionDto.PENDIENTE)));
        assertSame(seleccionada, estado.integracionSeleccionada());
    }

    private static IntegracionDto integracion(String id, EstadoIntegracionDto estado) {
        return new IntegracionDto(
                id,
                TipoSistemaHospitalarioDto.HCE,
                EstandarInteroperabilidadDto.FHIR,
                "https://hospital.example.test/" + id,
                estado);
    }
}
