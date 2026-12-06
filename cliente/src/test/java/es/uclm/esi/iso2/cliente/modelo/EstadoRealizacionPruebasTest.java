package es.uclm.esi.iso2.cliente.modelo;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.*;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.enEdt;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EstadoRealizacionPruebasTest {
    @Test
    @DisplayName("CP-C-07 · instantánea inmutable y estado inicial o vacío")
    void conservaInstantaneaYSeleccion() {
        enEdt(() -> {
            var estado = new EstadoRealizacionPruebas();
            assertFalse(estado.permiteConsultar());
            assertFalse(estado.permiteRegistrar());
            estado.iniciar(DIA);
            assertTrue(estado.permiteConsultar());
            var filas = new ArrayList<>(List.of(C1, C2));
            estado.instalarCitas(DIA, filas);
            filas.clear();
            assertEquals(List.of(C1, C2), estado.citas());
            assertThrows(UnsupportedOperationException.class, () -> estado.citas().clear());
            estado.instalarCitas(DIA, List.of());
            assertTrue(estado.permiteConsultar());
            assertFalse(estado.permiteRegistrar());
            assertNull(estado.seleccion());
        });
    }

    @Test
    @DisplayName("CP-S-01 / CP-S-02 · selección exacta y límites")
    void seleccionaPrimeraUltimaOLimpia() {
        enEdt(() -> {
            var estado = new EstadoRealizacionPruebas();
            estado.iniciar(DIA);
            estado.instalarCitas(DIA, List.of(C1, C2));
            assertTrue(estado.seleccionar(0));
            assertSame(C1, estado.seleccion());
            assertFalse(estado.seleccionar(0));
            assertTrue(estado.seleccionar(1));
            assertSame(C2, estado.seleccion());
            for (int fuera : new int[] {-1, 2}) {
                estado.seleccionar(0);
                assertTrue(estado.seleccionar(fuera));
                assertNull(estado.seleccion());
                assertFalse(estado.permiteRegistrar());
            }
        });
    }
}
