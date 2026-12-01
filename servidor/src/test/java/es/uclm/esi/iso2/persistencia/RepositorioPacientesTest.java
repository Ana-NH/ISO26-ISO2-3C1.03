package es.uclm.esi.iso2.persistencia;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.Paciente;

class RepositorioPacientesTest {
    private final RepositorioPacientes repositorio = new RepositorioPacientes();

    @Test
    @DisplayName("CP-36")
    void repositorioNuevoEmpiezaVacio() {
        assertFalse(repositorio.existePorDni("TEST001"));
        assertFalse(repositorio.existePorDni("TEST002"));
    }

    @Test
    @DisplayName("CP-37")
    void recuperaPacienteGuardadoPorSuDni() {
        Paciente paciente = pacienteFicticio();

        repositorio.guardar(paciente);
        Paciente recuperado = repositorio.buscarPorDni("TEST001");

        assertSame(paciente, recuperado);
    }

    @Test
    @DisplayName("CP-38")
    void distingueDniRegistradoDeDniInexistente() {
        repositorio.guardar(pacienteFicticio());

        assertTrue(repositorio.existePorDni("TEST001"));
        assertFalse(repositorio.existePorDni("TEST002"));
    }

    @Test
    @DisplayName("CP-39")
    void busquedaDeDniInexistenteDevuelveNull() {
        repositorio.guardar(pacienteFicticio());

        assertNull(repositorio.buscarPorDni("TEST002"));
    }

    private static Paciente pacienteFicticio() {
        return new Paciente("TEST001", "NombreUno", "ApellidosUno", LocalDate.of(1990, 5, 14),
                "600000001", "paciente@example.com");
    }
}
