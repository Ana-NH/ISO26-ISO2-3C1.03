package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.DatosCu05Cliente.*;
import static es.uclm.esi.iso2.cliente.SwingCu12.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.*;

class ControladorConsultaSeguimientoPacienteTest {

    private static final String ACTUALIZAR = "Actualizar";
    private static final String SIGUIENTE = "Siguiente";
    private static final String ANTERIOR = "Anterior";
    private static final String NO_DISPONIBLE = "Prescripción no disponible";
    private final Contrato contrato = new Contrato();
    private final Contrato otroContrato = new Contrato();
    private final SesionUsuario primero = new SesionUsuario(Rol.PACIENTE);
    private final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(primero);
    private final List<SesionUsuario> denegaciones = new ArrayList<>();
    private final List<Retenida<?>> retenidas = new ArrayList<>();
    private final AtomicInteger vueltas = new AtomicInteger();
    private VistaConsultaSeguimientoPaciente vista;
    private ControladorConsultaSeguimientoPaciente controlador;

    @BeforeEach
    void crear() throws Exception {
        enEdt(() -> {
            vista = new VistaConsultaSeguimientoPaciente();
            controlador = new ControladorConsultaSeguimientoPaciente(vista, () -> Optional.ofNullable(sesion.get()),
                    usuario -> Optional.of(usuario == primero ? contrato : otroContrato), (usuario, completada) -> {
                        assertFalse(completada);
                        denegaciones.add(usuario);
                        sesion.set(null);
                        controlador.desactivar();
                    }, vueltas::incrementAndGet);
            controlador.iniciar();
        });
    }

    @AfterEach
    void cerrar() throws Exception {
        retenidas.forEach(Retenida::liberar);
        if (controlador != null) {
            enEdt(controlador::desactivar);
        }
        for (var retenida : retenidas) {
            retenida.esperarSalida();
        }
    }

    @ParameterizedTest(name = "PAG01 · máximo {0}, total {1}")
    @CsvSource({"3,9", "3,8", "1,4", "1,1", "100,201"})
    void tamanosYPosiciones(int maximo, int total) throws Exception {
        prepararPlan(maximo, total);
        activar();
        enEdt(() -> {
            assertEquals(-1, planes(vista).getSelectedRow());
            assertFalse(boton(vista, SIGUIENTE).isEnabled());
        });
        seleccionar(0);
        enEdt(() -> assertFalse(boton(vista, ANTERIOR).isEnabled()));
        for (int desde = 1; ; desde += maximo) {
            var esperada = pagina(desde, maximo, total);
            comprobarPagina(esperada);
            if (esperada.siguienteOcurrencia().isEmpty()) {
                enEdt(() -> assertFalse(boton(vista, SIGUIENTE).isEnabled()));
                break;
            }
            pulsar(SIGUIENTE);
            reposo();
        }
    }

    @Test
    @DisplayName("PAG02 · recorrido, salto, retorno y mismo ordinal")
    void historialDeNavegacion() throws Exception {
        abrirP();
        pulsar(SIGUIENTE);
        reposo();
        pulsar(SIGUIENTE);
        reposo();
        saltar("11");
        reposo();
        pulsar(ANTERIOR);
        reposo();
        pulsar(ANTERIOR);
        reposo();
        saltar("4");
        reposo();
        comprobarPagina(pagina(4, 3, 12));
        assertEquals(List.of("L", "P:1", "P:4", "P:7", "P:11", "P:7", "P:4"), contrato.llamadas);
    }

    @ParameterizedTest(name = "PAG03 · fallo y reintento de {0}")
    @ValueSource(strings = {ANTERIOR, SIGUIENTE, "Ir"})
    void errorNoMueveHistorial(String accion) throws Exception {
        abrirP();
        pulsar(SIGUIENTE);
        reposo();
        contrato.responder = (id, numero) -> { throw new IllegalStateException("interno"); };
        navegar(accion, 9);
        reposo();
        comprobarPaginaSinControles(pagina(4, 3, 12));
        enEdt(() -> assertTrue(texto(vista, "última página disponible")));
        String destino = switch (accion) {
            case ANTERIOR -> "P:1";
            case SIGUIENTE -> "P:7";
            default -> "P:9";
        };
        assertEquals(destino, contrato.llamadas.getLast());

        contrato.responder = (id, numero) -> Optional.of(pagina(numero, 3, 12));
        pulsar(ACTUALIZAR);
        reposo();
        assertEquals(List.of("L", "P:4"), contrato.llamadas.subList(contrato.llamadas.size() - 2,
                contrato.llamadas.size()));
        navegar(accion, 9);
        reposo();
        assertEquals(destino, contrato.llamadas.getLast());
        if (!accion.equals(ANTERIOR)) {
            pulsar(ANTERIOR);
            reposo();
            assertEquals("P:4", contrato.llamadas.getLast());
        } else {
            enEdt(() -> assertFalse(boton(vista, ANTERIOR).isEnabled()));
        }
    }

    @ParameterizedTest(name = "ORD01 · entrada inválida [{0}]")
    @EmptySource
    @ValueSource(strings = {"   ", "abc", "1.5", "-1", "0", "13", "2147483648"})
    void ordinalInvalidoNoConsulta(String ordinal) throws Exception {
        abrirP();
        saltar(ordinal);
        reposo();
        enEdt(() -> assertTrue(texto(vista, "entre 1 y 12")));
        comprobarPagina(pagina(1, 3, 12));
        assertEquals(List.of("L", "P:1"), contrato.llamadas);
    }

