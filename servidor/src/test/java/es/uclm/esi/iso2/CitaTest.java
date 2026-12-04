package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CitaTest {

    @Test
    @DisplayName("MOD-01")
    void conservaElModeloDeCitaHeredado() {
        var cita = new Cita("C1", "P1", fecha, "RX");

        assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
        cita.setEstado(EstadoCita.CAMBIO_SOLICITADO);

        assertEquals("C1", cita.getIdCita());
        assertEquals("P1", cita.getDniPaciente());
        assertEquals(fecha, cita.getFecha());
        assertEquals("RX", cita.getTipoPrueba());
        assertEquals(EstadoCita.CAMBIO_SOLICITADO, cita.getEstado());
        assertNull(cita.getIdSolicitud());
        assertNull(cita.getIdHueco());
    }

    @Test
    @DisplayName("MOD-02 copia")
    void copiaVinculosYEstadoSinCompartirLaMutacion() {
        var original = new Cita("C1", "P1", fecha, "RX", "S1", "H1");
        original.setEstado(EstadoCita.CONFIRMADA);

        var copia = new Cita(original);

        assertEquals(original.getIdCita(), copia.getIdCita());
        assertEquals(original.getDniPaciente(), copia.getDniPaciente());
        assertEquals(original.getFecha(), copia.getFecha());
        assertEquals(original.getTipoPrueba(), copia.getTipoPrueba());
        assertEquals("S1", copia.getIdSolicitud());
        assertEquals("H1", copia.getIdHueco());
        assertEquals(EstadoCita.CONFIRMADA, copia.getEstado());
        copia.setEstado(EstadoCita.CANCELADA);
        assertEquals(EstadoCita.CONFIRMADA, original.getEstado());
    }

    @ParameterizedTest(name = "MOD-02 solicitud=[{0}], hueco=[{1}]")
    @CsvSource({"S1,", ",H1", "' ',H1", "S1,' '"})
    void rechazaVinculosIncompletosOBlancos(String solicitud, String hueco) {
        assertThrows(IllegalArgumentException.class, () -> new Cita("C1", "P1", fecha, "RX", solicitud, hueco));
    }

    private LocalDateTime fecha;

    @BeforeEach
    void preparar() {
        fecha = LocalDateTime.of(2026, 4, 10, 10, 30);
    }

    @Test
    @DisplayName("Crea una cita válida en estado programada")
    void creaCitaValida() {
        // Preparar
        // Ejecutar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Comprobar
        assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
    }

    @Test
    @DisplayName("Rechaza un identificador nulo")
    void rechazaIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita(null, "12345678A", fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un identificador vacío")
    void rechazaIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("", "12345678A", fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un identificador compuesto por espacios")
    void rechazaIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("   ", "12345678A", fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un DNI nulo")
    void rechazaDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", null, fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un DNI vacío")
    void rechazaDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "", fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un DNI compuesto por espacios")
    void rechazaDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "   ", fecha, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza una fecha nula")
    void rechazaFechaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "12345678A", null, "Radiografía"));
    }

    @Test
    @DisplayName("Rechaza un tipo de prueba nulo")
    void rechazaTipoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "12345678A", fecha, null));
    }

    @Test
    @DisplayName("Rechaza un tipo de prueba vacío")
    void rechazaTipoVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "12345678A", fecha, ""));
    }

    @Test
    @DisplayName("Rechaza un tipo de prueba compuesto por espacios")
    void rechazaTipoEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita("CITA-100", "12345678A", fecha, "   "));
    }

    @Test
    @DisplayName("Rechaza varios parámetros inválidos")
    void rechazaParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> new Cita(null, "", null, "   "));
    }

    @Test
    @DisplayName("Cambiar el estado a confirmada")
    void cambiaEstadoAConfirmada() {
        // Preparar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Ejecutar
        cita.setEstado(EstadoCita.CONFIRMADA);
        // Comprobar
        assertEquals(EstadoCita.CONFIRMADA, cita.getEstado());
    }

    @Test
    @DisplayName("Cambiar el estado a cambio solicitado")
    void cambiaEstadoACambioSolicitado() {
        // Preparar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Ejecutar
        cita.setEstado(EstadoCita.CAMBIO_SOLICITADO);
        // Comprobar
        assertEquals(EstadoCita.CAMBIO_SOLICITADO, cita.getEstado());
    }

    @Test
    @DisplayName("Cambiar el estado a cancelada")
    void cambiaEstadoACancelada() {
        // Preparar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Ejecutar
        cita.setEstado(EstadoCita.CANCELADA);
        // Comprobar
        assertEquals(EstadoCita.CANCELADA, cita.getEstado());
    }

    @Test
    @DisplayName("Cambiar el estado a realizada")
    void cambiaEstadoARealizada() {
        // Preparar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Ejecutar
        cita.setEstado(EstadoCita.REALIZADA);
        // Comprobar
        assertEquals(EstadoCita.REALIZADA, cita.getEstado());
    }

    @Test
    @DisplayName("Rechaza un estado nulo")
    void rechazaEstadoNulo() {
        // Preparar
        Cita cita = new Cita("CITA-100", "12345678A", fecha, "Radiografía");
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class, () -> cita.setEstado(null));
    }
}
