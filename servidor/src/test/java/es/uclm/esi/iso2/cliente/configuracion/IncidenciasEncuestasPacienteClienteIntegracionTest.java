package es.uclm.esi.iso2.cliente.configuracion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.vista.VistaIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.configuracion.ComposicionIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.EstadoIncidenciaDto;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

@DisplayName("CU04 - Integración real cliente-servidor")
class IncidenciasEncuestasPacienteClienteIntegracionTest {

    private static final String PACIENTE_A = "12345678Z";
    private static final String PACIENTE_B = "87654321X";
    private static final String MEDICO = "11111111H";
    private static final String CLAVE = "prueba123";

    private static final String MENU = "Incidencias y encuestas";
    private static final String ENTRAR = "Iniciar sesión";
    private static final String SALIR = "Cerrar sesión";
    private static final String ACTUALIZAR = "Actualizar";
    private static final String REGISTRAR = "Registrar incidencia";
    private static final String ENVIAR = "Enviar encuesta";
    private static final String VOLVER = "Volver al área del paciente";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-08T10:00:00Z"),
            ZoneOffset.UTC);

    private ServicioSesiones sesiones;
    private ComposicionIncidenciasEncuestasPaciente servidor;

    private JPanel raiz;

    private final AtomicReference<String> referenciaCliente =
            new AtomicReference<>();

    private final List<String> referencias = new ArrayList<>();

    @BeforeEach
    void preparar() throws Exception {

        // Únicamente se simula el proveedor externo de autenticación.
        sesiones = new ServicioSesiones((dni, contrasena) -> {

            if (!CLAVE.equals(contrasena)) {
                return null;
            }

            return switch (dni) {
                case PACIENTE_A, PACIENTE_B -> Rol.PACIENTE;
                case MEDICO -> Rol.MEDICO;
                default -> null;
            };
        });

        servidor = ComposicionIncidenciasEncuestasPaciente
                .enMemoria(sesiones, RELOJ);

        montar(AplicacionCliente.conIncidenciasEncuestasPaciente(
                sesiones,
                this::vincular));
    }

    @AfterEach
    void limpiar() {

        String referencia = referenciaCliente.getAndSet(null);

        if (referencia != null) {
            sesiones.cerrarSesion(referencia);
        }

        referencias.forEach(sesiones::cerrarSesion);
    }

    @Test
    @DisplayName("I01 - Consultar listados inicialmente vacíos")
    void listadosInicialesVacios() throws Exception {

        abrirCu04(PACIENTE_A);

        edt(() -> {
            assertEquals(0, tablaIncidencias().getRowCount());
            assertEquals(0, tablaEncuestas().getRowCount());
        });
    }

    @Test
    @DisplayName("I02 - Registrar una incidencia desde el cliente")
    void registrarIncidenciaValida() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Problema con la cita", 1);

        var registros = contrato(PACIENTE_A).consultarIncidencias();

        assertEquals(1, registros.size());
        assertEquals("Problema con la cita",
                registros.getFirst().descripcion());

        edt(() -> assertEquals(
                registros.getFirst().idIncidencia(),
                tablaIncidencias().getValueAt(0, 0)));
    }

    @Test
    @DisplayName("I03 - Comprobar el estado inicial ABIERTA")
    void estadoInicialAbierta() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Incidencia de prueba", 1);

        var incidencia = contrato(PACIENTE_A)
                .consultarIncidencias().getFirst();

        assertEquals(EstadoIncidenciaDto.ABIERTA,
                incidencia.estado());

        edt(() -> assertEquals("Abierta",
                tablaIncidencias().getValueAt(0, 3)));
    }

    @Test
    @DisplayName("I04 - Registrar varias incidencias independientes")
    void registrarVariasIncidencias() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Primera incidencia", 1);
        registrarIncidencia("Segunda incidencia", 2);

        var registros = contrato(PACIENTE_A).consultarIncidencias();

        assertEquals(2, registros.size());

        assertNotEquals(
                registros.get(0).idIncidencia(),
                registros.get(1).idIncidencia());
    }

    @Test
    @DisplayName("I05 - Registrar encuesta con comentario")
    void registrarEncuestaConComentario() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarEncuesta(4, "Buena atención", 1);

        var encuesta = contrato(PACIENTE_A)
                .consultarEncuestas().getFirst();

        assertEquals(4, encuesta.puntuacion());
        assertEquals("Buena atención", encuesta.comentario());

        edt(() -> {
            assertEquals(encuesta.idEncuesta(),
                    tablaEncuestas().getValueAt(0, 0));

            assertEquals("4/5",
                    tablaEncuestas().getValueAt(0, 1));
        });
    }

    @Test
    @DisplayName("I06 - Registrar encuesta sin comentario")
    void registrarEncuestaSinComentario() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarEncuesta(3, "", 1);

        var encuesta = contrato(PACIENTE_A)
                .consultarEncuestas().getFirst();

        assertEquals("", encuesta.comentario());
        assertEquals(3, encuesta.puntuacion());
    }

    @Test
    @DisplayName("I07 - Registrar encuesta con puntuación mínima")
    void registrarPuntuacionMinima() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarEncuesta(1, "Valoración mínima", 1);

        assertEquals(1, contrato(PACIENTE_A)
                .consultarEncuestas().getFirst().puntuacion());
    }

    @Test
    @DisplayName("I08 - Registrar encuesta con puntuación máxima")
    void registrarPuntuacionMaxima() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarEncuesta(5, "Valoración máxima", 1);

        assertEquals(5, contrato(PACIENTE_A)
                .consultarEncuestas().getFirst().puntuacion());
    }

    @Test
    @DisplayName("I09 - Rechazar una descripción vacía")
    void rechazarDescripcionVacia() throws Exception {

        abrirCu04(PACIENTE_A);

        edt(() -> {
            pestanas().setSelectedIndex(0);
            campoDescripcion().setText("   ");
            botonVista(REGISTRAR).doClick(0);

            assertEquals(0, tablaIncidencias().getRowCount());
        });

        assertTrue(contrato(PACIENTE_A)
                .consultarIncidencias().isEmpty());
    }

    @Test
    @DisplayName("I10 - Actualizar ambos listados desde el servidor")
    void actualizarListados() throws Exception {

        abrirCu04(PACIENTE_A);

        var acceso = contrato(PACIENTE_A);

        var incidencia = acceso.registrarIncidencia(
                "Registrada desde otra sesión");

        var encuesta = acceso.registrarEncuesta(
                5, "Encuesta externa");

        edt(() -> {
            assertEquals(0, tablaIncidencias().getRowCount());
            assertEquals(0, tablaEncuestas().getRowCount());

            botonVista(ACTUALIZAR).doClick(0);
        });

        esperar(() -> preparado()
                && tablaIncidencias().getRowCount() == 1
                && tablaEncuestas().getRowCount() == 1);

        edt(() -> {
            assertEquals(incidencia.idIncidencia(),
                    tablaIncidencias().getValueAt(0, 0));

            assertEquals(encuesta.idEncuesta(),
                    tablaEncuestas().getValueAt(0, 0));
        });
    }

    @Test
    @DisplayName("I11 - Aislar incidencias de distintos pacientes")
    void aislamientoIncidencias() throws Exception {

        contrato(PACIENTE_A).registrarIncidencia("Incidencia A");
        contrato(PACIENTE_B).registrarIncidencia("Incidencia B");

        abrirCu04(PACIENTE_A);

        edt(() -> {
            assertEquals(1, tablaIncidencias().getRowCount());
            assertEquals("Incidencia A",
                    tablaIncidencias().getValueAt(0, 1));
        });

        cerrarSesion();

        abrirCu04(PACIENTE_B);

        edt(() -> {
            assertEquals(1, tablaIncidencias().getRowCount());
            assertEquals("Incidencia B",
                    tablaIncidencias().getValueAt(0, 1));
        });
    }

    @Test
    @DisplayName("I12 - Aislar encuestas de distintos pacientes")
    void aislamientoEncuestas() throws Exception {

        contrato(PACIENTE_A).registrarEncuesta(1, "Encuesta A");
        contrato(PACIENTE_B).registrarEncuesta(5, "Encuesta B");

        abrirCu04(PACIENTE_A);

        edt(() -> {
            assertEquals(1, tablaEncuestas().getRowCount());
            assertEquals("Encuesta A",
                    tablaEncuestas().getValueAt(0, 2));
        });

        cerrarSesion();

        abrirCu04(PACIENTE_B);

        edt(() -> {
            assertEquals(1, tablaEncuestas().getRowCount());
            assertEquals("Encuesta B",
                    tablaEncuestas().getValueAt(0, 2));
        });
    }

    @Test
    @DisplayName("I13 - Revocar sesión antes de actualizar")
    void revocarAntesDeConsultar() throws Exception {

        abrirCu04(PACIENTE_A);

        revocarSesionCliente();

        edt(() -> botonVista(ACTUALIZAR).doClick(0));

        esperarCierreAcceso();
    }

    @Test
    @DisplayName("I14 - Revocar sesión antes de registrar incidencia")
    void revocarAntesDeRegistrarIncidencia() throws Exception {

        abrirCu04(PACIENTE_A);

        revocarSesionCliente();

        edt(() -> {
            pestanas().setSelectedIndex(0);
            campoDescripcion().setText("Registro no autorizado");
            botonVista(REGISTRAR).doClick(0);
        });

        esperarCierreAcceso();

        assertTrue(contrato(PACIENTE_A)
                .consultarIncidencias().isEmpty());
    }

    @Test
    @DisplayName("I15 - Revocar sesión antes de enviar encuesta")
    void revocarAntesDeRegistrarEncuesta() throws Exception {

        abrirCu04(PACIENTE_A);

        revocarSesionCliente();

        edt(() -> {
            pestanas().setSelectedIndex(1);
            campoPuntuacion().setSelectedItem(5);
            campoComentario().setText("Envío no autorizado");
            botonVista(ENVIAR).doClick(0);
        });

        esperarCierreAcceso();

        assertTrue(contrato(PACIENTE_A)
                .consultarEncuestas().isEmpty());
    }

    @Test
    @DisplayName("I16 - Impedir acceso al CU04 con rol médico")
    void impedirAccesoOtrosRoles() throws Exception {

        iniciarSesion(MEDICO);

        esperar(() -> botonVisible(SALIR) != null);

        edt(() -> assertNull(botonVisible(MENU)));

        assertNull(referenciaCliente.get());

        var accesoMedico = contrato(MEDICO);

        assertThrows(SecurityException.class,
                accesoMedico::consultarIncidencias);

        assertThrows(SecurityException.class,
                accesoMedico::consultarEncuestas);
    }

    @Test
    @DisplayName("I17 - Limpiar información al cambiar de paciente")
    void cambiarPaciente() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Datos privados de A", 1);
        registrarEncuesta(5, "Comentario privado de A", 1);

        cerrarSesion();

        edt(() -> {
            assertEquals(0, tablaIncidencias().getRowCount());
            assertEquals(0, tablaEncuestas().getRowCount());
            assertEquals("", campoDescripcion().getText());
            assertEquals("", campoComentario().getText());
        });

        abrirCu04(PACIENTE_B);

        edt(() -> {
            assertEquals(0, tablaIncidencias().getRowCount());
            assertEquals(0, tablaEncuestas().getRowCount());
        });
    }

    @Test
    @DisplayName("I18 - Recuperar registros al volver a autenticarse")
    void recuperarRegistrosMismoPaciente() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Incidencia persistente en memoria", 1);
        registrarEncuesta(4, "Encuesta anterior", 1);

        cerrarSesion();

        abrirCu04(PACIENTE_A);

        edt(() -> {
            assertEquals(1, tablaIncidencias().getRowCount());
            assertEquals(1, tablaEncuestas().getRowCount());

            assertEquals("Incidencia persistente en memoria",
                    tablaIncidencias().getValueAt(0, 1));

            assertEquals("Encuesta anterior",
                    tablaEncuestas().getValueAt(0, 2));
        });
    }

    @Test
    @DisplayName("I19 - Composición independiente del CU04")
    void composicionIndependiente() throws Exception {

        abrirCu04(PACIENTE_A);

        registrarIncidencia("Composición independiente", 1);

        edt(() -> botonVista(VOLVER).doClick(0));

        esperar(() -> botonVisible(MENU) != null);

        clic(MENU);

        esperar(() -> preparado()
                && tablaIncidencias().getRowCount() == 1);
    }

    @Test
    @DisplayName("I20 - Composición conjunta con el flujo de citas")
    void composicionConjunta() throws Exception {

        var citas = ComposicionCitasAdministrativas
                .enMemoriaConCitasPaciente(
                        Optional::empty,
                        codigo -> true,
                        sesiones);

        var administrativa = citas.administrativa();

        montar(AplicacionCliente.conCitasPaciente(
                sesiones,
                citas::citasPaciente,
                administrativa.citas(),
                administrativa.solicitudes(),
                administrativa.pacientes(),
                administrativa.agendas(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                this::vincular));

        iniciarSesion(PACIENTE_A);

        esperar(() -> botonVisible(MENU) != null
                && botonVisible("Mis citas") != null);

        clic(MENU);

        esperar(this::preparado);

        registrarIncidencia("Composición conjunta", 1);

        edt(() -> botonVista(VOLVER).doClick(0));

        esperar(() -> botonVisible("Mis citas") != null);

        clic("Mis citas");

        esperar(() -> !visibles(raiz, JTable.class).isEmpty());

        assertEquals(1, contrato(PACIENTE_A)
                .consultarIncidencias().size());
    }

    // -----------------------------------------------------
    // Métodos auxiliares de preparación y acceso
    // -----------------------------------------------------

    private void montar(AplicacionCliente aplicacion)
            throws Exception {

        edt(() -> raiz = aplicacion
                .crearNavegador()
                .getPanelPrincipal());
    }

    private IncidenciasEncuestasPaciente vincular(
            String referencia) {

        referenciaCliente.set(referencia);

        return servidor.incidenciasEncuestasPaciente(referencia);
    }

    private IncidenciasEncuestasPaciente contrato(String dni) {

        var acceso = sesiones.abrirSesion(dni, CLAVE)
                .orElseThrow();

        referencias.add(acceso.referencia());

        return servidor.incidenciasEncuestasPaciente(
                acceso.referencia());
    }

    private void iniciarSesion(String dni) throws Exception {

        esperar(() -> botonVisible(ENTRAR) != null
                && botonVisible(ENTRAR).isEnabled());

        edt(() -> {

            visibles(raiz, JTextField.class).stream()
                    .filter(campo ->
                            !(campo instanceof JPasswordField))
                    .findFirst()
                    .orElseThrow()
                    .setText(dni);

            visibles(raiz, JPasswordField.class)
                    .getFirst()
                    .setText(CLAVE);

            botonVisible(ENTRAR).doClick(0);
        });
    }

    private void abrirCu04(String dni) throws Exception {

        iniciarSesion(dni);

        esperar(() -> botonVisible(MENU) != null);

        clic(MENU);

        esperar(this::preparado);
    }

    private void cerrarSesion() throws Exception {

        edt(() -> botonVista(VOLVER).doClick(0));

        esperar(() -> botonVisible(SALIR) != null);

        clic(SALIR);

        esperarCierreAcceso();

        referenciaCliente.set(null);
    }

    private void revocarSesionCliente() {

        String referencia = referenciaCliente.get();

        assertNotNull(referencia);

        sesiones.cerrarSesion(referencia);
    }

    private void esperarCierreAcceso() throws Exception {

        esperar(() -> botonVisible(ENTRAR) != null
                && botonVisible(ENTRAR).isEnabled());

        edt(() -> {
            assertEquals(0, tablaIncidencias().getRowCount());
            assertEquals(0, tablaEncuestas().getRowCount());
            assertNull(botonVisible(MENU));
        });
    }

    // -----------------------------------------------------
    // Métodos auxiliares de interacción gráfica
    // -----------------------------------------------------

    private void registrarIncidencia(
            String descripcion,
            int filasEsperadas) throws Exception {

        edt(() -> {
            pestanas().setSelectedIndex(0);
            campoDescripcion().setText(descripcion);
            botonVista(REGISTRAR).doClick(0);
        });

        esperar(() -> preparado()
                && tablaIncidencias().getRowCount()
                        == filasEsperadas);
    }

    private void registrarEncuesta(
            int puntuacion,
            String comentario,
            int filasEsperadas) throws Exception {

        edt(() -> {
            pestanas().setSelectedIndex(1);
            campoPuntuacion().setSelectedItem(puntuacion);
            campoComentario().setText(comentario);
            botonVista(ENVIAR).doClick(0);
        });

        esperar(() -> preparado()
                && tablaEncuestas().getRowCount()
                        == filasEsperadas);
    }

    private boolean preparado() {

        return vista().isVisible()
                && botonVista(ACTUALIZAR).isEnabled()
                && botonVista(REGISTRAR).isEnabled()
                && botonVista(ENVIAR).isEnabled();
    }

    private VistaIncidenciasEncuestasPaciente vista() {

        return componentes(
                raiz,
                VistaIncidenciasEncuestasPaciente.class)
                .getFirst();
    }

    private JTabbedPane pestanas() {

        return componentes(vista(), JTabbedPane.class)
                .getFirst();
    }

    private JTable tablaIncidencias() {

        return componentes(
                pestanas().getComponentAt(0),
                JTable.class).getFirst();
    }

    private JTable tablaEncuestas() {

        return componentes(
                pestanas().getComponentAt(1),
                JTable.class).getFirst();
    }

    private JTextArea campoDescripcion() {

        return componentes(
                pestanas().getComponentAt(0),
                JTextArea.class).getFirst();
    }

    private JTextArea campoComentario() {

        return componentes(
                pestanas().getComponentAt(1),
                JTextArea.class).getFirst();
    }

    private JComboBox<?> campoPuntuacion() {

        return componentes(
                pestanas().getComponentAt(1),
                JComboBox.class).getFirst();
    }

    private JButton botonVista(String texto) {

        return componentes(vista(), JButton.class).stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElseThrow();
    }

    private JButton botonVisible(String texto) {

        return visibles(raiz, JButton.class).stream()
                .filter(boton -> texto.equals(boton.getText()))
                .findFirst()
                .orElse(null);
    }

    private void clic(String texto) throws Exception {

        edt(() -> {
            JButton boton = botonVisible(texto);
            assertNotNull(boton);
            boton.doClick(0);
        });
    }

    // -----------------------------------------------------
    // Localización de componentes Swing
    // -----------------------------------------------------

    private static <T extends Component> List<T> componentes(
            Component origen,
            Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        buscar(origen, tipo, resultado, false);

        return resultado;
    }

    private static <T extends Component> List<T> visibles(
            Component origen,
            Class<T> tipo) {

        List<T> resultado = new ArrayList<>();

        buscar(origen, tipo, resultado, true);

        return resultado;
    }

    private static <T extends Component> void buscar(
            Component origen,
            Class<T> tipo,
            List<T> resultado,
            boolean soloVisibles) {

        if (soloVisibles && !origen.isVisible()) {
            return;
        }

        if (tipo.isInstance(origen)) {
            resultado.add(tipo.cast(origen));
        }

        if (origen instanceof Container contenedor) {

            for (Component hijo : contenedor.getComponents()) {

                buscar(hijo, tipo, resultado, soloVisibles);
            }
        }
    }

    // -----------------------------------------------------
    // Sincronización controlada con el EDT
    // -----------------------------------------------------

    private static void edt(Runnable tarea) throws Exception {

        SwingUtilities.invokeAndWait(tarea);
    }

    private static void esperar(BooleanSupplier condicion)
            throws Exception {

        var completado = new CountDownLatch(1);

        var fallo = new AtomicReference<Throwable>();

        var temporizador = new Timer(10, evento -> {

            try {

                if (condicion.getAsBoolean()) {
                    completado.countDown();
                }

            } catch (Throwable error) {

                fallo.set(error);
                completado.countDown();
            }
        });

        edt(temporizador::start);

        try {

            assertTrue(
                    completado.await(5, TimeUnit.SECONDS),
                    "No se alcanzó el estado esperado en Swing");

            if (fallo.get() != null) {
                throw new AssertionError(
                        "Error durante la espera en Swing",
                        fallo.get());
            }

        } finally {

            edt(temporizador::stop);
        }
    }
}