package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionHistorialPruebasPacienteMockTest {

    private GestionHistorialPruebasPaciente gestionHistorial;

    @BeforeEach
    void prepararGestion() {
        gestionHistorial = new GestionHistorialPruebasPacienteMock();
    }

    @Test
    @DisplayName("Consulta las dos pruebas del primer paciente")
    void consultaHistorialPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPruebas("12345678A");
        // Comprobar
        assertEquals(2, resultado.size());
        assertEquals("PRUEBA-001", resultado.get(0).getIdPrueba());
        assertEquals("PRUEBA-002", resultado.get(1).getIdPrueba());
        assertTrue(resultado.stream()
                .allMatch(prueba -> "12345678A".equals(prueba.getDniPaciente())));
    }

    @Test
    @DisplayName("Consulta la prueba del segundo paciente")
    void consultaHistorialSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPruebas("99999999X");
        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("PRUEBA-003", resultado.get(0).getIdPrueba());
        assertEquals("99999999X", resultado.get(0).getDniPaciente());
    }

    @Test
    @DisplayName("Devuelve lista vacía para paciente sin pruebas")
    void consultaHistorialPacienteSinPruebas() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPruebas("00000000B");
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar historial con DNI nulo")
    void rechazaConsultarHistorialDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPruebas(null));
    }

    @Test
    @DisplayName("Rechaza consultar historial con DNI vacío")
    void rechazaConsultarHistorialDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPruebas(""));
    }

    @Test
    @DisplayName("Rechaza consultar historial con DNI compuesto por espacios")
    void rechazaConsultarHistorialDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPruebas("   "));
    }

    @Test
    @DisplayName("Filtra radiografías del primer paciente")
    void filtraRadiografiasPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "12345678A", ModalidadPrueba.RADIOGRAFIA);
        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("PRUEBA-001", resultado.get(0).getIdPrueba());
    }

    @Test
    @DisplayName("Filtra ecografías del primer paciente")
    void filtraEcografiasPrimerPaciente() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "12345678A", ModalidadPrueba.ECOGRAFIA);
        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("PRUEBA-002", resultado.get(0).getIdPrueba());
        assertFalse(resultado.get(0).isInformeDisponible());
    }

    @Test
    @DisplayName("Filtra TAC del segundo paciente")
    void filtraTacSegundoPaciente() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "99999999X", ModalidadPrueba.TAC);
        // Comprobar
        assertEquals(1, resultado.size());
        assertEquals("PRUEBA-003", resultado.get(0).getIdPrueba());
    }

    @Test
    @DisplayName("Devuelve lista vacía si el primer paciente no tiene TAC")
    void pacienteSinTacRecibeListaVacia() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "12345678A", ModalidadPrueba.TAC);
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Devuelve lista vacía si el segundo paciente no tiene radiografías")
    void segundoPacienteSinRadiografiaRecibeListaVacia() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "99999999X", ModalidadPrueba.RADIOGRAFIA);
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Devuelve lista vacía para paciente sin pruebas y modalidad mamografía")
    void pacienteSinPruebasYMamografiaRecibeListaVacia() {
        // Preparar
        // Ejecutar
        List<PruebaRealizada> resultado =
                gestionHistorial.consultarHistorialPorModalidad(
                        "00000000B", ModalidadPrueba.MAMOGRAFIA);
        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Rechaza filtrar por modalidad con DNI nulo")
    void rechazaFiltrarDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPorModalidad(
                        null, ModalidadPrueba.RADIOGRAFIA));
    }

    @Test
    @DisplayName("Rechaza filtrar por modalidad nula")
    void rechazaFiltrarModalidadNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPorModalidad(
                        "12345678A", null));
    }

    @Test
    @DisplayName("Rechaza filtrar con DNI vacío y modalidad nula")
    void rechazaFiltrarDniVacioYModalidadNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPorModalidad("", null));
    }

    @Test
    @DisplayName("Rechaza filtrar con DNI compuesto por espacios")
    void rechazaFiltrarDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarHistorialPorModalidad(
                        "   ", ModalidadPrueba.TAC));
    }

    @Test
    @DisplayName("Consulta el detalle de la primera prueba del primer paciente")
    void consultaDetallePrimeraPruebaPrimerPaciente() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("12345678A", "PRUEBA-001");
        // Comprobar
        assertEquals("PRUEBA-001", resultado.getIdPrueba());
        assertEquals("12345678A", resultado.getDniPaciente());
    }

    @Test
    @DisplayName("Consulta el detalle de la segunda prueba del primer paciente")
    void consultaDetalleSegundaPruebaPrimerPaciente() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("12345678A", "PRUEBA-002");
        // Comprobar
        assertEquals("PRUEBA-002", resultado.getIdPrueba());
        assertFalse(resultado.isInformeDisponible());
    }

    @Test
    @DisplayName("Consulta el detalle de la prueba del segundo paciente")
    void consultaDetallePruebaSegundoPaciente() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("99999999X", "PRUEBA-003");
        // Comprobar
        assertEquals("PRUEBA-003", resultado.getIdPrueba());
        assertEquals("99999999X", resultado.getDniPaciente());
    }

    @Test
    @DisplayName("Impide consultar una prueba perteneciente a otro paciente")
    void consultaDetallePruebaDeOtroPaciente() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("12345678A", "PRUEBA-003");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Impide cruzar el segundo paciente con una prueba ajena")
    void segundoPacienteConsultaPruebaAjena() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("99999999X", "PRUEBA-001");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Devuelve nulo para paciente e identificador inexistentes")
    void pacienteEIdInexistentesDevuelvenNulo() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("00000000B", "PRUEBA-999");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Devuelve nulo para un identificador inexistente")
    void consultaDetalleIdInexistente() {
        // Preparar
        // Ejecutar
        PruebaRealizada resultado =
                gestionHistorial.consultarDetallePrueba("12345678A", "PRUEBA-999");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza consultar detalle con DNI nulo")
    void rechazaDetalleDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba(null, "PRUEBA-001"));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con identificador nulo")
    void rechazaDetalleIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con DNI vacío")
    void rechazaDetalleDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("", "PRUEBA-001"));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con identificador vacío")
    void rechazaDetalleIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("12345678A", ""));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con DNI compuesto por espacios")
    void rechazaDetalleDniEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("   ", "PRUEBA-001"));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con identificador compuesto por espacios")
    void rechazaDetalleIdEnBlanco() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("12345678A", "   "));
    }

    @Test
    @DisplayName("Rechaza consultar detalle con DNI vacío e identificador nulo")
    void rechazaDetalleParametrosInvalidosCombinados() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionHistorial.consultarDetallePrueba("", null));
    }
}
