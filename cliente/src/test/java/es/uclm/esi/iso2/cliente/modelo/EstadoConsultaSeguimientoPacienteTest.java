package es.uclm.esi.iso2.cliente.modelo;

import static es.uclm.esi.iso2.cliente.DatosCu05Cliente.*;
import static es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSeguimientoPaciente.Fase.*;
import static es.uclm.esi.iso2.cliente.modelo.EstadoConsultaSeguimientoPaciente.Movimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EstadoConsultaSeguimientoPacienteTest {

    private final EstadoConsultaSeguimientoPaciente estado = new EstadoConsultaSeguimientoPaciente();

    @Test
    @DisplayName("M01 · estado inicial y limpieza")
    void limpiaTodosLosDatos() {
        comprobarInicial();
        prepararPagina();
        estado.confirmarPagina(pagina(4, 3, 12), SIGUIENTE);
        estado.cambiarFase(ERROR_ACTUALIZACION);
        assertTrue(estado.resultadoAnterior());
        estado.limpiar();
        comprobarInicial();
    }

    @Test
    @DisplayName("M02 · colecciones vacías e inmutables")
    void conservaCopiaOrdenadaComoElContrato() {
        for (var planes : List.of(List.<es.uclm.esi.iso2.contratos.SeguimientoPacienteDto>of(),
                List.of(P), List.of(Q, P))) {
            var origen = new ArrayList<>(planes);
            estado.establecerListado(origen);
            origen.clear();
            assertEquals(planes, estado.prescripciones());
            assertThrows(UnsupportedOperationException.class, () -> estado.prescripciones().add(R));
        }
    }

    @Test
    @DisplayName("M03 · selección por ID aunque coincida el código")
    void seleccionaPorIdentificador() {
        prepararPagina();
        estado.confirmarPagina(pagina(4, 3, 12), SIGUIENTE);
        estado.seleccionar(P.idPrescripcion());
        estado.establecerListado(List.of(Q, P));
        assertEquals(P, estado.seleccionada().orElseThrow());
        assertEquals(4, estado.ordinalActual().orElseThrow());
        assertEquals(1, estado.ordinalAnterior().orElseThrow());
        estado.seleccionar(Q.idPrescripcion());
        assertEquals(Q, estado.seleccionada().orElseThrow());
        comprobarDetalleVacio();
        estado.establecerListado(List.of(P));
        assertTrue(estado.seleccionada().isEmpty());
        comprobarDetalleVacio();
        estado.seleccionar(P.idPrescripcion());
        estado.limpiarSeleccion();
        assertTrue(estado.seleccionada().isEmpty());
        comprobarDetalleVacio();
    }

    @Test
    @DisplayName("M04 · solo las páginas confirmadas cambian el historial")
    void actualizaPaginaEHistorialJuntos() {
        prepararPagina();
        assertEquals(4, estado.ordinalSiguiente().orElseThrow());
        assertTrue(estado.ordinalAnterior().isEmpty());
        estado.confirmarPagina(pagina(4, 3, 12), SIGUIENTE);
        estado.confirmarPagina(pagina(8, 3, 12), SALTO);
        estado.cambiarFase(ERROR_PAGINA);
        assertTrue(estado.resultadoAnterior());
        assertEquals(8, estado.ordinalActual().orElseThrow());
        assertEquals(4, estado.ordinalAnterior().orElseThrow());
        estado.confirmarPagina(pagina(8, 2, 12), REFRESCO);
        assertEquals(10, estado.ordinalSiguiente().orElseThrow());
        assertEquals(4, estado.ordinalAnterior().orElseThrow());
        estado.confirmarPagina(pagina(4, 3, 12), ANTERIOR);
        assertEquals(4, estado.ordinalActual().orElseThrow());
        assertEquals(1, estado.ordinalAnterior().orElseThrow());
        estado.confirmarPagina(pagina(1, 3, 12), ANTERIOR);
        assertTrue(estado.ordinalAnterior().isEmpty());
    }

    private void prepararPagina() {
        estado.establecerListado(List.of(P, Q));
        estado.seleccionar(P.idPrescripcion());
        estado.confirmarPagina(pagina(1, 3, 12), PRIMERA);
    }

    private void comprobarInicial() {
        assertEquals(INICIAL, estado.fase());
        assertTrue(estado.prescripciones().isEmpty());
        assertTrue(estado.seleccionada().isEmpty());
        assertFalse(estado.resultadoAnterior());
        comprobarDetalleVacio();
    }

    private void comprobarDetalleVacio() {
        assertTrue(estado.pagina().isEmpty());
        assertTrue(estado.ordinalActual().isEmpty());
        assertTrue(estado.ordinalSiguiente().isEmpty());
        assertTrue(estado.ordinalAnterior().isEmpty());
    }
}