    @ParameterizedTest(name = "ORD02 · máximo {0}, destino {1}")
    @CsvSource({"12,1", "12,6", "12,12", "2147483647,2147483647"})
    void ordinalValido(int total, int destino) throws Exception {
        prepararPlan(3, total);
        abrirP();
        pulsar(SIGUIENTE);
        reposo();
        saltar(Integer.toString(destino));
        reposo();
        assertEquals("P:" + destino, contrato.llamadas.getLast());
        comprobarPagina(pagina(destino, 3, total));
    }

    @Test
    @DisplayName("ACT01 · actualización sin selección y conservación de ordinal e historial")
    void actualizarMismoPlan() throws Exception {
        activar();
        pulsar(ACTUALIZAR);
        reposo();
        assertEquals(List.of("L", "L"), contrato.llamadas);
        seleccionar(0);
        pulsar(SIGUIENTE);
        reposo();
        contrato.listar = () -> List.of(Q, P, R);
        pulsar(ACTUALIZAR);
        reposo();
        enEdt(() -> assertEquals(1, planes(vista).getSelectedRow()));
        assertEquals("P:4", contrato.llamadas.getLast());
        pulsar(ANTERIOR);
        reposo();
        assertEquals("P:1", contrato.llamadas.getLast());
    }

    @Test
    @DisplayName("ACT02 · proyecta los cambios de solicitud, cita y realización")
    void actualizarEvolucion() throws Exception {
        abrirP();
        for (var proyeccion : List.of(
                ocurrencia(1, EstadoSolicitudSeguimientoDto.CITADA, EstadoCitaDto.PROGRAMADA, false),
                new OcurrenciaSeguimientoDto(1, FECHA,
                        Optional.of(new SolicitudSeguimientoDto("S1", EstadoSolicitudSeguimientoDto.CITADA)),
                        Optional.of(new CitaPacienteDto("C1", HORA.plusHours(1), "RX", EstadoCitaDto.CONFIRMADA)),
                        Optional.empty()),
                ocurrencia(1, EstadoSolicitudSeguimientoDto.REALIZADA, null, true))) {
            contrato.responder = (id, desde) ->
                    Optional.of(new PaginaOcurrenciasSeguimientoDto(List.of(proyeccion), OptionalInt.of(2)));
            pulsar(ACTUALIZAR);
            reposo();
            enEdt(() -> {
                var tabla = ocurrencias(vista);
                assertEquals("07/03/2026", tabla.getValueAt(0, 1));
                assertEquals(proyeccion.fechaRealizacion().isPresent() ? "Realizada" : "Citada", tabla.getValueAt(0, 2));
                assertEquals(proyeccion.fechaRealizacion().isPresent() ? "07/03/2026 09:05" : "—",
                        tabla.getValueAt(0, 4));
                String esperada = proyeccion.citaVigente().map(c -> c.estado() == EstadoCitaDto.PROGRAMADA
                        ? "07/03/2026 09:05 · Programada" : "07/03/2026 10:05 · Confirmada").orElse("—");
                assertEquals(esperada, tabla.getValueAt(0, 3));
            });
        }
    }

    @ParameterizedTest(name = "ACT03 · plan no disponible tras {0}")
    @ValueSource(strings = {"listado", "página", "refresco"})
    void planNoDisponible(String causa) throws Exception {
        abrirP();
        pulsar(SIGUIENTE);
        reposo();
        int antes = contrato.llamadas.size();
        if (causa.equals("listado")) {
            contrato.listar = () -> List.of(Q, R);
        } else {
            contrato.responder = (id, desde) -> Optional.empty();
        }
        pulsar(causa.equals("página") ? SIGUIENTE : ACTUALIZAR);
        reposo();
        comprobarPlanNoDisponible();
        if (causa.equals("listado")) {
            assertEquals(List.of("L"), contrato.llamadas.subList(antes, contrato.llamadas.size()));
        }
    }

    @Test
    @DisplayName("ERR01 · fallo inicial, página sin previo, argumento y recuperación")
    void erroresYReintentos() throws Exception {
        contrato.listar = () -> { throw new IllegalStateException("error confidencial"); };
        activar();
        enEdt(() -> {
            assertTrue(texto(vista, "No se pudieron consultar las prescripciones"));
            assertFalse(texto(vista, "confidencial"));
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertEquals(0, planes(vista).getRowCount());
        });
        contrato.listar = () -> List.of(P, Q, R);
        contrato.responder = (id, desde) -> { throw new IllegalStateException("error confidencial"); };
        pulsar(ACTUALIZAR);
        reposo();
        seleccionar(0);
        enEdt(() -> {
            assertTrue(texto(vista, "No se pudo consultar la página"));
            assertEquals(List.of(), ordinales(vista));
        });
        contrato.responder = (id, desde) -> Optional.of(pagina(desde, 3, 12));
        pulsar(ACTUALIZAR);
        reposo();
        comprobarPagina(pagina(1, 3, 12));
        contrato.responder = (id, desde) -> { throw new IllegalArgumentException("error confidencial"); };
        pulsar(SIGUIENTE);
        reposo();
        enEdt(() -> {
            assertTrue(texto(vista, "ordinal indicado"));
            assertEquals(List.of(1, 2, 3), ordinales(vista));
            assertFalse(texto(vista, "confidencial"));
        });
    }

