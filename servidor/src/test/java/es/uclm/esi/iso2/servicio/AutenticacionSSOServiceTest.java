package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.contratos.Rol;

class AutenticacionSSOServiceTest {

    private static final String DNI_PACIENTE = "12345678A";
    private static final String CONTRASENA_PACIENTE = "paciente123";

    @ParameterizedTest(name = "Autentica {2} con las credenciales correctas")
    @MethodSource("credencialesValidas")
    @DisplayName("Autentica cada rol")
    void autenticaCadaRol(String dni, String contrasena, Rol rolEsperado) {
        // Preparar
        AutenticacionSSOService servicio = new AutenticacionSSOService(new ProveedorSSOMock());

        // Ejecutar
        Rol resultado = servicio.autenticar(dni, contrasena);

        // Comprobar
        assertEquals(rolEsperado, resultado);
    }

    static Stream<Arguments> credencialesValidas() {
        return Stream.of(
                Arguments.of("12345678A", "paciente123", Rol.PACIENTE),
                Arguments.of("87654321B", "medico123", Rol.MEDICO),
                Arguments.of("11223344C", "administrativo123", Rol.ADMINISTRATIVO),
                Arguments.of("44332211D", "administrador123", Rol.ADMINISTRADOR));
    }

    @ParameterizedTest(name = "Credenciales incorrectas: dni={0}, contraseña={1}")
    @MethodSource("credencialesIncorrectas")
    @DisplayName("Devuelve null para credenciales incorrectas")
    void devuelveNullParaCredencialesIncorrectas(String dni, String contrasena) {
        // Preparar
        AutenticacionSSOService servicio = new AutenticacionSSOService(new ProveedorSSOMock());

        // Ejecutar
        Rol resultado = servicio.autenticar(dni, contrasena);

        // Comprobar
        assertNull(resultado);
    }

    static Stream<Arguments> credencialesIncorrectas() {
        return Stream.of(
                Arguments.of("99999999Z", CONTRASENA_PACIENTE),
                Arguments.of(DNI_PACIENTE, "contrasenaIncorrecta"),
                Arguments.of("87654321B", CONTRASENA_PACIENTE),
                Arguments.of(DNI_PACIENTE, "paciente123 "),
                Arguments.of(" 12345678A", CONTRASENA_PACIENTE),
                Arguments.of("12345678", CONTRASENA_PACIENTE),
                Arguments.of("12345678AA", CONTRASENA_PACIENTE));
    }

    @ParameterizedTest(name = "Rechaza sin delegar: dni={0}, contraseña={1}")
    @MethodSource("combinacionesEntradasInvalidas")
    @DisplayName("Rechaza entradas inválidas antes de llamar al proveedor")
    void rechazaEntradasInvalidasSinDelegar(String dni, String contrasena) {
        // Preparar
        AtomicInteger llamadasAlProveedor = new AtomicInteger();
        ProveedorSSO proveedor = (dniRecibido, contrasenaRecibida) -> {
            llamadasAlProveedor.incrementAndGet();
            return Rol.PACIENTE;
        };
        AutenticacionSSOService servicio = new AutenticacionSSOService(proveedor);

        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.autenticar(dni, contrasena));

        // Comprobar
        assertEquals(0, llamadasAlProveedor.get());
    }

    static Stream<Arguments> combinacionesEntradasInvalidas() {
        String[] valoresDni = { DNI_PACIENTE, null, "", "   " };
        String[] valoresContrasena = { CONTRASENA_PACIENTE, null, "", "   " };

        return Stream.of(valoresDni)
                .flatMap(dni -> Stream.of(valoresContrasena)
                        .filter(contrasena -> !(DNI_PACIENTE.equals(dni)
                                && CONTRASENA_PACIENTE.equals(contrasena)))
                        .map(contrasena -> Arguments.of(dni, contrasena)));
    }

    @Test
    @DisplayName("Rechaza un proveedor nulo al construir el servicio")
    void rechazaProveedorNulo() {
        // Preparar
        // Ejecutar
        // Comprobar
        assertThrows(NullPointerException.class, () -> new AutenticacionSSOService(null));
    }

    @Test
    @DisplayName("Delega las entradas válidas sin modificarlas")
    void delegaEntradasSinModificarlas() {
        // Preparar
        String dni = new String(" 12345678A ");
        String contrasena = new String(" clave ");
        AtomicReference<String> dniRecibido = new AtomicReference<>();
        AtomicReference<String> contrasenaRecibida = new AtomicReference<>();
        ProveedorSSO proveedor = (dniProveedor, contrasenaProveedor) -> {
            dniRecibido.set(dniProveedor);
            contrasenaRecibida.set(contrasenaProveedor);
            return Rol.ADMINISTRADOR;
        };
        AutenticacionSSOService servicio = new AutenticacionSSOService(proveedor);

        // Ejecutar
        Rol resultado = servicio.autenticar(dni, contrasena);

        // Comprobar
        assertEquals(Rol.ADMINISTRADOR, resultado);
        assertSame(dni, dniRecibido.get());
        assertSame(contrasena, contrasenaRecibida.get());
    }
}
