package es.uclm.esi.iso2.servicio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;

class GestionPacientesAdministrativoTest {
    private static final String DNI = "TEST001";
    private static final String INEXISTENTE = "TEST002";
    private static final Datos INICIALES = new Datos("TEST001", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com");
    private static final Datos NUEVOS = new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com");

    private final RepositorioPacientes repositorio = new RepositorioPacientes();
    private final GestionPacientesAdministrativo servicio = new GestionPacientesAdministrativoImpl(repositorio);

    @Test
    @DisplayName("CP-01")
    void altaRegistraPacienteActivoConTodosSusDatos() {
        Paciente creado = alta(INICIALES);

        assertEstado(INICIALES, true, creado);
        assertSame(creado, servicio.consultarPaciente(DNI));
        assertSame(creado, repositorio.buscarPorDni(DNI));
    }

    @Test
    @DisplayName("CP-02")
    void altaRechazaDniDuplicadoActivo() {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> alta(NUEVOS));

        assertConservado(original, true);
    }

    @Test
    @DisplayName("CP-03")
    void altaRechazaDniDuplicadoInactivo() {
        Paciente original = registrar(false);

        assertThrows(IllegalArgumentException.class, () -> alta(NUEVOS));

        assertConservado(original, false);
    }

    @Test
    @DisplayName("CP-10")
    void altaAceptaCadenasDeUnCaracter() {
        Datos minimos = new Datos("D", "N", "A", INICIALES.fecha(), "T", "E");

        Paciente creado = alta(minimos);

        assertEstado(minimos, true, creado);
        assertEstado(minimos, true, repositorio.buscarPorDni(minimos.dni()));
    }

    @Test
    @DisplayName("CP-11")
    void modificacionActualizaTodosLosDatosEditables() {
        Paciente original = registrar(true);

        Paciente actualizado = modificar(NUEVOS);

        assertSame(original, actualizado);
        assertEstado(NUEVOS, true, actualizado);
        assertEstado(NUEVOS, true, repositorio.buscarPorDni(DNI));
    }

    @Test
    @DisplayName("CP-12")
    void modificacionRechazaDniInexistente() {
        Paciente original = registrar(true);
        Datos sinRegistro = new Datos(INEXISTENTE, NUEVOS.nombre(), NUEVOS.apellidos(),
                NUEVOS.fecha(), NUEVOS.telefono(), NUEVOS.email());

        assertThrows(IllegalArgumentException.class, () -> modificar(sinRegistro));

        assertNull(repositorio.buscarPorDni(INEXISTENTE));
        assertConservado(original, true);
    }

    @Test
    @DisplayName("CP-13")
    void modificacionRechazaPacienteInactivo() {
        Paciente original = registrar(false);

        assertThrows(IllegalArgumentException.class, () -> modificar(NUEVOS));

        assertConservado(original, false);
    }

    @Test
    @DisplayName("CP-20")
    void emailInvalidoImpideCualquierCambio() {
        Paciente original = registrar(true);
        Datos emailInvalido = new Datos(DNI, NUEVOS.nombre(), NUEVOS.apellidos(),
                NUEVOS.fecha(), NUEVOS.telefono(), " ");

        assertThrows(IllegalArgumentException.class, () -> modificar(emailInvalido));

        assertConservado(original, true);
    }

    @Test
    @DisplayName("CP-21")
    void bajaConservaPacienteInactivoEnRepositorio() {
        Paciente original = registrar(true);

        Paciente baja = servicio.darBajaPaciente(DNI);

        assertSame(original, baja);
        assertSame(baja, servicio.consultarPaciente(DNI));
        assertConservado(original, false);
    }

    @Test
    @DisplayName("CP-22")
    void bajaRechazaPacienteYaInactivo() {
        Paciente original = registrar(false);

        assertThrows(IllegalArgumentException.class, () -> servicio.darBajaPaciente(DNI));

        assertConservado(original, false);
    }

    @Test
    @DisplayName("CP-23")
    void bajaRechazaDniInexistente() {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> servicio.darBajaPaciente(INEXISTENTE));

