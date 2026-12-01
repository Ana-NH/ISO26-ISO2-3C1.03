package es.uclm.esi.iso2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.modelo.Rol;
import es.uclm.esi.iso2.servicio.AutenticacionSSO;

class AutenticacionSSOMockTest {

    private AutenticacionSSO autenticacion;

    @BeforeEach
    void prepararAutenticacion() {
        autenticacion = new AutenticacionSSOMock();
    }

    @Test
    @DisplayName("Autentica al usuario paciente")
    void autenticaPaciente() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("12345678A", "paciente123");
        // Comprobar
        assertEquals(Rol.PACIENTE, resultado);
    }

    @Test
    @DisplayName("Autentica al usuario médico")
    void autenticaMedico() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("87654321B", "medico123");
        // Comprobar
        assertEquals(Rol.MEDICO, resultado);
    }

    @Test
    @DisplayName("Autentica al usuario administrativo")
    void autenticaAdministrativo() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("11223344C", "administrativo123");
        // Comprobar
        assertEquals(Rol.ADMINISTRATIVO, resultado);
    }

    @Test
    @DisplayName("Autentica al usuario administrador")
    void autenticaAdministrador() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("44332211D", "administrador123");
        // Comprobar
        assertEquals(Rol.ADMINISTRADOR, resultado);
    }

    @Test
    @DisplayName("Rechaza un DNI nulo")
    void rechazaDniNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar(null, "paciente123"));
    }

    @Test
    @DisplayName("Rechaza una contraseña nula")
    void rechazaContrasenaNula() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("12345678A", null));
    }

    @Test
    @DisplayName("Rechaza un DNI vacío")
    void rechazaDniVacio() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("", "paciente123"));
    }

    @Test
    @DisplayName("Rechaza una contraseña vacía")
    void rechazaContrasenaVacia() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("12345678A", ""));
    }

    @Test
    @DisplayName("Rechaza un DNI compuesto solo por espacios")
    void rechazaDniSoloEspacios() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("   ", "paciente123"));
    }

    @Test
    @DisplayName("Rechaza una contraseña compuesta solo por espacios")
    void rechazaContrasenaSoloEspacios() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("12345678A", "   "));
    }

    @Test
    @DisplayName("Rechaza ambos parámetros nulos")
    void rechazaParametrosNulos() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar(null, null));
    }

    @Test
    @DisplayName("Rechaza ambos parámetros vacíos")
    void rechazaParametrosVacios() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(IllegalArgumentException.class,
                () -> autenticacion.autenticar("", ""));
    }

    @Test
    @DisplayName("Rechaza un DNI que no existe")
    void rechazaDniInexistente() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("99999999Z", "paciente123");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza una contraseña incorrecta")
    void rechazaContrasenaIncorrecta() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("12345678A", "contrasenaIncorrecta");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza una combinación DNI y contraseña no coincidente")
    void rechazaCombinacionNoCoincidente() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("87654321B", "paciente123");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza una contraseña con espacio final")
    void rechazaContrasenaConEspacioFinal() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("12345678A", "paciente123 ");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza un DNI con espacio inicial")
    void rechazaDniConEspacioInicial() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar(" 12345678A", "paciente123");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza un DNI con longitud 8")
    void rechazaDniLongitud8() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("12345678", "paciente123");
        // Comprobar
        assertNull(resultado);
    }

    @Test
    @DisplayName("Rechaza un DNI con longitud 10")
    void rechazaDniLongitud10() {
        // Preparar
        // Ejecutar
        Rol resultado = autenticacion.autenticar("12345678AA", "paciente123");
        // Comprobar
        assertNull(resultado);
    }
}
