package es.uclm.esi.iso2.cliente.controlador;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Color;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.EncuestaSatisfaccionDto;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;

@DisplayName("CU04 - Controlador de incidencias y encuestas")
class ControladorIncidenciasEncuestasPacienteTest {

    private static final LocalDateTime FECHA =
            LocalDateTime.of(2026, 12, 8, 10, 30);

    private static final Color COLOR_ERROR =
            new Color(155, 32, 32);

    private VistaIncidenciasEncuestasPaciente vista;

    private ControladorIncidenciasEncuestasPaciente controlador;

    private SesionUsuario sesion;

    private ContratoPrueba contrato;

    private boolean contratoDisponible;

    private boolean falloLanzamiento;

    private Queue<SwingWorker<?, ?>> trabajos;

    private AtomicInteger accesosTerminados;

    private AtomicInteger vueltas;

    private AtomicInteger vinculaciones;

    private SesionUsuario sesionTerminada;

    private Boolean resultadoAcceso;

    private JTextArea descripcion;
    private JTextArea comentario;

    private JComboBox<?> puntuacion;

    private JTable tablaIncidencias;
    private JTable tablaEncuestas;

    private JButton registrarIncidencia;
    private JButton registrarEncuesta;
    private JButton actualizar;
    private JButton volver;

    private JLabel mensaje;

    @BeforeEach
    void preparar() throws Exception {

        sesion = new SesionUsuario(Rol.PACIENTE);

        contrato = new ContratoPrueba();

        contratoDisponible = true;

        falloLanzamiento = false;

        trabajos = new ArrayDeque<>();

        accesosTerminados = new AtomicInteger();

        vueltas = new AtomicInteger();

        vinculaciones = new AtomicInteger();

        enEdt(() -> {

            vista = new VistaIncidenciasEncuestasPaciente();

            controlador =
                    new ControladorIncidenciasEncuestasPaciente(
                            vista,
                            () -> Optional.ofNullable(sesion),
                            actual -> {

                                vinculaciones.incrementAndGet();

                                return contratoDisponible
                                        ? Optional.of(contrato)
                                        : Optional.empty();
                            },
                            (actual, resultado) -> {

                                assertTrue(
                                        SwingUtilities
                                                .isEventDispatchThread());

                                sesionTerminada = actual;
                                resultadoAcceso = resultado;

                                accesosTerminados.incrementAndGet();
                            },
                            vueltas::incrementAndGet,
                            trabajador -> {

                                if (falloLanzamiento) {

                                    throw new IllegalStateException(
                                            "Fallo de ejecución simulado");
                                }

                                trabajos.add(trabajador);
                            });

            localizarComponentes();

            controlador.iniciar();
        });
    }