    @ParameterizedTest(name = "ERR02 · fallo de {0}")
    @ValueSource(strings = {"listado", "página", "vacío"})
    void actualizarEsAtomico(String fallo) throws Exception {
        if (fallo.equals("vacío")) {
            contrato.listar = List::of;
            activar();
        } else {
            abrirP();
            pulsar(SIGUIENTE);
            reposo();
        }
        if (fallo.equals("página")) {
            contrato.listar = () -> List.of(Q, P, R);
            contrato.responder = (id, desde) -> { throw new IllegalStateException("confidencial"); };
        } else {
            contrato.listar = () -> { throw new IllegalStateException("confidencial"); };
        }
        pulsar(ACTUALIZAR);
        reposo();
        enEdt(() -> {
            assertTrue(texto(vista, "no se ha actualizado"));
            assertFalse(texto(vista, "confidencial"));
            assertEquals(fallo.equals("vacío") ? List.of() : List.of(4, 5, 6), ordinales(vista));
            assertEquals(fallo.equals("vacío") ? 0 : 3, planes(vista).getRowCount());
            assertEquals(fallo.equals("vacío") ? -1 : 0, planes(vista).getSelectedRow());
        });
        contrato.listar = () -> List.of(P, Q, R);
        contrato.responder = (id, desde) -> Optional.of(pagina(desde, 3, 12));
        pulsar(ACTUALIZAR);
        reposo();
        enEdt(() -> assertFalse(texto(vista, "no se ha actualizado")));
    }

    @Test
    @DisplayName("ERR03 · la validación del ordinal conserva el aviso de datos anteriores")
    void entradaInvalidaNoOcultaAvisoDeDatosAnteriores() throws Exception {
        abrirP();
        contrato.listar = () -> { throw new IllegalStateException("fallo"); };
        pulsar(ACTUALIZAR);
        reposo();
        enEdt(() -> assertTrue(texto(vista, "no se ha actualizado")));
        int antes = contrato.llamadas.size();
        saltar("0");
        enEdt(() -> {
            assertTrue(texto(vista, "entre 1 y 12"));
            assertEquals(List.of(1, 2, 3), ordinales(vista));
            assertEquals(antes, contrato.llamadas.size());
            assertTrue(texto(vista, "no se ha actualizado"), "La página conservada debe seguir marcada como anterior");
        });
    }

    @Test
    @DisplayName("ERR04 · el mensaje de reintento identifica cómo repetir el salto")
    void recuperacionDeSaltoOrientaAlOrdinalFallido() throws Exception {
        activar();
        contrato.responder = (id, desde) -> { throw new IllegalStateException("fallo"); };
        seleccionar(0);
        saltar("4");
        reposo();
        assertEquals("P:4", contrato.llamadas.getLast());
        boolean mensajeDeSalto = enEdt(() -> texto(vista, "Pulse Ir") || texto(vista, "volver a solicitar"));
        pulsar(ACTUALIZAR);
        reposo();
        assertEquals("P:1", contrato.llamadas.getLast());
        contrato.responder = (id, desde) -> Optional.of(pagina(desde, 3, 12));
        saltar("4");
        reposo();
        assertEquals("P:4", contrato.llamadas.getLast());
        comprobarPagina(pagina(4, 3, 12));
        assertTrue(mensajeDeSalto, "El aviso debe distinguir repetir Ir de Actualizar desde el primer ordinal");
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}, {5}")
    @MethodSource("matrizP2")
    void navegacionPairwise(String caso, int maximo, String posicion, String historial, String accion, String resultado)
            throws Exception {
        int total = switch (posicion) {
            case "Final parcial" -> 5 * maximo - 1;
            case "Única" -> 1;
            default -> 5 * maximo;
        };
        int actual = switch (posicion) {
            case "Intermedia" -> 2 * maximo + 1;
            case "Final completa", "Final parcial" -> 4 * maximo + 1;
            default -> 1;
        };
        prepararPlan(maximo, total);
        activar();
        // La primera consulta fallida permite preparar un salto sin historial.
        var normal = contrato.responder;
        contrato.responder = (id, numero) -> { throw new IllegalStateException("preparación"); };
        seleccionar(0);
        contrato.responder = normal;

        int cantidadHistorial = switch (historial) {
            case "Vacío" -> 0;
            case "Uno" -> 1;
            case "Varios" -> 2;
            default -> throw new AssertionError(historial);
        };
        var visitados = java.util.stream.IntStream.rangeClosed(1, total).filter(i -> i != actual)
                .limit(cantidadHistorial).boxed().toList();
        for (int visitado : visitados) {
            saltar(Integer.toString(visitado));
            reposo();
        }
        saltar(Integer.toString(actual));
        reposo();
        comprobarPagina(pagina(actual, maximo, total));

        int salto = actual == 1 ? 2 : 1;
        int destino = switch (accion) {
            case ANTERIOR -> visitados.getLast();
            case SIGUIENTE -> actual + maximo;
            case "Ir" -> salto;
            case ACTUALIZAR -> actual;
            default -> throw new AssertionError(accion);
        };
        if (!resultado.equals("Página")) {
            contrato.responder = (id, numero) -> {
                if (resultado.equals("No disponible")) {
                    return Optional.empty();
                }
                throw new IllegalStateException("confidencial");
            };
        }
        int antes = contrato.llamadas.size();
        navegar(accion, salto);
        reposo();
        assertEquals(accion.equals(ACTUALIZAR) ? List.of("L", "P:" + destino) : List.of("P:" + destino),
                contrato.llamadas.subList(antes, contrato.llamadas.size()));
        switch (resultado) {
            case "Página" -> {
                comprobarPagina(pagina(destino, maximo, total));
                int restantes = switch (accion) {
                    case ANTERIOR -> cantidadHistorial - 1;
                    case SIGUIENTE, "Ir" -> cantidadHistorial + 1;
                    default -> cantidadHistorial;
                };
                enEdt(() -> assertEquals(restantes > 0, boton(vista, ANTERIOR).isEnabled()));
                if (restantes > 0) {
                    int previo = switch (accion) {
                        case SIGUIENTE, "Ir" -> actual;
                        case ANTERIOR -> visitados.get(visitados.size() - 2);
                        default -> visitados.getLast();
                    };
                    pulsar(ANTERIOR);
                    reposo();
                    assertEquals("P:" + previo, contrato.llamadas.getLast());
                }
            }
            case "No disponible" -> comprobarPlanNoDisponible();
            case "Error técnico" -> {
                comprobarPagina(pagina(actual, maximo, total));
                enEdt(() -> {
                    assertEquals(cantidadHistorial > 0, boton(vista, ANTERIOR).isEnabled());
                    assertFalse(texto(vista, "confidencial"));
                    assertTrue(texto(vista, accion.equals(ACTUALIZAR) ? "no se ha actualizado" : "última página"));
                });
            }
            default -> throw new AssertionError(resultado);
        }
    }

