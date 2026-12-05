package es.uclm.esi.iso2.cliente.modelo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico.Mensaje;
import es.uclm.esi.iso2.cliente.modelo.EstadoSeguimientoPeriodico.TipoMensaje;

import static org.junit.jupiter.api.Assertions.*;

class EstadoSeguimientoPeriodicoTest {
    private final EstadoSeguimientoPeriodico estado = new EstadoSeguimientoPeriodico();

    @Test
    void cicloDelMensaje() {
        assertTrue(estado.mensaje().isEmpty());
        estado.mostrarMensaje("En curso", TipoMensaje.INFORMACION);
        assertEquals(new Mensaje("En curso", TipoMensaje.INFORMACION), estado.mensaje().orElseThrow());
        estado.mostrarMensaje("PLAN-01", TipoMensaje.CONFIRMACION);
        assertEquals(new Mensaje("PLAN-01", TipoMensaje.CONFIRMACION), estado.mensaje().orElseThrow());
        estado.limpiar();
        assertTrue(estado.mensaje().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(TipoMensaje.class)
    void conservaTipoYTexto(TipoMensaje tipo) {
        estado.mostrarMensaje("Aviso", tipo);
        assertEquals(new Mensaje("Aviso", tipo), estado.mensaje().orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rechazaMensajeNulo(boolean faltaTexto) {
        var previo = new Mensaje("Previo", TipoMensaje.INFORMACION);
        estado.mostrarMensaje(previo.texto(), previo.tipo());
        assertThrows(NullPointerException.class, () -> estado.mostrarMensaje(
                faltaTexto ? null : "Aviso", faltaTexto ? TipoMensaje.ERROR : null));
        assertEquals(previo, estado.mensaje().orElseThrow());
    }
}
