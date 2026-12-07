package es.uclm.esi.iso2.integracion.cu12;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionPacientes;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.DatosPacienteDto;
import es.uclm.esi.iso2.contratos.PacienteDto;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.modelo.Paciente;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;

class GestionPacientesCu12IntegracionTest {

    private static final long LIMITE_SEGUNDOS = 5;
    private static final String DNI = "TEST001";
    private static final DatosPacienteDto INICIALES =
            new DatosPacienteDto("Ana", "Prueba Uno", LocalDate.of(1990, 5, 14), "600000001", "ana@example.test");
    private static final DatosPacienteDto NUEVOS =
            new DatosPacienteDto("Bea", "Prueba Dos", LocalDate.of(2000, 2, 29), "600000002", "bea@example.test");
    private static final List<String> ETIQUETAS =
            List.of("DNI", "Nombre", "Apellidos", "Nacimiento (AAAA-MM-DD)", "Teléfono", "Correo electrónico");
    private static final List<String> VALORES_NUEVOS = valores(DNI, NUEVOS);
    private static final String MATRIZ_ALTA = """
            VVVVVVI VEEEEEA VBBBBBD VVVFEED VVVIBBA EEEFVB-
            EBBIEV- BEEVBV- BBBEVE- VVEBEEI EVVEBE- VEVBVVA
            VEEIVVD VEBVEBI VBVFBVI BVBFEB- VBEVVEA BVVIVE-
            VVVEVVI VVVEVBD VVBFVVA VVVVVVD VVVIVVI EVVVVV-
            EVVBVV- BVVBVV- VVVVVVA
            """;

    @Test
    @DisplayName("INT-01")
    void recorreConsultaAltaModificacionBajaYConsultaFinal() throws Exception {
        var entorno = abrirComoAdministrativo('I', JOptionPane.YES_OPTION);

        entorno.consultar();
        enEdt(() -> {
            assertEquals("TEST001", entorno.vista.leerDniBusqueda());
            assertEquals("", entorno.vista.leerFormulario().dni());
            assertTrue(entorno.mensaje().contains("No se encontró"));
            assertFalse(boton(entorno.vista, "Guardar cambios").isEnabled());
            assertFalse(boton(entorno.vista, "Dar de baja").isEnabled());
        });

        entorno.alta(valores(DNI, INICIALES));
        comprobarFicha(entorno, INICIALES, true, "Paciente dado de alta.");
        assertEquals(Optional.of(new PacienteDto(DNI, INICIALES, true)), entorno.adaptador.consultarPaciente(DNI));

        entorno.consultar();
        comprobarFicha(entorno, INICIALES, true, "Paciente encontrado.");

        entorno.modificar(NUEVOS);
        comprobarFicha(entorno, NUEVOS, true, "Cambios guardados.");

        entorno.baja();
        comprobarFicha(entorno, NUEVOS, false, "Paciente dado de baja.");
        enEdt(() -> assertEquals(List.of(DNI), entorno.confirmaciones));

        entorno.consultar();
        comprobarFicha(entorno, NUEVOS, false, "Paciente encontrado.");
        assertEquals(Optional.of(new PacienteDto(DNI, NUEVOS, false)), entorno.adaptador.consultarPaciente(DNI));
    }

    @ParameterizedTest(name = "INT-02 estado inicial={0}")
    @ValueSource(chars = {'A', 'D'})
    void rechazaDuplicadosSinSobrescribirPacientes(char estado) throws Exception {
        var entorno = abrirComoAdministrativo(estado, JOptionPane.YES_OPTION);
        var original = entorno.adaptador.consultarPaciente(DNI);

        entorno.alta(VALORES_NUEVOS);

        enEdt(() -> {
            assertTrue(entorno.mensaje().contains("El alta fue rechazada"));
            assertEquals(VALORES_NUEVOS, entorno.valoresVisibles());
            assertTrue(boton(entorno.vista, "Guardar alta").isEnabled());
        });
        assertEquals(List.of(new Alta(DNI, NUEVOS)), entorno.servicio.altas);
        assertEquals(original, entorno.adaptador.consultarPaciente(DNI));
    }