    static Stream<Arguments> matrizP2() throws IOException {
        return matriz("P2", 20, 119, List.of(List.of("1", "3", "100"),
                List.of("Primera", "Intermedia", "Final completa", "Final parcial", "Única"),
                List.of("Vacío", "Uno", "Varios"), List.of(ANTERIOR, SIGUIENTE, "Ir", ACTUALIZAR),
                List.of("Página", "No disponible", "Error técnico")), fila -> {
                    String posicion = fila.get(1);
                    String accion = fila.get(3);
                    boolean historial = !fila.get(2).equals("Vacío");
                    if (posicion.equals("Única")) {
                        return !historial && accion.equals(ACTUALIZAR);
                    }
                    if (fila.getFirst().equals("1") && posicion.equals("Final parcial")) {
                        return false;
                    }
                    return switch (accion) {
                        case ANTERIOR -> historial;
                        case SIGUIENTE -> List.of("Primera", "Intermedia").contains(posicion);
                        default -> true;
                    };
                });
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}, {5}")
    @MethodSource("matrizP3")
    void estadosPairwise(String caso, String operacion, String previo, String seleccion, String resultado, String datos)
            throws Exception {
        prepararEstado(previo);
        int antes = contrato.llamadas.size();
        boolean conPlan = seleccion.equals("Con plan");
        int destino = datos.equals("Página") ? 4 : 1;
        int destinoPagina = datos.equals("Página") ? 7 : 1;
        contrato.listar = () -> {
            if (resultado.equals("Lista vacía")) {
                return List.of();
            }
            if (resultado.equals("Plan desaparecido")) {
                return List.of(Q, R);
            }
            if (resultado.equals("Error técnico") && (!conPlan || operacion.equals("Listado"))) {
                throw new IllegalStateException("confidencial");
            }
            if (resultado.equals("Denegación") && !conPlan) {
                throw new SecurityException("confidencial");
            }
            return List.of(P, Q, R);
        };
        contrato.responder = (id, numero) -> resultadoPagina(resultado, numero);
        switch (operacion) {
            case "Listado" -> {
                if (previo.equals("Apertura")) {
                    activar();
                } else {
                    pulsar(ACTUALIZAR);
                }
            }
            case "Página" -> saltar(Integer.toString(destinoPagina));
            case "Actualizar" -> pulsar(ACTUALIZAR);
            default -> throw new AssertionError(operacion);
        }
        reposo();
        List<String> esperadas = switch (operacion) {
            case "Listado" -> List.of("L");
            case "Página" -> List.of("P:" + destinoPagina);
            case "Actualizar" -> conPlan && !resultado.equals("Plan desaparecido")
                    ? List.of("L", "P:" + destino) : List.of("L");
            default -> throw new AssertionError(operacion);
        };
        assertEquals(esperadas, contrato.llamadas.subList(antes, contrato.llamadas.size()));
        switch (resultado) {
            case "Datos" -> {
                if (conPlan) {
                    comprobarPagina(pagina(operacion.equals("Página") ? destinoPagina : destino, 3, 12));
                } else {
                    enEdt(() -> {
                        assertEquals(3, planes(vista).getRowCount());
                        assertEquals(-1, planes(vista).getSelectedRow());
                        assertEquals(List.of(), ordinales(vista));
                    });
                }
            }
            case "Lista vacía" -> enEdt(() -> {
                assertTrue(texto(vista, "No tiene seguimientos"));
                assertEquals(0, planes(vista).getRowCount());
                assertEquals(List.of(), ordinales(vista));
                assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            });
            case "Plan desaparecido", "No disponible" -> comprobarPlanNoDisponible();
            case "Error técnico", "Argumento" -> enEdt(() -> {
                assertEquals(datos.equals("Página") ? List.of(4, 5, 6) : List.of(), ordinales(vista));
                assertEquals(datos.equals("Página") || datos.equals("Resúmenes") ? 3 : 0, planes(vista).getRowCount());
                assertEquals(datos.equals("Página"), boton(vista, ANTERIOR).isEnabled());
                assertFalse(texto(vista, "confidencial"));
                assertTrue(texto(vista, operacion.equals("Actualizar") ? "no se ha actualizado"
                        : operacion.equals("Listado") ? "No se pudieron consultar"
                        : resultado.equals("Argumento") ? "ordinal indicado" : "No se pudo consultar la página"));
            });
            case "Denegación" -> comprobarDenegacion();
            default -> throw new AssertionError(resultado);
        }
    }