        assertNull(repositorio.buscarPorDni(INEXISTENTE));
        assertConservado(original, true);
    }

    @Test
    @DisplayName("CP-25")
    void consultaDevuelvePacienteActivo() {
        Paciente original = registrar(true);

        Paciente encontrado = servicio.consultarPaciente(DNI);

        assertSame(original, encontrado);
        assertEstado(INICIALES, true, encontrado);
    }

    @Test
    @DisplayName("CP-26")
    void consultaDevuelvePacienteInactivo() {
        Paciente original = registrar(false);

        Paciente encontrado = servicio.consultarPaciente(DNI);

        assertSame(original, encontrado);
        assertEstado(INICIALES, false, encontrado);
    }

    @Test
    @DisplayName("Regresion de consulta de tres pacientes activos")
    void consultaTresPacientesActivosRegistradosExplicitamente() {
        for (String dni : new String[] {DNI, INEXISTENTE, "TEST003"}) {
            repositorio.guardar(new Paciente(dni, INICIALES.nombre(), INICIALES.apellidos(),
                    INICIALES.fecha(), INICIALES.telefono(), INICIALES.email()));
        }

        Paciente primero = servicio.consultarPaciente(DNI);
        Paciente segundo = servicio.consultarPaciente(INEXISTENTE);
        Paciente tercero = servicio.consultarPaciente("TEST003");

        assertAll(
                () -> assertTrue(primero.isActivo()),
                () -> assertTrue(segundo.isActivo()),
                () -> assertTrue(tercero.isActivo()));
    }

    @Test
    @DisplayName("CP-27")
    void consultaDevuelveNullParaDniInexistente() {
        assertNull(servicio.consultarPaciente(INEXISTENTE));
    }

    @ParameterizedTest(name = "CP-24 darBajaPaciente con DNI [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void darBajaPacienteRechazaDniInvalido(String dni) {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> servicio.darBajaPaciente(dni));

        assertNull(repositorio.buscarPorDni(dni));
        assertConservado(original, true);
    }

    @ParameterizedTest(name = "CP-28 consultarPaciente con DNI [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void consultarPacienteRechazaDniInvalido(String dni) {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> servicio.consultarPaciente(dni));

        assertNull(repositorio.buscarPorDni(dni));
        assertConservado(original, true);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entradasInvalidasAlta")
    void altaRechazaDatosInvalidos(String caso, Datos datos) {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> alta(datos));

        assertNull(repositorio.buscarPorDni(datos.dni()));
        assertConservado(original, true);
    }

    private static Stream<Arguments> entradasInvalidasAlta() {
        return Stream.of(
                Arguments.of("CP-04 dni nulo", new Datos(null, "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-04 dni vacio", new Datos("", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-04 dni blanco", new Datos(" ", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-05 nombre nulo", new Datos("TEST002", null, "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-05 nombre vacio", new Datos("TEST002", "", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-05 nombre blanco", new Datos("TEST002", " ", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-06 apellidos nulo", new Datos("TEST002", "NombreUno", null, LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-06 apellidos vacio", new Datos("TEST002", "NombreUno", "", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-06 apellidos blanco", new Datos("TEST002", "NombreUno", " ", LocalDate.parse("1990-05-14"), "600000001", "paciente@example.com")),
                Arguments.of("CP-07 fecha nulo", new Datos("TEST002", "NombreUno", "ApellidosUno", null, "600000001", "paciente@example.com")),
                Arguments.of("CP-08 telefono nulo", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), null, "paciente@example.com")),
                Arguments.of("CP-08 telefono vacio", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "", "paciente@example.com")),
                Arguments.of("CP-08 telefono blanco", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), " ", "paciente@example.com")),
                Arguments.of("CP-09 email nulo", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", null)),
                Arguments.of("CP-09 email vacio", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", "")),
                Arguments.of("CP-09 email blanco", new Datos("TEST002", "NombreUno", "ApellidosUno", LocalDate.parse("1990-05-14"), "600000001", " ")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entradasInvalidasModificacion")
    void modificarRechazaDatosInvalidos(String caso, Datos datos) {
        Paciente original = registrar(true);

        assertThrows(IllegalArgumentException.class, () -> modificar(datos));

        assertDniAlternativoAusente(datos.dni());
        assertConservado(original, true);
    }

    private static Stream<Arguments> entradasInvalidasModificacion() {
        return Stream.of(
                Arguments.of("CP-14 dni nulo", new Datos(null, "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-14 dni vacio", new Datos("", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-14 dni blanco", new Datos(" ", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-15 nombre nulo", new Datos("TEST001", null, "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-15 nombre vacio", new Datos("TEST001", "", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-15 nombre blanco", new Datos("TEST001", " ", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-16 apellidos nulo", new Datos("TEST001", "NombreDos", null, LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-16 apellidos vacio", new Datos("TEST001", "NombreDos", "", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-16 apellidos blanco", new Datos("TEST001", "NombreDos", " ", LocalDate.parse("1991-06-15"), "600000002", "actualizado@example.com")),
                Arguments.of("CP-17 fecha nulo", new Datos("TEST001", "NombreDos", "ApellidosDos", null, "600000002", "actualizado@example.com")),
                Arguments.of("CP-18 telefono nulo", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), null, "actualizado@example.com")),
                Arguments.of("CP-18 telefono vacio", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "", "actualizado@example.com")),
                Arguments.of("CP-18 telefono blanco", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), " ", "actualizado@example.com")),
                Arguments.of("CP-19 email nulo", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", null)),
                Arguments.of("CP-19 email vacio", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", "")),
                Arguments.of("CP-19 email blanco", new Datos("TEST001", "NombreDos", "ApellidosDos", LocalDate.parse("1991-06-15"), "600000002", " ")));
    }

    @ParameterizedTest(name = "{0} alta")
    @MethodSource("combinacionesPairwise")
    void altaPairwise(String caso, String combinacion) {
        Datos entrada = INICIALES.combinar(combinacion);
        Paciente testigo = new Paciente(INEXISTENTE, "Testigo", "Testigo",
                INICIALES.fecha(), "600000003", "testigo@example.com");
        repositorio.guardar(testigo);

        if ("PW-01".equals(caso)) {
            Paciente creado = alta(entrada);

            assertEstado(INICIALES, true, creado);
            assertEstado(INICIALES, true, repositorio.buscarPorDni(DNI));
        } else {
            assertThrows(IllegalArgumentException.class, () -> alta(entrada));

            assertNull(repositorio.buscarPorDni(DNI));
            assertNull(repositorio.buscarPorDni(null));
        }
        assertSame(testigo, repositorio.buscarPorDni(INEXISTENTE));
        assertEstado(new Datos(INEXISTENTE, "Testigo", "Testigo", INICIALES.fecha(),
                "600000003", "testigo@example.com"), true, testigo);
    }

    @ParameterizedTest(name = "{0} modificacion")
    @MethodSource("combinacionesPairwise")
    void modificacionPairwise(String caso, String combinacion) {
        Paciente original = registrar(true);
        Datos entrada = NUEVOS.combinar(combinacion);

        if ("PW-01".equals(caso)) {
            Paciente actualizado = modificar(entrada);

            assertEstado(NUEVOS, true, actualizado);
            assertEstado(NUEVOS, true, repositorio.buscarPorDni(DNI));
        } else {
            assertThrows(IllegalArgumentException.class, () -> modificar(entrada));

            assertConservado(original, true);
            assertDniAlternativoAusente(entrada.dni());
        }
    }

    private static Stream<Arguments> combinacionesPairwise() {
        return Stream.of(
                Arguments.of("PW-01", "VVVVVV"),
                Arguments.of("PW-02", "VVXXXX"),
                Arguments.of("PW-03", "VXVXVX"),
                Arguments.of("PW-04", "VXXVXV"),
                Arguments.of("PW-05", "XVVXXV"),
                Arguments.of("PW-06", "XVXVVX"),
                Arguments.of("PW-07", "XXVVXX"),
                Arguments.of("PW-08", "XXXXVV"));
    }

    private Paciente registrar(boolean activo) {
        Paciente paciente = new Paciente(DNI, INICIALES.nombre(), INICIALES.apellidos(),
                INICIALES.fecha(), INICIALES.telefono(), INICIALES.email());
        if (!activo) {
            paciente.darDeBaja();
        }
        repositorio.guardar(paciente);
        return paciente;
    }

    private Paciente alta(Datos datos) {
        return servicio.darAltaPaciente(datos.dni(), datos.nombre(), datos.apellidos(),
                datos.fecha(), datos.telefono(), datos.email());
    }

    private Paciente modificar(Datos datos) {
        return servicio.modificarPaciente(datos.dni(), datos.nombre(), datos.apellidos(),
                datos.fecha(), datos.telefono(), datos.email());
    }

    private void assertConservado(Paciente original, boolean activo) {
        Paciente almacenado = repositorio.buscarPorDni(DNI);
        assertSame(original, almacenado);
        assertEstado(INICIALES, activo, almacenado);
    }

    private void assertDniAlternativoAusente(String dni) {
        if (!DNI.equals(dni)) {
            assertNull(repositorio.buscarPorDni(dni));
        }
    }

    private static void assertEstado(Datos esperados, boolean activo, Paciente paciente) {
        assertNotNull(paciente);
        assertAll(
                () -> assertEquals(esperados.dni(), paciente.getDni()),
                () -> assertEquals(esperados.nombre(), paciente.getNombre()),
                () -> assertEquals(esperados.apellidos(), paciente.getApellidos()),
                () -> assertEquals(esperados.fecha(), paciente.getFechaNacimiento()),
                () -> assertEquals(esperados.telefono(), paciente.getTelefono()),
                () -> assertEquals(esperados.email(), paciente.getEmail()),
                () -> assertEquals(activo, paciente.isActivo()));
    }

    private record Datos(String dni, String nombre, String apellidos, LocalDate fecha,
                         String telefono, String email) {
        Datos combinar(String combinacion) {
            return new Datos(
                    combinacion.charAt(0) == 'V' ? dni : null,
                    combinacion.charAt(1) == 'V' ? nombre : null,
                    combinacion.charAt(2) == 'V' ? apellidos : null,
                    combinacion.charAt(3) == 'V' ? fecha : null,
                    combinacion.charAt(4) == 'V' ? telefono : null,
                    combinacion.charAt(5) == 'V' ? email : null);
        }
    }
}
