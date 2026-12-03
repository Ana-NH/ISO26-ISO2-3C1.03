package es.uclm.esi.iso2.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;

class GestionPacientesAdaptadorTest {

    private static final String DNI = "TEST001";
    private static final DatosPacienteDto INICIALES =
            new DatosPacienteDto("Ana", "Prueba Uno", LocalDate.of(1990, 5, 14), "600000001", "ana@example.test");
    private static final DatosPacienteDto NUEVOS =
            new DatosPacienteDto("Bea", "Prueba Dos", LocalDate.of(2000, 2, 29), "600000002", "bea@example.test");
    private static final List<String> CAMPOS = List.of("dni", "nombre", "apellidos", "fecha", "telefono", "email");
    private static final String MATRIZ = """
            VVVVVVI VEENEEA VBBVBBD VNNVNNA EVVNBN- BEBNNV-
            NENNVB- EBEVVE- BNVVEB- VBBNENI VNENBVD NVVVNE-
            VENVBEI VVEVNBI VVNVEVD VEVVVND VNBVVEA VBVVBVA
            EBNVNV- BVEVVN- EVBVEB- BBNVBE- NBEVEV- NNBVBN-
            VVVVVBA VVVVNED VNVVVVI EEVVVV- ENVVVV- VVVVVVA
            VVVVVVD
            """;

    @Test
    @DisplayName("ADP-01")
    void delegaConsultaYMapeaLaEntidad() {
        var entorno = new Entorno(Estado.ACTIVO);

        var resultado = entorno.adaptador.consultarPaciente(DNI);

        assertEquals(Optional.of(new PacienteDto(DNI, INICIALES, true)), resultado);
        assertEquals(List.of(new Llamada(Operacion.CONSULTA, DNI, null)), entorno.registro.llamadas);
    }

    @Test
    @DisplayName("ADP-02")
    void devuelveOptionalVacioSiNoExiste() {
        var entorno = new Entorno(Estado.INEXISTENTE);

        assertEquals(Optional.empty(), entorno.adaptador.consultarPaciente(DNI));
        assertEquals(List.of(new Llamada(Operacion.CONSULTA, DNI, null)), entorno.registro.llamadas);
    }

    @Test
    @DisplayName("ADP-03")
    void delegaAltaYDevuelveFichaActiva() {
        var entorno = new Entorno(Estado.INEXISTENTE);

        var ficha = entorno.adaptador.darAltaPaciente(DNI, NUEVOS);

        assertEquals(new PacienteDto(DNI, NUEVOS, true), ficha);
        assertEquals(List.of(new Llamada(Operacion.ALTA, DNI, NUEVOS)), entorno.registro.llamadas);
        assertEquals(Optional.of(ficha), entorno.adaptador.consultarPaciente(DNI));
    }

    @Test
    @DisplayName("ADP-04")
    void delegaModificacionYConservaDni() {
        var entorno = new Entorno(Estado.ACTIVO);

        var ficha = entorno.adaptador.modificarPaciente(DNI, NUEVOS);

        assertEquals(new PacienteDto(DNI, NUEVOS, true), ficha);
        assertEquals(List.of(new Llamada(Operacion.MODIFICACION, DNI, NUEVOS)), entorno.registro.llamadas);
        assertEquals(Optional.of(ficha), entorno.adaptador.consultarPaciente(DNI));
    }

    @Test
    @DisplayName("ADP-05")
    void delegaBajaSinEliminarLaFicha() {
        var entorno = new Entorno(Estado.ACTIVO);

        var ficha = entorno.adaptador.darBajaPaciente(DNI);

        assertEquals(new PacienteDto(DNI, INICIALES, false), ficha);
        assertEquals(List.of(new Llamada(Operacion.BAJA, DNI, null)), entorno.registro.llamadas);
        assertEquals(Optional.of(ficha), entorno.adaptador.consultarPaciente(DNI));
    }

