package es.uclm.esi.iso2.cliente.navegacion;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.Arrays;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

@Timeout(5)
class NavegadorAplicacionTest {

    @Test
    void cpc32MuestraElInicioAlConstruirse() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(vista);
            assertSame(vista, tarjetaVisible(navegador));
        });
    }

    @ParameterizedTest(name = "{0} - {1}")
    @CsvSource({"CPC33,PACIENTE", "CPC34,MEDICO", "CPC35,ADMINISTRATIVO", "CPC36,ADMINISTRADOR"})
    void muestraElDestinoDelRol(String caso, Rol rol) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            assertTrue(navegador.mostrarVistaSegunRol(rol), caso);
            JPanel tarjeta = assertInstanceOf(JPanel.class, tarjetaVisible(navegador));
            BorderLayout layout = assertInstanceOf(BorderLayout.class, tarjeta.getLayout());
            JLabel titulo = assertInstanceOf(JLabel.class, layout.getLayoutComponent(BorderLayout.CENTER));
            assertEquals("Área inicial: " + rol.name(), titulo.getText(), caso);
        });
    }

    @Test
    void cpc37ConservaLaTarjetaAnteRolNulo() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var navegador = new NavegadorAplicacion(new VistaInicioSesion());
            assertTrue(navegador.mostrarVistaSegunRol(Rol.MEDICO));
            Component anterior = tarjetaVisible(navegador);
            assertFalse(navegador.mostrarVistaSegunRol(null));
            assertSame(anterior, tarjetaVisible(navegador));
        });
    }

    @Test
    void cpc38VuelveAlFormulario() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var vista = new VistaInicioSesion();
            var navegador = new NavegadorAplicacion(vista);
            assertTrue(navegador.mostrarVistaSegunRol(Rol.PACIENTE));
            assertNotSame(vista, tarjetaVisible(navegador));
            navegador.mostrarInicioSesion();
            assertSame(vista, tarjetaVisible(navegador));
        });
    }

    private static Component tarjetaVisible(NavegadorAplicacion navegador) {
        var visibles = Arrays.stream(navegador.getPanelPrincipal().getComponents())
                .filter(Component::isVisible).toList();
        assertEquals(1, visibles.size());
        return visibles.getFirst();
    }
}
