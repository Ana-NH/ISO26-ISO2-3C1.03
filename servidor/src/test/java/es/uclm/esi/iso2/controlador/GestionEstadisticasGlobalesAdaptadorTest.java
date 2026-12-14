package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.contratos.EstadisticasGlobalesDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;

/**
 * Pruebas del adaptador del servidor del CU21 / RF21.
 */
class GestionEstadisticasGlobalesAdaptadorTest {

    private static final EstadisticasGlobalesDto ESTADISTICAS =
            new EstadisticasGlobalesDto(
                    4, 2, 1, 1,
                    3, 1, 1,
                    1, 2, 1,
                    200.0 / 3,
                    100.0 / 3,
                    Map.of(
                            "URGENTE", 2L,
                            "PREFERENTE", 1L,
                            "ORDINARIO", 1L),
                    Map.of("TAC", 1L));

    @Test
    void cp16ImplementaContratoCompartido() {

        var adaptador =
                new GestionEstadisticasGlobalesAdaptador(
                        () -> ESTADISTICAS);

        assertInstanceOf(
                GestionEstadisticasGlobales.class,
                adaptador);
    }

    @Test
    void cp17DevuelveEstadisticasDelServicio() {

        // Preparar
        var adaptador =
                new GestionEstadisticasGlobalesAdaptador(
                        () -> ESTADISTICAS);

        // Ejecutar
        var resultado = adaptador.generarEstadisticas();

        // Comprobar
        assertEquals(ESTADISTICAS, resultado);
    }

    @Test
    void cp18DelegaCadaConsulta() {

        // Preparar
        var consultas = new AtomicInteger();

        var adaptador =
                new GestionEstadisticasGlobalesAdaptador(
                        () -> {
                            consultas.incrementAndGet();
                            return ESTADISTICAS;
                        });

        // Ejecutar
        adaptador.generarEstadisticas();
        adaptador.generarEstadisticas();

        // Comprobar
        assertEquals(2, consultas.get());
    }

    @Test
    void cp19PropagaAccesoDenegado() {

        // Preparar
        var adaptador =
                new GestionEstadisticasGlobalesAdaptador(
                        () -> {
                            throw new SecurityException(
                                    "Acceso denegado");
                        });

        // Ejecutar y comprobar
        assertThrows(
                SecurityException.class,
                adaptador::generarEstadisticas);
    }

    @Test
    void cp20PropagaErrorDelServicio() {

        // Preparar
        var adaptador =
                new GestionEstadisticasGlobalesAdaptador(
                        () -> {
                            throw new IllegalStateException(
                                    "Error del servicio");
                        });

        // Ejecutar y comprobar
        assertThrows(
                IllegalStateException.class,
                adaptador::generarEstadisticas);
    }

    @Test
    void cp21RechazaDependenciaNula() {

        assertThrows(
                NullPointerException.class,
                () -> new GestionEstadisticasGlobalesAdaptador(
                        null));
    }
}