    @ParameterizedTest(name = "ADP-06 {0} {1}")
    @CsvSource({"ALTA,ACTIVO", "ALTA,INACTIVO", "MODIFICACION,INEXISTENTE", "MODIFICACION,INACTIVO",
            "BAJA,INEXISTENTE", "BAJA,INACTIVO"})
    void conservaRechazosFuncionales(Operacion operacion, Estado estado) {
        var entorno = new Entorno(estado);

        assertThrows(IllegalArgumentException.class, () -> operacion.ejecutar(entorno.adaptador, DNI, NUEVOS));

        assertEquals(1, entorno.registro.llamadas.size());
        entorno.comprobarOriginal();
    }

    @Test
    @DisplayName("ADP-07 servicio nulo")
    void rechazaServicioNulo() {
        assertThrows(NullPointerException.class, () -> new GestionPacientesAdaptador(null));
    }

    @Test
    @DisplayName("ADP-08")
    void mantieneInstantaneasIndependientesDelDominio() {
        var entorno = new Entorno(Estado.INEXISTENTE);
        var alta = entorno.adaptador.darAltaPaciente(DNI, INICIALES);
        var consulta = entorno.adaptador.consultarPaciente(DNI).orElseThrow();

        entorno.servicio.modificarPaciente(DNI, NUEVOS.nombre(), NUEVOS.apellidos(), NUEVOS.fechaNacimiento(),
                NUEVOS.telefono(), NUEVOS.email());
        entorno.servicio.darBajaPaciente(DNI);

        assertEquals(new PacienteDto(DNI, INICIALES, true), alta);
        assertEquals(alta, consulta);
        assertEquals(Optional.of(new PacienteDto(DNI, NUEVOS, false)), entorno.adaptador.consultarPaciente(DNI));
    }

