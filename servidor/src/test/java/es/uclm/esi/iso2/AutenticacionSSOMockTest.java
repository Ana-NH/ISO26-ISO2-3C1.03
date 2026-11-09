package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class AutenticacionSSOMockTest {

    private final AutenticacionSSO autenticacion = new AutenticacionSSOMock();

    @Test
    void autenticaPaciente() {
        assertEquals("Paciente", autenticacion.autenticar("12345678A", "paciente123"));
    }

    @Test
    void autenticaMedico() {
        assertEquals("Medico", autenticacion.autenticar("87654321B", "medico123"));
    }

    @Test
    void autenticaAdministrativo() {
        assertEquals("Administrativo", autenticacion.autenticar("11223344C", "administrativo123"));
    }

    @Test
    void autenticaAdministrador() {
        assertEquals("Administrador", autenticacion.autenticar("44332211D", "administrador123"));
    }

    @Test
    void rechazaCredencialesIncorrectas() {
        assertNull(autenticacion.autenticar("12345678A", "contrasenaIncorrecta"));
    }

    @Test
    void rechazaUsuarioNoRegistrado() {
        assertNull(autenticacion.autenticar("99999999Z", "cualquierContrasena"));
    }
}