    private void localizarComponentes() {

        JTabbedPane pestanas =
                buscarComponentes(
                        vista, JTabbedPane.class).getFirst();

        Container panelIncidencias =
                (Container) pestanas.getComponentAt(0);

        Container panelEncuestas =
                (Container) pestanas.getComponentAt(1);

        descripcion = buscarComponentes(
                panelIncidencias, JTextArea.class).getFirst();

        comentario = buscarComponentes(
                panelEncuestas, JTextArea.class).getFirst();

        puntuacion = buscarComponentes(
                panelEncuestas, JComboBox.class).getFirst();

        tablaIncidencias = buscarComponentes(
                panelIncidencias, JTable.class).getFirst();

        tablaEncuestas = buscarComponentes(
                panelEncuestas, JTable.class).getFirst();

        registrarIncidencia =
                buscarBoton("Registrar incidencia");

        registrarEncuesta =
                buscarBoton("Enviar encuesta");

        actualizar = buscarBoton("Actualizar");

        volver = buscarBoton(
                "Volver al área del paciente");

        mensaje = buscarComponentes(vista, JLabel.class)
                .stream()
                .filter(etiqueta ->
                        " ".equals(etiqueta.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static <T extends Component> List<T>
            buscarComponentes(
                    Container contenedor,
                    Class<T> tipo) {

        List<T> encontrados = new ArrayList<>();

        for (Component componente :
                contenedor.getComponents()) {

            if (tipo.isInstance(componente)) {

                encontrados.add(tipo.cast(componente));
            }

            if (componente instanceof Container hijo) {

                encontrados.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return encontrados;
    }

    private JButton buscarBoton(String texto) {

        return buscarComponentes(vista, JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static void enEdt(Runnable accion)
            throws Exception {

        if (SwingUtilities.isEventDispatchThread()) {

            accion.run();
            return;
        }

        FutureTask<Void> tarea =
                new FutureTask<>(accion, null);

        SwingUtilities.invokeAndWait(tarea);

        try {

            tarea.get();

        } catch (java.util.concurrent.ExecutionException error) {

            if (error.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }

            if (error.getCause() instanceof RuntimeException fallo) {
                throw fallo;
            }

            throw error;
        }
    }

    /**
     * Ejecuta un trabajo pendiente fuera del EDT.
     *
     * La finalización se sincroniza mediante el cambio
     * de estado DONE del SwingWorker.
     */
    private void completarTrabajo() throws Exception {

        SwingWorker<?, ?>[] seleccionado =
                new SwingWorker<?, ?>[1];

        CountDownLatch terminado =
                new CountDownLatch(1);

        enEdt(() -> {

            assertFalse(trabajos.isEmpty(),
                    "Debe existir un trabajo pendiente");

            seleccionado[0] = trabajos.remove();

            seleccionado[0].addPropertyChangeListener(evento -> {

                if ("state".equals(
                        evento.getPropertyName())
                        && evento.getNewValue()
                                == SwingWorker.StateValue.DONE) {

                    terminado.countDown();
                }
            });
        });

        assertFalse(
                SwingUtilities.isEventDispatchThread());

        seleccionado[0].run();

        assertTrue(
                terminado.await(5, TimeUnit.SECONDS),
                "El trabajador debe finalizar");

        // Esperar a que el EDT procese la finalización.
        enEdt(() -> {
        });
    }

    private void activarYCompletar() throws Exception {

        enEdt(controlador::activar);

        completarTrabajo();
    }

    private void enviarIncidencia(String texto)
            throws Exception {

        enEdt(() -> {

            descripcion.setText(texto);

            registrarIncidencia.doClick(0);
        });
    }

    private void enviarEncuesta(
            int valor, String texto)
            throws Exception {

        enEdt(() -> {

            puntuacion.setSelectedItem(valor);

            comentario.setText(texto);

            registrarEncuesta.doClick(0);
        });
    }

    private void comprobarSinTrabajos()
            throws Exception {

        enEdt(() -> assertTrue(trabajos.isEmpty()));
    }

    private void comprobarError(String texto)
            throws Exception {

        enEdt(() -> {

            assertTrue(mensaje.getText().contains(texto),
                    mensaje.getText());

            assertEquals(
                    COLOR_ERROR,
                    mensaje.getForeground());
        });
    }

    private void comprobarControles(
            boolean consultas,
            boolean registros)
            throws Exception {

        enEdt(() -> {

            assertAll(
                    () -> assertEquals(
                            consultas,
                            actualizar.isEnabled()),

                    () -> assertEquals(
                            registros,
                            registrarIncidencia.isEnabled()),

                    () -> assertEquals(
                            registros,
                            registrarEncuesta.isEnabled()),

                    () -> assertEquals(
                            registros,
                            descripcion.isEnabled()),

                    () -> assertEquals(
                            registros,
                            comentario.isEnabled()),

                    () -> assertEquals(
                            registros,
                            puntuacion.isEnabled()),

                    () -> assertTrue(volver.isEnabled()));
        });
    }

    private static IncidenciaDto incidenciaPrueba() {

        return new IncidenciaDto(
                "INC-001",
                "Incidencia existente",
                FECHA,
                EstadoIncidenciaDto.ABIERTA);
    }

    private static EncuestaSatisfaccionDto encuestaPrueba() {

        return new EncuestaSatisfaccionDto(
                "ENC-001",
                4,
                "Encuesta existente",
                FECHA);
    }

    // ==================================================
    // ACTIVACIÓN Y CONSULTAS
    // ==================================================

    @Test
    @DisplayName("CT01 - Iniciar conecta las acciones de la vista")
    void iniciarControlador() throws Exception {

        enEdt(() -> {

            assertEquals(1,
                    registrarIncidencia
                            .getActionListeners().length);

            assertEquals(1,
                    registrarEncuesta
                            .getActionListeners().length);

            assertEquals(1,
                    actualizar.getActionListeners().length);

            assertEquals(1,
                    volver.getActionListeners().length);
        });
    }

    @Test
    @DisplayName("CT02 - Iniciar dos veces no duplica acciones")
    void iniciarDosVeces() throws Exception {

        enEdt(() -> {

            controlador.iniciar();

            controlador.iniciar();

            assertEquals(1,
                    registrarIncidencia
                            .getActionListeners().length);

            assertEquals(1,
                    registrarEncuesta
                            .getActionListeners().length);

            assertEquals(1,
                    actualizar.getActionListeners().length);

            assertEquals(1,
                    volver.getActionListeners().length);
        });
    }

    @Test
    @DisplayName("CT03 - Activar sin sesión no permite consultas")
    void activarSinSesion() throws Exception {

        sesion = null;

        enEdt(controlador::activar);

        comprobarSinTrabajos();

        comprobarControles(false, false);

        comprobarError("No dispone de acceso");

        assertEquals(0, vinculaciones.get());

        assertEquals(0, contrato.consultasIncidencias);

        assertEquals(0, contrato.consultasEncuestas);
    }

    @ParameterizedTest(name = "CT04-CT06 - Rechazar rol {0}")
    @EnumSource(
            value = Rol.class,
            names = {
                    "MEDICO",
                    "ADMINISTRATIVO",
                    "ADMINISTRADOR"
            })
    void activarRolNoPermitido(Rol rol)
            throws Exception {

        sesion = new SesionUsuario(rol);

        enEdt(controlador::activar);

        comprobarSinTrabajos();

        comprobarControles(false, false);

        comprobarError("No dispone de acceso");

        assertEquals(0, vinculaciones.get());

        assertEquals(0, contrato.consultasIncidencias);

        assertEquals(0, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT07 - Paciente sin contrato no puede consultar")
    void activarSinContrato() throws Exception {

        contratoDisponible = false;

        enEdt(controlador::activar);

        comprobarSinTrabajos();

        comprobarControles(false, false);

        comprobarError("No dispone de acceso");

        assertEquals(1, vinculaciones.get());

        assertEquals(0, contrato.consultasIncidencias);
    }

    @Test
    @DisplayName("CT08 - Activar consulta ambos listados")
    void activarConContrato() throws Exception {

        activarYCompletar();

        assertEquals(1, vinculaciones.get());

        assertEquals(1, contrato.consultasIncidencias);

        assertEquals(1, contrato.consultasEncuestas);

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT09 - Consultas vacías permiten registrar")
    void consultasVacias() throws Exception {

        activarYCompletar();

        enEdt(() -> {

            assertEquals(0,
                    tablaIncidencias.getRowCount());

            assertEquals(0,
                    tablaEncuestas.getRowCount());

            assertTrue(mensaje.getText().contains(
                    "No tiene incidencias ni encuestas"));
        });

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT10 - Presentar datos de ambas consultas")
    void consultasConDatos() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());

        contrato.encuestas.add(encuestaPrueba());

        activarYCompletar();

        enEdt(() -> {

            assertEquals(1,
                    tablaIncidencias.getRowCount());

            assertEquals(1,
                    tablaEncuestas.getRowCount());

            assertEquals("INC-001",
                    tablaIncidencias.getValueAt(0, 0));

            assertEquals("ENC-001",
                    tablaEncuestas.getValueAt(0, 0));

            assertTrue(mensaje.getText().contains(
                    "Información actualizada correctamente"));
        });
    }

    @Test
    @DisplayName("CT11 - Actualizar vuelve a consultar el contrato")
    void actualizarListados() throws Exception {

        activarYCompletar();

        contrato.incidencias.add(incidenciaPrueba());

        contrato.encuestas.add(encuestaPrueba());

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        assertEquals(2, contrato.consultasIncidencias);

        assertEquals(2, contrato.consultasEncuestas);

        enEdt(() -> {

            assertEquals(1,
                    tablaIncidencias.getRowCount());

            assertEquals(1,
                    tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("CT12 - Error al consultar incidencias")
    void falloConsultaIncidencias() throws Exception {

        contrato.falloConsultaIncidencias =
                new IllegalStateException("Fallo simulado");

        activarYCompletar();

        comprobarError("No se pudo actualizar");

        comprobarControles(true, false);

        assertEquals(1, contrato.consultasIncidencias);

        assertEquals(0, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT13 - Un fallo en encuestas no presenta datos parciales")
    void falloConsultaEncuestas() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());

        contrato.falloConsultaEncuestas =
                new IllegalStateException("Fallo simulado");

        activarYCompletar();

        comprobarError("No se pudo actualizar");

        comprobarControles(true, false);

        enEdt(() -> {

            assertEquals(0,
                    tablaIncidencias.getRowCount());

            assertEquals(0,
                    tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("CT14 - Actualizar permite recuperarse de un error")
    void recuperarConsulta() throws Exception {

        contrato.falloConsultaIncidencias =
                new IllegalStateException("Fallo simulado");

        activarYCompletar();

        comprobarControles(true, false);

        contrato.falloConsultaIncidencias = null;

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        comprobarControles(true, true);

        assertEquals(2, contrato.consultasIncidencias);

        assertEquals(1, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT15 - No duplicar consultas pendientes")
    void impedirConsultaSimultanea() throws Exception {

        enEdt(() -> {

            controlador.activar();

            actualizar.doClick(0);

            actualizar.doClick(0);

            assertEquals(1, trabajos.size());
        });

        completarTrabajo();

        assertEquals(1, contrato.consultasIncidencias);

        assertEquals(1, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT16 - Bloquear registros durante una consulta")
    void bloquearRegistroDuranteConsulta()
            throws Exception {

        enEdt(controlador::activar);

        comprobarControles(false, false);

        enviarIncidencia("Incidencia pendiente");

        enviarEncuesta(5, "Comentario pendiente");

        enEdt(() -> assertEquals(1, trabajos.size()));

        completarTrabajo();

        assertEquals(0, contrato.registrosIncidencias);

        assertEquals(0, contrato.registrosEncuestas);
    }

    // ==================================================
    // REGISTRO DE INCIDENCIAS
    // ==================================================

    @Test
    @DisplayName("CT17 - Delegar una descripción válida")
    void registrarDescripcionValida() throws Exception {

        activarYCompletar();

        enviarIncidencia("Problema de acceso");

        completarTrabajo();

        assertEquals(1, contrato.registrosIncidencias);

        assertEquals("Problema de acceso",
                contrato.ultimaDescripcion);
    }

    @Test
    @DisplayName("CT18 - Admitir una descripción de un carácter")
    void registrarDescripcionMinima() throws Exception {

        activarYCompletar();

        enviarIncidencia("A");

        completarTrabajo();

        assertEquals("A", contrato.ultimaDescripcion);

        assertEquals(1, contrato.registrosIncidencias);
    }

    @ParameterizedTest(
            name = "CT19-CT20 - Rechazar descripción inválida [{0}]")
    @ValueSource(strings = {"", "   "})
    void rechazarDescripcionInvalida(String texto)
            throws Exception {

        activarYCompletar();

        enviarIncidencia(texto);

        comprobarSinTrabajos();

        comprobarError("Introduzca una descripción");

        comprobarControles(true, true);

        assertEquals(0, contrato.registrosIncidencias);
    }

    @Test
    @DisplayName("CT21 - Conservar espacios exteriores")
    void conservarDescripcion() throws Exception {

        activarYCompletar();

        enviarIncidencia(" Error de acceso ");

        completarTrabajo();

        assertEquals(" Error de acceso ",
                contrato.ultimaDescripcion);
    }

    @Test
    @DisplayName("CT22 - Incorporar incidencia sin perder las anteriores")
    void incorporarIncidencia() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());

        activarYCompletar();

        enviarIncidencia("Nueva incidencia");

        completarTrabajo();

        enEdt(() -> {

            assertEquals(2,
                    tablaIncidencias.getRowCount());

            assertEquals("INC-001",
                    tablaIncidencias.getValueAt(0, 0));

            assertEquals("Nueva incidencia",
                    tablaIncidencias.getValueAt(1, 1));
        });

        assertEquals(1, contrato.consultasIncidencias);
    }

    @Test
    @DisplayName("CT23 - Limpiar formulario tras registrar incidencia")
    void limpiarIncidenciaRegistrada()
            throws Exception {

        activarYCompletar();

        enEdt(() -> {

            comentario.setText("Comentario pendiente");

            puntuacion.setSelectedItem(4);
        });

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        enEdt(() -> {

            assertEquals("",
                    vista.descripcionIntroducida());

            assertEquals("Comentario pendiente",
                    vista.comentarioIntroducido());

            assertEquals(4,
                    vista.puntuacionIntroducida());
        });
    }

    @Test
    @DisplayName("CT24 - Confirmar el registro de la incidencia")
    void confirmarIncidencia() throws Exception {

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        enEdt(() -> {

            assertTrue(mensaje.getText().contains(
                    "Incidencia registrada correctamente"));

            assertTrue(mensaje.getText().contains(
                    contrato.ultimaIncidencia.idIncidencia()));
        });
    }

    @Test
    @DisplayName("CT25 - Error funcional conserva la descripción")
    void errorFuncionalIncidencia() throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new IllegalArgumentException("Datos inválidos");

        enviarIncidencia("Descripción conservada");

        completarTrabajo();

        comprobarError("Los datos introducidos no son válidos");

        comprobarControles(true, true);

        enEdt(() -> {

            assertEquals("Descripción conservada",
                    vista.descripcionIntroducida());

            assertEquals(0,
                    tablaIncidencias.getRowCount());
        });
    }

    @Test
    @DisplayName("CT26 - Error técnico de incidencia exige actualizar")
    void errorTecnicoIncidencia() throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new IllegalStateException("Fallo simulado");

        enviarIncidencia("Descripción conservada");

        completarTrabajo();

        comprobarError("No se pudo confirmar el registro");

        comprobarControles(true, false);

        enEdt(() -> assertEquals(
                "Descripción conservada",
                vista.descripcionIntroducida()));
    }

    @Test
    @DisplayName("CT27 - Error de autorización al registrar incidencia")
    void errorAutorizacionIncidencia()
            throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new SecurityException("Sesión revocada");

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        assertEquals(1, accesosTerminados.get());

        assertSame(sesion, sesionTerminada);

        assertEquals(Boolean.FALSE, resultadoAcceso);

        comprobarControles(false, false);

        enEdt(() -> assertEquals(
                "", vista.descripcionIntroducida()));
    }

    @Test
    @DisplayName("CT28 - Doble pulsación no duplica incidencias")
    void impedirDobleRegistroIncidencia()
            throws Exception {

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        enEdt(() -> {

            registrarIncidencia.doClick(0);

            assertEquals(1, trabajos.size());
        });

        completarTrabajo();

        assertEquals(1, contrato.registrosIncidencias);
    }

    @Test
    @DisplayName("CT29 - No registrar sin una consulta inicial correcta")
    void impedirIncidenciaSinConsulta()
            throws Exception {

        contrato.falloConsultaIncidencias =
                new IllegalStateException("Fallo simulado");

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        comprobarSinTrabajos();

        assertEquals(0, contrato.registrosIncidencias);
    }

    // ==================================================
    // REGISTRO DE ENCUESTAS
    // ==================================================

    @ParameterizedTest(
            name = "CT30-CT34 - Registrar puntuación {0}")
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void registrarPuntuacionValida(int valor)
            throws Exception {

        activarYCompletar();

        enviarEncuesta(valor, "Comentario");

        completarTrabajo();

        assertEquals(1, contrato.registrosEncuestas);

        assertEquals(valor, contrato.ultimaPuntuacion);
    }

    @ParameterizedTest(
            name = "CT35-CT37 - Registrar comentario [{0}]")
    @ValueSource(strings = {
            "Buena atención", "", "   "
    })
    void registrarComentarioValido(String texto)
            throws Exception {

        activarYCompletar();

        enviarEncuesta(3, texto);

        completarTrabajo();

        assertEquals(texto, contrato.ultimoComentario);

        assertEquals(1, contrato.registrosEncuestas);
    }

    @Test
    @DisplayName("P1 - Rechazar encuesta sin puntuación seleccionada")
    void rechazarEncuestaSinPuntuacion()
            throws Exception {

        activarYCompletar();

        enEdt(() -> {

            puntuacion.setSelectedIndex(-1);

            comentario.setText("Comentario");

            registrarEncuesta.doClick(0);
        });

        comprobarSinTrabajos();

        comprobarError("Seleccione una puntuación entre 1 y 5");

        assertEquals(0, contrato.registrosEncuestas);

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT38 - Incorporar encuesta conservando las anteriores")
    void incorporarEncuesta() throws Exception {

        contrato.encuestas.add(encuestaPrueba());

        activarYCompletar();

        enviarEncuesta(5, "Nueva encuesta");

        completarTrabajo();

        enEdt(() -> {

            assertEquals(2,
                    tablaEncuestas.getRowCount());

            assertEquals("ENC-001",
                    tablaEncuestas.getValueAt(0, 0));

            assertEquals("5/5",
                    tablaEncuestas.getValueAt(1, 1));

            assertEquals("Nueva encuesta",
                    tablaEncuestas.getValueAt(1, 2));
        });
    }

    @Test
    @DisplayName("CT39 - Limpiar formulario tras enviar encuesta")
    void limpiarEncuestaRegistrada()
            throws Exception {

        activarYCompletar();

        enEdt(() ->
                descripcion.setText("Incidencia pendiente"));

        enviarEncuesta(5, "Comentario");

        completarTrabajo();

        enEdt(() -> {

            assertEquals("",
                    vista.comentarioIntroducido());

            assertEquals(0,
                    vista.puntuacionIntroducida());

            assertEquals("Incidencia pendiente",
                    vista.descripcionIntroducida());
        });
    }

    @Test
    @DisplayName("CT40 - Confirmar el envío de la encuesta")
    void confirmarEncuesta() throws Exception {

        activarYCompletar();

        enviarEncuesta(5, "Comentario");

        completarTrabajo();

        enEdt(() -> {

            assertTrue(mensaje.getText().contains(
                    "Encuesta enviada correctamente"));

            assertTrue(mensaje.getText().contains(
                    contrato.ultimaEncuesta.idEncuesta()));
        });
    }

    @Test
    @DisplayName("CT41 - Error funcional conserva el formulario")
    void errorFuncionalEncuesta() throws Exception {

        activarYCompletar();

        contrato.falloRegistroEncuesta =
                new IllegalArgumentException("Datos inválidos");

        enviarEncuesta(4, "Comentario conservado");

        completarTrabajo();

        comprobarError("Los datos introducidos no son válidos");

        comprobarControles(true, true);

        enEdt(() -> {

            assertEquals(4,
                    vista.puntuacionIntroducida());

            assertEquals("Comentario conservado",
                    vista.comentarioIntroducido());

            assertEquals(0,
                    tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("CT42 - Error técnico de encuesta exige actualizar")
    void errorTecnicoEncuesta() throws Exception {

        activarYCompletar();

        contrato.falloRegistroEncuesta =
                new IllegalStateException("Fallo simulado");

        enviarEncuesta(4, "Comentario conservado");

        completarTrabajo();

        comprobarError("No se pudo confirmar el envío");

        comprobarControles(true, false);

        enEdt(() -> {

            assertEquals(4,
                    vista.puntuacionIntroducida());

            assertEquals("Comentario conservado",
                    vista.comentarioIntroducido());
        });
    }

    @Test
    @DisplayName("CT43 - Error de autorización al enviar encuesta")
    void errorAutorizacionEncuesta()
            throws Exception {

        activarYCompletar();

        contrato.falloRegistroEncuesta =
                new SecurityException("Sesión revocada");

        enviarEncuesta(5, "Comentario");

        completarTrabajo();

        assertEquals(1, accesosTerminados.get());

        assertSame(sesion, sesionTerminada);

        assertEquals(Boolean.FALSE, resultadoAcceso);

        comprobarControles(false, false);

        enEdt(() -> {

            assertEquals(0,
                    vista.puntuacionIntroducida());

            assertEquals("",
                    vista.comentarioIntroducido());
        });
    }

    @Test
    @DisplayName("CT44 - Doble pulsación no duplica encuestas")
    void impedirDobleRegistroEncuesta()
            throws Exception {

        activarYCompletar();

        enviarEncuesta(5, "Comentario");

        enEdt(() -> {

            registrarEncuesta.doClick(0);

            assertEquals(1, trabajos.size());
        });

        completarTrabajo();

        assertEquals(1, contrato.registrosEncuestas);
    }

    @Test
    @DisplayName("CT45 - No enviar encuesta sin consulta correcta")
    void impedirEncuestaSinConsulta()
            throws Exception {

        contrato.falloConsultaEncuestas =
                new IllegalStateException("Fallo simulado");

        activarYCompletar();

        enviarEncuesta(5, "Comentario");

        comprobarSinTrabajos();

        assertEquals(0, contrato.registrosEncuestas);
    }

    // ==================================================
    // COBERTURA PAIRWISE
    // ==================================================

    static Stream<Arguments> combinacionesEncuestas() {

        return Stream.of(
                Arguments.of("PW01", 1, "Buena atención"),
                Arguments.of("PW02", 1, ""),
                Arguments.of("PW03", 1, "   "),
                Arguments.of("PW04", 3, "Buena atención"),
                Arguments.of("PW05", 3, ""),
                Arguments.of("PW06", 3, "   "),
                Arguments.of("PW07", 5, "Buena atención"),
                Arguments.of("PW08", 5, ""),
                Arguments.of("PW09", 5, "   "));
    }

    @ParameterizedTest(
            name = "{0} - Puntuación {1}, comentario [{2}]")
    @MethodSource("combinacionesEncuestas")
    void pairwiseEncuestas(
            String id,
            int valor,
            String texto)
            throws Exception {

        activarYCompletar();

        enviarEncuesta(valor, texto);

        completarTrabajo();

        assertEquals(1, contrato.registrosEncuestas);

        assertEquals(valor, contrato.ultimaPuntuacion);

        assertEquals(texto, contrato.ultimoComentario);

        enEdt(() -> {

            assertEquals(1,
                    tablaEncuestas.getRowCount());

            assertEquals(valor + "/5",
                    tablaEncuestas.getValueAt(0, 1));

            assertEquals(texto,
                    tablaEncuestas.getValueAt(0, 2));

            assertEquals("",
                    vista.comentarioIntroducido());

            assertEquals(0,
                    vista.puntuacionIntroducida());
        });

        comprobarControles(true, true);
    }

    static Stream<Arguments> combinacionesListados() {

        return Stream.of(
                Arguments.of("PW10", false, false),
                Arguments.of("PW11", false, true),
                Arguments.of("PW12", true, false),
                Arguments.of("PW13", true, true));
    }

    @ParameterizedTest(
            name = "{0} - Incidencias {1}, encuestas {2}")
    @MethodSource("combinacionesListados")
    void pairwiseListados(
            String id,
            boolean conIncidencias,
            boolean conEncuestas)
            throws Exception {

        if (conIncidencias) {

            contrato.incidencias.add(incidenciaPrueba());
        }

        if (conEncuestas) {

            contrato.encuestas.add(encuestaPrueba());
        }

        activarYCompletar();

        enEdt(() -> {

            assertEquals(conIncidencias ? 1 : 0,
                    tablaIncidencias.getRowCount());

            assertEquals(conEncuestas ? 1 : 0,
                    tablaEncuestas.getRowCount());
        });

        comprobarControles(true, true);
    }

    static Stream<Arguments> combinacionesRespuestas() {

        return Stream.of(
                Arguments.of("PW14", true, "CORRECTA"),
                Arguments.of("PW15", true, "FUNCIONAL"),
                Arguments.of("PW16", true, "TECNICA"),
                Arguments.of("PW17", true, "AUTORIZACION"),
                Arguments.of("PW18", false, "CORRECTA"),
                Arguments.of("PW19", false, "FUNCIONAL"),
                Arguments.of("PW20", false, "TECNICA"),
                Arguments.of("PW21", false, "AUTORIZACION"));
    }

    @ParameterizedTest(
            name = "{0} - Incidencia {1}, respuesta {2}")
    @MethodSource("combinacionesRespuestas")
    void pairwiseRespuestas(
            String id,
            boolean esIncidencia,
            String respuesta)
            throws Exception {

        activarYCompletar();

        RuntimeException fallo = switch (respuesta) {

            case "FUNCIONAL" ->
                    new IllegalArgumentException("Datos inválidos");

            case "TECNICA" ->
                    new IllegalStateException("Fallo técnico");

            case "AUTORIZACION" ->
                    new SecurityException("Sesión revocada");

            default -> null;
        };

        if (esIncidencia) {

            contrato.falloRegistroIncidencia = fallo;

            enviarIncidencia("Descripción de prueba");

        } else {

            contrato.falloRegistroEncuesta = fallo;

            enviarEncuesta(5, "Comentario de prueba");
        }

        completarTrabajo();

        assertEquals(esIncidencia ? 1 : 0,
                contrato.registrosIncidencias);

        assertEquals(esIncidencia ? 0 : 1,
                contrato.registrosEncuestas);

        switch (respuesta) {

            case "CORRECTA" -> {

                comprobarControles(true, true);

                enEdt(() -> {

                    assertEquals(esIncidencia ? 1 : 0,
                            tablaIncidencias.getRowCount());

                    assertEquals(esIncidencia ? 0 : 1,
                            tablaEncuestas.getRowCount());

                    assertEquals("",
                            vista.descripcionIntroducida());

                    assertEquals("",
                            vista.comentarioIntroducido());
                });

                assertEquals(0, accesosTerminados.get());
            }

            case "FUNCIONAL", "TECNICA" -> {

                comprobarControles(
                        true,
                        "FUNCIONAL".equals(respuesta));

                enEdt(() -> {

                    assertEquals(COLOR_ERROR,
                            mensaje.getForeground());

                    assertEquals(0,
                            tablaIncidencias.getRowCount());

                    assertEquals(0,
                            tablaEncuestas.getRowCount());

                    if (esIncidencia) {

                        assertEquals("Descripción de prueba",
                                vista.descripcionIntroducida());

                    } else {

                        assertEquals("Comentario de prueba",
                                vista.comentarioIntroducido());

                        assertEquals(5,
                                vista.puntuacionIntroducida());
                    }
                });

                assertEquals(0, accesosTerminados.get());
            }

            case "AUTORIZACION" -> {

                comprobarControles(false, false);

                assertEquals(1, accesosTerminados.get());

                assertSame(sesion, sesionTerminada);

                assertEquals(Boolean.FALSE, resultadoAcceso);

                enEdt(() -> {

                    assertEquals("",
                            vista.descripcionIntroducida());

                    assertEquals("",
                            vista.comentarioIntroducido());

                    assertEquals(0,
                            tablaIncidencias.getRowCount());

                    assertEquals(0,
                            tablaEncuestas.getRowCount());
                });
            }

            default -> fail("Respuesta desconocida");
        }
    }

        // ==================================================
    // CONCURRENCIA, SEGURIDAD Y CAMBIOS DE SESIÓN
    // ==================================================

    @Test
    @DisplayName("CT46 - Desactivar durante una consulta pendiente")
    void desactivarDuranteConsulta() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());
        contrato.encuestas.add(encuestaPrueba());

        enEdt(controlador::activar);

        enEdt(() -> {
            descripcion.setText("Descripción pendiente");
            comentario.setText("Comentario pendiente");
            controlador.desactivar();
        });

        comprobarVistaLimpia();
        comprobarControles(false, false);

        completarTrabajo();

        comprobarVistaLimpia();
        comprobarControles(false, false);
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT47 - Desactivar durante un registro pendiente")
    void desactivarDuranteRegistro() throws Exception {

        activarYCompletar();

        enviarIncidencia("Incidencia pendiente");

        enEdt(controlador::desactivar);

        completarTrabajo();

        assertEquals(1, contrato.registrosIncidencias);

        comprobarVistaLimpia();
        comprobarControles(false, false);
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT48 - Esperar operación pendiente de la misma sesión")
    void esperarOperacionMismaSesion() throws Exception {

        activarYCompletar();

        enviarIncidencia("Incidencia pendiente");

        enEdt(() -> {
            controlador.desactivar();
            controlador.activar();

            assertEquals(1, trabajos.size());

            assertTrue(mensaje.getText().contains(
                    "Esperando a que finalice"));
        });

        comprobarControles(false, false);

        completarTrabajo();

        enEdt(() -> assertEquals(1, trabajos.size()));

        completarTrabajo();

        comprobarControles(true, true);

        assertEquals(1, contrato.registrosIncidencias);
        assertEquals(2, contrato.consultasIncidencias);
        assertEquals(2, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT49 - Recargar listados tras una activación anterior")
    void recargarTrasActivacionAnterior() throws Exception {

        activarYCompletar();

        enviarEncuesta(5, "Encuesta pendiente");

        enEdt(() -> {
            controlador.desactivar();
            controlador.activar();
        });

        completarTrabajo();

        enEdt(() -> {
            assertEquals(0, tablaEncuestas.getRowCount());
            assertEquals(1, trabajos.size());
        });

        completarTrabajo();

        enEdt(() -> {
            assertEquals(1, tablaEncuestas.getRowCount());

            assertEquals("Encuesta pendiente",
                    tablaEncuestas.getValueAt(0, 2));
        });

        assertEquals(1, contrato.registrosEncuestas);
        assertEquals(2, contrato.consultasIncidencias);
        assertEquals(2, contrato.consultasEncuestas);

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT50 - Descartar consulta de otro paciente")
    void cambiarPacienteDuranteConsulta() throws Exception {

        ContratoPrueba anterior = contrato;

        anterior.incidencias.add(incidenciaPrueba());
        anterior.encuestas.add(encuestaPrueba());

        enEdt(controlador::activar);

        cambiarPaciente();

        enEdt(() -> assertEquals(2, trabajos.size()));

        completarTrabajo();

        comprobarVistaLimpia();
        comprobarControles(false, false);

        completarTrabajo();

        comprobarVistaLimpia();
        comprobarControles(true, true);

        assertEquals(1, anterior.consultasIncidencias);
        assertEquals(1, contrato.consultasIncidencias);
        assertEquals(0, accesosTerminados.get());
    }

    @Test
    @DisplayName("CT51 - Descartar registro de otro paciente")
    void cambiarPacienteDuranteRegistro() throws Exception {

        activarYCompletar();

        ContratoPrueba anterior = contrato;

        enviarIncidencia("Incidencia del paciente anterior");

        cambiarPaciente();

        completarTrabajo();
        completarTrabajo();

        assertEquals(1, anterior.registrosIncidencias);
        assertEquals(0, contrato.registrosIncidencias);

        comprobarVistaLimpia();
        comprobarControles(true, true);

        assertEquals(0, accesosTerminados.get());
    }

    @Test
    @DisplayName("CT52 - Error de autorización antiguo no cierra sesión nueva")
    void ignorarAutorizacionSesionAnterior() throws Exception {

        contrato.falloConsultaIncidencias =
                new SecurityException("Sesión anterior revocada");

        enEdt(controlador::activar);

        SesionUsuario anterior = sesion;

        cambiarPaciente();

        assertNotSame(anterior, sesion);

        completarTrabajo();

        assertEquals(0, accesosTerminados.get());

        completarTrabajo();

        comprobarControles(true, true);

        assertEquals(0, accesosTerminados.get());
    }

    @Test
    @DisplayName("CT53 - Error de autorización de la misma sesión")
    void cerrarAccesoMismaSesion() throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new SecurityException("Sesión revocada");

        enviarIncidencia("Incidencia pendiente");

        enEdt(() -> {
            controlador.desactivar();
            controlador.activar();
        });

        completarTrabajo();

        assertEquals(1, accesosTerminados.get());
        assertSame(sesion, sesionTerminada);
        assertEquals(Boolean.FALSE, resultadoAcceso);

        comprobarVistaLimpia();
        comprobarControles(false, false);
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT54 - Bloquear encuesta durante registro de incidencia")
    void bloquearEncuestaDuranteIncidencia() throws Exception {

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        enviarEncuesta(5, "Encuesta simultánea");

        enEdt(() -> assertEquals(1, trabajos.size()));

        completarTrabajo();

        assertEquals(1, contrato.registrosIncidencias);
        assertEquals(0, contrato.registrosEncuestas);

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT55 - Bloquear incidencia durante envío de encuesta")
    void bloquearIncidenciaDuranteEncuesta() throws Exception {

        activarYCompletar();

        enviarEncuesta(4, "Encuesta válida");

        enviarIncidencia("Incidencia simultánea");

        enEdt(() -> assertEquals(1, trabajos.size()));

        completarTrabajo();

        assertEquals(0, contrato.registrosIncidencias);
        assertEquals(1, contrato.registrosEncuestas);

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT56 - Recuperar registro incierto sin repetir envío")
    void recuperarRegistroIncierto() throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new IllegalStateException("Respuesta no recibida");

        enviarIncidencia("Incidencia con resultado incierto");

        completarTrabajo();

        comprobarControles(true, false);

        // Simular que el servidor guardó la incidencia,
        // aunque el cliente no recibió la confirmación.
        contrato.incidencias.add(new IncidenciaDto(
                "INC-RECUPERADA",
                "Incidencia con resultado incierto",
                FECHA,
                EstadoIncidenciaDto.ABIERTA));

        contrato.falloRegistroIncidencia = null;

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        assertEquals(1, contrato.registrosIncidencias);
        assertEquals(2, contrato.consultasIncidencias);
        assertEquals(2, contrato.consultasEncuestas);

        enEdt(() -> {
            assertEquals(1, tablaIncidencias.getRowCount());

            assertEquals("INC-RECUPERADA",
                    tablaIncidencias.getValueAt(0, 0));
        });

        comprobarControles(true, true);
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT57 - Bloquear registros tras error técnico")
    void bloquearRegistrosTrasErrorTecnico() throws Exception {

        activarYCompletar();

        contrato.falloRegistroIncidencia =
                new IllegalStateException("Fallo técnico");

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        comprobarControles(true, false);

        contrato.falloRegistroIncidencia = null;

        enviarIncidencia("Segundo intento");
        enviarEncuesta(5, "Encuesta bloqueada");

        comprobarSinTrabajos();

        assertEquals(1, contrato.registrosIncidencias);
        assertEquals(0, contrato.registrosEncuestas);
    }

    @Test
    @DisplayName("CT58 - Recuperar fallo al lanzar trabajo asíncrono")
    void recuperarFalloLanzamiento() throws Exception {

        falloLanzamiento = true;

        enEdt(controlador::activar);

        comprobarSinTrabajos();

        comprobarError("No se pudo actualizar");

        comprobarControles(true, false);

        assertEquals(0, contrato.consultasIncidencias);
        assertEquals(0, contrato.consultasEncuestas);

        falloLanzamiento = false;

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        comprobarControles(true, true);

        assertEquals(1, contrato.consultasIncidencias);
        assertEquals(1, contrato.consultasEncuestas);
    }

    @Test
    @DisplayName("CT59 - Ejecutar operaciones del contrato fuera del EDT")
    void ejecutarContratoFueraEdt() throws Exception {

        // ContratoPrueba comprueba el hilo en cada
        // invocación mediante comprobarHilo().

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        enviarEncuesta(5, "Encuesta válida");

        completarTrabajo();

        assertEquals(1, contrato.consultasIncidencias);
        assertEquals(1, contrato.consultasEncuestas);
        assertEquals(1, contrato.registrosIncidencias);
        assertEquals(1, contrato.registrosEncuestas);

        enEdt(() -> {
            assertEquals(1, tablaIncidencias.getRowCount());
            assertEquals(1, tablaEncuestas.getRowCount());
        });

        comprobarControles(true, true);
    }

    @Test
    @DisplayName("CT60 - Actualizar las tablas en el EDT")
    void actualizarVistaEnEdt() throws Exception {

        AtomicInteger eventos = new AtomicInteger();

        AtomicInteger eventosFueraEdt = new AtomicInteger();

        javax.swing.event.TableModelListener observador =
                evento -> {

                    eventos.incrementAndGet();

                    if (!SwingUtilities.isEventDispatchThread()) {
                        eventosFueraEdt.incrementAndGet();
                    }
                };

        enEdt(() -> {

            tablaIncidencias.getModel()
                    .addTableModelListener(observador);

            tablaEncuestas.getModel()
                    .addTableModelListener(observador);
        });

        activarYCompletar();

        enviarIncidencia("Incidencia válida");

        completarTrabajo();

        enviarEncuesta(5, "Encuesta válida");

        completarTrabajo();

        assertTrue(eventos.get() > 0);

        assertEquals(0, eventosFueraEdt.get());

        enEdt(() -> {
            assertEquals(1, tablaIncidencias.getRowCount());
            assertEquals(1, tablaEncuestas.getRowCount());
        });
    }

    @Test
    @DisplayName("CT61 - Volver al área del paciente")
    void volverAreaPaciente() throws Exception {

        activarYCompletar();

        enEdt(() -> {

            descripcion.setText("Descripción pendiente");

            comentario.setText("Comentario pendiente");

            volver.doClick(0);
        });

        assertEquals(1, vueltas.get());

        comprobarVistaLimpia();
        comprobarControles(false, false);
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT62 - Desactivar repetidamente de forma segura")
    void desactivarRepetidamente() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());
        contrato.encuestas.add(encuestaPrueba());

        activarYCompletar();

        enEdt(() -> {

            descripcion.setText("Descripción pendiente");

            comentario.setText("Comentario pendiente");

            puntuacion.setSelectedItem(5);

            controlador.desactivar();

            controlador.desactivar();

            controlador.desactivar();
        });

        comprobarVistaLimpia();
        comprobarControles(false, false);
        comprobarSinTrabajos();

        assertEquals(0, accesosTerminados.get());
    }

    @Test
    @DisplayName("CT63 - Recargar tras fallo de una activación anterior")
    void recuperarFalloActivacionAnterior() throws Exception {

        activarYCompletar();

        contrato.falloRegistroEncuesta =
                new IllegalStateException("Fallo técnico");

        enviarEncuesta(5, "Encuesta pendiente");

        enEdt(() -> {
            controlador.desactivar();
            controlador.activar();
        });

        completarTrabajo();

        enEdt(() -> assertEquals(1, trabajos.size()));

        completarTrabajo();

        comprobarControles(true, true);

        assertEquals(1, contrato.registrosEncuestas);
        assertEquals(2, contrato.consultasIncidencias);
        assertEquals(2, contrato.consultasEncuestas);

        comprobarVistaLimpia();
        comprobarSinTrabajos();
    }

    @Test
    @DisplayName("CT64 - Nueva sesión no bloqueada por operación antigua")
    void nuevaSesionConOperacionAntigua() throws Exception {

        ContratoPrueba anterior = contrato;

        anterior.incidencias.add(incidenciaPrueba());

        enEdt(controlador::activar);

        cambiarPaciente();

        contrato.encuestas.add(encuestaPrueba());

        enEdt(() -> {

            assertEquals(2, trabajos.size());

            // Ejecutar primero la consulta de la sesión nueva,
            // manteniendo pendiente la consulta anterior.
            SwingWorker<?, ?> antiguo = trabajos.remove();

            trabajos.add(antiguo);
        });

        completarTrabajo();

        comprobarControles(true, true);

        enEdt(() -> {
            assertEquals(0, tablaIncidencias.getRowCount());
            assertEquals(1, tablaEncuestas.getRowCount());
        });

        assertEquals(0, anterior.consultasIncidencias);
        assertEquals(1, contrato.consultasIncidencias);

        completarTrabajo();

        enEdt(() -> {
            assertEquals(0, tablaIncidencias.getRowCount());
            assertEquals(1, tablaEncuestas.getRowCount());

            assertEquals("ENC-001",
                    tablaEncuestas.getValueAt(0, 0));
        });

        comprobarControles(true, true);
        comprobarSinTrabajos();

        assertEquals(0, accesosTerminados.get());
    }

    // ==================================================
    // PRUEBA ADICIONAL DE REGRESIÓN
    // ==================================================

    @Test
    @DisplayName("REG01 - Error funcional durante actualización")
    void errorFuncionalDuranteActualizacion() throws Exception {

        contrato.incidencias.add(incidenciaPrueba());

        contrato.encuestas.add(encuestaPrueba());

        activarYCompletar();

        contrato.falloConsultaIncidencias =
                new IllegalArgumentException(
                        "Respuesta de consulta inválida");

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        enEdt(() -> {

            assertEquals(1, tablaIncidencias.getRowCount());

            assertEquals(1, tablaEncuestas.getRowCount());
        });

        comprobarControles(true, false);

        comprobarError("No se pudo actualizar");

        contrato.falloConsultaIncidencias = null;

        enEdt(() -> actualizar.doClick(0));

        completarTrabajo();

        comprobarControles(true, true);
    }

    // ==================================================
    // AUXILIARES DE CONCURRENCIA Y SEGURIDAD
    // ==================================================

    private void cambiarPaciente() throws Exception {

        enEdt(() -> {

            controlador.desactivar();

            sesion = new SesionUsuario(Rol.PACIENTE);

            contrato = new ContratoPrueba();

            controlador.activar();
        });
    }

    private void comprobarVistaLimpia() throws Exception {

        enEdt(() -> {

            assertAll(

                    () -> assertEquals(
                            0, tablaIncidencias.getRowCount()),

                    () -> assertEquals(
                            0, tablaEncuestas.getRowCount()),

                    () -> assertEquals(
                            "", vista.descripcionIntroducida()),

                    () -> assertEquals(
                            "", vista.comentarioIntroducido()),

                    () -> assertEquals(
                            0, vista.puntuacionIntroducida()));
        });
    }

    // ==================================================
    // DOBLE DE PRUEBA DEL CONTRATO
    // ==================================================

    private static final class ContratoPrueba
            implements IncidenciasEncuestasPaciente {

        private final List<IncidenciaDto> incidencias =
                new ArrayList<>();

        private final List<EncuestaSatisfaccionDto> encuestas =
                new ArrayList<>();

        private int consultasIncidencias;

        private int consultasEncuestas;

        private int registrosIncidencias;

        private int registrosEncuestas;

        private String ultimaDescripcion;

        private int ultimaPuntuacion;

        private String ultimoComentario;

        private IncidenciaDto ultimaIncidencia;

        private EncuestaSatisfaccionDto ultimaEncuesta;

        private RuntimeException falloConsultaIncidencias;

        private RuntimeException falloConsultaEncuestas;

        private RuntimeException falloRegistroIncidencia;

        private RuntimeException falloRegistroEncuesta;

        @Override
        public List<IncidenciaDto> consultarIncidencias() {

            comprobarHilo();

            consultasIncidencias++;

            if (falloConsultaIncidencias != null) {

                throw falloConsultaIncidencias;
            }

            return List.copyOf(incidencias);
        }

        @Override
        public List<EncuestaSatisfaccionDto> consultarEncuestas() {

            comprobarHilo();

            consultasEncuestas++;

            if (falloConsultaEncuestas != null) {

                throw falloConsultaEncuestas;
            }

            return List.copyOf(encuestas);
        }

        @Override
        public IncidenciaDto registrarIncidencia(
                String descripcion) {

            comprobarHilo();

            registrosIncidencias++;

            ultimaDescripcion = descripcion;

            if (falloRegistroIncidencia != null) {

                throw falloRegistroIncidencia;
            }

            ultimaIncidencia = new IncidenciaDto(
                    "INC-" + (incidencias.size() + 100),
                    descripcion,
                    FECHA,
                    EstadoIncidenciaDto.ABIERTA);

            incidencias.add(ultimaIncidencia);

            return ultimaIncidencia;
        }

        @Override
        public EncuestaSatisfaccionDto registrarEncuesta(
                int puntuacion,
                String comentario) {

            comprobarHilo();

            registrosEncuestas++;

            ultimaPuntuacion = puntuacion;

            ultimoComentario = comentario;

            if (falloRegistroEncuesta != null) {

                throw falloRegistroEncuesta;
            }

            ultimaEncuesta = new EncuestaSatisfaccionDto(
                    "ENC-" + (encuestas.size() + 100),
                    puntuacion,
                    comentario,
                    FECHA);

            encuestas.add(ultimaEncuesta);

            return ultimaEncuesta;
        }

        private static void comprobarHilo() {

            assertFalse(
                    SwingUtilities.isEventDispatchThread(),
                    "El contrato no debe ejecutarse en el EDT");
        }
    }
}