    @Test
    @DisplayName("ADP-09")
    void conservaValoresEnRecordsInmutables() {
        var datos = new DatosPacienteDto("Ana", "Prueba Uno", LocalDate.of(1990, 5, 14),
                "600000001", "ana@example.test");
        var ficha = new PacienteDto(DNI, datos, true);

        assertEquals(INICIALES, datos);
        assertEquals(new PacienteDto(DNI, INICIALES, true), ficha);
        assertEquals(DNI, ficha.dni());
        assertEquals("Ana", ficha.datos().nombre());
        assertEquals(LocalDate.of(1990, 5, 14), ficha.datos().fechaNacimiento());
        assertTrue(ficha.activo());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("eachUseCampos")
    void validaCadaClaseDelContrato(String caso, Operacion operacion, String fila) {
        verificarFila(operacion, fila);
    }

    @ParameterizedTest(name = "EU-CT-03 {0} {1}")
    @MethodSource("consultaYBaja")
    void compruebaDniYEstadoEnConsultaYBaja(Operacion operacion, String niveles) {
        String dni = cadena(niveles.charAt(0), DNI);
        Estado estado = estado(niveles.charAt(1));
        var entorno = new Entorno(estado);

        if (niveles.charAt(0) != 'V' || operacion == Operacion.BAJA && estado != Estado.ACTIVO) {
            assertThrows(IllegalArgumentException.class, () -> operacion.ejecutar(entorno.adaptador, dni, null));
            entorno.comprobarOriginal();
        } else if (operacion == Operacion.CONSULTA) {
            assertEquals(entorno.original, entorno.adaptador.consultarPaciente(dni));
        } else {
            assertEquals(new PacienteDto(DNI, INICIALES, false), entorno.adaptador.darBajaPaciente(dni));
            assertEquals(Optional.of(new PacienteDto(DNI, INICIALES, false)), entorno.adaptador.consultarPaciente(dni));
        }
        assertEquals(new Llamada(operacion, dni, null), entorno.registro.llamadas.getFirst());
    }

    @ParameterizedTest(name = "ADP-07 / EU-CT-04 {0} {1}")
    @MethodSource("escriturasPorDni")
    void rechazaDatosNulosSinDelegar(Operacion operacion, String niveles) {
        var entorno = new Entorno(estado(niveles.charAt(1)));
        String dni = cadena(niveles.charAt(0), DNI);

        assertThrows(NullPointerException.class, () -> operacion.ejecutar(entorno.adaptador, dni, null));

        assertTrue(entorno.registro.llamadas.isEmpty());
        entorno.comprobarOriginal();
    }

    @ParameterizedTest(name = "EU-CT-05 {0} {1}")
    @CsvSource({"ALTA,I", "ALTA,A", "ALTA,D", "MODIFICACION,I", "MODIFICACION,A", "MODIFICACION,D"})
    void aplicaReglasAlEstadoPersistido(Operacion operacion, String estado) {
        verificarFila(operacion, "VVVVVV" + estado);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseAlta")
    void verificaPairwiseAlta(String caso, String fila) {
        verificarFila(Operacion.ALTA, fila);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseModificacion")
    void verificaPairwiseModificacion(String caso, String fila) {
        verificarFila(Operacion.MODIFICACION, fila);
    }

    private static Stream<Arguments> eachUseCampos() {
        var casos = new ArrayList<Arguments>();
        for (Operacion operacion : List.of(Operacion.ALTA, Operacion.MODIFICACION)) {
            boolean alta = operacion == Operacion.ALTA;
            String id = alta ? "EU-CT-01" : "EU-CT-02";
            char estado = alta ? 'I' : 'A';
            casos.add(Arguments.of(id + "-V", operacion, "VVVVVV" + estado));
            for (int indice = 0; indice < CAMPOS.size(); indice++) {
                String clases = indice == 3 ? "N" : "EBN";
                for (char clase : clases.toCharArray()) {
                    char[] fila = ("VVVVVV" + estado).toCharArray();
                    fila[indice] = clase;
                    if (indice == 0) {
                        fila[6] = '-';
                    }
                    casos.add(Arguments.of("ADP-06 / " + id + "-" + CAMPOS.get(indice) + "-" + clase,
                            operacion, new String(fila)));
                }
            }
        }
        return casos.stream();
    }

    private static Stream<Arguments> consultaYBaja() {
        return porDni(Operacion.CONSULTA, Operacion.BAJA);
    }

    private static Stream<Arguments> escriturasPorDni() {
        return porDni(Operacion.ALTA, Operacion.MODIFICACION);
    }

    private static Stream<Arguments> porDni(Operacion primera, Operacion segunda) {
        return Stream.of(primera, segunda).flatMap(operacion -> Stream.of("VI", "VA", "VD", "E-", "B-", "N-")
                .map(niveles -> Arguments.of(operacion, niveles)));
    }

    private static Stream<Arguments> pairwiseAlta() {
        return filas("PW-CA");
    }

    private static Stream<Arguments> pairwiseModificacion() {
        return filas("PW-CM");
    }

    private static Stream<Arguments> filas(String id) {
        var filas = MATRIZ.strip().split("\\s+");
        return IntStream.range(0, filas.length)
                .mapToObj(indice -> Arguments.of("%s-%02d".formatted(id, indice + 1), filas[indice]));
    }

    private static void verificarFila(Operacion operacion, String fila) {
        Estado estado = estado(fila.charAt(6));
        var entorno = new Entorno(estado);
        String dni = cadena(fila.charAt(0), DNI);
        var datos = new DatosPacienteDto(
                cadena(fila.charAt(1), NUEVOS.nombre()), cadena(fila.charAt(2), NUEVOS.apellidos()),
                fila.charAt(3) == 'V' ? NUEVOS.fechaNacimiento() : null,
                cadena(fila.charAt(4), NUEVOS.telefono()), cadena(fila.charAt(5), NUEVOS.email()));
        Estado estadoValido = operacion == Operacion.ALTA ? Estado.INEXISTENTE : Estado.ACTIVO;

        if (fila.startsWith("VVVVVV") && estado == estadoValido) {
            var resultado = operacion.ejecutar(entorno.adaptador, dni, datos);
            assertEquals(new PacienteDto(DNI, NUEVOS, true), resultado);
            assertEquals(List.of(new Llamada(operacion, dni, datos)), entorno.registro.llamadas);
            assertEquals(Optional.of(new PacienteDto(DNI, NUEVOS, true)), entorno.adaptador.consultarPaciente(DNI));
        } else {
            assertThrows(IllegalArgumentException.class, () -> operacion.ejecutar(entorno.adaptador, dni, datos));
            assertEquals(List.of(new Llamada(operacion, dni, datos)), entorno.registro.llamadas);
            entorno.comprobarOriginal();
        }
    }

    private static String cadena(char clase, String valido) {
        return switch (clase) {
            case 'V' -> valido;
            case 'E' -> "";
            case 'B' -> " ";
            case 'N' -> null;
            default -> throw new IllegalArgumentException("Clase desconocida: " + clase);
        };
    }

    private static Estado estado(char codigo) {
        return switch (codigo) {
            case 'I', '-' -> Estado.INEXISTENTE;
            case 'A' -> Estado.ACTIVO;
            case 'D' -> Estado.INACTIVO;
            default -> throw new IllegalArgumentException("Estado desconocido: " + codigo);
        };
    }

    private enum Estado {
        INEXISTENTE, ACTIVO, INACTIVO
    }

    private enum Operacion {
        CONSULTA, ALTA, MODIFICACION, BAJA;

        Object ejecutar(GestionPacientes contrato, String dni, DatosPacienteDto datos) {
            return switch (this) {
                case CONSULTA -> contrato.consultarPaciente(dni);
                case ALTA -> contrato.darAltaPaciente(dni, datos);
                case MODIFICACION -> contrato.modificarPaciente(dni, datos);
                case BAJA -> contrato.darBajaPaciente(dni);
            };
        }
    }

    private record Llamada(Operacion operacion, String dni, DatosPacienteDto datos) {
    }

    private static final class Entorno {
        private final RepositorioPacientes repositorio = new RepositorioPacientes();
        private final GestionPacientesAdministrativoImpl servicio = new GestionPacientesAdministrativoImpl(repositorio);
        private final ServicioRegistrador registro = new ServicioRegistrador(repositorio);
        private final GestionPacientes adaptador = new GestionPacientesAdaptador(registro);
        private final Optional<PacienteDto> original;

        Entorno(Estado estado) {
            if (estado == Estado.INEXISTENTE) {
                original = Optional.empty();
                return;
            }
            servicio.darAltaPaciente(DNI, INICIALES.nombre(), INICIALES.apellidos(), INICIALES.fechaNacimiento(),
                    INICIALES.telefono(), INICIALES.email());
            if (estado == Estado.INACTIVO) {
                servicio.darBajaPaciente(DNI);
            }
            original = Optional.of(new PacienteDto(DNI, INICIALES, estado == Estado.ACTIVO));
        }

        void comprobarOriginal() {
            assertEquals(original, adaptador.consultarPaciente(DNI));
        }
    }

    private static final class ServicioRegistrador extends GestionPacientesAdministrativoImpl {
        private final List<Llamada> llamadas = new ArrayList<>();

        ServicioRegistrador(RepositorioPacientes repositorio) {
            super(repositorio);
        }

        @Override
        public Paciente consultarPaciente(String dni) {
            llamadas.add(new Llamada(Operacion.CONSULTA, dni, null));
            return super.consultarPaciente(dni);
        }

        @Override
        public Paciente darAltaPaciente(String dni, String nombre, String apellidos, LocalDate fecha,
                String telefono, String email) {
            llamadas.add(new Llamada(Operacion.ALTA, dni, new DatosPacienteDto(nombre, apellidos, fecha, telefono, email)));
            return super.darAltaPaciente(dni, nombre, apellidos, fecha, telefono, email);
        }

        @Override
        public Paciente modificarPaciente(String dni, String nombre, String apellidos, LocalDate fecha,
                String telefono, String email) {
            llamadas.add(new Llamada(Operacion.MODIFICACION, dni,
                    new DatosPacienteDto(nombre, apellidos, fecha, telefono, email)));
            return super.modificarPaciente(dni, nombre, apellidos, fecha, telefono, email);
        }

        @Override
        public Paciente darBajaPaciente(String dni) {
            llamadas.add(new Llamada(Operacion.BAJA, dni, null));
            return super.darBajaPaciente(dni);
        }
    }
}