    private void prepararEstado(String previo) throws Exception {
        switch (previo) {
            case "Apertura" -> { }
            case "Error de listado" -> {
                contrato.listar = () -> { throw new IllegalStateException("preparación"); };
                activar();
            }
            case "Listado vacío" -> {
                contrato.listar = List::of;
                activar();
            }
            case "Listado disponible" -> activar();
            case "Selección sin página" -> {
                activar();
                contrato.responder = (id, numero) -> { throw new IllegalStateException("preparación"); };
                seleccionar(0);
            }
            case "Página confirmada", "Página anterior" -> {
                abrirP();
                pulsar(SIGUIENTE);
                reposo();
                if (previo.equals("Página anterior")) {
                    contrato.responder = (id, numero) -> { throw new IllegalStateException("preparación"); };
                    pulsar(ACTUALIZAR);
                    reposo();
                }
            }
            default -> throw new AssertionError(previo);
        }
    }

    static Stream<Arguments> matrizP3() throws IOException {
        return matriz("P3", 34, 115, List.of(List.of("Listado", "Página", "Actualizar"),
                List.of("Apertura", "Error de listado", "Listado vacío", "Listado disponible",
                        "Selección sin página", "Página confirmada", "Página anterior"), List.of("Sin plan", "Con plan"),
                List.of("Datos", "Lista vacía", "Plan desaparecido", "No disponible", "Argumento", "Error técnico",
                        "Denegación"), List.of("Ninguno", "Resúmenes", "Página")), fila -> {
                    String operacion = fila.getFirst();
                    String previo = fila.get(1);
                    boolean seleccionado = fila.get(2).equals("Con plan");
                    String datos = fila.get(4);
                    boolean estadoValido = switch (previo) {
                        case "Apertura", "Error de listado" -> operacion.equals("Listado") && !seleccionado && datos.equals("Ninguno");
                        case "Listado vacío" -> operacion.equals(ACTUALIZAR) && !seleccionado && datos.equals("Ninguno");
                        case "Listado disponible" -> operacion.equals(ACTUALIZAR) && !seleccionado && datos.equals("Resúmenes");
                        case "Selección sin página" -> !operacion.equals("Listado") && seleccionado && datos.equals("Resúmenes");
                        case "Página anterior", "Página confirmada" -> !operacion.equals("Listado") && seleccionado && datos.equals("Página");
                        default -> false;
                    };
                    return estadoValido && switch (fila.get(3)) {
                        case "Lista vacía" -> !seleccionado && !operacion.equals("Página");
                        case "Plan desaparecido" -> seleccionado && operacion.equals(ACTUALIZAR);
                        case "No disponible", "Argumento" -> seleccionado;
                        default -> true;
                    };
                });
    }

    @ParameterizedTest(name = "{0} · {1}, {2}, {3}, {4}, pendiente {5}")
    @MethodSource("matrizP4")
    void peticionesPairwise(String caso, String estadoSesion, String activacion, String peticion, String resultado,
            String pendiente) throws Exception {
        comprobarCarrera(estadoSesion, activacion, peticion, resultado, pendiente.equals("Sí"));
    }

    static Stream<Arguments> matrizP4() throws IOException {
        return matriz("P4", 17, 57, List.of(List.of("Vigente", "Anterior", "Cerrada"),
                List.of("Actual", "Anterior"), List.of("Vigente", "Obsoleta"),
                List.of("Datos", "Vacío", "Error técnico", "Denegación"), List.of("No", "Sí")), fila -> {
                    boolean obsoleta = fila.get(2).equals("Obsoleta");
                    boolean pendiente = fila.get(4).equals("Sí");
                    return fila.get(1).equals("Anterior") ? obsoleta && !pendiente
                            : fila.getFirst().equals("Vigente") && (obsoleta || !pendiente);
                });
    }

