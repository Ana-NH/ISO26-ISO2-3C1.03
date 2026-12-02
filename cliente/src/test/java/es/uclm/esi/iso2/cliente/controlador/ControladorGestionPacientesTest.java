package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorGestionPacientesTest {

    private static final String DNI = "TEST001";
    private static final String OTRO_DNI = "TEST002";
    private static final List<String> CAMPOS =
            List.of("DNI", "Nombre", "Apellidos", "Nacimiento (AAAA-MM-DD)", "Teléfono", "Correo electrónico");
    private static final List<String> VALIDOS = List.of(DNI, "Bea", "Prueba Dos", "2000-02-29", "600000002",
            "bea@example.test");
    private static final DatosPacienteDto NUEVOS = datos(VALIDOS);
    private static final DatosPacienteDto INICIALES =
            new DatosPacienteDto("Ana", "Prueba Uno", LocalDate.of(1990, 5, 14), "600000001", "ana@example.test");

    @ParameterizedTest(name = "{0}")
    @CsvSource({"CTL-01,true", "CTL-03,false"})
    void consultaYPresentaFicha(String caso, boolean activa) throws Exception {
        var formulario = crear();
        formulario.servicio.responder(solicitud -> new PacienteDto(DNI, INICIALES, activa));

        consultar(formulario, DNI);

        enEdt(() -> {
            assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
            assertEquals(DNI, formulario.vista.leerFormulario().dni());
            assertEquals("Ana", formulario.vista.leerFormulario().nombre());
            assertEquals("Paciente encontrado.", formulario.mensaje());
            assertEquals(activa, boton(formulario.vista, "Guardar cambios").isEnabled());
            assertEquals(activa, boton(formulario.vista, "Dar de baja").isEnabled());
        });
    }

    @Test
    @DisplayName("CTL-02 / EU-SW-03")
    void limpiaFichaAnteriorCuandoNoHayResultado() throws Exception {
        var formulario = crear();
        consultar(formulario, DNI);
        formulario.servicio.responder(solicitud -> null);

        consultar(formulario, OTRO_DNI);

        enEdt(() -> {
            assertEquals(List.of(Solicitud.consulta(DNI), Solicitud.consulta(OTRO_DNI)), formulario.servicio.llamadas);
            formulario.comprobarFichaVacia();
            assertTrue(formulario.mensaje().contains("No se encontró"));
        });
    }

    @ParameterizedTest(name = "CTL-04 / EU-SW-03 [{0}]")
    @ValueSource(strings = {"", " "})
    void rechazaDniDeBusquedaVacioOBlanco(String dni) throws Exception {
        var formulario = crear();
        consultar(formulario, DNI);

        enEdt(() -> {
            formulario.buscar(dni);
            assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
            formulario.comprobarFichaVacia();
            assertTrue(formulario.mensaje().contains("Introduzca el DNI"));
        });
    }

    @Test
    @DisplayName("CTL-05")
    void registraAltaYPintaLaRespuesta() throws Exception {
        var formulario = preparar(Operacion.ALTA);
        formulario.servicio.responder(solicitud -> new PacienteDto(DNI, INICIALES, true));

        guardar(formulario, Operacion.ALTA, VALIDOS);

        enEdt(() -> {
            assertEquals(List.of(new Solicitud(Operacion.ALTA, DNI, NUEVOS)), formulario.servicio.llamadas);
            assertEquals("Ana", formulario.vista.leerFormulario().nombre());
            assertEquals("Paciente dado de alta.", formulario.mensaje());
        });
    }

    @Test
    @DisplayName("CTL-06")
    void presentaRechazoDeAltaDuplicada() throws Exception {
        var formulario = preparar(Operacion.ALTA);
        formulario.servicio.responder(solicitud -> { throw new IllegalArgumentException("DNI duplicado"); });

        guardar(formulario, Operacion.ALTA, VALIDOS);

        enEdt(() -> {
            assertEquals(List.of(new Solicitud(Operacion.ALTA, DNI, NUEVOS)), formulario.servicio.llamadas);
            assertTrue(formulario.mensaje().contains("El alta fue rechazada"));
            formulario.comprobarBorrador(VALIDOS);
            assertTrue(boton(formulario.vista, "Guardar alta").isEnabled());
        });
    }

    @Test
    @DisplayName("CTL-07")
    void modificaConElDniDeLaFicha() throws Exception {
        var formulario = preparar(Operacion.MODIFICACION);
        enEdt(() -> campo(formulario.vista, "DNI de búsqueda").setText(OTRO_DNI));

        guardar(formulario, Operacion.MODIFICACION, VALIDOS);

        enEdt(() -> {
            assertEquals(List.of(new Solicitud(Operacion.MODIFICACION, DNI, NUEVOS)), formulario.servicio.llamadas);
            assertEquals(DNI, formulario.vista.leerFormulario().dni());
            assertEquals("Cambios guardados.", formulario.mensaje());
        });
    }

    @ParameterizedTest(name = "CTL-08 / EU-SW-04 {0}")
    @ValueSource(booleans = {false, true})
    void impideEscriturasSinFichaActiva(boolean hayFicha) throws Exception {
        var formulario = crear();
        if (hayFicha) {
            formulario.servicio.responder(solicitud -> new PacienteDto(DNI, INICIALES, false));
            consultar(formulario, DNI);
            formulario.servicio.llamadas.clear();
        }

        enEdt(() -> {
            formulario.forzar("Guardar cambios");
            formulario.forzar("Dar de baja");
            assertEquals(hayFicha ? DNI : "", formulario.vista.leerFormulario().dni());
            assertFalse(boton(formulario.vista, "Dar de baja").isEnabled());
            assertTrue(formulario.confirmaciones.isEmpty());
            assertTrue(formulario.servicio.llamadas.isEmpty());
        });
    }

    @Test
    @DisplayName("CTL-09 / EU-SW-04")
    void confirmaBajaConElDniSeleccionado() throws Exception {
        var formulario = preparar(Operacion.BAJA);
        enEdt(() -> {
            campo(formulario.vista, "DNI de búsqueda").setText(OTRO_DNI);
            formulario.pulsar("Dar de baja");
        });

        formulario.esperarDisponible();

        enEdt(() -> {
            assertEquals(List.of(DNI), formulario.confirmaciones);
            assertEquals(List.of(new Solicitud(Operacion.BAJA, DNI, null)), formulario.servicio.llamadas);
            assertEquals(DNI, formulario.vista.leerFormulario().dni());
            assertEquals("Paciente dado de baja.", formulario.mensaje());
            assertFalse(boton(formulario.vista, "Dar de baja").isEnabled());
            assertFalse(boton(formulario.vista, "Guardar cambios").isEnabled());
        });
    }

    @ParameterizedTest(name = "CTL-10 / EU-SW-04 respuesta={0}")
    @ValueSource(ints = {JOptionPane.NO_OPTION, JOptionPane.CLOSED_OPTION})
    void conservaFichaAlCancelarBaja(int respuesta) throws Exception {
        var formulario = preparar(Operacion.BAJA);

        enEdt(() -> {
            formulario.confirmador = dni -> respuesta;
            formulario.pulsar("Dar de baja");

            assertEquals(List.of(DNI), formulario.confirmaciones);
            assertTrue(formulario.servicio.llamadas.isEmpty());
            assertEquals(DNI, formulario.vista.leerFormulario().dni());
            assertTrue(boton(formulario.vista, "Dar de baja").isEnabled());
        });
    }

    @ParameterizedTest(name = "CTL-11 {0}")
    @EnumSource(Operacion.class)
    void distingueRechazoPorTipoDeExcepcion(Operacion operacion) throws Exception {
        var formulario = preparar(operacion);
        formulario.servicio.responder(solicitud -> { throw new IllegalArgumentException("Texto arbitrario"); });

        ejecutar(formulario, operacion);

        enEdt(() -> {
            assertEquals(1, formulario.servicio.llamadas.size());
            assertEquals(operacion, formulario.servicio.llamadas.getFirst().operacion());
            assertTrue(formulario.mensaje().contains("rechazada"));
            assertFalse(formulario.mensaje().contains("Texto arbitrario"));
            formulario.comprobarDisponibilidad(operacion);
        });
    }

    @Test
    @DisplayName("CTL-12")
    void restauraControlesTrasFalloDeConsulta() throws Exception {
        var formulario = preparar(Operacion.MODIFICACION);
        formulario.servicio.responder(solicitud -> { throw new IllegalStateException("Fallo de prueba"); });

        consultar(formulario, OTRO_DNI);

        enEdt(() -> {
            formulario.comprobarFichaVacia();
            formulario.comprobarDisponibilidad(Operacion.CONSULTA);
            assertTrue(formulario.mensaje().contains("No se pudo completar la consulta"));
            assertEquals(List.of(Solicitud.consulta(OTRO_DNI)), formulario.servicio.llamadas);
        });
    }

    @ParameterizedTest(name = "CTL-13 {0}")
    @EnumSource(value = Operacion.class, names = {"ALTA", "MODIFICACION", "BAJA"})
    void noReintentaEscriturasTrasFalloTecnico(Operacion operacion) throws Exception {
        var formulario = preparar(operacion);
        formulario.servicio.responder(solicitud -> { throw new IllegalStateException("Fallo de prueba"); });

        ejecutar(formulario, operacion);

        enEdt(() -> {
            assertEquals(1, formulario.servicio.llamadas.size());
            assertEquals(operacion, formulario.servicio.llamadas.getFirst().operacion());
            assertTrue(formulario.mensaje().contains("Consulte el DNI antes de repetir"));
            formulario.comprobarDisponibilidad(operacion);
            if (operacion != Operacion.BAJA) {
                formulario.comprobarBorrador(VALIDOS);
            }
        });
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("eachUse")
    void validaYConvierteLosDatosDelFormulario(String caso, Operacion operacion, List<String> valores)
            throws Exception {
        verificarEntrada(operacion, valores);
    }

    @Test
    @DisplayName("CTL-15")
    void evitaSolicitudesSimultaneasYUsaElEdt() throws Exception {
        var formulario = crear();
        var llamada = iniciarConsultaBloqueada(formulario, false);
        try {
            enEdt(() -> {
                assertFalse(boton(formulario.vista, "Consultar").isEnabled());
                assertEquals("Operación en curso…", formulario.mensaje());
                formulario.forzar("Consultar");
                formulario.forzar("Guardar cambios");
                assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
            });
        } finally {
            llamada.liberar.countDown();
        }

        formulario.esperarDisponible();
        enEdt(() -> {
            assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
            assertEquals(DNI, formulario.vista.leerFormulario().dni());
        });
    }

    @ParameterizedTest(name = "CTL-16 error={0}")
    @ValueSource(booleans = {false, true})
    void descartaRespuestaAlAbandonarElPanel(boolean error) throws Exception {
        var formulario = crear();
        var llamada = iniciarConsultaBloqueada(formulario, error);
        try {
            enEdt(() -> {
                formulario.controlador.desactivar();
                formulario.comprobarFichaVacia();
                assertEquals("", formulario.mensaje());
                assertFalse(boton(formulario.vista, "Consultar").isEnabled());
                formulario.controlador.activar();
            });
        } finally {
            llamada.liberar.countDown();
        }

        formulario.esperarDisponible();
        comprobarRespuestaDescartada(formulario);
    }

    @Test
    @DisplayName("CTL-17")
    void mantieneElBloqueoAlReentrar() throws Exception {
        var formulario = crear();
        var llamada = iniciarConsultaBloqueada(formulario, false);
        try {
            enEdt(() -> {
                formulario.controlador.desactivar();
                formulario.controlador.activar();
                assertFalse(boton(formulario.vista, "Consultar").isEnabled());
                formulario.forzar("Consultar");
            });
        } finally {
            llamada.liberar.countDown();
        }

        formulario.esperarDisponible();
        comprobarRespuestaDescartada(formulario);
        formulario.servicio.responder(solicitud -> new PacienteDto(OTRO_DNI, INICIALES, true));
        consultar(formulario, OTRO_DNI);
        enEdt(() -> {
            assertEquals(List.of(Solicitud.consulta(DNI), Solicitud.consulta(OTRO_DNI)), formulario.servicio.llamadas);
            assertEquals(OTRO_DNI, formulario.vista.leerFormulario().dni());
        });
    }

    @ParameterizedTest(name = "CTL-18 nueva sesión={0}")
    @NullSource
    @EnumSource(value = Rol.class, names = {"ADMINISTRATIVO", "MEDICO"})
    void descartaRespuestaDeOtraSesion(Rol rol) throws Exception {
        var formulario = crear();
        var llamada = iniciarConsultaBloqueada(formulario, false);
        try {
            enEdt(() -> formulario.sesion.set(rol == null ? null : new SesionUsuario(rol)));
        } finally {
            llamada.liberar.countDown();
        }

        esperarEnEdt(() -> formulario.mensaje().contains("Se requiere una sesión"));
        enEdt(() -> {
            formulario.comprobarFichaVacia();
            assertFalse(boton(formulario.vista, "Consultar").isEnabled());
            assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
        });
    }

    @Test
    @DisplayName("CTL-19")
    void registraListenersUnaSolaVez() throws Exception {
        var formulario = crear();
        enEdt(() -> {
            formulario.controlador.iniciar();
            formulario.controlador.desactivar();
            formulario.controlador.activar();
            formulario.controlador.activar();
            assertEquals(1, boton(formulario.vista, "Consultar").getActionListeners().length);
        });

        consultar(formulario, DNI);

        assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
    }

    @ParameterizedTest(name = "CTL-20 origen={0}")
    @EnumSource(value = Operacion.class, names = {"ALTA", "MODIFICACION"})
    void limpiaElFormularioSinDelegar(Operacion origen) throws Exception {
        var formulario = preparar(origen);

        enEdt(() -> {
            campo(formulario.vista, "DNI de búsqueda").setText(DNI);
            formulario.vista.mostrarMensaje("Mensaje anterior");
            formulario.pulsar("Limpiar");

            formulario.comprobarFichaVacia();
            assertEquals("", formulario.vista.leerDniBusqueda());
            assertEquals("", formulario.mensaje());
            assertTrue(formulario.servicio.llamadas.isEmpty());
        });
    }

    @ParameterizedTest(name = "CTL-21 {0}")
    @NullSource
    @EnumSource(value = Rol.class, names = {"PACIENTE", "MEDICO", "ADMINISTRADOR"})
    void requiereSesionAdministrativaEnLaVista(Rol rol) throws Exception {
        enEdt(() -> {
            var formulario = new Formulario(false);
            formulario.sesion.set(rol == null ? null : new SesionUsuario(rol));

            formulario.controlador.activar();
            formulario.forzar("Consultar");

            assertTrue(formulario.mensaje().contains("Se requiere una sesión"));
            assertFalse(boton(formulario.vista, "Consultar").isEnabled());
            assertTrue(formulario.servicio.llamadas.isEmpty());
        });
    }

    @Test
    @DisplayName("CTL-22")
    void rechazaDependenciasNulas() throws Exception {
        enEdt(() -> {
            var formulario = new Formulario(false);

            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionPacientes(null, formulario.servicio, Optional::empty));
            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionPacientes(formulario.vista, null, Optional::empty));
            assertThrows(NullPointerException.class,
                    () -> new ControladorGestionPacientes(formulario.vista, formulario.servicio, null));
        });
    }

    @ParameterizedTest(name = "CTL-23 desactivar={0}")
    @ValueSource(booleans = {true, false})
    void ignoraConfirmacionDeUnContextoAnterior(boolean desactivar) throws Exception {
        var formulario = preparar(Operacion.BAJA);
        enEdt(() -> {
            formulario.confirmador = dni -> {
                if (desactivar) {
                    formulario.controlador.desactivar();
                } else {
                    formulario.sesion.set(new SesionUsuario(Rol.ADMINISTRATIVO));
                }
                return JOptionPane.YES_OPTION;
            };

            formulario.pulsar("Dar de baja");

            assertEquals(List.of(DNI), formulario.confirmaciones);
            assertTrue(formulario.servicio.llamadas.isEmpty());
            formulario.comprobarFichaVacia();
        });
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("limites")
    void verificaLimitesDeEntrada(String caso, List<String> valores) throws Exception {
        var formulario = verificarEntrada(Operacion.ALTA, valores);
        if (!formulario.servicio.llamadas.isEmpty()) {
            String dni = valores.getFirst();
            String alternativo = dni.strip().equals(dni) ? OTRO_DNI : dni.strip();
            formulario.servicio.responder(solicitud -> solicitud.dni().equals(dni)
                    ? new PacienteDto(dni, datos(valores), true) : null);

            consultar(formulario, dni);
            enEdt(() -> formulario.comprobarBorrador(valores));
            consultar(formulario, alternativo);
            enEdt(() -> {
                formulario.comprobarFichaVacia();
                assertEquals(List.of(new Solicitud(Operacion.ALTA, dni, datos(valores)),
                        Solicitud.consulta(dni), Solicitud.consulta(alternativo)), formulario.servicio.llamadas);
            });
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairwiseModificacion")
    void verificaPairwiseModificacionSwing(String caso, List<String> valores) throws Exception {
        verificarEntrada(Operacion.MODIFICACION, valores);
    }

    private static Stream<Arguments> eachUse() {
        var casos = new ArrayList<Arguments>();
        for (Operacion operacion : List.of(Operacion.ALTA, Operacion.MODIFICACION)) {
            boolean alta = operacion == Operacion.ALTA;
            String id = alta ? "EU-SW-01" : "EU-SW-02";
            casos.add(Arguments.of("CTL-14 / " + id + "-V", operacion, VALIDOS));
            for (int indice = alta ? 0 : 1; indice < CAMPOS.size(); indice++) {
                String clases = indice == 3 ? "EBFI" : "EB";
                for (char clase : clases.toCharArray()) {
                    casos.add(Arguments.of("CTL-14 / " + id + "-" + CAMPOS.get(indice) + "-" + clase,
                            operacion, sustituir(indice, clase)));
                }
            }
        }
        return casos.stream();
    }

    private static Stream<Arguments> limites() {
        var dniExacto = new ArrayList<>(VALIDOS);
        dniExacto.set(0, " TeSt001 ");
        var isoExtendido = new ArrayList<>(VALIDOS);
        isoExtendido.set(3, "+10000-01-01");
        return Stream.of(
                Arguments.of("EU-LIM-01", List.of("X", "A", "B", "2000-02-29", "C", "D")),
                Arguments.of("EU-LIM-02", dniExacto),
                Arguments.of("EU-LIM-03-bisiesta", VALIDOS),
                Arguments.of("EU-LIM-03-imposible", sustituir(3, 'I')),
                Arguments.of("EU-LIM-03-extendida", isoExtendido));
    }

    private static Stream<Arguments> pairwiseModificacion() {
        String matriz = """
                VVVVV VEEEE VBBBB EVFEB EEIBV BBFVE
                BVVBE BEEVB BBBEV EVBVE EBVEB VVIVE
                VEFBV EVEBV BBIEB VEVVV VEBVV VBEVV
                """;
        var filas = matriz.strip().split("\\s+");
        return java.util.stream.IntStream.range(0, filas.length).mapToObj(fila -> {
            var valores = new ArrayList<>(VALIDOS);
            for (int columna = 0; columna < filas[fila].length(); columna++) {
                valores.set(columna + 1, valor(columna + 1, filas[fila].charAt(columna)));
            }
            return Arguments.of("PW-SM-%02d".formatted(fila + 1), valores);
        });
    }

    private static List<String> sustituir(int indice, char clase) {
        var valores = new ArrayList<>(VALIDOS);
        valores.set(indice, valor(indice, clase));
        return valores;
    }

    private static String valor(int indice, char clase) {
        return switch (clase) {
            case 'V' -> VALIDOS.get(indice);
            case 'E' -> "";
            case 'B' -> " ";
            case 'F' -> "29/02/2000";
            case 'I' -> "1900-02-29";
            default -> throw new IllegalArgumentException("Clase desconocida: " + clase);
        };
    }

    private static Formulario verificarEntrada(Operacion operacion, List<String> valores) throws Exception {
        var formulario = preparar(operacion);
        guardar(formulario, operacion, valores);
        enEdt(() -> {
            boolean blanco = valores.stream().anyMatch(String::isBlank);
            String fecha = valores.get(3);
            boolean fechaInvalida = fecha.equals("29/02/2000") || fecha.equals("1900-02-29");
            if (blanco || fechaInvalida) {
                assertTrue(formulario.servicio.llamadas.isEmpty());
                assertTrue(formulario.mensaje().contains(blanco ? "Rellene todos" : "fecha válida"));
            } else {
                assertEquals(List.of(new Solicitud(operacion, valores.getFirst(), datos(valores))),
                        formulario.servicio.llamadas);
            }
            formulario.comprobarBorrador(valores);
            assertTrue(boton(formulario.vista, "Consultar").isEnabled());
        });
        return formulario;
    }

    private static DatosPacienteDto datos(List<String> valores) {
        return new DatosPacienteDto(valores.get(1), valores.get(2), LocalDate.parse(valores.get(3)),
                valores.get(4), valores.get(5));
    }

    private static Formulario crear() throws Exception {
        return enEdt(() -> new Formulario(true));
    }

    private static Formulario preparar(Operacion operacion) throws Exception {
        var formulario = crear();
        switch (operacion) {
            case ALTA -> enEdt(() -> formulario.pulsar("Nueva alta"));
            case MODIFICACION, BAJA -> {
                consultar(formulario, DNI);
                formulario.servicio.llamadas.clear();
            }
            case CONSULTA -> { }
        }
        return formulario;
    }

    private static void consultar(Formulario formulario, String dni) throws Exception {
        enEdt(() -> formulario.buscar(dni));
        formulario.esperarDisponible();
    }

    private static void guardar(Formulario formulario, Operacion operacion, List<String> valores) throws Exception {
        enEdt(() -> {
            int primerCampo = operacion == Operacion.ALTA ? 0 : 1;
            for (int indice = primerCampo; indice < CAMPOS.size(); indice++) {
                campo(formulario.vista, CAMPOS.get(indice)).setText(valores.get(indice));
            }
            formulario.pulsar(operacion.boton);
        });
        formulario.esperarDisponible();
    }

    private static void ejecutar(Formulario formulario, Operacion operacion) throws Exception {
        switch (operacion) {
            case CONSULTA -> consultar(formulario, DNI);
            case ALTA, MODIFICACION -> guardar(formulario, operacion, VALIDOS);
            case BAJA -> {
                enEdt(() -> formulario.pulsar("Dar de baja"));
                formulario.esperarDisponible();
            }
        }
    }

    private static LlamadaBloqueada iniciarConsultaBloqueada(Formulario formulario, boolean error) throws Exception {
        var llamada = new LlamadaBloqueada();
        formulario.servicio.responder(solicitud -> {
            llamada.entrada.countDown();
            try {
                assertTrue(llamada.liberar.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException excepcion) {
                Thread.currentThread().interrupt();
                throw new AssertionError(excepcion);
            }
            if (error) {
                throw new IllegalStateException("Respuesta obsoleta");
            }
            return new PacienteDto(DNI, INICIALES, true);
        });
        boolean entradaConfirmada = false;
        try {
            enEdt(() -> formulario.buscar(DNI));
            entradaConfirmada = llamada.entrada.await(5, TimeUnit.SECONDS);
            assertTrue(entradaConfirmada);
            return llamada;
        } finally {
            if (!entradaConfirmada) {
                llamada.liberar.countDown();
            }
        }
    }

    private static void comprobarRespuestaDescartada(Formulario formulario) throws Exception {
        enEdt(() -> {
            formulario.comprobarFichaVacia();
            assertEquals("", formulario.mensaje());
            assertEquals(List.of(Solicitud.consulta(DNI)), formulario.servicio.llamadas);
        });
    }

    private enum Operacion {
        CONSULTA("Consultar"), ALTA("Guardar alta"), MODIFICACION("Guardar cambios"), BAJA("Dar de baja");

        private final String boton;

        Operacion(String boton) {
            this.boton = boton;
        }
    }

    private record Solicitud(Operacion operacion, String dni, DatosPacienteDto datos) {
        static Solicitud consulta(String dni) {
            return new Solicitud(Operacion.CONSULTA, dni, null);
        }
    }

    private static final class LlamadaBloqueada {
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch liberar = new CountDownLatch(1);
    }

    private static final class ContratoControlado implements GestionPacientes {
        private final List<Solicitud> llamadas = new CopyOnWriteArrayList<>();
        private volatile Function<Solicitud, PacienteDto> respuesta = solicitud -> new PacienteDto(
                solicitud.dni(), solicitud.datos() == null ? INICIALES : solicitud.datos(),
                solicitud.operacion() != Operacion.BAJA);

        void responder(Function<Solicitud, PacienteDto> respuesta) {
            this.respuesta = respuesta;
        }

        @Override
        public Optional<PacienteDto> consultarPaciente(String dni) {
            return Optional.ofNullable(ejecutar(Solicitud.consulta(dni)));
        }

        @Override
        public PacienteDto darAltaPaciente(String dni, DatosPacienteDto datos) {
            return ejecutar(new Solicitud(Operacion.ALTA, dni, datos));
        }

        @Override
        public PacienteDto modificarPaciente(String dni, DatosPacienteDto datos) {
            return ejecutar(new Solicitud(Operacion.MODIFICACION, dni, datos));
        }

        @Override
        public PacienteDto darBajaPaciente(String dni) {
            return ejecutar(new Solicitud(Operacion.BAJA, dni, null));
        }

        private PacienteDto ejecutar(Solicitud solicitud) {
            assertFalse(SwingUtilities.isEventDispatchThread(), "El contrato debe ejecutarse fuera del EDT");
            llamadas.add(solicitud);
            return respuesta.apply(solicitud);
        }
    }

    private static final class Formulario {
        private final List<String> confirmaciones = new ArrayList<>();
        private Function<String, Integer> confirmador = dni -> JOptionPane.YES_OPTION;
        private final VistaGestionPacientes vista = new VistaGestionPacientes((padre, dni) -> {
            confirmaciones.add(dni);
            return confirmador.apply(dni);
        });
        private final ContratoControlado servicio = new ContratoControlado();
        private final AtomicReference<SesionUsuario> sesion =
                new AtomicReference<>(new SesionUsuario(Rol.ADMINISTRATIVO));
        private final ControladorGestionPacientes controlador =
                new ControladorGestionPacientes(vista, servicio, () -> Optional.ofNullable(sesion.get()));

        Formulario(boolean activar) {
            if (activar) {
                controlador.activar();
            }
        }

        void buscar(String dni) {
            campo(vista, "DNI de búsqueda").setText(dni);
            pulsar("Consultar");
        }

        void pulsar(String texto) {
            boton(vista, texto).doClick(0);
        }

        void forzar(String texto) {
            var accion = boton(vista, texto);
            assertEquals(1, accion.getActionListeners().length);
            accion.getActionListeners()[0].actionPerformed(
                    new ActionEvent(accion, ActionEvent.ACTION_PERFORMED, texto));
        }

        String mensaje() {
            return mensajes(vista).getText();
        }

        void esperarDisponible() throws Exception {
            esperarEnEdt(() -> boton(vista, "Consultar").isEnabled());
        }

        void comprobarFichaVacia() {
            comprobarBorrador(List.of("", "", "", "", "", ""));
            assertFalse(boton(vista, "Guardar cambios").isEnabled());
            assertFalse(boton(vista, "Dar de baja").isEnabled());
        }

        void comprobarBorrador(List<String> valores) {
            assertEquals(valores, CAMPOS.stream().map(nombre -> campo(vista, nombre).getText()).toList());
        }

        void comprobarDisponibilidad(Operacion operacion) {
            assertTrue(boton(vista, "Consultar").isEnabled());
            assertTrue(boton(vista, operacion.boton).isEnabled());
        }
    }
}
