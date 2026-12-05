package es.uclm.esi.iso2.cliente.controlador;

import static es.uclm.esi.iso2.cliente.controlador.SwingCu01Test.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.EstadoCitasPaciente;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaCitasPaciente;
import es.uclm.esi.iso2.contratos.CitaPacienteDto;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.EstadoCitaDto;
import es.uclm.esi.iso2.contratos.Rol;

class ControladorCitasPacienteTest {

    private static final String ACTUALIZAR = "Actualizar";
    private static final String CONFIRMAR = "Confirmar cita";
    private static final String CAMBIO = "Solicitar cambio";
    private static final String CANCELAR = "Cancelar cita";
    private static final String[] ACCIONES = {CONFIRMAR, CAMBIO, CANCELAR};
    private static final String[] OPERACIONES = {ACTUALIZAR, CONFIRMAR, CAMBIO, CANCELAR};
    private static final EstadoCitaDto[] SELECCIONES = {
        null, EstadoCitaDto.PROGRAMADA, EstadoCitaDto.CONFIRMADA, EstadoCitaDto.CAMBIO_SOLICITADO,
        EstadoCitaDto.CANCELADA, EstadoCitaDto.REALIZADA
    };
    private static final String[] RESULTADOS = {"Éxito", "Fallo técnico", "Acceso denegado"};
    private static final String[] CONTEXTOS = {"Vigente", "Panel cambiado", "Sesión cambiada"};
    private static final List<FilaAccion> PW_A = crearFilasAccion();
    private static final List<FilaResultado> PW_R = crearFilasResultado();

    private final Servicio servicio = new Servicio();
    private final AtomicReference<SesionUsuario> sesion = new AtomicReference<>(new SesionUsuario(Rol.PACIENTE));
    private final AtomicReference<Boolean> accesoTerminado = new AtomicReference<>();
    private Supplier<String> motivo = () -> "Preferencia";
    private boolean confirmarCancelacion = true;
    private ControladorCitasPaciente controlador;
    private VistaCitasPaciente vista;
    private JTable tabla;

    @BeforeEach
    void montar() throws Exception {
        edt(() -> {
            vista = new VistaCitasPaciente(() -> motivo.get(), cita -> confirmarCancelacion);
            tabla = elementos(vista, JTable.class).getFirst();
            controlador = new ControladorCitasPaciente(vista, () -> Optional.ofNullable(sesion.get()),
                    usuario -> Optional.of(servicio), (usuario, resultado) -> {
                        assertSame(sesion.get(), usuario);
                        accesoTerminado.set(resultado);
                        sesion.set(null);
                        controlador.desactivar();
                    });
            controlador.iniciar();
        });
    }

    private static List<FilaAccion> crearFilasAccion() {
        var filas = new ArrayList<FilaAccion>();
        for (int estado = 0; estado < SELECCIONES.length; estado++) {
            for (String accion : ACCIONES) {
                filas.add(new FilaAccion(estado, accion, false));
            }
            filas.add(new FilaAccion(estado, ACCIONES[estado % ACCIONES.length], true));
        }
        return List.copyOf(filas);
    }

    private static List<FilaResultado> crearFilasResultado() {
        var filas = new ArrayList<FilaResultado>();
        for (int operacion = 0; operacion < OPERACIONES.length; operacion++) {
            for (int resultado = 0; resultado < RESULTADOS.length; resultado++) {
                filas.add(new FilaResultado(OPERACIONES[operacion], RESULTADOS[resultado],
                        CONTEXTOS[(operacion + resultado) % CONTEXTOS.length]));
            }
        }
        return List.copyOf(filas);
    }

    static List<FilaAccion> filasAccion() { return PW_A; }
    static List<FilaResultado> filasResultado() { return PW_R; }

    @Test
    void verificaCadaParDeLasDosMatricesEjecutadas() {
        assertEquals(24, PW_A.size());
        assertEquals(12, PW_R.size());
        comprobarPares(PW_A.stream().map(FilaAccion::niveles).toList(),
                List.of(List.of(0, 1, 2, 3, 4, 5), List.of(ACCIONES), List.of(false, true)));
        comprobarPares(PW_R.stream().map(FilaResultado::niveles).toList(),
                List.of(List.of(OPERACIONES), List.of(RESULTADOS), List.of(CONTEXTOS)));
    }