    private void comprobarCarrera(String estadoSesion, String estadoActivacion, String peticion, String resultado,
            boolean pendiente) throws Exception {
        activar();
        var retenida = retener(() -> resultadoPagina(resultado, 1));
        contrato.responder = (id, numero) -> id.equals("P") ? retenida.get() : Optional.of(pagina(numero, 3, 12));
        enEdt(() -> planes(vista).setRowSelectionInterval(0, 0));
        retenida.esperarEntrada();
        Object contextoAnterior = enEdt(() -> contexto());
        if (estadoActivacion.equals("Anterior")) {
            pulsar(VOLVER);
            if (estadoSesion.equals("Anterior")) {
                sesion.set(new SesionUsuario(Rol.PACIENTE));
                otroContrato.listar = () -> List.of(R);
                activar();
            } else if (estadoSesion.equals("Cerrada")) {
                sesion.set(null);
            } else {
                activar();
            }
        } else if (peticion.equals("Obsoleta")) {
            enEdt(() -> {
                if (pendiente) {
                    planes(vista).setRowSelectionInterval(1, 1);
                } else {
                    planes(vista).clearSelection();
                }
            });
            assertEquals(List.of("L", "P:1"), contrato.llamadas);
        }

        retenida.liberar();
        esperarContexto(contextoAnterior);
        reposo();
        if (estadoSesion.equals("Vigente") && resultado.equals("Denegación")) {
            comprobarDenegacion();
            assertFalse(contrato.llamadas.contains("Q:1"));
        } else if (estadoActivacion.equals("Anterior")) {
            enEdt(() -> {
                assertTrue(denegaciones.isEmpty());
                assertEquals(List.of(), ordinales(vista));
                assertEquals(-1, planes(vista).getSelectedRow());
                assertEquals(switch (estadoSesion) {
                    case "Anterior" -> 1;
                    case "Cerrada" -> 0;
                    default -> 3;
                }, planes(vista).getRowCount());
                assertFalse(texto(vista, NO_DISPONIBLE));
                assertFalse(texto(vista, "No se pudo consultar la página"));
            });
        } else if (peticion.equals("Obsoleta")) {
            enEdt(() -> {
                assertEquals(pendiente ? List.of(1, 2, 3) : List.of(), ordinales(vista));
                assertEquals(pendiente ? 1 : -1, planes(vista).getSelectedRow());
                assertTrue(denegaciones.isEmpty());
                assertFalse(texto(vista, NO_DISPONIBLE));
                assertFalse(texto(vista, "No se pudo consultar la página"));
            });
            assertEquals(pendiente ? List.of("L", "P:1", "Q:1") : List.of("L", "P:1"), contrato.llamadas);
        } else {
            switch (resultado) {
                case "Datos" -> comprobarPagina(pagina(1, 3, 12));
                case "Vacío" -> comprobarPlanNoDisponible();
                case "Error técnico" -> enEdt(() -> {
                    assertTrue(texto(vista, "No se pudo consultar la página"));
                    assertEquals(List.of(), ordinales(vista));
                });
                default -> throw new AssertionError(resultado);
            }
        }
    }

    @Test
    @DisplayName("V06 / CON01 / CON02 · EDT y solo la última selección se ejecuta en la activación")
    void seleccionPendienteReemplazable() throws Exception {
        var inicio = retener(() -> List.of(P, Q, R));
        contrato.listar = inicio;
        enEdt(controlador::activar);
        inicio.esperarEntrada();
        enEdt(() -> {
            assertTrue(texto(vista, "Cargando prescripciones"));
            assertFalse(planes(vista).isEnabled());
            assertFalse(boton(vista, SIGUIENTE).isEnabled());
            assertFalse(boton(vista, "Ir").isEnabled());
            assertFalse(boton(vista, ACTUALIZAR).isEnabled());
            assertTrue(boton(vista, VOLVER).isEnabled());
        });
        inicio.liberar();
        reposo();

        var primera = retener(() -> Optional.of(pagina(1, 3, 12)));
        contrato.responder = (id, numero) -> id.equals("P") ? primera.get() : Optional.of(pagina(numero, 3, 9));
        var modelosFueraEdt = new AtomicInteger();
        var tablasConDatos = new ArrayList<Integer>();
        enEdt(() -> {
            ocurrencias(vista).getModel().addTableModelListener(evento -> {
                if (!SwingUtilities.isEventDispatchThread()) {
                    modelosFueraEdt.incrementAndGet();
                }
                if (!ordinales(vista).isEmpty()) {
                    tablasConDatos.add(planes(vista).getSelectedRow());
                }
            });
            planes(vista).setRowSelectionInterval(0, 0);
        });
        primera.esperarEntrada();
        enEdt(() -> {
            assertTrue(planes(vista).isEnabled());
            assertTrue(boton(vista, ACTUALIZAR).isEnabled());
            assertFalse(boton(vista, "Ir").isEnabled());
            assertTrue(boton(vista, VOLVER).isEnabled());
            planes(vista).setRowSelectionInterval(1, 1);
            planes(vista).setRowSelectionInterval(2, 2);
            assertEquals(List.of(), ordinales(vista));
        });
        assertEquals(List.of("L", "P:1"), contrato.llamadas);
        primera.liberar();
        reposo();
        assertEquals(List.of("L", "P:1", "R:1"), contrato.llamadas);
        assertEquals(1, contrato.maxConcurrentes.get());
        assertEquals(0, modelosFueraEdt.get());
        enEdt(() -> {
            assertFalse(tablasConDatos.isEmpty());
            assertTrue(tablasConDatos.stream().allMatch(fila -> fila == 2));
            assertEquals(List.of(1, 2, 3), ordinales(vista));
        });
    }

    @Test
    @DisplayName("CON03 · quitar selección descarta la página y libera el trabajador")
    void quitarSeleccionDuranteConsulta() throws Exception {
        comprobarCarrera("Vigente", "Actual", "Obsoleta", "Datos", false);
        seleccionar(1);
        assertEquals("Q:1", contrato.llamadas.getLast());
    }