    @ParameterizedTest(name = "INT-03 rol={2}")
    @CsvSource({"12345678A,paciente123,PACIENTE", "87654321B,medico123,MEDICO",
            "44332211D,administrador123,ADMINISTRADOR"})
    void restringeElAccesoGraficoPorRol(String dni, String clave, Rol rol) throws Exception {
        var entorno = enEdt(() -> new Entorno('I', JOptionPane.YES_OPTION));

        entorno.autenticar(dni, clave, rol);

        enEdt(() -> {
            JPanel destino = entorno.tarjetaVisible();
            assertTrue(componentes(destino).anyMatch(componente ->
                    componente instanceof JLabel etiqueta && ("Área inicial: " + rol).equals(etiqueta.getText())));
            assertFalse(componentes(destino).anyMatch(componente ->
                    componente instanceof JButton boton && "Gestionar pacientes".equals(boton.getText())));
            boton(entorno.navegador.getPanelPrincipal(), "Gestionar pacientes").doClick(0);
            assertSame(destino, entorno.tarjetaVisible());
        });
    }

    @ParameterizedTest(name = "INT-04 respuesta={0}")
    @ValueSource(ints = {JOptionPane.NO_OPTION, JOptionPane.CLOSED_OPTION})
    void conservaPacienteActivoAlCancelarBaja(int respuesta) throws Exception {
        var entorno = abrirComoAdministrativo('A', respuesta);
        entorno.consultar();

        entorno.baja();

        comprobarFicha(entorno, INICIALES, true, "Paciente encontrado.");
        enEdt(() -> assertEquals(List.of(DNI), entorno.confirmaciones));
        entorno.consultar();
        comprobarFicha(entorno, INICIALES, true, "Paciente encontrado.");
        assertEquals(Optional.of(new PacienteDto(DNI, INICIALES, true)), entorno.adaptador.consultarPaciente(DNI));
    }

    @Test
    @DisplayName("INT-05")
    void rechazaEdicionDeFichaDadaDeBajaEnServidor() throws Exception {
        var entorno = abrirComoAdministrativo('A', JOptionPane.YES_OPTION);
        entorno.consultar();
        entorno.adaptador.darBajaPaciente(DNI);

        entorno.modificar(NUEVOS);

        enEdt(() -> {
            assertTrue(entorno.mensaje().contains("La modificación fue rechazada"));
            assertEquals(VALORES_NUEVOS, entorno.valoresVisibles());
            assertTrue(boton(entorno.vista, "Consultar").isEnabled());
        });
        entorno.consultar();
        comprobarFicha(entorno, INICIALES, false, "Paciente encontrado.");
        assertEquals(Optional.of(new PacienteDto(DNI, INICIALES, false)), entorno.adaptador.consultarPaciente(DNI));
    }

