package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionAgendasMedicosMockTest {

    private GestionAgendasMedicos gestionAgendas;

    @BeforeEach
    void prepararGestion() {
        gestionAgendas = new GestionAgendasMedicosMock();
    }

    @Test
    @DisplayName("Consulta los dos huecos del médico MED-101")
    void consultaLosDosHuecosDelMedico101() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        List<HuecoAgenda> resultado = gestionAgendas.consultarAgendaDiaria("MED-101", fecha);

        // Comprobar
        assertAll(
                () -> assertEquals(2, resultado.size()),
                () -> assertTrue(resultado.stream().anyMatch(hueco -> "H-001".equals(hueco.getIdHueco()))),
                () -> assertTrue(resultado.stream().anyMatch(hueco -> "H-002".equals(hueco.getIdHueco()))));
    }

    @Test
    @DisplayName("Consulta el hueco del médico MED-102")
    void consultaElHuecoDelMedico102() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        List<HuecoAgenda> resultado = gestionAgendas.consultarAgendaDiaria("MED-102", fecha);

        // Comprobar
        assertAll(
                () -> assertEquals(1, resultado.size()),
                () -> assertEquals("H-003", resultado.get(0).getIdHueco()));
    }

    @Test
    @DisplayName("Devuelve una lista vacía para un médico inexistente")
    void devuelveListaVaciaParaMedicoInexistente() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        List<HuecoAgenda> resultado = gestionAgendas.consultarAgendaDiaria("MED-999", fecha);

        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Devuelve una lista vacía para una fecha sin registros")
    void devuelveListaVaciaParaFechaSinRegistros() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 25);

        // Ejecutar
        List<HuecoAgenda> resultado = gestionAgendas.consultarAgendaDiaria("MED-101", fecha);

        // Comprobar
        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Rechaza consultar con identificador de médico nulo")
    void rechazaConsultarConMedicoNulo() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.consultarAgendaDiaria(null, fecha));
    }

    @Test
    @DisplayName("Rechaza consultar con identificador de médico vacío o en blanco")
    void rechazaConsultarConMedicoVacio() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.consultarAgendaDiaria("", fecha)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.consultarAgendaDiaria("   ", fecha)));
    }

    @Test
    @DisplayName("Rechaza consultar con fecha nula")
    void rechazaConsultarConFechaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.consultarAgendaDiaria("MED-101", null));
    }

    @Test
    @DisplayName("Crea un hueco que termina exactamente al inicio de otro")
    void creaHuecoEnLaFronteraIzquierda() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);
        LocalTime inicio = LocalTime.of(8, 30);
        LocalTime fin = LocalTime.of(9, 0);

        // Ejecutar
        HuecoAgenda resultado = gestionAgendas.habilitarHuecoAgenda(
                "MED-101", fecha, inicio, fin);

        // Comprobar
        assertAll(
                () -> assertEquals("MED-101", resultado.getIdMedico()),
                () -> assertEquals(inicio, resultado.getHoraInicio()),
                () -> assertEquals(fin, resultado.getHoraFin()),
                () -> assertEquals(EstadoHueco.DISPONIBLE, resultado.getEstado()));
    }

    @Test
    @DisplayName("Rechaza un hueco duplicado exactamente con H-002")
    void rechazaHuecoDuplicadoConH2() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, LocalTime.of(9, 30), LocalTime.of(10, 0)));
    }

    @Test
    @DisplayName("Rechaza un hueco que se solapa parcialmente")
    void rechazaHuecoSolapadoParcialmente() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, LocalTime.of(9, 15), LocalTime.of(9, 45)));
    }

    @Test
    @DisplayName("Crea un hueco posterior libre")
    void creaHuecoPosteriorLibre() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        HuecoAgenda resultado = gestionAgendas.habilitarHuecoAgenda(
                "MED-101", fecha, LocalTime.of(10, 30), LocalTime.of(11, 0));

        // Comprobar
        assertAll(
                () -> assertEquals(LocalTime.of(10, 30), resultado.getHoraInicio()),
                () -> assertEquals(LocalTime.of(11, 0), resultado.getHoraFin()),
                () -> assertFalse(resultado.getIdHueco().isBlank()));
    }

    @Test
    @DisplayName("Crea un hueco válido en el límite inferior del día")
    void creaHuecoEnLimiteInferior() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        HuecoAgenda resultado = gestionAgendas.habilitarHuecoAgenda(
                "MED-101", fecha, LocalTime.MIDNIGHT, LocalTime.of(0, 30));

        // Comprobar
        assertEquals(LocalTime.MIDNIGHT, resultado.getHoraInicio());
    }

    @Test
    @DisplayName("Crea un hueco válido cerca del límite superior del día")
    void creaHuecoCercaLimiteSuperior() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        HuecoAgenda resultado = gestionAgendas.habilitarHuecoAgenda(
                "MED-101", fecha, LocalTime.of(23, 30), LocalTime.of(23, 59));

        // Comprobar
        assertEquals(LocalTime.of(23, 59), resultado.getHoraFin());
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con identificador de médico nulo")
    void rechazaHabilitarConMedicoNulo() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        null, fecha, LocalTime.of(11, 0), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con identificador de médico vacío")
    void rechazaHabilitarConMedicoVacio() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "", fecha, LocalTime.of(11, 0), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("Permite habilitar un hueco para un médico inexistente")
    void habilitaHuecoParaMedicoInexistente() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        HuecoAgenda resultado = gestionAgendas.habilitarHuecoAgenda(
                "MED-999", fecha, LocalTime.of(11, 0), LocalTime.of(11, 30));

        // Comprobar
        assertEquals("MED-999", resultado.getIdMedico());
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con fecha nula")
    void rechazaHabilitarConFechaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", null, LocalTime.of(11, 0), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con hora de inicio nula")
    void rechazaHabilitarConHoraInicioNula() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, null, LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con hora de fin nula")
    void rechazaHabilitarConHoraFinNula() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, LocalTime.of(11, 0), null));
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con horas iguales")
    void rechazaHabilitarConHorasIguales() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, LocalTime.of(11, 30), LocalTime.of(11, 30)));
    }

    @Test
    @DisplayName("Rechaza habilitar un hueco con hora de fin anterior")
    void rechazaHabilitarConHoraFinAnterior() {
        // Preparar
        LocalDate fecha = LocalDate.of(2026, 11, 24);

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.habilitarHuecoAgenda(
                        "MED-101", fecha, LocalTime.of(11, 30), LocalTime.of(11, 0)));
    }

    @Test
    @DisplayName("Bloquea un hueco disponible")
    void bloqueaHuecoDisponible() {
        // Preparar
        // Ejecutar
        boolean resultado = gestionAgendas.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.BLOQUEADO,
                        gestionAgendas.consultarAgendaDiaria("MED-101", LocalDate.of(2026, 11, 24))
                                .get(0).getEstado()));
    }

    @Test
    @DisplayName("Rechaza bloquear un hueco ocupado")
    void rechazaBloquearHuecoOcupado() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.bloquearHuecoAgenda("H-002", "Operación clínica"));
    }

    @Test
    @DisplayName("Rechaza bloquear un hueco inexistente")
    void rechazaBloquearHuecoInexistente() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.bloquearHuecoAgenda("H-999", "Mantenimiento"));
    }

    @Test
    @DisplayName("Rechaza bloquear con identificador de hueco nulo")
    void rechazaBloquearConIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.bloquearHuecoAgenda(null, "Mantenimiento"));
    }

    @Test
    @DisplayName("Rechaza bloquear con identificador de hueco vacío o en blanco")
    void rechazaBloquearConIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.bloquearHuecoAgenda("", "Mantenimiento")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.bloquearHuecoAgenda("   ", "Mantenimiento")));
    }

    @Test
    @DisplayName("Rechaza bloquear con motivo nulo")
    void rechazaBloquearConMotivoNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.bloquearHuecoAgenda("H-001", null));
    }

    @Test
    @DisplayName("Rechaza bloquear con motivo vacío o en blanco")
    void rechazaBloquearConMotivoVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.bloquearHuecoAgenda("H-001", "")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.bloquearHuecoAgenda("H-001", "   ")));
    }

    @Test
    @DisplayName("Mantiene bloqueado un hueco al bloquearlo dos veces")
    void bloqueaHuecoPorSegundaVez() {
        // Preparar
        gestionAgendas.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Ejecutar
        boolean resultado = gestionAgendas.bloquearHuecoAgenda("H-001", "Segunda solicitud");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.BLOQUEADO,
                        gestionAgendas.consultarAgendaDiaria("MED-101", LocalDate.of(2026, 11, 24))
                                .get(0).getEstado()));
    }

    @Test
    @DisplayName("Desbloquea un hueco bloqueado")
    void desbloqueaHuecoBloqueado() {
        // Preparar
        gestionAgendas.bloquearHuecoAgenda("H-001", "Mantenimiento");

        // Ejecutar
        boolean resultado = gestionAgendas.desbloquearHuecoAgenda("H-001");

        // Comprobar
        assertAll(
                () -> assertTrue(resultado),
                () -> assertEquals(EstadoHueco.DISPONIBLE,
                        gestionAgendas.consultarAgendaDiaria("MED-101", LocalDate.of(2026, 11, 24))
                                .get(0).getEstado()));
    }

    @Test
    @DisplayName("Rechaza desbloquear un hueco disponible")
    void rechazaDesbloquearHuecoDisponible() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.desbloquearHuecoAgenda("H-003"));
    }

    @Test
    @DisplayName("Rechaza desbloquear un hueco ocupado")
    void rechazaDesbloquearHuecoOcupado() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.desbloquearHuecoAgenda("H-002"));
    }

    @Test
    @DisplayName("Rechaza desbloquear un hueco inexistente")
    void rechazaDesbloquearHuecoInexistente() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.desbloquearHuecoAgenda("H-999"));
    }

    @Test
    @DisplayName("Rechaza desbloquear con identificador nulo")
    void rechazaDesbloquearConIdNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.desbloquearHuecoAgenda(null));
    }

    @Test
    @DisplayName("Rechaza desbloquear con identificador vacío o en blanco")
    void rechazaDesbloquearConIdVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.desbloquearHuecoAgenda("")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> gestionAgendas.desbloquearHuecoAgenda("   ")));
    }

    @Test
    @DisplayName("Rechaza desbloquear dos veces el mismo hueco")
    void rechazaDesbloquearHuecoPorSegundaVez() {
        // Preparar
        gestionAgendas.bloquearHuecoAgenda("H-001", "Mantenimiento");
        gestionAgendas.desbloquearHuecoAgenda("H-001");

        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> gestionAgendas.desbloquearHuecoAgenda("H-001"));
    }
}