    @Test
    @DisplayName("CON04 · refrescos consecutivos se reducen a la última intención")
    void actualizacionesConsecutivas() throws Exception {
        abrirP();
        pulsar(SIGUIENTE);
        reposo();
        var primera = retener(() -> List.of(P, Q, R));
        var veces = new AtomicInteger();
        contrato.listar = () -> veces.getAndIncrement() == 0 ? primera.get() : List.of(P, Q, R);
        pulsar(ACTUALIZAR);
        primera.esperarEntrada();
        pulsar(ACTUALIZAR);
        pulsar(ACTUALIZAR);
        assertEquals(List.of("L", "P:1", "P:4", "L"), contrato.llamadas);
        primera.liberar();
        reposo();
        assertEquals(List.of("L", "P:1", "P:4", "L", "P:4", "L", "P:4"), contrato.llamadas);
        assertEquals(1, contrato.maxConcurrentes.get());
        comprobarPagina(pagina(4, 3, 12));
    }

    @Test
    @DisplayName("CON05 · salir durante una consulta elimina la intención pendiente")
    void salirDuranteConsulta() throws Exception {
        activar();
        var primera = retener(() -> Optional.of(pagina(1, 3, 12)));
        contrato.responder = (id, numero) -> primera.get();
        enEdt(() -> planes(vista).setRowSelectionInterval(0, 0));
        primera.esperarEntrada();
        Object contexto = enEdt(() -> contexto());
        enEdt(() -> planes(vista).setRowSelectionInterval(1, 1));
        pulsar(VOLVER);
        primera.liberar();
        esperarContexto(contexto);
        enEdt(() -> {
            assertEquals(0, planes(vista).getRowCount());
            assertEquals(List.of(), ordinales(vista));
            assertEquals(1, vueltas.get());
        });
        assertEquals(List.of("L", "P:1"), contrato.llamadas);
    }

    @Test
    @DisplayName("CON06 · terminar una activación anterior no libera la consulta nueva")
    void reaperturaAntesDeTerminarLaConsulta() throws Exception {
        activar();
        var antigua = retener(() -> Optional.of(pagina(1, 3, 12)));
        contrato.responder = (id, numero) -> antigua.get();
        enEdt(() -> planes(vista).setRowSelectionInterval(0, 0));
        antigua.esperarEntrada();
        Object anterior = enEdt(() -> contexto());
        pulsar(VOLVER);
        activar();
        var nueva = retener(() -> Optional.of(pagina(1, 3, 8)));
        contrato.responder = (id, numero) -> id.equals("Q") ? nueva.get() : Optional.of(pagina(numero, 3, 9));
        enEdt(() -> planes(vista).setRowSelectionInterval(1, 1));
        nueva.esperarEntrada();
        enEdt(() -> planes(vista).setRowSelectionInterval(2, 2));
        antigua.liberar();
        esperarContexto(anterior);
        assertEquals(List.of("L", "P:1", "L", "Q:1"), contrato.llamadas);
        enEdt(() -> assertEquals(List.of(), ordinales(vista)));
        nueva.liberar();
        reposo();
        assertEquals(List.of("L", "P:1", "L", "Q:1", "R:1"), contrato.llamadas);
        enEdt(() -> assertEquals(2, planes(vista).getSelectedRow()));
    }

    @Test
    @DisplayName("CON07 · una respuesta retenida del paciente anterior no aparece en la nueva sesión")
    void datosTardiosDeOtroPaciente() throws Exception {
        comprobarCarrera("Anterior", "Anterior", "Obsoleta", "Datos", false);
        enEdt(() -> assertEquals("ECO", planes(vista).getValueAt(0, 0)));
    }

    @ParameterizedTest(name = "CON08 · denegación {0}")
    @ValueSource(strings = {"vigente", "otra selección", "otra activación"})
    void denegacionDeSesionVigente(String variante) throws Exception {
        comprobarCarrera("Vigente", variante.equals("otra activación") ? "Anterior" : "Actual",
                variante.equals("vigente") ? "Vigente" : "Obsoleta", "Denegación", variante.equals("otra selección"));
    }

    @ParameterizedTest(name = "CON09 · denegación de sesión {0}")
    @ValueSource(strings = {"Anterior", "Cerrada"})
    void denegacionTardia(String estado) throws Exception {
        comprobarCarrera(estado, "Anterior", "Obsoleta", "Denegación", false);
    }

    @ParameterizedTest(name = "CON10 · se ignora resultado ordinario tardío {0}")
    @ValueSource(strings = {"Datos", "Vacío", "Error técnico"})
    void resultadoTardioOrdinario(String resultado) throws Exception {
        comprobarCarrera("Vigente", "Anterior", "Obsoleta", resultado, false);
    }

    private static Optional<PaginaOcurrenciasSeguimientoDto> resultadoPagina(String resultado, int numero) {
        return switch (resultado) {
            case "Datos" -> Optional.of(pagina(numero, 3, 12));
            case "Vacío", "No disponible" -> Optional.empty();
            case "Error técnico" -> throw new IllegalStateException("confidencial");
            case "Argumento" -> throw new IllegalArgumentException("confidencial");
            case "Denegación" -> throw new SecurityException("confidencial");
            default -> throw new AssertionError(resultado);
        };
    }

    private void prepararPlan(int maximo, int total) {
        contrato.listar = () -> List.of(plan("P", "RX", total));
        contrato.responder = (id, numero) -> Optional.of(pagina(numero, maximo, total));
    }

    private void abrirP() throws Exception {
        activar();
        seleccionar(0);
    }