    private static void comprobarPares(List<List<?>> filas, List<List<?>> factores) {
        for (int a = 0; a < factores.size(); a++) {
            for (int b = a + 1; b < factores.size(); b++) {
                var observados = new HashSet<List<?>>();
                for (var fila : filas) {
                    observados.add(List.of(fila.get(a), fila.get(b)));
                }
                var esperados = new HashSet<List<?>>();
                for (Object primero : factores.get(a)) {
                    for (Object segundo : factores.get(b)) {
                        esperados.add(List.of(primero, segundo));
                    }
                }
                assertEquals(esperados, observados);
            }
        }
    }

    @ParameterizedTest(name = "PW-A {0}")
    @MethodSource("filasAccion")
    void habilitaYEnvíaSoloAccionesPermitidas(FilaAccion fila) throws Exception {
        var cita = cita(SELECCIONES[fila.seleccion()] == null ? EstadoCitaDto.PROGRAMADA : SELECCIONES[fila.seleccion()]);
        cargar(List.of(cita));
        if (fila.seleccion() != 0) {
            seleccionar();
        }
        boolean permitido = !fila.ocupada() && switch (fila.seleccion()) {
            case 1 -> true;
            case 2 -> !CONFIRMAR.equals(fila.accion());
            case 3 -> CANCELAR.equals(fila.accion());
            default -> false;
        };

        Llamada carga = null;
        if (fila.ocupada()) {
            clic(ACTUALIZAR);
            carga = servicio.tomar(ACTUALIZAR);
        }
        edt(() -> {
            assertEquals(permitido, boton(vista, fila.accion()).isEnabled());
            boton(vista, fila.accion()).doClick(0);
        });
        if (permitido) {
            Llamada escritura = servicio.tomar(fila.accion());
            assertEquals("C1", escritura.id());
            escritura.resultado().complete(true);
            servicio.tomar(ACTUALIZAR).resultado().complete(List.of(cita));
            esperar(this::disponible);
        }
        if (carga != null) {
            carga.resultado().complete(List.of(cita));
            esperar(this::disponible);
        }
        assertTrue(servicio.llamadas.isEmpty());
    }

