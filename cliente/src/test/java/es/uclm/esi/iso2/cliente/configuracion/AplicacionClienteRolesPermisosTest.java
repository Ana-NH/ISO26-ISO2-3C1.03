package es.uclm.esi.iso2.cliente.configuracion;

import static es.uclm.esi.iso2.cliente.configuracion.EntornoCu18.*;
import static es.uclm.esi.iso2.contratos.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.swing.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Element;
import es.uclm.esi.iso2.contratos.*;

class AplicacionClienteRolesPermisosTest {
    private static final String MENU = "Gestionar roles y permisos";

    static Stream<Arguments> navegacion() throws IOException { return filas("N"); }

    @ParameterizedTest(name = "{0}")
    @MethodSource("navegacion")
    void menu(String id, String montaje, String rol, String accion) {
        comprobarMenu(montaje, Rol.valueOf(rol.toUpperCase(Locale.ROOT)), accion.equals("intentarEntrada"));
    }

    private static void comprobarMenu(String montaje, Rol rol, boolean abrir) {
        var vinculaciones = new AtomicInteger();
        var consultas = new AtomicInteger();
        var servicio = new Contrato();
        servicio.leerUsuarios = () -> {
            consultas.incrementAndGet();
            return servicio.usuarios;
        };
        GestionSesiones sesiones = new GestionSesiones() {
            @Override public Optional<SesionAutenticadaDto> abrirSesion(String dni, String clave) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                return Optional.of(new SesionAutenticadaDto("referencia-prueba", rol));
            }
            @Override public void cerrarSesion(String referencia) { assertEquals("referencia-prueba", referencia); }
        };
        AplicacionCliente app = switch (montaje) {
            case "protegidoCU18" -> AplicacionCliente.conRolesPermisos(sesiones, referencia -> {
                assertEquals("referencia-prueba", referencia);
                vinculaciones.incrementAndGet();
                return servicio;
            });
            case "protegidoLegado" -> AplicacionCliente.conNotificacionesPaciente(sesiones, referencia -> notificaciones());
            case "ssoLegado" -> new AplicacionCliente((dni, clave) -> rol);
            default -> throw new AssertionError(montaje);
        };
        JPanel panel = leerEdt(() -> app.crearNavegador().getPanelPrincipal());
        edt(() -> {
            componentes(panel, JTextField.class, true).getFirst().setText("sintetico");
            componentes(panel, JPasswordField.class, true).getFirst().setText("prueba");
        });
        click(panel, "Iniciar sesión");
        esperar(() -> componentes(panel, JLabel.class, true).stream().anyMatch(etiqueta -> ("Área inicial: " + rol.name()).equals(etiqueta.getText())));
        boolean disponible = montaje.equals("protegidoCU18") && rol == ADMINISTRADOR;
        edt(() -> assertEquals(disponible, boton(panel, MENU) != null));
        assertEquals(disponible ? 1 : 0, vinculaciones.get());
        assertEquals(0, consultas.get());
        if (abrir) {
            click(panel, MENU);
            esperar(() -> consultas.get() == 1 && !componentes(panel, JTabbedPane.class, true).isEmpty());
            assertEquals(2, leerEdt(() -> componentes(panel, JTabbedPane.class, true).getFirst().getTabCount()));
        }
        if (!montaje.equals("ssoLegado")) {
            click(panel, "Cerrar sesión");
            esperar(() -> boton(panel, "Iniciar sesión") != null);
        }
    }

    private static NotificacionesPaciente notificaciones() {
        return new NotificacionesPaciente() {
            @Override public java.util.List<NotificacionDto> consultarNotificaciones() { return java.util.List.of(); }
            @Override public java.util.List<NotificacionDto> consultarNotificacionesNoLeidas() { return java.util.List.of(); }
            @Override public boolean marcarComoLeida(String id) { return false; }
        };
    }

    @Test
    @DisplayName("NAV-02")
    void preservarMontajesYDependencias() throws Exception {
        comprobarMenu("ssoLegado", ADMINISTRADOR, false);
        comprobarMenu("protegidoLegado", PACIENTE, false);
        comprobarMenu("protegidoCU18", ADMINISTRADOR, true);
        Path raiz = Files.isRegularFile(Path.of("cliente/pom.xml")) ? Path.of(".") : Path.of("..");
        assertFalse(dependencias(raiz.resolve("cliente/pom.xml")).anyMatch(e ->
                "servidor".equals(campo(e, "artifactId"))));
        assertTrue(dependencias(raiz.resolve("servidor/pom.xml")).anyMatch(e ->
                "cliente".equals(campo(e, "artifactId")) && "test".equals(campo(e, "scope"))));
    }

    private static Stream<Element> dependencias(Path pom) throws Exception {
        var fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        try (InputStream entrada = Files.newInputStream(pom)) {
            var nodos = fabrica.newDocumentBuilder().parse(entrada).getElementsByTagName("dependency");
            return java.util.stream.IntStream.range(0, nodos.getLength()).mapToObj(i -> (Element) nodos.item(i));
        }
    }

    private static String campo(Element e, String nombre) {
        var nodos = e.getElementsByTagName(nombre);
        return nodos.getLength() == 0 ? "" : nodos.item(0).getTextContent();
    }
}