    @ParameterizedTest(name = "INT-06 nueva sesión={0}")
    @ValueSource(booleans = {false, true})
    void limpiaDatosAlNavegarYAlReautenticar(boolean nuevaSesion) throws Exception {
        var entorno = abrirComoAdministrativo('A', JOptionPane.YES_OPTION);
        entorno.consultar();
        var sesionAnterior = enEdt(() -> entorno.autenticacion.getSesionActual().orElseThrow());

        enEdt(() -> {
            if (nuevaSesion) {
                entorno.navegador.mostrarInicioSesion();
                assertSame(entorno.inicio, entorno.tarjetaVisible());
            } else {
                boton(entorno.tarjetaVisible(), "Volver al área administrativa").doClick(0);
                assertTrue(boton(entorno.tarjetaVisible(), "Gestionar pacientes").isEnabled());
            }
            entorno.comprobarLimpieza();
        });
        if (nuevaSesion) {
            entorno.autenticarComoAdministrativo();
        }
        enEdt(() -> {
            var sesion = entorno.autenticacion.getSesionActual().orElseThrow();
            if (nuevaSesion) {
                assertNotSame(sesionAnterior, sesion);
            } else {
                assertSame(sesionAnterior, sesion);
            }
            assertEquals(Rol.ADMINISTRATIVO, sesion.rol());
        });

        entorno.abrir();
        enEdt(entorno::comprobarLimpieza);
        entorno.consultar();
        comprobarFicha(entorno, INICIALES, true, "Paciente encontrado.");
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("filasAlta")
    void verificaPairwiseAltaSwing(String caso, String fila) throws Exception {
        char estado = fila.charAt(6);
        var entorno = abrirComoAdministrativo(estado, JOptionPane.YES_OPTION);
        var original = entorno.adaptador.consultarPaciente(DNI);
        List<String> entradas = IntStream.range(0, ETIQUETAS.size())
                .mapToObj(indice -> valor(indice, fila.charAt(indice))).toList();

        entorno.alta(entradas);

        if (!fila.startsWith("VVVVVV")) {
            assertTrue(entorno.servicio.altas.isEmpty(), caso);
            enEdt(() -> {
                String mensaje = entradas.stream().anyMatch(String::isBlank) ? "Rellene todos" : "fecha válida";
                assertTrue(entorno.mensaje().contains(mensaje), caso);
                assertEquals(entradas, entorno.valoresVisibles());
                assertTrue(boton(entorno.vista, "Guardar alta").isEnabled());
            });
            assertEquals(original, entorno.adaptador.consultarPaciente(DNI));
        } else {
            assertEquals(List.of(new Alta(DNI, NUEVOS)), entorno.servicio.altas, caso);
            if (estado == 'I') {
                comprobarFicha(entorno, NUEVOS, true, "Paciente dado de alta.");
                assertEquals(Optional.of(new PacienteDto(DNI, NUEVOS, true)), entorno.adaptador.consultarPaciente(DNI));
            } else {
                enEdt(() -> {
                    assertTrue(entorno.mensaje().contains("El alta fue rechazada"), caso);
                    assertEquals(entradas, entorno.valoresVisibles());
                    assertTrue(boton(entorno.vista, "Guardar alta").isEnabled());
                });
                assertEquals(original, entorno.adaptador.consultarPaciente(DNI));
            }
        }
    }

    private static Stream<Arguments> filasAlta() {
        var filas = MATRIZ_ALTA.strip().split("\\s+");
        return IntStream.range(0, filas.length)
                .mapToObj(indice -> Arguments.of("PW-SA-%02d".formatted(indice + 1), filas[indice]));
    }

    private static String valor(int indice, char clase) {
        return switch (clase) {
            case 'V' -> VALORES_NUEVOS.get(indice);
            case 'E' -> "";
            case 'B' -> " ";
            case 'F' -> "29/02/2000";
            case 'I' -> "1900-02-29";
            default -> throw new IllegalArgumentException("Clase desconocida: " + clase);
        };
    }

    private static List<String> valores(String dni, DatosPacienteDto datos) {
        return List.of(dni, datos.nombre(), datos.apellidos(), datos.fechaNacimiento().toString(),
                datos.telefono(), datos.email());
    }

    private static Entorno abrirComoAdministrativo(char estado, int confirmacion) throws Exception {
        var entorno = enEdt(() -> new Entorno(estado, confirmacion));
        entorno.autenticarComoAdministrativo();
        entorno.abrir();
        return entorno;
    }

    private static void comprobarFicha(Entorno entorno, DatosPacienteDto datos, boolean activa, String mensaje)
            throws Exception {
        enEdt(() -> {
            assertEquals(valores(DNI, datos), entorno.valoresVisibles());
            assertEquals(mensaje, entorno.mensaje());
            assertEquals(activa ? "Activo" : "Dado de baja", ((JLabel) asociado(entorno.vista, "Estado")).getText());
            assertFalse(campo(entorno.vista, "DNI").isEditable());
            assertTrue(boton(entorno.vista, "Consultar").isEnabled());
            assertEquals(activa, boton(entorno.vista, "Guardar cambios").isEnabled());
            assertEquals(activa, boton(entorno.vista, "Dar de baja").isEnabled());
        });
    }

    private static void ejecutarYEsperar(Supplier<JButton> control, Runnable accion) throws Exception {
        var finalizado = new CompletableFuture<Boolean>();
        PropertyChangeListener listener = evento -> {
            if (Boolean.TRUE.equals(evento.getNewValue())) {
                finalizado.complete(SwingUtilities.isEventDispatchThread());
            }
        };
        JButton boton = enEdt(() -> {
            JButton observado = control.get();
            assertTrue(observado.isEnabled());
            observado.addPropertyChangeListener("enabled", listener);
            try {
                accion.run();
                if (observado.isEnabled()) {
                    finalizado.complete(true);
                }
                return observado;
            } catch (RuntimeException | AssertionError fallo) {
                observado.removePropertyChangeListener("enabled", listener);
                throw fallo;
            }
        });
        try {
            assertTrue(finalizado.get(LIMITE_SEGUNDOS, TimeUnit.SECONDS));
        } finally {
            enEdt(() -> boton.removePropertyChangeListener("enabled", listener));
        }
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

    private static JButton boton(Container panel, String texto) {
        return componentes(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> texto.equals(boton.getText())).findFirst().orElseThrow();
    }

    private static JTextField campo(Container panel, String etiqueta) {
        return JTextField.class.cast(asociado(panel, etiqueta));
    }

    private static Component asociado(Container panel, String texto) {
        return componentes(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText()))
                .map(JLabel::getLabelFor).findFirst().orElseThrow();
    }

    private static <T extends Component> T componente(Container panel, Class<T> tipo) {
        return componentes(panel).filter(candidato -> candidato.getClass() == tipo)
                .map(tipo::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> componentes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(candidato -> candidato instanceof Container hijo
                ? Stream.concat(Stream.of(candidato), componentes(hijo)) : Stream.of(candidato));
    }

    private record Alta(String dni, DatosPacienteDto datos) {
    }

    private static final class ServicioRegistrador extends GestionPacientesAdministrativoImpl {
        private final List<Alta> altas = new ArrayList<>();

        ServicioRegistrador(RepositorioPacientes repositorio) {
            super(repositorio);
        }

        @Override
        public Paciente darAltaPaciente(String dni, String nombre, String apellidos, LocalDate fecha,
                String telefono, String email) {
            assertFalse(SwingUtilities.isEventDispatchThread(), "El alta debe ejecutarse fuera del EDT");
            altas.add(new Alta(dni, new DatosPacienteDto(nombre, apellidos, fecha, telefono, email)));
            return super.darAltaPaciente(dni, nombre, apellidos, fecha, telefono, email);
        }
    }

    private static final class Entorno {
        private final VistaInicioSesion inicio = new VistaInicioSesion();
        private final NavegadorAplicacion navegador = new NavegadorAplicacion(inicio);
        private final ControladorAutenticacion autenticacion = new ControladorAutenticacion(
                new AutenticacionSSOService(new ProveedorSSOMock()), inicio, navegador);
        private final List<String> confirmaciones = new ArrayList<>();
        private final VistaGestionPacientes vista;
        private final ServicioRegistrador servicio;
        private final GestionPacientesAdaptador adaptador;

        Entorno(char estado, int respuesta) {
            var repositorio = new RepositorioPacientes();
            if (estado == 'A' || estado == 'D') {
                var preparacion = new GestionPacientesAdaptador(new GestionPacientesAdministrativoImpl(repositorio));
                preparacion.darAltaPaciente(DNI, INICIALES);
                if (estado == 'D') {
                    preparacion.darBajaPaciente(DNI);
                }
            }
            servicio = new ServicioRegistrador(repositorio);
            adaptador = new GestionPacientesAdaptador(servicio);
            vista = new VistaGestionPacientes((padre, dni) -> {
                assertTrue(SwingUtilities.isEventDispatchThread());
                confirmaciones.add(dni);
                return respuesta;
            });
            var gestion = new ControladorGestionPacientes(vista, adaptador, autenticacion::getSesionActual);
            navegador.registrarGestionPacientes(vista,
                    () -> autenticacion.getSesionActual().map(SesionUsuario::rol).orElse(null) == Rol.ADMINISTRATIVO,
                    gestion::activar, gestion::desactivar);
            autenticacion.iniciar();
        }

        void autenticarComoAdministrativo() throws Exception {
            autenticar("11223344C", "administrativo123", Rol.ADMINISTRATIVO);
        }

        void autenticar(String dni, String clave, Rol rol) throws Exception {
            ejecutarYEsperar(() -> boton(inicio, "Iniciar sesión"), () -> {
                componente(inicio, JTextField.class).setText(dni);
                componente(inicio, JPasswordField.class).setText(clave);
                boton(inicio, "Iniciar sesión").doClick(0);
            });
            enEdt(() -> assertEquals(rol, autenticacion.getSesionActual().orElseThrow().rol()));
        }

        void abrir() throws Exception {
            enEdt(() -> {
                boton(tarjetaVisible(), "Gestionar pacientes").doClick(0);
                assertTrue(componentes(tarjetaVisible()).anyMatch(vista::equals));
                assertTrue(boton(vista, "Consultar").isEnabled());
            });
        }

        void consultar() throws Exception {
            ejecutarYEsperar(() -> boton(vista, "Consultar"), () -> {
                campo(vista, "DNI de búsqueda").setText(DNI);
                boton(vista, "Consultar").doClick(0);
            });
        }

        void alta(List<String> entradas) throws Exception {
            ejecutarYEsperar(() -> boton(vista, "Consultar"), () -> {
                boton(vista, "Nueva alta").doClick(0);
                escribir(0, entradas);
                boton(vista, "Guardar alta").doClick(0);
            });
        }

        void modificar(DatosPacienteDto datos) throws Exception {
            ejecutarYEsperar(() -> boton(vista, "Consultar"), () -> {
                escribir(1, valores(DNI, datos));
                boton(vista, "Guardar cambios").doClick(0);
            });
        }

        void baja() throws Exception {
            ejecutarYEsperar(() -> boton(vista, "Consultar"), () -> boton(vista, "Dar de baja").doClick(0));
        }

        void escribir(int primerCampo, List<String> entradas) {
            for (int indice = primerCampo; indice < ETIQUETAS.size(); indice++) {
                campo(vista, ETIQUETAS.get(indice)).setText(entradas.get(indice));
            }
        }

        List<String> valoresVisibles() {
            return ETIQUETAS.stream().map(etiqueta -> campo(vista, etiqueta).getText()).toList();
        }

        String mensaje() {
            return componente(vista, JTextArea.class).getText();
        }

        void comprobarLimpieza() {
            assertEquals("", vista.leerDniBusqueda());
            assertTrue(valoresVisibles().stream().allMatch(String::isEmpty));
            assertEquals("", mensaje());
            assertEquals("—", ((JLabel) asociado(vista, "Estado")).getText());
        }

        JPanel tarjetaVisible() {
            var visibles = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                    .filter(Component::isVisible).toList();
            assertEquals(1, visibles.size());
            return assertInstanceOf(JPanel.class, visibles.getFirst());
        }
    }
}
