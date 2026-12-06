package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.util.EntornoRealizacion.*;
import static es.uclm.esi.iso2.cliente.util.EntornoSeguimiento.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Stream;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import javax.swing.table.TableRowSorter;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.util.EntornoRealizacion;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.contratos.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class ControladorRealizacionPruebasTest {

    enum Consulta { FILAS, VACIA, FALLO }
    enum Registro { CONFIRMADO, RECHAZO, DENEGACION }

    private record FilaConsulta(String id, LocalDate fecha, Consulta resultado, boolean previa) {
        @Override public String toString() { return id; }
    }

    private record FilaRegistro(String id, EstadoCitaDto estado, String texto, Registro resultado) {
        @Override public String toString() { return id; }
    }

    private static final Set<FilaConsulta> CONSULTAS_EJECUTADAS = ConcurrentHashMap.newKeySet();
    private static final Set<FilaRegistro> REGISTROS_EJECUTADOS = ConcurrentHashMap.newKeySet();

    @ParameterizedTest(name = "CP-A-04 · {0}")
    @ValueSource(strings = {"ausente", "sin enlace", "sustituida"})
    void exigeAccesoVigente(String variante) {
        var e = new EntornoRealizacion();
        enEdt(() -> {
            switch (variante) {
                case "ausente" -> { e.sesion = null; e.control.activar(); }
                case "sin enlace" -> { e.enlace = null; e.control.activar(); }
                case "sustituida" -> e.sesion = new SesionUsuario(Rol.MEDICO);
                default -> throw new AssertionError(variante);
            }
            evento(boton(e.vista, "Consultar"));
            evento(boton(e.vista, REGISTRAR));
            assertEquals(0, tabla(e.vista).getRowCount());
            assertFalse(boton(e.vista, REGISTRAR).isEnabled());
        });
        assertTrue(e.contrato.consultas.isEmpty());
        assertTrue(e.contrato.registros.isEmpty());
    }

    @ParameterizedTest(name = "CP-C-01 · {0}")
    @CsvSource({"2026-02-10T22:59:59.999999999Z, 2026-02-10", "2026-02-10T23:00:00Z, 2026-02-11"})
    void usaFechaInicialDeMadrid(String instante, String esperada) {
        var e = new EntornoRealizacion(Instant.parse(instante));
        assertEquals(esperada, edt(e.vista::leerFecha));
        assertTrue(e.contrato.consultas.isEmpty());
    }

    @ParameterizedTest(name = "CP-C-02 · [{0}]")
    @ValueSource(strings = {"", " ", "026-02-10", "02026-02-10", "2026-2-10", "2026-02-1",
            "2026/02/10", " 2026-02-10", "2026-02-10 ", "2026-02-10x", "2026-02-29", "2028-02-30", "2026-13-01"})
    void validaFecha(String entrada) {
        var e = new EntornoRealizacion();
        enEdt(() -> fecha(e.vista).setText(entrada));
        e.consultar();
        e.esperarMensaje("formato AAAA-MM-DD");
        assertTrue(e.contrato.consultas.isEmpty());
        assertListadoInvalidado(e);
    }

    @Test
    @DisplayName("CP-C-03 · invalidación inmediata al editar fecha")
    void invalidaListadoAlCambiarFecha() {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "borrador");
        enEdt(() -> fecha(e.vista).setText(BISIESTO.toString()));
        assertListadoInvalidado(e);
        assertEquals(List.of(DIA), e.contrato.consultas);
    }

    static Stream<FilaConsulta> matrizConsulta() {
        return Stream.of(new FilaConsulta("PW-C-01", DIA, Consulta.FILAS, false),
                new FilaConsulta("PW-C-02", DIA, Consulta.VACIA, true),
                new FilaConsulta("PW-C-03", DIA, Consulta.FALLO, false),
                new FilaConsulta("PW-C-04", BISIESTO, Consulta.FILAS, true),
                new FilaConsulta("PW-C-05", BISIESTO, Consulta.VACIA, false),
                new FilaConsulta("PW-C-06", BISIESTO, Consulta.FALLO, true));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matrizConsulta")
    void consultaMatriz(FilaConsulta fila) {
        var e = new EntornoRealizacion();
        enEdt(() -> fecha(e.vista).setText(fila.fecha().toString()));
        if (fila.previa()) {
            e.contrato.responderConsulta = fecha -> List.of(cita("ANTERIOR", fecha, EstadoCitaDto.PROGRAMADA));
            e.consultar();
            e.esperarTrabajo(0);
            e.seleccionar(0, "borrador previo");
        }
        try (var retencion = new Retencion()) {
            e.contrato.responderConsulta = fecha -> {
                retencion.esperarLiberacion();
                return switch (fila.resultado()) {
                    case FILAS -> List.of(cita("NUEVA", fecha, EstadoCitaDto.CONFIRMADA));
                    case VACIA -> List.of();
                    case FALLO -> throw new UnsupportedOperationException("sentinela");
                };
            };
            e.consultar();
            retencion.esperarEntrada();
            assertListadoInvalidado(e);
            enEdt(() -> assertFalse(boton(e.vista, "Consultar").isEnabled()));
        }
        e.esperarTrabajo(fila.previa() ? 1 : 0);
        enEdt(() -> {
            assertFalse(boton(e.vista, REGISTRAR).isEnabled());
            assertTrue(boton(e.vista, "Consultar").isEnabled());
            if (fila.resultado() == Consulta.FILAS) {
                assertEquals(1, tabla(e.vista).getRowCount());
                assertEquals("NUEVA", tabla(e.vista).getValueAt(0, 0));
            } else {
                assertEquals(0, tabla(e.vista).getRowCount());
                assertTrue(mensaje(e.vista).contains(fila.resultado() == Consulta.VACIA
                        ? "No hay citas" : "No se pudieron consultar"));
            }
        });
        assertEquals(fila.previa() ? List.of(fila.fecha(), fila.fecha()) : List.of(fila.fecha()),
                e.contrato.consultas);
        CONSULTAS_EJECUTADAS.add(fila);
    }

    static Stream<Arguments> consultasInvalidas() {
        return Stream.of(
                Arguments.of("CP-C-04 · lista nula", null),
                Arguments.of("CP-C-04 · fila nula", Collections.singletonList(null)),
                Arguments.of("CP-C-04 · cita nula", List.of(cambiar(null, "H", "DNI", "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-04 · cita blanca", List.of(cambiar(" ", "H", "DNI", "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-04 · hueco nulo", List.of(cambiar("C", null, "DNI", "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-04 · hueco blanco", List.of(cambiar("C", " ", "DNI", "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-04 · fecha nula", List.of(cambiar("C", "H", "DNI", "TIPO", null, C1.estado()))),
                Arguments.of("CP-C-04 · estado nulo", List.of(cambiar("C", "H", "DNI", "TIPO", FECHA_C1, null))),
                Arguments.of("CP-C-05 · fecha ajena", List.of(C1, cita("otra", DIA.plusDays(1), C1.estado()))),
                Arguments.of("CP-C-05 · DNI nulo", List.of(C1, cambiar("C", "H", null, "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-05 · DNI blanco", List.of(C1, cambiar("C", "H", " ", "TIPO", FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-05 · código nulo", List.of(C1, cambiar("C", "H", "DNI", null, FECHA_C1, C1.estado()))),
                Arguments.of("CP-C-05 · código blanco", List.of(C1, cambiar("C", "H", "DNI", " ", FECHA_C1, C1.estado()))));
    }

    private static CitaRealizacionDto cambiar(String id, String hueco, String dni, String tipo,
            java.time.LocalDateTime fecha, EstadoCitaDto estado) {
        return new CitaRealizacionDto(id, hueco, dni, tipo, fecha, estado);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("consultasInvalidas")
    void rechazaRespuestaInvalida(String id, List<CitaRealizacionDto> respuesta) {
        var e = new EntornoRealizacion();
        e.contrato.responderConsulta = f -> respuesta;
        e.consultar();
        e.esperarTrabajo(0);
        e.esperarMensaje("No se pudieron consultar");
        assertListadoInvalidado(e);
    }

    @Test
    @DisplayName("CP-C-06 · denegación de consulta vigente")
    void reautenticaSiLaConsultaSeDeniega() {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "privado");
        e.contrato.responderConsulta = f -> { throw new SecurityException("sentinela"); };
        e.consultar();
        e.esperarTrabajo(1);
        assertEquals(List.of(false), e.accesosTerminados);
        assertListadoInvalidado(e);
        assertEquals("", edt(e.vista::leerFecha));
        assertFalse(edt(() -> mensaje(e.vista).contains("sentinela")));
    }

    @Test
    @DisplayName("CP-C-07 · copia de respuesta mutable")
    void separaRespuestaMutableDelListado() {
        var e = new EntornoRealizacion();
        var filas = new ArrayList<>(List.of(C1, C2));
        e.contrato.responderConsulta = f -> filas;
        e.cargar();
        filas.clear();
        assertEquals(2, edt(() -> tabla(e.vista).getRowCount()));
    }

    @Test
    @DisplayName("CP-S-02 / CP-S-03 · ausencia de selección y borrador por fila")
    void limpiaIncidenciasAlCambiarFila() {
        var e = new EntornoRealizacion();
        e.confirmar = cita -> { fail("Diálogo sin selección"); return false; };
        e.cargar();
        enEdt(() -> evento(boton(e.vista, REGISTRAR)));
        e.seleccionar(0, "borrador");
        enEdt(() -> {
            tabla(e.vista).setRowSelectionInterval(1, 1);
            assertEquals("", e.vista.leerIncidencias());
            incidencias(e.vista).setText("segundo");
            tabla(e.vista).setRowSelectionInterval(0, 0);
            assertEquals("", e.vista.leerIncidencias());
            tabla(e.vista).clearSelection();
            evento(boton(e.vista, REGISTRAR));
        });
        assertTrue(e.contrato.registros.isEmpty());
    }

    @ParameterizedTest(name = "CP-S-04 / CP-R-03 · incidencia [{0}]")
    @ValueSource(strings = {" ", "X", "  texto  ", "línea 1\nlínea 2"})
    void registraSeleccionExacta(String incidencia) {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = datos -> RESULTADO;
        e.cargar();
        e.seleccionar(0, incidencia);
        e.registrar();
        e.esperarTrabajo(2);
        assertEquals(List.of(datos(C1, incidencia)), e.contrato.registros);
        assertEquals(List.of(DIA, DIA), e.contrato.consultas);
        comprobarConfirmacion(e);
    }

    @Test
    @DisplayName("CP-S-05 · envía el DTO de la fila visible reordenada")
    void registraFilaReordenada() {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = datos -> RESULTADO;
        e.cargar();
        enEdt(() -> {
            var tabla = tabla(e.vista);
            tabla.setRowSorter(new TableRowSorter<>(tabla.getModel()));
            tabla.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING)));
        });
        e.seleccionar(0, "observación");
        e.registrar();
        e.esperarTrabajo(2);
        assertEquals(List.of(datos(C2, "observación")), e.contrato.registros);
    }

    @Test
    @DisplayName("CP-R-01 · conserva fila y borrador al cancelar")
    void conservaBorradorSiCancela() {
        var e = new EntornoRealizacion();
        e.confirmar = cita -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            assertSame(C1, cita);
            return false;
        };
        e.cargar();
        e.seleccionar(0, "  borrador\nlínea 2");
        e.registrar();
        enEdt(() -> {
            assertEquals(0, e.vista.filaSeleccionada());
            assertEquals("  borrador\nlínea 2", e.vista.leerIncidencias());
            assertTrue(boton(e.vista, REGISTRAR).isEnabled());
        });
        assertTrue(e.contrato.registros.isEmpty());
    }

    @Test
    @DisplayName("CP-R-02 · falla el diálogo nativo en headless y libera la confirmación")
    void recuperaSiFallaDialogoReal() {
        assertTrue(java.awt.GraphicsEnvironment.isHeadless());
        var e = new EntornoRealizacion(edt(VistaRealizacionPruebas::new), Instant.parse("2026-02-10T10:00:00Z"));
        e.cargar();
        e.seleccionar(0, "borrador");
        e.registrar();
        e.esperarMensaje("No se pudo mostrar la confirmación");
        enEdt(() -> {
            assertEquals(0, e.vista.filaSeleccionada());
            assertEquals("borrador", e.vista.leerIncidencias());
            assertTrue(boton(e.vista, REGISTRAR).isEnabled());
        });
        assertTrue(e.contrato.registros.isEmpty());
    }

    static Stream<FilaRegistro> matrizRegistro() {
        return Stream.of(
                new FilaRegistro("PW-R-01", EstadoCitaDto.PROGRAMADA, "", Registro.CONFIRMADO),
                new FilaRegistro("PW-R-02", EstadoCitaDto.CONFIRMADA, "", Registro.RECHAZO),
                new FilaRegistro("PW-R-03", EstadoCitaDto.PROGRAMADA, "", Registro.DENEGACION),
                new FilaRegistro("PW-R-04", EstadoCitaDto.CONFIRMADA, "  nota  ", Registro.CONFIRMADO),
                new FilaRegistro("PW-R-05", EstadoCitaDto.PROGRAMADA, "  nota  ", Registro.RECHAZO),
                new FilaRegistro("PW-R-06", EstadoCitaDto.CONFIRMADA, "  nota  ", Registro.DENEGACION),
                new FilaRegistro("PW-R-07", EstadoCitaDto.PROGRAMADA, "una\ndos", Registro.CONFIRMADO),
                new FilaRegistro("PW-R-08", EstadoCitaDto.CONFIRMADA, "una\ndos", Registro.RECHAZO),
                new FilaRegistro("PW-R-09", EstadoCitaDto.PROGRAMADA, "una\ndos", Registro.DENEGACION));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matrizRegistro")
    void registraMatriz(FilaRegistro fila) {
        var e = new EntornoRealizacion();
        var cita = cita("C1", DIA, fila.estado());
        e.contrato.responderConsulta = f -> e.contrato.registros.isEmpty() ? List.of(cita, C2) : List.of(C2);
        e.contrato.responderRegistro = datos -> switch (fila.resultado()) {
            case CONFIRMADO -> RESULTADO;
            case RECHAZO -> throw new IllegalStateException("sentinela");
            case DENEGACION -> throw new SecurityException("sentinela");
        };
        e.cargar();
        e.seleccionar(0, fila.texto());
        e.registrar();
        e.esperarTrabajo(fila.resultado() == Registro.CONFIRMADO ? 2 : 1);
        assertEquals(List.of(datos(cita, fila.texto())), e.contrato.registros);
        assertTrue(e.accesosTerminados.isEmpty());
        if (fila.resultado() == Registro.CONFIRMADO) {
            assertEquals(List.of(DIA, DIA), e.contrato.consultas);
            comprobarConfirmacion(e);
            enEdt(() -> assertEquals(C2.idCita(), tabla(e.vista).getValueAt(0, 0)));
        } else {
            assertListadoInvalidado(e);
            assertEquals(List.of(DIA), e.contrato.consultas);
            e.esperarMensaje(fila.resultado() == Registro.RECHAZO
                    ? "El servidor rechazó el registro" : "No se pudo acceder a la cita");
        }
        REGISTROS_EJECUTADOS.add(fila);
    }

    @ParameterizedTest(name = "CP-R-04 · {0}")
    @MethodSource("rechazos")
    void clasificaRechazos(RuntimeException fallo, String mensaje) {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = datos -> { throw fallo; };
        e.cargar();
        e.seleccionar(0, "nota");
        e.registrar();
        e.esperarTrabajo(1);
        e.esperarMensaje(mensaje);
        assertListadoInvalidado(e);
        assertFalse(edt(() -> mensaje(e.vista).contains("sentinela")));
        assertTrue(e.accesosTerminados.isEmpty());
        assertEquals(List.of(DIA), e.contrato.consultas);
    }

    static Stream<Arguments> rechazos() {
        return Stream.of(Arguments.of(new IllegalArgumentException("sentinela"), "rechazó los datos"),
                Arguments.of(new IllegalStateException("sentinela"), "rechazó el registro"),
                Arguments.of(new SecurityException("sentinela"), "No se pudo acceder a la cita"));
    }

    static Stream<Arguments> registrosInvalidos() {
        return Stream.of(respuesta("fallo", datos -> { throw new UnsupportedOperationException("sentinela"); }),
                respuesta("nulo", datos -> null),
                respuesta("ID nulo", datos -> new RegistroRealizacionDto(null, FECHA_C1)),
                respuesta("ID vacío", datos -> new RegistroRealizacionDto("", FECHA_C1)),
                respuesta("ID blanco", datos -> new RegistroRealizacionDto(" ", FECHA_C1)),
                respuesta("fecha nula", datos -> new RegistroRealizacionDto("id", null)));
    }

    private static Arguments respuesta(String variante, Function<DatosRealizacionPruebaDto, RegistroRealizacionDto> f) {
        return Arguments.of(variante, f);
    }

    @ParameterizedTest(name = "CP-R-05 · {0}")
    @MethodSource("registrosInvalidos")
    void trataRegistroIncierto(String variante, Function<DatosRealizacionPruebaDto, RegistroRealizacionDto> respuesta) {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = respuesta;
        e.cargar();
        e.seleccionar(0, "nota");
        e.registrar();
        e.esperarTrabajo(1);
        e.esperarMensaje("No se pudo confirmar");
        assertListadoInvalidado(e);
        assertEquals(List.of(DIA), e.contrato.consultas);
        assertEquals(1, e.contrato.registros.size());
    }

    @Test
    @DisplayName("CP-R-06 · fallo local de lanzamiento sin envío")
    void recuperaTrasFalloDeLanzamiento() {
        var e = new EntornoRealizacion();
        e.cargar();
        e.seleccionar(0, "nota");
        enEdt(() -> e.rechazarLanzamiento = true);
        e.registrar();
        e.esperarMensaje("No se pudo iniciar el registro");
        assertListadoInvalidado(e);
        assertTrue(e.contrato.registros.isEmpty());
        enEdt(() -> {
            e.rechazarLanzamiento = false;
            e.control.desactivar();
            e.control.activar();
        });
        e.cargar();
    }

    @ParameterizedTest(name = "CP-R-07 / CP-X-08 · incierto={0}")
    @ValueSource(booleans = {false, true})
    void exigeConsultaYSeleccionNuevas(boolean incierto) {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = datos -> {
            if (incierto) {
                return null;
            }
            throw new IllegalStateException();
        };
        e.cargar();
        e.seleccionar(0, "original");
        e.registrar();
        e.esperarTrabajo(1);
        registrarSinEnviar(e);
        e.contrato.responderConsulta = fecha -> { throw new UnsupportedOperationException(); };
        e.consultar();
        e.esperarTrabajo(2);
        registrarSinEnviar(e);
        e.contrato.responderConsulta = fecha -> List.of();
        e.consultar();
        e.esperarTrabajo(3);
        registrarSinEnviar(e);
        e.contrato.responderConsulta = fecha -> List.of(C2);
        e.consultar();
        e.esperarTrabajo(4);
        registrarSinEnviar(e);
        try (var retencion = new Retencion()) {
            e.contrato.responderRegistro = datos -> {
                retencion.esperarLiberacion();
                return RESULTADO;
            };
            e.seleccionar(0, "nueva");
            e.registrar();
            retencion.esperarEntrada();
            enEdt(() -> assertFalse(boton(e.vista, "Consultar").isEnabled()));
            enEdt(() -> evento(boton(e.vista, REGISTRAR)));
            assertEquals(2, e.contrato.registros.size());
        }
        e.esperarTrabajo(6);
        assertEquals(List.of(datos(C1, "original"), datos(C2, "nueva")), e.contrato.registros);
    }

    @Test
    @DisplayName("CP-R-08 · desaparecer del listado no acredita un registro incierto")
    void noDeduceExitoDeListaPosterior() {
        var e = new EntornoRealizacion();
        e.contrato.responderRegistro = datos -> null;
        e.cargar();
        e.seleccionar(0, "");
        e.registrar();
        e.esperarTrabajo(1);
        e.contrato.responderConsulta = f -> List.of(C2);
        e.consultar();
        e.esperarTrabajo(2);
        enEdt(() -> {
            assertEquals(C2.idCita(), tabla(e.vista).getValueAt(0, 0));
            assertFalse(mensaje(e.vista).contains("Realización registrada"));
        });
        assertEquals(1, e.contrato.registros.size());
    }

    @ParameterizedTest(name = "CP-F-01 · refresco vacío={0}")
    @ValueSource(booleans = {false, true})
    void conservaConfirmacionDuranteRefresco(boolean vacio) {
        var e = new EntornoRealizacion();
        e.contrato.responderConsulta = f -> e.contrato.registros.isEmpty() ? List.of(C1, C2)
                : vacio ? List.of() : List.of(C2);
        registrarBase(e);
        comprobarConfirmacion(e);
        enEdt(() -> {
            assertEquals(vacio ? 0 : 1, tabla(e.vista).getRowCount());
            assertFalse(boton(e.vista, REGISTRAR).isEnabled());
            if (vacio) {
                assertTrue(mensaje(e.vista).contains("No hay citas"));
            }
        });
    }

    @ParameterizedTest(name = "CP-F-02 / CP-F-04 · recuperación={0}")
    @ValueSource(booleans = {false, true})
    void conservaConfirmacionSiFallaRefresco(boolean recuperar) {
        var e = new EntornoRealizacion();
        e.contrato.responderConsulta = f -> {
            if (e.contrato.registros.isEmpty()) {
                return List.of(C1, C2);
            }
            throw new UnsupportedOperationException("sentinela");
        };
        registrarBase(e);
        comprobarConfirmacion(e);
        e.esperarMensaje("No se pudo actualizar");
        assertListadoInvalidado(e);
        if (recuperar) {
            e.contrato.responderConsulta = f -> List.of(C2);
            e.consultar();
            e.esperarTrabajo(3);
            comprobarConfirmacion(e);
            enEdt(() -> assertEquals(C2.idCita(), tabla(e.vista).getValueAt(0, 0)));
        }
        assertEquals(1, e.contrato.registros.size());
    }

    @Test
    @DisplayName("CP-F-03 · refresco denegado después de éxito")
    void reautenticaConConfirmacionSiRefrescoDenegado() {
        var e = new EntornoRealizacion();
        e.contrato.responderConsulta = f -> {
            if (e.contrato.registros.isEmpty()) {
                return List.of(C1, C2);
            }
            throw new SecurityException();
        };
        registrarBase(e);
        assertEquals(List.of(true), e.accesosTerminados);
        assertListadoInvalidado(e);
        assertEquals("", edt(e.vista::leerFecha));
        assertFalse(edt(() -> mensaje(e.vista).contains(RESULTADO.idPrueba())));
    }

    private static void registrarBase(EntornoRealizacion e) {
        e.contrato.responderRegistro = datos -> RESULTADO;
        e.cargar();
        e.seleccionar(0, "");
        e.registrar();
        e.esperarTrabajo(2);
    }

    private static void comprobarConfirmacion(EntornoRealizacion e) {
        e.esperarMensaje(RESULTADO.idPrueba());
        assertTrue(edt(() -> mensaje(e.vista).contains("10/02/2026 15:16:17")));
        assertEquals("", edt(e.vista::leerIncidencias));
    }

    private static void registrarSinEnviar(EntornoRealizacion e) {
        enEdt(() -> evento(boton(e.vista, REGISTRAR)));
        assertEquals(1, e.contrato.registros.size());
    }

    private static void assertListadoInvalidado(EntornoRealizacion e) {
        enEdt(() -> {
            assertEquals(0, tabla(e.vista).getRowCount());
            assertEquals(-1, e.vista.filaSeleccionada());
            assertEquals("", e.vista.leerIncidencias());
            assertFalse(boton(e.vista, REGISTRAR).isEnabled());
        });
    }

    @AfterAll
    static void cubreParesDeLasFilasEjecutadas() {
        assertEquals(6, CONSULTAS_EJECUTADAS.size());
        assertEquals(9, REGISTROS_EJECUTADOS.size());
        assertPares(CONSULTAS_EJECUTADAS.stream().map(f -> List.<Object>of(f.fecha(), f.resultado(), f.previa())).toList(),
                List.of(List.of(DIA, BISIESTO), List.of(Consulta.values()), List.of(false, true)), 16);
        assertPares(REGISTROS_EJECUTADOS.stream().map(f -> List.<Object>of(f.estado(), f.texto(), f.resultado())).toList(),
                List.of(List.of(EstadoCitaDto.PROGRAMADA, EstadoCitaDto.CONFIRMADA),
                        List.of("", "  nota  ", "una\ndos"), List.of(Registro.values())), 21);
    }

    private static void assertPares(List<List<Object>> filas, List<? extends List<?>> dominios, int esperados) {
        int pares = 0;
        for (int i = 0; i < dominios.size(); i++) {
            for (int j = i + 1; j < dominios.size(); j++) {
                Set<List<Object>> factibles = new HashSet<>();
                for (Object izquierda : dominios.get(i)) {
                    for (Object derecha : dominios.get(j)) {
                        factibles.add(List.of(izquierda, derecha));
                    }
                }
                Set<List<Object>> cubiertos = new HashSet<>();
                for (List<Object> fila : filas) {
                    cubiertos.add(List.of(fila.get(i), fila.get(j)));
                }
                assertEquals(factibles, cubiertos, "Pareja de factores " + i + " y " + j);
                pares += cubiertos.size();
            }
        }
        assertEquals(esperados, pares);
    }
}