    @ParameterizedTest(name = "PW-R {0}")
    @MethodSource("filasResultado")
    void resuelveResultadosSegunElContextoVigente(FilaResultado fila) throws Exception {
        var inicial = cita(EstadoCitaDto.PROGRAMADA);
        cargar(List.of(inicial));
        seleccionar();
        clic(fila.operacion());
        Llamada anterior = servicio.tomar(fila.operacion());
        boolean cambiaSesion = CONTEXTOS[2].equals(fila.contexto());
        boolean cambiaPanel = CONTEXTOS[1].equals(fila.contexto());
        if (cambiaPanel || cambiaSesion) {
            edt(() -> {
                controlador.desactivar();
                if (cambiaSesion) {
                    sesion.set(new SesionUsuario(Rol.PACIENTE));
                }
                controlador.activar();
                assertEquals(0, tabla.getRowCount());
            });
        }
        Llamada nueva = cambiaSesion ? servicio.tomar(ACTUALIZAR) : null;

        switch (fila.resultado()) {
            case "Éxito" -> {
                boolean consulta = ACTUALIZAR.equals(fila.operacion());
                anterior.resultado().complete(consulta ? List.of(citaConId("Vieja")) : true);
                if (!consulta) {
                    servicio.tomar(ACTUALIZAR).resultado().complete(List.of(citaConId("Vieja")));
                }
            }
            case "Fallo técnico" -> anterior.resultado().completeExceptionally(new IllegalStateException());
            case "Acceso denegado" -> anterior.resultado().completeExceptionally(new SecurityException());
            default -> fail(fila.resultado());
        }

        if (cambiaPanel || cambiaSesion) {
            if (nueva == null) {
                nueva = servicio.tomar(ACTUALIZAR);
            }
            nueva.resultado().complete(List.of(citaConId("Nueva")));
            esperar(this::disponible);
            edt(() -> {
                assertEquals("Nueva", tabla.getValueAt(0, 0));
                assertNull(accesoTerminado.get());
                assertTrue(mensaje("Listado actualizado."));
            });
        } else if (RESULTADOS[2].equals(fila.resultado())) {
            esperar(() -> accesoTerminado.get() != null);
            edt(() -> assertEquals(0, tabla.getRowCount()));
        } else {
            esperar(this::disponible);
            edt(() -> {
                if (RESULTADOS[0].equals(fila.resultado())) {
                    assertEquals("Vieja", tabla.getValueAt(0, 0));
                } else {
                    assertTrue(mensaje("No se pudo"));
                    assertFalse(boton(vista, CONFIRMAR).isEnabled());
                }
            });
        }
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void motivoDescartadoOVacioNoEscribe(String valor) throws Exception {
        motivo = () -> valor;
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        clic(CAMBIO);
        assertTrue(servicio.llamadas.isEmpty());
        edt(() -> assertEquals(valor != null, mensaje("Introduzca el motivo")));
    }

    @Test
    void pideMotivoSinAlterarloYAceptaDesdeConfirmada() throws Exception {
        motivo = () -> "  A ";
        cargar(List.of(cita(EstadoCitaDto.CONFIRMADA)));
        seleccionar();
        clic(CAMBIO);
        var escritura = servicio.tomar(CAMBIO);
        assertEquals("  A ", escritura.motivo());
        escritura.resultado().complete(true);
        servicio.tomar(ACTUALIZAR).resultado().complete(List.of(cita(EstadoCitaDto.CAMBIO_SOLICITADO)));
        esperar(this::disponible);
        edt(() -> assertTrue(boton(vista, CANCELAR).isEnabled() && !boton(vista, CAMBIO).isEnabled()));
    }

    @Test
    void rechazaCancelacionYNoAdmiteRespuestaDeDialogoDeOtraSesion() throws Exception {
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        confirmarCancelacion = false;
        clic(CANCELAR);
        motivo = () -> {
            sesion.set(new SesionUsuario(Rol.PACIENTE));
            controlador.desactivar();
            return "Motivo obsoleto";
        };
        clic(CAMBIO);
        assertTrue(servicio.llamadas.isEmpty());
        edt(() -> assertEquals(0, tabla.getRowCount()));
    }

    @Test
    void rechazaEscrituraConFalseYActualizaSeleccionPorId() throws Exception {
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        clic(CONFIRMAR);
        servicio.tomar(CONFIRMAR).resultado().complete(false);
        servicio.tomar(ACTUALIZAR).resultado().complete(List.of(citaConId("Otra")));
        esperar(this::disponible);
        edt(() -> {
            assertTrue(mensaje("operación ya no está disponible"));
            assertEquals(-1, tabla.getSelectedRow());
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void distingueResultadoDeEscrituraYFalloAlRefrescar(boolean aplicada) throws Exception {
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        clic(CONFIRMAR);
        servicio.tomar(CONFIRMAR).resultado().complete(aplicada);
        servicio.tomar(ACTUALIZAR).resultado().completeExceptionally(new IllegalStateException());
        esperar(this::disponible);
        edt(() -> {
            assertTrue(mensaje(aplicada ? "Cita confirmada" : "operación ya no está disponible"));
            assertTrue(mensaje("No se pudo actualizar"));
            assertFalse(boton(vista, CONFIRMAR).isEnabled());
        });
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    void conservaExitoDeEscrituraAlDenegarElRefresco() throws Exception {
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        clic(CONFIRMAR);
        servicio.tomar(CONFIRMAR).resultado().complete(true);
        servicio.tomar(ACTUALIZAR).resultado().completeExceptionally(new SecurityException());
        esperar(() -> Boolean.TRUE.equals(accesoTerminado.get()));
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    void bloqueaElReenvioYLaConsultaMientrasUnaEscrituraSigueEnCurso() throws Exception {
        cargar(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        seleccionar();
        clic(CONFIRMAR);
        var escritura = servicio.tomar(CONFIRMAR);
        edt(() -> {
            for (String accion : OPERACIONES) {
                var boton = boton(vista, accion);
                assertFalse(boton.isEnabled());
                boton.doClick(0);
            }
        });
        assertTrue(servicio.llamadas.isEmpty());
        escritura.resultado().complete(true);
        servicio.tomar(ACTUALIZAR).resultado().complete(List.of(cita(EstadoCitaDto.CONFIRMADA)));
        esperar(this::disponible);
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    void controlaValidacionFalloInicialYListaVacia() throws Exception {
        edt(controlador::activar);
        servicio.tomar(ACTUALIZAR).resultado().completeExceptionally(new IllegalStateException());
        esperar(() -> disponible() && mensaje("No se pudo consultar"));
        clic(ACTUALIZAR);
        servicio.tomar(ACTUALIZAR).resultado().complete(List.of());
        esperar(() -> disponible() && mensaje("No hay citas"));
        clic(ACTUALIZAR);
        servicio.tomar(ACTUALIZAR).resultado().complete(List.of(cita(EstadoCitaDto.PROGRAMADA)));
        esperar(this::disponible);
        seleccionar();
        clic(CONFIRMAR);
        servicio.tomar(CONFIRMAR).resultado().completeExceptionally(new IllegalArgumentException());
        esperar(() -> disponible() && mensaje("no es válida"));
        edt(() -> assertFalse(boton(vista, CONFIRMAR).isEnabled()));
    }

    @Test
    void vistaNoPermiteEditarNiSolicitaDniYModeloConservaSeleccionPorIdentificador() throws Exception {
        var original = cita(EstadoCitaDto.PROGRAMADA);
        var modelo = new EstadoCitasPaciente();
        assertEquals(0, modelo.actualizar(List.of(original), original.idCita()));
        assertEquals(1, modelo.actualizar(List.of(citaConId("Otra"), original), original.idCita()));
        assertEquals(original, modelo.seleccionada().orElseThrow());
        modelo.limpiar();
        assertTrue(modelo.seleccionada().isEmpty());
        cargar(List.of(original));
        edt(() -> {
            assertEquals(List.of("Identificador", "Fecha y hora", "Tipo de prueba", "Estado"),
                    java.util.stream.IntStream.range(0, 4).mapToObj(tabla::getColumnName).toList());
            for (int columna = 0; columna < tabla.getColumnCount(); columna++) {
                assertFalse(tabla.isCellEditable(0, columna));
            }
            assertTrue(elementos(vista, javax.swing.JTextField.class).isEmpty());
        });
    }

    private void cargar(List<CitaPacienteDto> citas) throws Exception {
        edt(controlador::activar);
        servicio.tomar(ACTUALIZAR).resultado().complete(citas);
        esperar(this::disponible);
    }

    private boolean disponible() {
        return boton(vista, ACTUALIZAR).isEnabled();
    }

    private boolean mensaje(String texto) {
        return elementos(vista, JTextArea.class).stream().anyMatch(campo -> campo.getText().contains(texto));
    }

    private void clic(String texto) throws Exception {
        edt(() -> boton(vista, texto).doClick(0));
    }

    private void seleccionar() throws Exception {
        edt(() -> tabla.setRowSelectionInterval(0, 0));
    }

    private static CitaPacienteDto cita(EstadoCitaDto estado) {
        return new CitaPacienteDto("C1", LocalDateTime.of(2028, 2, 29, 9, 0), "RX", estado);
    }

    private static CitaPacienteDto citaConId(String id) {
        return new CitaPacienteDto(id, cita(EstadoCitaDto.PROGRAMADA).fecha(), "RX", EstadoCitaDto.PROGRAMADA);
    }

    private record FilaAccion(int seleccion, String accion, boolean ocupada) {
        List<?> niveles() { return List.of(seleccion, accion, ocupada); }
    }

    private record FilaResultado(String operacion, String resultado, String contexto) {
        List<?> niveles() { return List.of(operacion, resultado, contexto); }
    }

    private record Llamada(String operacion, String id, String motivo, CompletableFuture<Object> resultado) { }

    private static final class Servicio implements CitasPaciente {
        private final BlockingQueue<Llamada> llamadas = new LinkedBlockingQueue<>();

        Llamada tomar(String operacion) throws Exception {
            Llamada llamada = llamadas.poll(5, TimeUnit.SECONDS);
            assertNotNull(llamada, operacion);
            assertEquals(operacion, llamada.operacion());
            return llamada;
        }

        private Object esperarResultado(String operacion, String id, String motivo) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            var resultado = new CompletableFuture<Object>();
            llamadas.add(new Llamada(operacion, id, motivo, resultado));
            try {
                return resultado.get(8, TimeUnit.SECONDS);
            } catch (ExecutionException fallo) {
                throw (RuntimeException) fallo.getCause();
            } catch (InterruptedException fallo) {
                Thread.currentThread().interrupt();
                throw new AssertionError(fallo);
            } catch (java.util.concurrent.TimeoutException fallo) {
                throw new AssertionError(fallo);
            }
        }

        @Override public List<CitaPacienteDto> consultarCitas() {
            return ((List<?>) esperarResultado(ACTUALIZAR, null, null)).stream()
                    .map(CitaPacienteDto.class::cast).toList();
        }
        @Override public boolean confirmarCita(String id) { return (boolean) esperarResultado(CONFIRMAR, id, null); }
        @Override public boolean solicitarCambioCita(String id, String motivo) {
            return (boolean) esperarResultado(CAMBIO, id, motivo);
        }
        @Override public boolean cancelarCita(String id) { return (boolean) esperarResultado(CANCELAR, id, null); }
    }
}
