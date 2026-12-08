
package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU04 - Modelo de incidencia")
class IncidenciaTest {

    private static final String ID = "INC-001";
    private static final String DNI = "12345678A";
    private static final String DESCRIPCION = "Retraso en recepción";

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 0);

    private Incidencia incidencia;

    @BeforeEach
    void preparar() {
        incidencia = new Incidencia(
                ID, DNI, DESCRIPCION, FECHA);
    }

    @Test
    @DisplayName("MOD-01 - Crear incidencia con datos válidos")
    void crearIncidenciaValida() {
        // Ejecutar
        Incidencia resultado = new Incidencia(
                ID, DNI, DESCRIPCION, FECHA);

        // Comprobar
        assertAll(
                () -> assertEquals(ID, resultado.getIdIncidencia()),
                () -> assertEquals(DNI, resultado.getDniPaciente()),
                () -> assertEquals(DESCRIPCION, resultado.getDescripcion()),
                () -> assertEquals(FECHA, resultado.getFechaRegistro()),
                () -> assertEquals(EstadoIncidencia.ABIERTA,
                        resultado.getEstado())
        );
    }

    @Test
    @DisplayName("MOD-02 - Rechazar identificador nulo")
    void rechazarIdNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(null, DNI, DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-03 - Rechazar identificador vacío")
    void rechazarIdVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia("", DNI, DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-04 - Rechazar identificador en blanco")
    void rechazarIdEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia("   ", DNI, DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-05 - Rechazar DNI nulo")
    void rechazarDniNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, null, DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-06 - Rechazar DNI vacío")
    void rechazarDniVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, "", DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-07 - Rechazar DNI en blanco")
    void rechazarDniEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, "   ", DESCRIPCION, FECHA));
    }

    @Test
    @DisplayName("MOD-08 - Rechazar descripción nula")
    void rechazarDescripcionNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, DNI, null, FECHA));
    }

    @Test
    @DisplayName("MOD-09 - Rechazar descripción vacía")
    void rechazarDescripcionVacia() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, DNI, "", FECHA));
    }

    @Test
    @DisplayName("MOD-10 - Rechazar descripción en blanco")
    void rechazarDescripcionEnBlanco() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, DNI, "   ", FECHA));
    }

    @Test
    @DisplayName("MOD-11 - Rechazar fecha nula")
    void rechazarFechaNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new Incidencia(ID, DNI, DESCRIPCION, null));
    }

    @Test
    @DisplayName("MOD-12 - Actualizar estado a EN_REVISION")
    void actualizarEstadoEnRevision() {
        // Ejecutar
        incidencia.actualizarEstado(EstadoIncidencia.EN_REVISION);

        // Comprobar
        assertEquals(EstadoIncidencia.EN_REVISION,
                incidencia.getEstado());
    }

    @Test
    @DisplayName("MOD-13 - Actualizar estado a RESUELTA")
    void actualizarEstadoResuelta() {
        // Ejecutar
        incidencia.actualizarEstado(EstadoIncidencia.RESUELTA);

        // Comprobar
        assertEquals(EstadoIncidencia.RESUELTA,
                incidencia.getEstado());
    }

    @Test
    @DisplayName("MOD-14 - Rechazar actualización a estado nulo")
    void rechazarEstadoNulo() {
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class,
                () -> incidencia.actualizarEstado(null));

        assertEquals(EstadoIncidencia.ABIERTA,
                incidencia.getEstado());
    }

    @Test
    @DisplayName("MOD-15 - Incidencias con el mismo ID son iguales")
    void comprobarIgualdadMismoId() {
        // Preparar
        Incidencia otra = new Incidencia(
                ID, "99999999X", "Otra descripción",
                FECHA.plusDays(1));

        // Ejecutar y comprobar
        assertEquals(incidencia, otra);
        assertEquals(otra, incidencia);
        assertEquals(incidencia.hashCode(), otra.hashCode());
    }

    @Test
    @DisplayName("MOD-16 - Incidencias con distinto ID son diferentes")
    void comprobarDesigualdadDistintoId() {
        // Preparar
        Incidencia otra = new Incidencia(
                "INC-002", DNI, DESCRIPCION, FECHA);

        // Ejecutar y comprobar
        assertNotEquals(incidencia, otra);
    }

    @Test
    @DisplayName("MOD-17 - Una incidencia no es igual a null ni a otro tipo")
    void comprobarDesigualdadOtrosObjetos() {
        assertAll(
                () -> assertFalse(incidencia.equals(null)),
                () -> assertFalse(incidencia.equals(ID))
        );
    }

    @Test
    @DisplayName("MOD-35 - Una incidencia es igual a sí misma")
    void comprobarIgualdadMismaInstancia() {
        assertTrue(incidencia.equals(incidencia));
    }
}
