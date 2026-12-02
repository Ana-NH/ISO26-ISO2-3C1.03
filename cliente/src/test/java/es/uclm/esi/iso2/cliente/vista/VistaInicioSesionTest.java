package es.uclm.esi.iso2.cliente.vista;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(5)
class VistaInicioSesionTest {

    @Test
    void cpc39RecogeLasCredenciales() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            componente(vista, JTextField.class).setText(" 12345678Z ");
            componente(vista, JPasswordField.class).setText(" clave ");
            assertEquals(" 12345678Z ", vista.getDniIntroducido());
            assertArrayEquals(" clave ".toCharArray(), vista.getContrasenaIntroducida());
        });
    }

    @Test
    void cpc40LimpiaElCampoDeContrasena() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            componente(vista, JPasswordField.class).setText("clave");
            vista.limpiarContrasena();
            assertArrayEquals(new char[0], vista.getContrasenaIntroducida());
        });
    }

    @Test
    void cpc41MuestraCadaTipoDeMensaje() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            JTextArea mensaje = componente(vista, JTextArea.class);
            vista.mostrarErrorValidacion("Campos obligatorios");
            assertEquals("Campos obligatorios", mensaje.getText());
            vista.mostrarErrorAutenticacion("Credenciales incorrectas");
            assertEquals("Credenciales incorrectas", mensaje.getText());
            vista.mostrarErrorTecnico("Servicio no disponible");
            assertEquals("Servicio no disponible", mensaje.getText());
            vista.establecerAutenticacionEnCurso(true);
            assertEquals("Validando credenciales...", mensaje.getText());
        });
    }

    @Test
    void cpc42LimpiaElMensaje() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            vista.mostrarErrorValidacion("Campos obligatorios");
            vista.limpiarMensaje();
            assertEquals("", componente(vista, JTextArea.class).getText());
        });
    }

    @Test
    void cpc43CambiaLaHabilitacionDelFormulario() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            var dni = componente(vista, JTextField.class);
            var contrasena = componente(vista, JPasswordField.class);
            var boton = componente(vista, JButton.class);
            vista.establecerAutenticacionEnCurso(true);
            assertAll(() -> assertFalse(dni.isEnabled()), () -> assertFalse(contrasena.isEnabled()),
                    () -> assertFalse(boton.isEnabled()));
            vista.establecerAutenticacionEnCurso(false);
            assertAll(() -> assertTrue(dni.isEnabled()), () -> assertTrue(contrasena.isEnabled()),
                    () -> assertTrue(boton.isEnabled()));
        });
    }

    @Test
    void cpc44AjustaMensajesLargosYConservaSuContenido() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            String texto = "No se ha podido completar la autenticación. ".repeat(20);
            vista.mostrarErrorTecnico(texto);
            var panel = componente(vista, JScrollPane.class);
            var area = assertInstanceOf(JTextArea.class, panel.getViewport().getView());
            assertTrue(area.getLineWrap());
            assertTrue(area.getWrapStyleWord());
            assertEquals(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, panel.getVerticalScrollBarPolicy());
            assertEquals(texto, area.getAccessibleContext().getAccessibleEditableText()
                    .getTextRange(0, area.getDocument().getLength()));
        });
    }

    private static <T extends Component> T componente(Container panel, Class<T> tipo) {
        return descendientes(panel).filter(c -> c.getClass() == tipo)
                .map(tipo::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> descendientes(Container panel) {
        return Arrays.stream(panel.getComponents()).flatMap(c -> c instanceof Container hijo
                ? Stream.concat(Stream.of(c), descendientes(hijo)) : Stream.of(c));
    }
}
