package es.uclm.esi.iso2.persistencia;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RepositorioAgendasMedicosTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 11, 24);

    @Test
    @DisplayName("CP-62 El repositorio nuevo empieza vacío")
    void cp62_repositorioNuevoVacio() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar
        List<HuecoAgenda> agenda = repositorio.consultarPorMedicoYFecha("MED-101", FECHA);

        // Comprobar
        assertTrue(agenda.isEmpty());
    }

    @Test
    @DisplayName("CP-63 Guarda y recupera un hueco por su ID")
    void cp63_guardaYBuscaPorId() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();
        HuecoAgenda hueco = crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30));

        // Ejecutar
        repositorio.guardar(hueco);
        HuecoAgenda recuperado = repositorio.buscarPorId("H-001");

        // Comprobar
        assertAll(
                () -> assertEquals(hueco.getIdHueco(), recuperado.getIdHueco()),
                () -> assertEquals(hueco.getIdMedico(), recuperado.getIdMedico()),
                () -> assertEquals(hueco.getHoraInicio(), recuperado.getHoraInicio()),
                () -> assertEquals(hueco.getHoraFin(), recuperado.getHoraFin()));
    }

    @Test
    @DisplayName("CP-64 Rechaza guardar null")
    void cp64_rechazaGuardarNulo() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar / Comprobar
        assertThrows(IllegalArgumentException.class, () -> repositorio.guardar(null));
    }

    @Test
    @DisplayName("CP-65 La búsqueda de un ID inexistente devuelve null")
    void cp65_buscaIdInexistente() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar
        HuecoAgenda resultado = repositorio.buscarPorId("H-999");

        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("CP-66 La búsqueda de un ID nulo devuelve null")
    void cp66_buscaIdNulo() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar
        HuecoAgenda resultado = repositorio.buscarPorId(null);

        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("CP-67 existePorId devuelve true para un ID guardado")
    void cp67_idGuardadoExiste() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();
        repositorio.guardar(crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30)));

        // Ejecutar
        boolean existe = repositorio.existePorId("H-001");

        // Comprobar
        assertTrue(existe);
    }

    @Test
    @DisplayName("CP-68 existePorId devuelve false para un ID inexistente")
    void cp68_idInexistenteNoExiste() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar
        boolean existe = repositorio.existePorId("H-999");

        // Comprobar
        assertFalse(existe);
    }

    @Test
    @DisplayName("CP-69 existePorId devuelve false para null")
    void cp69_idNuloNoExiste() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();

        // Ejecutar
        boolean existe = repositorio.existePorId(null);

        // Comprobar
        assertFalse(existe);
    }

    @Test
    @DisplayName("CP-70 Guardar el mismo ID actualiza el registro existente")
    void cp70_actualizaRegistroPorId() {
        // Preparar
        RepositorioAgendasMedicos repositorio = new RepositorioAgendasMedicos();
        repositorio.guardar(crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30)));
        HuecoAgenda actualizado = crearHueco("H-001", LocalTime.of(10, 0), LocalTime.of(10, 30));

        // Ejecutar
        repositorio.guardar(actualizado);

        // Comprobar
        List<HuecoAgenda> agenda = repositorio.consultarPorMedicoYFecha("MED-101", FECHA);
        assertAll(
                () -> assertEquals(1, agenda.size()),
                () -> assertEquals(LocalTime.of(10, 0), agenda.get(0).getHoraInicio()),
                () -> assertEquals(LocalTime.of(10, 30), agenda.get(0).getHoraFin()));
    }

    @Test
    @DisplayName("CP-72 Dos repositorios mantienen sus datos aislados")
    void cp72_repositoriosAislados() {
        // Preparar
        RepositorioAgendasMedicos primero = new RepositorioAgendasMedicos();
        RepositorioAgendasMedicos segundo = new RepositorioAgendasMedicos();

        // Ejecutar
        primero.guardar(crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30)));

        // Comprobar
        assertTrue(primero.existePorId("H-001"));
        assertTrue(segundo.consultarPorMedicoYFecha("MED-101", FECHA).isEmpty());
    }

    @Test
    @DisplayName("PER-H-01")
    void conservaLosHuecosAnteMutacionesExternas() {
        var repositorio = new RepositorioAgendasMedicos();
        var hueco = crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30));
        repositorio.guardar(hueco);

        ocupar(hueco, "C-EXTERNA");
        ocupar(repositorio.buscarPorId("H-001"), "C-LECTURA");
        ocupar(repositorio.consultarPorMedicoYFecha("MED-101", FECHA).getFirst(), "C-AGENDA");

        comprobarHueco(repositorio.buscarPorId("H-001"), EstadoHueco.DISPONIBLE, null);
    }

    @Test
    @DisplayName("PER-H-02")
    void restauraConUnaCopiaDelHuecoAnterior() {
        var repositorio = new RepositorioAgendasMedicos();
        var anterior = crearHueco("H-001", LocalTime.of(9, 0), LocalTime.of(9, 30));
        ocupar(anterior, "C-ORIGINAL");
        repositorio.guardar(crearHueco("H-001", LocalTime.of(10, 0), LocalTime.of(10, 30)));

        repositorio.restaurar(anterior);
        anterior.setEstado(EstadoHueco.DISPONIBLE);
        anterior.setIdCitaAsociada(null);

        comprobarHueco(repositorio.buscarPorId("H-001"), EstadoHueco.OCUPADO, "C-ORIGINAL");
    }

    private static void ocupar(HuecoAgenda hueco, String idCita) {
        hueco.setEstado(EstadoHueco.OCUPADO);
        hueco.setIdCitaAsociada(idCita);
    }

    private static void comprobarHueco(HuecoAgenda hueco, EstadoHueco estado, String idCita) {
        assertAll(
                () -> assertEquals("H-001", hueco.getIdHueco()),
                () -> assertEquals("MED-101", hueco.getIdMedico()),
                () -> assertEquals(FECHA, hueco.getFecha()),
                () -> assertEquals(LocalTime.of(9, 0), hueco.getHoraInicio()),
                () -> assertEquals(LocalTime.of(9, 30), hueco.getHoraFin()),
                () -> assertEquals(estado, hueco.getEstado()),
                () -> assertEquals(idCita, hueco.getIdCitaAsociada()));
    }

    private static HuecoAgenda crearHueco(String id, LocalTime inicio, LocalTime fin) {
        return new HuecoAgenda(id, "MED-101", FECHA, inicio, fin);
    }
}
