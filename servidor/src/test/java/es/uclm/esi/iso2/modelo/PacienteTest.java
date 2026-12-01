package es.uclm.esi.iso2.modelo;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PacienteTest {
    private static final LocalDate FECHA = LocalDate.of(1990, 5, 14);

    @Test
    @DisplayName("CP-29")
    void constructorConservaDatosEInicializaActivo() {
        Paciente paciente = pacienteInicial();

        assertDatosIniciales(paciente);
    }

    @ParameterizedTest(name = "CP-30 {0}")
    @MethodSource("constructoresInvalidos")
    void constructorRechazaDatosInvalidos(String campo, Executable construir) {
        assertThrows(IllegalArgumentException.class, construir);
    }

    private static Stream<Arguments> constructoresInvalidos() {
        return Stream.of(
                Arguments.of("DNI nulo", (Executable) () -> new Paciente(null, "NombreUno", "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("DNI vacio", (Executable) () -> new Paciente("", "NombreUno", "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("DNI blanco", (Executable) () -> new Paciente(" ", "NombreUno", "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("nombre nulo", (Executable) () -> new Paciente("TEST001", null, "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("nombre vacio", (Executable) () -> new Paciente("TEST001", "", "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("nombre blanco", (Executable) () -> new Paciente("TEST001", " ", "ApellidosUno", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("apellidos nulo", (Executable) () -> new Paciente("TEST001", "NombreUno", null, FECHA, "600000001", "paciente@example.com")),
                Arguments.of("apellidos vacio", (Executable) () -> new Paciente("TEST001", "NombreUno", "", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("apellidos blanco", (Executable) () -> new Paciente("TEST001", "NombreUno", " ", FECHA, "600000001", "paciente@example.com")),
                Arguments.of("fecha nulo", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", null, "600000001", "paciente@example.com")),
                Arguments.of("telefono nulo", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, null, "paciente@example.com")),
                Arguments.of("telefono vacio", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, "", "paciente@example.com")),
                Arguments.of("telefono blanco", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, " ", "paciente@example.com")),
                Arguments.of("email nulo", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, "600000001", null)),
                Arguments.of("email vacio", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, "600000001", "")),
                Arguments.of("email blanco", (Executable) () -> new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA, "600000001", " ")));
    }

    @Test
    @DisplayName("CP-31")
    void settersActualizanDatosValidos() {
        Paciente paciente = pacienteInicial();
        LocalDate nuevaFecha = LocalDate.of(1991, 6, 15);

        paciente.setNombre("NombreDos");
        paciente.setApellidos("ApellidosDos");
        paciente.setFechaNacimiento(nuevaFecha);
        paciente.setTelefono("600000002");
        paciente.setEmail("actualizado@example.com");

        assertAll(
                () -> assertEquals("TEST001", paciente.getDni()),
                () -> assertEquals("NombreDos", paciente.getNombre()),
                () -> assertEquals("ApellidosDos", paciente.getApellidos()),
                () -> assertEquals(nuevaFecha, paciente.getFechaNacimiento()),
                () -> assertEquals("600000002", paciente.getTelefono()),
                () -> assertEquals("actualizado@example.com", paciente.getEmail()),
                () -> assertTrue(paciente.isActivo()));
    }

    @ParameterizedTest(name = "CP-32 nombre [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void setterDeNombreRechazaValorInvalido(String valor) {
        Paciente paciente = pacienteInicial();

        assertThrows(IllegalArgumentException.class, () -> paciente.setNombre(valor));

        assertDatosIniciales(paciente);
    }

    @ParameterizedTest(name = "CP-32 apellidos [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void setterDeApellidosRechazaValorInvalido(String valor) {
        Paciente paciente = pacienteInicial();

        assertThrows(IllegalArgumentException.class, () -> paciente.setApellidos(valor));

        assertDatosIniciales(paciente);
    }

    @ParameterizedTest(name = "CP-32 telefono [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void setterDeTelefonoRechazaValorInvalido(String valor) {
        Paciente paciente = pacienteInicial();

        assertThrows(IllegalArgumentException.class, () -> paciente.setTelefono(valor));

        assertDatosIniciales(paciente);
    }

    @ParameterizedTest(name = "CP-32 email [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void setterDeEmailRechazaValorInvalido(String valor) {
        Paciente paciente = pacienteInicial();

        assertThrows(IllegalArgumentException.class, () -> paciente.setEmail(valor));

        assertDatosIniciales(paciente);
    }

    @Test
    @DisplayName("CP-32 fecha nula")
    void setterDeFechaRechazaNulo() {
        Paciente paciente = pacienteInicial();

        assertThrows(IllegalArgumentException.class, () -> paciente.setFechaNacimiento(null));

        assertDatosIniciales(paciente);
    }

    @Test
    @DisplayName("CP-33")
    void pacientesConMismoDniSonIgualesYTienenMismoHash() {
        Paciente primero = pacienteInicial();
        Paciente segundo = new Paciente("TEST001", "Otro", "Nombre", FECHA,
                "600000002", "otro@example.com");

        assertNotSame(primero, segundo);
        assertEquals(primero, segundo);
        assertEquals(primero.hashCode(), segundo.hashCode());
    }

    @Test
    @DisplayName("CP-34")
    void pacientesConDistintoDniSonDistintos() {
        Paciente primero = pacienteInicial();
        Paciente segundo = new Paciente("TEST002", "NombreUno", "ApellidosUno", FECHA,
                "600000001", "paciente@example.com");

        assertFalse(primero.equals(segundo));
    }

    @Test
    @DisplayName("CP-35")
    void comparaConLaMismaInstanciaNullYOtroTipo() {
        Paciente paciente = pacienteInicial();

        assertAll(
                () -> assertTrue(paciente.equals(paciente)),
                () -> assertFalse(paciente.equals(null)),
                () -> assertFalse(paciente.equals("TEST001")));
    }

    @Test
    @DisplayName("CP-40")
    void bajaDirectaCambiaEstadoAInactivo() {
        Paciente paciente = pacienteInicial();

        paciente.darDeBaja();

        assertFalse(paciente.isActivo());
    }

    private static Paciente pacienteInicial() {
        return new Paciente("TEST001", "NombreUno", "ApellidosUno", FECHA,
                "600000001", "paciente@example.com");
    }

    private static void assertDatosIniciales(Paciente paciente) {
        assertAll(
                () -> assertEquals("TEST001", paciente.getDni()),
                () -> assertEquals("NombreUno", paciente.getNombre()),
                () -> assertEquals("ApellidosUno", paciente.getApellidos()),
                () -> assertEquals(FECHA, paciente.getFechaNacimiento()),
                () -> assertEquals("600000001", paciente.getTelefono()),
                () -> assertEquals("paciente@example.com", paciente.getEmail()),
                () -> assertTrue(paciente.isActivo()));
    }
}
