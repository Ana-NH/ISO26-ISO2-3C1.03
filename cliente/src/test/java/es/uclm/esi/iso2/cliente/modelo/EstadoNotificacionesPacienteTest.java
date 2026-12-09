package es.uclm.esi.iso2.cliente.modelo;

import static es.uclm.esi.iso2.cliente.NotificacionesCu02Prueba.A1;
import static es.uclm.esi.iso2.cliente.NotificacionesCu02Prueba.A2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EstadoNotificacionesPacienteTest {

    private final EstadoNotificacionesPaciente estado = new EstadoNotificacionesPaciente();

    @Test
    @DisplayName("MOD01")
    void parteSinSeleccionEnModoTodas() {
        assertFalse(estado.soloPendientes());
        assertEquals(Optional.empty(), estado.seleccionada());
    }

    @Test
    @DisplayName("MOD02")
    void resuelveLaSeleccionYConservaElModo() {
        estado.actualizarAvisos(List.of(A1, A2));
        estado.seleccionar("NOTIF-002");
        estado.establecerSoloPendientes(true);

        assertEquals(Optional.of(A2), estado.seleccionada());
        assertTrue(estado.soloPendientes());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"MOD03", "MOD04"})
    void resuelveComoAusenteUnaSeleccionSinCoincidencia(String caso) {
        estado.actualizarAvisos(List.of(A1));
        if ("MOD03".equals(caso)) {
            estado.seleccionar(A1.idNotificacion());
            assertEquals(Optional.of(A1), estado.seleccionada());
            estado.seleccionar(null);
            assertEquals(Optional.empty(), estado.seleccionada());
        } else {
            estado.seleccionar("");
            assertEquals(Optional.empty(), estado.seleccionada());
            estado.seleccionar("NOTIF-INEXISTENTE");
            assertEquals(Optional.empty(), estado.seleccionada());
        }

        estado.seleccionar(A1.idNotificacion());
        assertEquals(Optional.of(A1), estado.seleccionada());
    }

    @Test
    @DisplayName("MOD05")
    void copiaLasListasYRestableceLaSeleccion() {
        estado.actualizarAvisos(List.of(A2));
        estado.seleccionar(A2.idNotificacion());
        var lista = new ArrayList<>(List.of(A1));

        estado.actualizarAvisos(lista);
        lista.clear();
        estado.seleccionar(A1.idNotificacion());
        assertEquals(Optional.of(A1), estado.seleccionada());

        estado.actualizarAvisos(List.of(A2));
        assertEquals(Optional.empty(), estado.seleccionada());
        estado.seleccionar(A1.idNotificacion());
        assertEquals(Optional.empty(), estado.seleccionada());
        estado.seleccionar(A2.idNotificacion());
        assertEquals(Optional.of(A2), estado.seleccionada());
    }

    @Test
    @DisplayName("MOD06")
    void limpiaAvisosModoYSeleccion() {
        estado.actualizarAvisos(List.of(A2));
        estado.establecerSoloPendientes(true);
        estado.seleccionar(A2.idNotificacion());

        estado.limpiar();

        assertFalse(estado.soloPendientes());
        assertEquals(Optional.empty(), estado.seleccionada());
        estado.seleccionar(A2.idNotificacion());
        assertEquals(Optional.empty(), estado.seleccionada());
    }
}
