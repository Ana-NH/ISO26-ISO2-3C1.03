
package es.uclm.esi.iso2.cliente.navegacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.HuecoAgendaDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SesionAutenticadaDto;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDto;

/**
 * Pruebas de integración entre los componentes del cliente
 * responsables de la autenticación y navegación del CU08.
 *
 * Casos N01-N10, N15 y N16 documentados en:
 * docs/pruebas/CU08-casos-prueba-cliente.md.
 *
 * Se utilizan las vistas, controladores y navegador reales.
 * Se simulan exclusivamente los contratos del servidor.
 */
class NavegacionConsultaSolicitudesAgendasTest {

    private static final String OPCION_CU08 =
            "Consultar solicitudes y agendas";

    private static final String VOLVER =
            "Volver al área del médico";

    private static final String CERRAR =
            "Cerrar sesión";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-12-06T10:00:00Z"),
            ZoneId.of("Europe/Madrid"));

    private VistaInicioSesion vistaInicio;

    private VistaConsultaSolicitudesAgendas vistaConsulta;

    private NavegadorAplicacion navegador;

    private ControladorAutenticacion autenticacion;

    private ControladorConsultaSolicitudesAgendas controlador;

    private GestionSesiones sesiones;

    private AtomicReference<Rol> rolEmitido;

    private AtomicReference<String> referenciaRevocada;

    private AtomicInteger aperturas;

    private AtomicInteger revocaciones;

    private AtomicInteger consultas;

    private AtomicInteger entradas;

    private AtomicInteger salidas;

    private AtomicInteger vinculaciones;

    @BeforeEach
    void preparar() throws Exception {

        rolEmitido = new AtomicReference<>(Rol.MEDICO);

        referenciaRevocada = new AtomicReference<>();

        aperturas = new AtomicInteger();

        revocaciones = new AtomicInteger();

        consultas = new AtomicInteger();

        entradas = new AtomicInteger();

        salidas = new AtomicInteger();

        vinculaciones = new AtomicInteger();

        sesiones = new GestionSesiones() {

            @Override
            public Optional<SesionAutenticadaDto> abrirSesion(
                    String dni, String contrasena) {

                int numero = aperturas.incrementAndGet();

                return Optional.of(
                        new SesionAutenticadaDto(
                                "SESION-" + numero,
                                rolEmitido.get()));
            }

            @Override
            public void cerrarSesion(String referencia) {

                referenciaRevocada.set(referencia);

                revocaciones.incrementAndGet();
            }
        };

        edt(() -> {

            vistaInicio = new VistaInicioSesion();

            vistaConsulta =
                    new VistaConsultaSolicitudesAgendas();

            navegador =
                    new NavegadorAplicacion(vistaInicio);
        });
    }

    /**
     * Configura la arquitectura común del cliente,
     * con o sin la funcionalidad CU08.
     */
    private void configurar(boolean incluirCu08)
            throws Exception {

        edt(() -> {

            if (incluirCu08) {

                autenticacion =
                        new ControladorAutenticacion(
                                sesiones,
                                this::contratoCitasPaciente,
                                null,
                                null,
                                null,
                                null,
                                this::vincularConsulta,
                                vistaInicio,
                                navegador);

            } else {

                // Constructor anterior a la incorporación de CU08.
                autenticacion =
                        new ControladorAutenticacion(
                                sesiones,
                                this::contratoCitasPaciente,
                                vistaInicio,
                                navegador);
            }

            autenticacion.iniciar();

            if (incluirCu08) {

                controlador =
                        new ControladorConsultaSolicitudesAgendas(
                                vistaConsulta,
                                autenticacion::getSesionActual,
                                autenticacion::consultaDe,
                                RELOJ);

                controlador.iniciar();

                registrarCu08();
            }
        });
    }

    private void registrarCu08() {

        navegador.registrarConsultaSolicitudesAgendas(
                vistaConsulta,

                () -> autenticacion.getSesionActual()
                        .filter(sesion ->
                                sesion.rol() == Rol.MEDICO)
                        .flatMap(autenticacion::consultaDe)
                        .isPresent(),

                () -> {
                    entradas.incrementAndGet();

                    controlador.activar();
                },

                () -> {
                    salidas.incrementAndGet();

                    controlador.desactivar();
                },

                autenticacion::cerrarSesion);
    }

    /**
     * Contrato simulado que permite distinguir los resultados
     * correspondientes a diferentes sesiones médicas.
     */
    private ConsultaSolicitudesAgendas vincularConsulta(
            String referencia) {

        vinculaciones.incrementAndGet();

        return new ConsultaSolicitudesAgendas() {

            @Override
            public List<SolicitudPruebaDto> consultarSolicitudes() {

                consultas.incrementAndGet();

                return List.of(
                        new SolicitudPruebaDto(
                                "SOL-" + referencia,
                                "PENDIENTE"));
            }

            @Override
            public List<HuecoAgendaDto> consultarAgendaDisponible(
                    LocalDate fecha) {

                return List.of();
            }
        };
    }

    /**
     * Satisface la dependencia del contrato CU01 cuando
     * se autentica un paciente.
     *
     * No se simula ninguna operación de negocio de CU01.
     */
    private CitasPaciente contratoCitasPaciente(
            String referencia) {

        return (CitasPaciente)
                java.lang.reflect.Proxy.newProxyInstance(
                        CitasPaciente.class.getClassLoader(),
                        new Class<?>[] { CitasPaciente.class },
                        (proxy, metodo, argumentos) -> {

                            throw new AssertionError(
                                    "No se esperaba invocar CU01: "
                                            + metodo.getName());
                        });
    }

    // ---------------------------------------------------------
    // N01-N06. Disponibilidad y control de acceso
    // ---------------------------------------------------------

    @Test
    @DisplayName("N01 - Mostrar CU08 al médico autenticado")
    void accesoMedico() throws Exception {

        // Preparar.
        configurar(true);

        // Ejecutar.
        autenticar(Rol.MEDICO, "MEDICO-001");

        // Comprobar.
        edt(() -> {

            assertTrue(opcionCu08().isVisible());

            assertTrue(opcionCu08().isEnabled());

            assertTrue(esVisibleEnNavegador(opcionCu08()));

            assertEquals(1, vinculaciones.get());

            assertEquals(0, entradas.get());

            assertEquals(0, consultas.get());
        });
    }

    @Test
    @DisplayName("N02 - No permitir CU08 al paciente")
    void accesoPaciente() throws Exception {

        comprobarRolNoAutorizado(Rol.PACIENTE);
    }

    @Test
    @DisplayName("N03 - No permitir CU08 al administrativo")
    void accesoAdministrativo() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRATIVO);
    }

    @Test
    @DisplayName("N04 - No permitir CU08 al administrador")
    void accesoAdministrador() throws Exception {

        comprobarRolNoAutorizado(Rol.ADMINISTRADOR);
    }

    @Test
    @DisplayName("N05 - Impedir acceso a CU08 sin autenticación")
    void accesoSinAutenticacion() throws Exception {

        // Preparar.
        configurar(true);

        // Ejecutar y comprobar.
        edt(() -> {

            assertTrue(
                    autenticacion.getSesionActual().isEmpty());

            assertFalse(
                    esVisibleEnNavegador(opcionCu08()));

            // Intento de pulsación programática.
            opcionCu08().doClick(0);

            assertTrue(vistaInicio.isVisible());

            assertFalse(
                    esVisibleEnNavegador(vistaConsulta));

            assertEquals(0, entradas.get());

            assertEquals(0, consultas.get());

            assertEquals(0, vinculaciones.get());
        });
    }

    @Test
    @DisplayName("N06 - No mostrar CU08 si no está configurado")
    void medicoSinContratoConfigurado() throws Exception {

        // Preparar.
        configurar(false);

        // Ejecutar.
        autenticar(Rol.MEDICO, "MEDICO-001");

        // Comprobar.
        edt(() -> {

            SesionUsuario sesion =
                    autenticacion.getSesionActual().orElseThrow();

            assertEquals(Rol.MEDICO, sesion.rol());

            assertTrue(
                    autenticacion.consultaDe(sesion).isEmpty());

            assertTrue(
                    buscarBotones(
                            navegador.getPanelPrincipal(),
                            OPCION_CU08).isEmpty());

            assertEquals(0, vinculaciones.get());

            assertFalse(
                    esVisibleEnNavegador(vistaConsulta));
        });
    }

    // ---------------------------------------------------------
    // N07-N10. Navegación y ciclo de vida de la pantalla
    // ---------------------------------------------------------

    @Test
    @DisplayName("N07 - Entrar en CU08 desde el menú médico")
    void entrarEnCu08() throws Exception {

        // Preparar.
        configurar(true);

        autenticar(Rol.MEDICO, "MEDICO-001");

        // Ejecutar.
        entrarCu08();

        // Comprobar.
        edt(() -> {

            assertTrue(
                    esVisibleEnNavegador(vistaConsulta));

            assertFalse(vistaInicio.isVisible());

            assertEquals(1, entradas.get());

            assertEquals(0, salidas.get());

            assertEquals(
                    "2026-12-06",
                    vistaConsulta.leerFecha());

            assertTrue(
                    botonConsultarSolicitudes().isEnabled());

            assertEquals(0, consultas.get());
        });
    }

    @Test
    @DisplayName("N08 - Volver al menú y limpiar los resultados")
    void volverAlMenuLimpiaResultados() throws Exception {

        // Preparar.
        configurar(true);

        autenticar(Rol.MEDICO, "MEDICO-001");

        entrarCu08();

        consultarSolicitudesYEsperar();

        // Ejecutar.
        edt(() -> {

            assertEquals(
                    1, tablaSolicitudes().getRowCount());

            botonVisible(VOLVER).doClick(0);
        });

        // Comprobar.
        edt(() -> {

            assertFalse(
                    esVisibleEnNavegador(vistaConsulta));

            assertTrue(
                    esVisibleEnNavegador(opcionCu08()));

            assertEquals(1, entradas.get());

            assertEquals(1, salidas.get());

            comprobarVistaLimpia();

            assertTrue(
                    autenticacion.getSesionActual().isPresent());

            assertEquals(0, revocaciones.get());
        });
    }

    @Test
    @DisplayName("N09 - Cerrar sesión desde CU08 y limpiar los datos")
    void cerrarSesionDesdeCu08() throws Exception {

        // Preparar.
        configurar(true);

        autenticar(Rol.MEDICO, "MEDICO-001");

        entrarCu08();

        consultarSolicitudesYEsperar();

        // Ejecutar.
        cerrarSesionDesdePantalla();

        // Comprobar.
        edt(() -> {

            assertTrue(vistaInicio.isVisible());

            assertTrue(
                    autenticacion.getSesionActual().isEmpty());

            assertFalse(
                    esVisibleEnNavegador(vistaConsulta));

            assertFalse(
                    esVisibleEnNavegador(opcionCu08()));

            comprobarVistaLimpia();

            assertEquals(1, salidas.get());

            assertEquals(1, revocaciones.get());

            assertEquals(
                    "SESION-1",
                    referenciaRevocada.get());
        });
    }

    @Test
    @DisplayName("N10 - Una nueva sesión no conserva datos del médico anterior")
    void nuevaSesionSinDatosAnteriores() throws Exception {

        // Preparar.
        configurar(true);

        autenticar(Rol.MEDICO, "MEDICO-001");

        entrarCu08();

        consultarSolicitudesYEsperar();

        edt(() -> {

            assertEquals(
                    "SOL-SESION-1",
                    tablaSolicitudes().getValueAt(0, 0));
        });

        // Ejecutar.
        cerrarSesionDesdePantalla();

        autenticar(Rol.MEDICO, "MEDICO-002");

        entrarCu08();

        // Comprobar que no hay datos anteriores.
        edt(() -> {

            assertEquals(
                    0, tablaSolicitudes().getRowCount());

            assertEquals(
                    0, tablaAgenda().getRowCount());

            assertEquals(1, consultas.get());

            assertEquals(2, entradas.get());

            assertEquals(1, salidas.get());

            assertEquals(2, vinculaciones.get());
        });

        // Consultar los datos de la nueva sesión.
        consultarSolicitudesYEsperar();

        edt(() -> {

            assertEquals(
                    1, tablaSolicitudes().getRowCount());

            assertEquals(
                    "SOL-SESION-2",
                    tablaSolicitudes().getValueAt(0, 0));

            assertEquals(2, consultas.get());
        });
    }

    // ---------------------------------------------------------
    // N15-N16. Compatibilidad y registro
    // ---------------------------------------------------------

    @Test
    @DisplayName("N15 - Mantener la navegación anterior sin CU08")
    void compatibilidadAnterior() throws Exception {

        // Preparar.
        configurar(false);

        AtomicInteger entradasCu06 = new AtomicInteger();

        AtomicInteger salidasCu06 = new AtomicInteger();

        JPanel vistaCu06 = new JPanel();

        edt(() -> {

            navegador.registrarSolicitudPruebaDiagnostica(
                    vistaCu06,

                    () -> autenticacion.getSesionActual()
                            .filter(sesion ->
                                    sesion.rol() == Rol.MEDICO)
                            .isPresent(),

                    entradasCu06::incrementAndGet,

                    salidasCu06::incrementAndGet);
        });

        // Ejecutar.
        autenticar(Rol.MEDICO, "MEDICO-001");

        edt(() -> {

            assertTrue(
                    buscarBotones(
                            navegador.getPanelPrincipal(),
                            OPCION_CU08).isEmpty());

            botonVisible(
                    "Solicitar prueba diagnóstica").doClick(0);

            assertTrue(
                    esVisibleEnNavegador(vistaCu06));

            assertEquals(1, entradasCu06.get());

            botonVisible(VOLVER).doClick(0);

            assertFalse(
                    esVisibleEnNavegador(vistaCu06));

            assertEquals(1, salidasCu06.get());

            assertTrue(
                    autenticacion.getSesionActual().isPresent());
        });
    }

    @Test
    @DisplayName("N16 - Rechazar el registro duplicado de CU08")
    void registroDuplicado() throws Exception {

        // Preparar.
        configurar(true);

        // Ejecutar y comprobar.
        edt(() -> {

            assertThrows(
                    IllegalStateException.class,
                    this::registrarCu08);

            assertEquals(
                    1,
                    buscarBotones(
                            navegador.getPanelPrincipal(),
                            OPCION_CU08).size());
        });

        // Comprobar que el registro original sigue funcionando.
        autenticar(Rol.MEDICO, "MEDICO-001");

        entrarCu08();

        edt(() -> {

            assertTrue(
                    esVisibleEnNavegador(vistaConsulta));

            assertEquals(1, entradas.get());
        });
    }

    // ---------------------------------------------------------
    // Métodos auxiliares
    // ---------------------------------------------------------

    private void comprobarRolNoAutorizado(Rol rol)
            throws Exception {

        // Preparar.
        configurar(true);

        // Ejecutar.
        autenticar(rol, "USUARIO-001");

        // Comprobar.
        edt(() -> {

            SesionUsuario sesion =
                    autenticacion.getSesionActual().orElseThrow();

            assertEquals(rol, sesion.rol());

            assertTrue(
                    autenticacion.consultaDe(sesion).isEmpty());

            assertFalse(
                    esVisibleEnNavegador(opcionCu08()));

            opcionCu08().doClick(0);

            assertFalse(
                    esVisibleEnNavegador(vistaConsulta));

            assertEquals(0, entradas.get());

            assertEquals(0, consultas.get());

            assertEquals(0, vinculaciones.get());
        });
    }

    private void autenticar(Rol rol, String dni)
            throws Exception {

        rolEmitido.set(rol);

        CountDownLatch terminado = new CountDownLatch(1);

        edt(() -> {

            JTextField campoDni =
                    buscarComponentes(
                            vistaInicio, JTextField.class)
                            .stream()
                            .filter(campo ->
                                    !(campo instanceof JPasswordField))
                            .findFirst()
                            .orElseThrow();

            JPasswordField campoContrasena =
                    buscarComponentes(
                            vistaInicio, JPasswordField.class)
                            .getFirst();

            JButton boton =
                    buscarBotones(
                            vistaInicio, "Iniciar sesión")
                            .getFirst();

            boton.addPropertyChangeListener(
                    "enabled", evento -> {

                        if (Boolean.TRUE.equals(
                                evento.getNewValue())) {

                            terminado.countDown();
                        }
                    });

            campoDni.setText(dni);

            campoContrasena.setText("clave-sintetica");

            boton.doClick(0);
        });

        assertTrue(
                terminado.await(10, TimeUnit.SECONDS),
                "La autenticación no ha finalizado");

        edt(() -> {

            assertEquals(
                    rol,
                    autenticacion.getSesionActual()
                            .orElseThrow().rol());
        });
    }

    private void entrarCu08() throws Exception {

        edt(() -> {

            assertTrue(
                    esVisibleEnNavegador(opcionCu08()));

            opcionCu08().doClick(0);

            assertTrue(
                    esVisibleEnNavegador(vistaConsulta));
        });
    }

    private void consultarSolicitudesYEsperar()
            throws Exception {

        CountDownLatch terminado = new CountDownLatch(1);

        edt(() -> {

            JTable tabla = tablaSolicitudes();

            tabla.getModel().addTableModelListener(evento -> {

                if (tabla.getRowCount() == 1) {

                    terminado.countDown();
                }
            });

            botonConsultarSolicitudes().doClick(0);
        });

        assertTrue(
                terminado.await(10, TimeUnit.SECONDS),
                "No se han mostrado las solicitudes");

        edt(() -> {

            assertEquals(
                    1, tablaSolicitudes().getRowCount());

            assertTrue(
                    botonConsultarSolicitudes().isEnabled());
        });
    }

    private void cerrarSesionDesdePantalla()
            throws Exception {

        CountDownLatch terminado = new CountDownLatch(1);

        edt(() -> {

            JButton botonInicio =
                    buscarBotones(
                            vistaInicio, "Iniciar sesión")
                            .getFirst();

            botonInicio.addPropertyChangeListener(
                    "enabled", evento -> {

                        if (Boolean.TRUE.equals(
                                evento.getNewValue())) {

                            terminado.countDown();
                        }
                    });

            botonVisible(CERRAR).doClick(0);
        });

        assertTrue(
                terminado.await(10, TimeUnit.SECONDS),
                "No ha finalizado el cierre de sesión");

        edt(() -> {

            assertTrue(
                    autenticacion.getSesionActual().isEmpty());

            assertTrue(vistaInicio.isVisible());
        });
    }

    private void comprobarVistaLimpia() {

        assertAll(

                () -> assertEquals(
                        0, tablaSolicitudes().getRowCount()),

                () -> assertEquals(
                        0, tablaAgenda().getRowCount()),

                () -> assertEquals(
                        "", vistaConsulta.leerFecha()),

                () -> assertFalse(
                        botonConsultarSolicitudes().isEnabled()),

                () -> assertFalse(
                        buscarBotones(
                                vistaConsulta,
                                "Consultar agenda")
                                .getFirst().isEnabled()),

                () -> assertFalse(
                        buscarComponentes(
                                vistaConsulta,
                                JTextField.class)
                                .getFirst().isEnabled()));
    }

    private JButton opcionCu08() {

        return buscarBotones(
                navegador.getPanelPrincipal(),
                OPCION_CU08)
                .stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra la opción CU08"));
    }

    private JButton botonConsultarSolicitudes() {

        return buscarBotones(
                vistaConsulta,
                "Consultar solicitudes")
                .getFirst();
    }

    private JButton botonVisible(String texto) {

        return buscarBotones(
                navegador.getPanelPrincipal(), texto)
                .stream()
                .filter(this::esVisibleEnNavegador)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra el botón visible: "
                                + texto));
    }

    private JTable tablaSolicitudes() {

        return buscarTabla("Identificador");
    }

    private JTable tablaAgenda() {

        return buscarTabla("Hueco");
    }

    private JTable buscarTabla(String primeraColumna) {

        return buscarComponentes(
                vistaConsulta, JTable.class)
                .stream()
                .filter(tabla ->
                        tabla.getColumnCount() > 0)
                .filter(tabla ->
                        primeraColumna.equals(
                                tabla.getColumnName(0)))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No se encuentra la tabla: "
                                + primeraColumna));
    }

    /**
     * Comprueba la visibilidad efectiva dentro del navegador,
     * sin necesidad de crear un JFrame.
     */
    private boolean esVisibleEnNavegador(
            Component componente) {

        Component actual = componente;

        while (actual != null) {

            if (!actual.isVisible()) {

                return false;
            }

            if (actual == navegador.getPanelPrincipal()) {

                return true;
            }

            actual = actual.getParent();
        }

        return false;
    }

    private static List<JButton> buscarBotones(
            Component raiz, String texto) {

        return buscarComponentes(raiz, JButton.class)
                .stream()
                .filter(boton ->
                        texto.equals(boton.getText()))
                .toList();
    }

    private static <T extends Component>
            List<T> buscarComponentes(
                    Component raiz, Class<T> tipo) {

        List<T> encontrados = new ArrayList<>();

        if (tipo.isInstance(raiz)) {

            encontrados.add(tipo.cast(raiz));
        }

        if (raiz instanceof Container contenedor) {

            for (Component hijo :
                    contenedor.getComponents()) {

                encontrados.addAll(
                        buscarComponentes(hijo, tipo));
            }
        }

        return encontrados;
    }

    private static void edt(Runnable accion)
            throws Exception {

        SwingUtilities.invokeAndWait(accion);
    }
}
