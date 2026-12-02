package es.uclm.esi.iso2.cliente.configuracion;

import java.awt.Dimension;
import java.util.Objects;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;

public class AplicacionCliente {

    private final AutenticacionSSO autenticacion;

    public AplicacionCliente(AutenticacionSSO autenticacion) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
    }

    public void iniciar() {
        SwingUtilities.invokeLater(this::crearYMostrarVentana);
    }

    private void crearYMostrarVentana() {
        VistaInicioSesion vistaInicioSesion = new VistaInicioSesion();
        NavegadorAplicacion navegador = new NavegadorAplicacion(vistaInicioSesion);
        ControladorAutenticacion controlador =
                new ControladorAutenticacion(autenticacion, vistaInicioSesion, navegador);

        JFrame ventana = new JFrame("Sistema de Radiodiagnóstico");
        ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        ventana.setContentPane(navegador.getPanelPrincipal());
        ventana.setMinimumSize(new Dimension(520, 390));

        controlador.iniciar();
        ventana.pack();
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}