    private void activar() throws Exception {
        enEdt(controlador::activar);
        reposo();
    }

    private void seleccionar(int fila) throws Exception {
        enEdt(() -> planes(vista).setRowSelectionInterval(fila, fila));
        reposo();
    }

    private void navegar(String accion, int destino) throws Exception {
        if (accion.equals("Ir")) {
            saltar(Integer.toString(destino));
        } else {
            pulsar(accion);
        }
    }

    private void pulsar(String texto) throws Exception {
        enEdt(() -> {
            var control = boton(vista, texto);
            assertTrue(control.isEnabled(), "Control deshabilitado: " + texto);
            control.doClick(0);
        });
    }

    private void saltar(String texto) throws Exception {
        enEdt(() -> campo(vista, "Ir a ocurrencia").setText(texto));
        pulsar("Ir");
    }

    private void comprobarPagina(PaginaOcurrenciasSeguimientoDto esperada) throws Exception {
        comprobarPaginaSinControles(esperada);
        enEdt(() -> assertEquals(esperada.siguienteOcurrencia().isPresent(), boton(vista, SIGUIENTE).isEnabled()));
    }

    private void comprobarPaginaSinControles(PaginaOcurrenciasSeguimientoDto esperada) throws Exception {
        enEdt(() -> assertEquals(esperada.ocurrencias().stream().map(OcurrenciaSeguimientoDto::numeroOcurrencia).toList(),
                ordinales(vista)));
    }

    private void comprobarPlanNoDisponible() throws Exception {
        enEdt(() -> {
            assertTrue(texto(vista, NO_DISPONIBLE));
            assertEquals(-1, planes(vista).getSelectedRow());
            assertEquals(List.of(), ordinales(vista));
            assertFalse(boton(vista, ANTERIOR).isEnabled());
            assertFalse(boton(vista, SIGUIENTE).isEnabled());
        });
    }

    private void comprobarDenegacion() throws Exception {
        enEdt(() -> {
            assertEquals(1, denegaciones.size());
            assertSame(primero, denegaciones.getFirst());
            assertEquals(List.of(), ordinales(vista));
            assertEquals(0, planes(vista).getRowCount());
        });
    }

    private void reposo() throws Exception {
        esperarEnEdt(() -> sinTrabajo(contexto()));
    }

    private static void esperarContexto(Object contexto) throws Exception {
        esperarEnEdt(() -> sinTrabajo(contexto));
    }

    // Testigo de fin de done(), también cuando descarte un resultado sin eventos visibles.
    private Object contexto() {
        return valor(controlador, "activacion");
    }

    private static boolean sinTrabajo(Object contexto) {
        return contexto == null || valor(contexto, "trabajo") == null;
    }

    private static Object valor(Object objeto, String nombre) {
        try {
            Field campo = objeto.getClass().getDeclaredField(nombre);
            campo.setAccessible(true);
            return campo.get(objeto);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private <T> Retenida<T> retener(Supplier<T> respuesta) {
        var retenida = new Retenida<>(respuesta);
        retenidas.add(retenida);
        return retenida;
    }

    private static final class Contrato implements ConsultaSeguimientoPaciente {
        private final List<String> llamadas = new CopyOnWriteArrayList<>();
        private final AtomicInteger activas = new AtomicInteger();
        private final AtomicInteger maxConcurrentes = new AtomicInteger();
        private volatile Supplier<List<SeguimientoPacienteDto>> listar = () -> List.of(P, Q, R);
        private volatile BiFunction<String, Integer, Optional<PaginaOcurrenciasSeguimientoDto>> responder =
                (id, ordinal) -> Optional.of(pagina(ordinal, 3, 12));

        @Override public List<SeguimientoPacienteDto> consultarSeguimientos() {
            return llamada("L", listar);
        }

        @Override public Optional<PaginaOcurrenciasSeguimientoDto> consultarOcurrencias(String id, int desde) {
            return llamada(id + ":" + desde, () -> responder.apply(id, desde));
        }

        private <T> T llamada(String llamada, Supplier<T> accion) {
            assertFalse(SwingUtilities.isEventDispatchThread(), "Se llamó al contrato en el EDT");
            maxConcurrentes.accumulateAndGet(activas.incrementAndGet(), Math::max);
            llamadas.add(llamada);
            try {
                return accion.get();
            } finally {
                activas.decrementAndGet();
            }
        }
    }

    private static final class Retenida<T> implements Supplier<T> {
        private final CountDownLatch entrada = new CountDownLatch(1);
        private final CountDownLatch permiso = new CountDownLatch(1);
        private final CountDownLatch salida = new CountDownLatch(1);
        private final Supplier<T> respuesta;

        private Retenida(Supplier<T> respuesta) {
            this.respuesta = respuesta;
        }

        @Override public T get() {
            entrada.countDown();
            try {
                esperar(permiso);
                return respuesta.get();
            } finally {
                salida.countDown();
            }
        }

        private void esperarEntrada() {
            esperar(entrada);
        }

        private void esperarSalida() {
            if (entrada.getCount() == 0) {
                esperar(salida);
            }
        }

        private void liberar() {
            permiso.countDown();
        }

        private static void esperar(CountDownLatch barrera) {
            try {
                assertTrue(barrera.await(5, TimeUnit.SECONDS), "No se alcanzó la fase esperada");
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new AssertionError(error);
            }
        }
    }
}
