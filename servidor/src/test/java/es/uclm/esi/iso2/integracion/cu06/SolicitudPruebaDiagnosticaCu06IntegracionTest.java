package es.uclm.esi.iso2.integracion.cu06;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorSolicitudesMedico;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.DatosSolicitudPruebaDto;
import es.uclm.esi.iso2.contratos.PrioridadDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.modelo.SolicitudPrueba;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

class SolicitudPruebaDiagnosticaCu06IntegracionTest {

    private static final long LIMITE_SEGUNDOS = 5;
    private static final String MEDICO_PRUEBA = "MED-PRUEBA";
    private static final IdentidadMedico IDENTIDAD_VALIDA = () -> Optional.of(MEDICO_PRUEBA);
    private static final String ABRIR = "Solicitar prueba diagnóstica";
    private static final String REGISTRAR = "Registrar solicitud";
    private static final String ESTADO_INICIAL = "PENDIENTE_CITACION";
    private static final String ERROR_VALIDACION = "La solicitud fue rechazada. Revise los datos introducidos.";
    private static final String ERROR_TECNICO =
            "No se pudo confirmar el registro. Compruebe el resultado antes de volver a enviar la solicitud.";
    private static final DatosSolicitudPruebaDto FORMULARIO_BASE = entrada("12345678A", "RX-TORAX", PrioridadDto.ORDINARIO);
    private static final DatosSolicitudPruebaDto FORMULARIO_VACIO = new DatosSolicitudPruebaDto("", "", "", "", null);

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "INT-01, 12345678A, RX-TORAX, URGENTE",
        "INT-02, 87654321B, TAC-CRANEAL, PREFERENTE",
        "INT-03, 12345678A, TAC-CRANEAL, ORDINARIO",
        "INT-04, 87654321B, TAC-CRANEAL, URGENTE",
        "INT-05, 12345678A, RX-TORAX, PREFERENTE",
        "INT-06, 87654321B, RX-TORAX, ORDINARIO"
    })
    void registraYConfirmaSolicitudDesdeElLogin(String caso, String dni, String codigo, PrioridadDto prioridad)
            throws Exception {
        var entorno = abrirConSesionMedica(IDENTIDAD_VALIDA);
        var datos = entrada(dni, codigo, prioridad);

        entorno.enviar(datos);

        assertEquals(1, entorno.repositorio.intentosGuardar.get(), caso);
        assertEquals(1, entorno.consultasIdentidad.get(), caso);
        var guardadas = entorno.repositorio.consultarPorMedico(MEDICO_PRUEBA);
        assertEquals(1, guardadas.size(), caso);
        var guardada = guardadas.getFirst();
        assertEquals(datos, datosGuardados(guardada), caso);
        assertEquals(MEDICO_PRUEBA, guardada.getIdMedico(), caso);
        assertNotNull(guardada.getIdSolicitud(), caso);
        assertFalse(guardada.getIdSolicitud().isBlank(), caso);
        assertEquals(ESTADO_INICIAL, guardada.getEstado(), caso);
        entorno.comprobarSolicitudesAnteriores();
        entorno.comprobarFormularioRestaurado(FORMULARIO_VACIO,
                "Solicitud registrada: " + guardada.getIdSolicitud() + "\nEstado: " + ESTADO_INICIAL);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"INT-07, false", "INT-08, true"})
    void restringeAccesoSinSesionMedicaValida(String caso, boolean autenticarPaciente) throws Exception {
        var entorno = enEdt(() -> new Entorno(IDENTIDAD_VALIDA));
        if (autenticarPaciente) {
            entorno.autenticar("12345678A", "paciente123", Rol.PACIENTE);
        }

        enEdt(() -> {
            if (autenticarPaciente) {
                assertFalse(componentes(entorno.tarjetaVisible()).anyMatch(componente ->
                        componente instanceof JButton boton && ABRIR.equals(boton.getText())));
            } else {
                assertTrue(entorno.autenticacion.getSesionActual().isEmpty());
                assertTrue(entorno.navegador.mostrarVistaSegunRol(Rol.MEDICO));
            }
            JPanel destino = entorno.tarjetaVisible();
            boton(entorno.navegador.getPanelPrincipal(), ABRIR).doClick(0);
            assertSame(destino, entorno.tarjetaVisible(), caso);
            assertFalse(componentes(destino).anyMatch(entorno.vista::equals), caso);
        });
        assertEquals(0, entorno.consultasIdentidad.get(), caso);
        entorno.comprobarSinAlta();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"INT-09, 00000000T, RX-TORAX", "INT-10, 12345678A, PRUEBA-NO-EXISTE"})
    void conservaFormularioSiPacienteOTipoNoExisten(String caso, String dni, String codigo) throws Exception {
        var entorno = abrirConSesionMedica(IDENTIDAD_VALIDA);
        var datos = entrada(dni, codigo, PrioridadDto.ORDINARIO);

        entorno.enviar(datos);

        assertEquals(1, entorno.consultasIdentidad.get(), caso);
        entorno.comprobarFormularioRestaurado(datos, ERROR_VALIDACION);
        entorno.comprobarSinAlta();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"INT-11, false", "INT-12, true"})
    void conservaFormularioAnteRechazoDeIdentidad(String caso, boolean denegada) throws Exception {
        IdentidadMedico identidad = denegada ? () -> {
            throw new IllegalStateException("El médico no está autorizado para registrar solicitudes.");
        } : Optional::empty;
        var entorno = abrirConSesionMedica(identidad);

        entorno.enviar(FORMULARIO_BASE);

        assertEquals(1, entorno.consultasIdentidad.get(), caso);
        entorno.comprobarFormularioRestaurado(FORMULARIO_BASE, ERROR_TECNICO);
        entorno.comprobarSinAlta();
    }

    @Test
    void conservaFormularioAnteFalloDelRepositorio() throws Exception {
        var entorno = abrirConSesionMedica(IDENTIDAD_VALIDA);
        entorno.repositorio.setSimularFallo(true);

        entorno.enviar(FORMULARIO_BASE);

        assertEquals(1, entorno.consultasIdentidad.get(), "INT-13");
        entorno.comprobarFormularioRestaurado(FORMULARIO_BASE, ERROR_TECNICO);
        entorno.repositorio.setSimularFallo(false);
        entorno.comprobarSinAlta();
    }

    private static Entorno abrirConSesionMedica(IdentidadMedico identidad) throws Exception {
        var entorno = enEdt(() -> new Entorno(identidad));
        entorno.autenticar("87654321B", "medico123", Rol.MEDICO);
        enEdt(() -> {
            var areaMedica = entorno.tarjetaVisible();
            assertFalse(componentes(areaMedica).anyMatch(entorno.vista::equals));
            boton(areaMedica, ABRIR).doClick(0);
            assertTrue(componentes(entorno.tarjetaVisible()).anyMatch(entorno.vista::equals));
        });
        return entorno;
    }

    private static DatosSolicitudPruebaDto entrada(String dni, String codigo, PrioridadDto prioridad) {
        return new DatosSolicitudPruebaDto(dni, codigo, "Indicación de prueba", "Justificación de prueba", prioridad);
    }

    private static DatosSolicitudPruebaDto datosGuardados(SolicitudPrueba solicitud) {
        return new DatosSolicitudPruebaDto(solicitud.getDniPaciente(), solicitud.getCodigoTipoPrueba(),
                solicitud.getIndicacionClinica(), solicitud.getJustificacion(),
                PrioridadDto.valueOf(solicitud.getPrioridad().name()));
    }

    private static void ejecutarYEsperar(Callable<JButton> prepararBoton) throws Exception {
        var restaurado = new CompletableFuture<Boolean>();
        enEdt(() -> {
            JButton boton = prepararBoton.call();
            boton.addPropertyChangeListener("enabled", evento -> {
                if (Boolean.TRUE.equals(evento.getNewValue())) {
                    restaurado.complete(SwingUtilities.isEventDispatchThread());
                }
            });
            boton.doClick(0);
            assertFalse(boton.isEnabled(), "La operación debe bloquear su botón hasta finalizar");
            return null;
        });
        assertTrue(restaurado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS),
                "La operación debe restaurar los controles en el EDT");
    }

    private static void enEdt(Runnable tarea) throws Exception {
        enEdt(() -> {
            tarea.run();
            return null;
        });
    }

    private static <T> T enEdt(Callable<T> tarea) throws Exception {
        var resultado = new FutureTask<>(tarea);
        SwingUtilities.invokeLater(resultado);
        try {
            return resultado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS);
        } catch (ExecutionException excepcion) {
            if (excepcion.getCause() instanceof AssertionError fallo) {
                throw fallo;
            }
            throw excepcion;
        } finally {
            resultado.cancel(false);
        }
    }

    private static Stream<Component> componentes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(componente -> componente instanceof Container hijo
                ? Stream.concat(Stream.of(componente), componentes(hijo)) : Stream.of(componente));
    }

    private static JButton boton(Container panel, String texto) {
        return componentes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText())).findFirst().orElseThrow();
    }

    private static <T extends Component> T campo(Container panel, String texto, Class<T> tipo) {
        return componentes(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText()))
                .map(etiqueta -> tipo.cast(etiqueta.getLabelFor())).findFirst().orElseThrow();
    }

    private record Registro(String id, String medico, DatosSolicitudPruebaDto datos, LocalDateTime fecha, String estado) {
        Registro(SolicitudPrueba solicitud) {
            this(solicitud.getIdSolicitud(), solicitud.getIdMedico(), datosGuardados(solicitud),
                    solicitud.getFechaSolicitud(), solicitud.getEstado());
        }
    }

    private static final class RepositorioConRegistro extends RepositorioSolicitudesMock {
        private final AtomicInteger intentosGuardar = new AtomicInteger();

        @Override
        public SolicitudPrueba guardar(SolicitudPrueba solicitud) {
            intentosGuardar.incrementAndGet();
            return super.guardar(solicitud);
        }
    }

    private static final class Entorno {
        private final VistaInicioSesion inicio = new VistaInicioSesion();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
        private final ControladorAutenticacion autenticacion =
                new ControladorAutenticacion(new AutenticacionSSOService(new ProveedorSSOMock()), inicio, navegador);
        private final VistaSolicitudPruebaDiagnostica vista = new VistaSolicitudPruebaDiagnostica();
        private final RepositorioConRegistro repositorio = new RepositorioConRegistro();
        private final List<Registro> iniciales = solicitudesAnteriores();
        private final AtomicInteger consultasIdentidad = new AtomicInteger();
        private final JTextField dni = campo(vista, "DNI del paciente", JTextField.class);
        private final JTextField codigo = campo(vista, "Código del tipo de prueba", JTextField.class);
        private final JTextArea indicacion = campo(vista, "Indicación clínica", JTextArea.class);
        private final JTextArea justificacion = campo(vista, "Justificación", JTextArea.class);

        Entorno(IdentidadMedico identidad) {
            var adaptador = new SolicitudPruebaDiagnosticaAdaptador(new ServicioSolicitudesMedico(repositorio), () -> {
                consultasIdentidad.incrementAndGet();
                return identidad.obtenerIdMedicoAutenticado();
            });
            var controlador = new ControladorSolicitudesMedico(vista, adaptador, autenticacion::getSesionActual);
            controlador.iniciar();
            navegador.registrarSolicitudPruebaDiagnostica(vista,
                    () -> autenticacion.getSesionActual().map(SesionUsuario::rol).orElse(null) == Rol.MEDICO,
                    controlador::activar, controlador::desactivar);
            autenticacion.iniciar();
        }

        void autenticar(String dniUsuario, String clave, Rol rol) throws Exception {
            ejecutarYEsperar(() -> {
                assertSame(inicio, tarjetaVisible());
                assertTrue(autenticacion.getSesionActual().isEmpty());
                componentes(inicio).filter(c -> c.getClass() == JTextField.class).map(JTextField.class::cast)
                        .findFirst().orElseThrow().setText(dniUsuario);
                componentes(inicio).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                        .findFirst().orElseThrow().setText(clave);
                return boton(inicio, "Iniciar sesión");
            });
            enEdt(() -> {
                assertEquals(rol, autenticacion.getSesionActual().orElseThrow().rol());
                assertTrue(componentes(tarjetaVisible()).anyMatch(componente -> componente instanceof JLabel etiqueta
                        && ("Área inicial: " + rol.name()).equals(etiqueta.getText())));
            });
        }

        void enviar(DatosSolicitudPruebaDto datos) throws Exception {
            ejecutarYEsperar(() -> {
                assertTrue(componentes(tarjetaVisible()).anyMatch(vista::equals));
                dni.setText(datos.dniPaciente());
                codigo.setText(datos.codigoTipoPrueba());
                indicacion.setText(datos.indicacionClinica());
                justificacion.setText(datos.justificacion());
                prioridades().filter(opcion -> datos.prioridad().name().equals(opcion.getText()))
                        .findFirst().orElseThrow().doClick(0);
                return boton(vista, REGISTRAR);
            });
        }

        void comprobarFormularioRestaurado(DatosSolicitudPruebaDto esperado, String mensaje) throws Exception {
            enEdt(() -> {
                assertEquals(esperado, new DatosSolicitudPruebaDto(
                        vista.getDniPacienteIntroducido(), vista.getCodigoTipoPruebaIntroducido(),
                        vista.getIndicacionClinicaIntroducida(), vista.getJustificacionIntroducida(),
                        vista.getPrioridadSeleccionada()));
                assertTrue(Stream.of(dni, codigo, indicacion, justificacion).allMatch(Component::isEnabled));
                assertTrue(prioridades().allMatch(Component::isEnabled));
                assertTrue(boton(vista, REGISTRAR).isEnabled());
                assertTrue(boton(vista, "Limpiar").isEnabled());
                var texto = componentes(vista).filter(JTextArea.class::isInstance).map(JTextArea.class::cast)
                        .filter(area -> !area.isEditable()).findFirst().orElseThrow();
                assertEquals(mensaje, texto.getText());
            });
        }

        void comprobarSinAlta() {
            assertEquals(0, repositorio.intentosGuardar.get());
            assertTrue(repositorio.consultarPorMedico(MEDICO_PRUEBA).isEmpty());
            comprobarSolicitudesAnteriores();
        }

        void comprobarSolicitudesAnteriores() {
            assertEquals(iniciales, solicitudesAnteriores());
        }

        private List<Registro> solicitudesAnteriores() {
            return Stream.of("MED-001", "MED-002").flatMap(medico -> repositorio.consultarPorMedico(medico).stream())
                    .map(Registro::new).toList();
        }

        private Stream<JRadioButton> prioridades() {
            return componentes(vista).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast);
        }

        JPanel tarjetaVisible() {
            var tarjetas = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                    .filter(Component::isVisible).toList();
            assertEquals(1, tarjetas.size());
            return assertInstanceOf(JPanel.class, tarjetas.getFirst());
        }
    }
}
