package es.uclm.esi.iso2.cliente.configuracion;

import java.awt.Dimension;
import java.util.Objects;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionPacientes;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.Rol;

public class AplicacionCliente {

    private final AutenticacionSSO autenticacion;
    private final GestionPacientes gestionPacientes;
    private final GestionParametrosSistema gestionParametros;

    public AplicacionCliente(AutenticacionSSO autenticacion) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        this.gestionPacientes = null;
        this.gestionParametros = null;
    }

    public AplicacionCliente(AutenticacionSSO autenticacion, GestionPacientes gestionPacientes) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        this.gestionPacientes = Objects.requireNonNull(gestionPacientes, "gestionPacientes no puede ser nula");
        this.gestionParametros = null;
    }

    public AplicacionCliente(AutenticacionSSO autenticacion, GestionParametrosSistema gestionParametros) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        this.gestionPacientes = null;
        this.gestionParametros = Objects.requireNonNull(gestionParametros, "gestionParametros no puede ser nula");
    }

    public AplicacionCliente(
            AutenticacionSSO autenticacion,
            GestionPacientes gestionPacientes,
            GestionParametrosSistema gestionParametros) {
        this.autenticacion = Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        this.gestionPacientes = Objects.requireNonNull(gestionPacientes, "gestionPacientes no puede ser nula");
        this.gestionParametros = Objects.requireNonNull(gestionParametros, "gestionParametros no puede ser nula");
    }

    public void iniciar() {
        SwingUtilities.invokeLater(this::crearYMostrarVentana);
    }

    private void crearYMostrarVentana() {
        VistaInicioSesion vistaInicioSesion = new VistaInicioSesion();
        NavegadorAplicacion navegador = new NavegadorAplicacion(vistaInicioSesion);
        ControladorAutenticacion controlador =
                new ControladorAutenticacion(autenticacion, vistaInicioSesion, navegador);
        if (gestionPacientes != null) {
            VistaGestionPacientes vistaPacientes = new VistaGestionPacientes();
            ControladorGestionPacientes controladorPacientes =
                    new ControladorGestionPacientes(vistaPacientes, gestionPacientes, controlador::getSesionActual);
            navegador.registrarGestionPacientes(vistaPacientes,
                    () -> controlador.getSesionActual().map(SesionUsuario::rol).orElse(null) == Rol.ADMINISTRATIVO,
                    controladorPacientes::activar, controladorPacientes::desactivar);
        }
        if (gestionParametros != null) {
            VistaConfiguracionParametros vistaParametros = new VistaConfiguracionParametros();
            ControladorConfiguracionParametros controladorParametros =
                    new ControladorConfiguracionParametros(
                            vistaParametros, gestionParametros, controlador::getSesionActual);
            navegador.registrarConfiguracionParametros(vistaParametros,
                    () -> controlador.getSesionActual().map(SesionUsuario::rol).orElse(null) == Rol.ADMINISTRADOR,
                    controladorParametros::activar, controladorParametros::desactivar);
        }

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