package es.uclm.esi.iso2.cliente.configuracion;

import java.awt.Dimension;
import java.util.Objects;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionIntegraciones;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionPacientes;
import es.uclm.esi.iso2.cliente.controlador.ControladorSolicitudesMedico;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.cliente.vista.VistaGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaGestionAgendas;
import es.uclm.esi.iso2.contratos.GestionAgendas;

public class AplicacionCliente {

        private final AutenticacionSSO autenticacion;
        private final GestionPacientes gestionPacientes;
        private final GestionParametrosSistema gestionParametros;
        private final SolicitudPruebaDiagnostica solicitudes;
        private final GestionIntegraciones gestionIntegraciones;
        private final GestionAgendas gestionAgendas;
        private final GestionCitasAdministrativas gestionCitas;

        public AplicacionCliente(AutenticacionSSO autenticacion) {
                this(exigirAutenticacion(autenticacion), null, null, null, null);
        }

        public AplicacionCliente(AutenticacionSSO autenticacion, GestionPacientes gestionPacientes) {
                this(exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(gestionPacientes, "gestionPacientes no puede ser nula"), null,
                                null, null);
        }

        public AplicacionCliente(AutenticacionSSO autenticacion, GestionParametrosSistema gestionParametros) {
                this(exigirAutenticacion(autenticacion), null,
                                Objects.requireNonNull(gestionParametros, "gestionParametros no puede ser nula"), null,
                                null);
        }

        public AplicacionCliente(
                        AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros) {
                this(exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(gestionPacientes, "gestionPacientes no puede ser nula"),
                                Objects.requireNonNull(gestionParametros, "gestionParametros no puede ser nula"), null,
                                null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes,
                        GestionIntegraciones gestionIntegraciones) {

                this(autenticacion, gestionPacientes, gestionParametros,
                                solicitudes, gestionIntegraciones, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes,
                        GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas) {

                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes,
                        GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas,
                        GestionCitasAdministrativas gestionCitas) {
                this.autenticacion = autenticacion;
                this.gestionPacientes = gestionPacientes;
                this.gestionParametros = gestionParametros;
                this.solicitudes = solicitudes;
                this.gestionIntegraciones = gestionIntegraciones;
                this.gestionAgendas = gestionAgendas;
                this.gestionCitas = gestionCitas;
        }

        public static AplicacionCliente conSolicitudesMedico(
                        AutenticacionSSO autenticacion, SolicitudPruebaDiagnostica solicitudes) {
                return new AplicacionCliente(exigirAutenticacion(autenticacion), null, null,
                                Objects.requireNonNull(solicitudes, "solicitudes no puede ser nula"), null);
        }

        public static AplicacionCliente conSolicitudesMedico(AutenticacionSSO autenticacion,
                        GestionPacientes pacientes, GestionParametrosSistema parametros,
                        SolicitudPruebaDiagnostica solicitudes) {
                return new AplicacionCliente(exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(pacientes, "gestionPacientes no puede ser nula"),
                                Objects.requireNonNull(parametros, "gestionParametros no puede ser nula"),
                                Objects.requireNonNull(solicitudes, "solicitudes no puede ser nula"), null);
        }

        public static AplicacionCliente conGestionIntegraciones(
                        AutenticacionSSO autenticacion,
                        GestionIntegraciones gestionIntegraciones) {
                return new AplicacionCliente(
                                exigirAutenticacion(autenticacion),
                                null,
                                null,
                                null,
                                Objects.requireNonNull(gestionIntegraciones, "gestionIntegraciones no puede ser nula"));
        }

        public static AplicacionCliente conGestionIntegraciones(
                        AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes,
                        GestionIntegraciones gestionIntegraciones) {
                return new AplicacionCliente(
                                exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(gestionPacientes, "gestionPacientes no puede ser nula"),
                                Objects.requireNonNull(gestionParametros, "gestionParametros no puede ser nula"),
                                Objects.requireNonNull(solicitudes, "solicitudes no puede ser nula"),
                                Objects.requireNonNull(gestionIntegraciones, "gestionIntegraciones no puede ser nula"));
        }

        public static AplicacionCliente conGestionAgendas(
                        AutenticacionSSO autenticacion,
                        GestionAgendas gestionAgendas) {

                return new AplicacionCliente(
                                exigirAutenticacion(autenticacion),
                                null,
                                null,
                                null,
                                null,
                                Objects.requireNonNull(
                                                gestionAgendas,
                                                "gestionAgendas no puede ser nula"));
        }

        public static AplicacionCliente conGestionAgendas(
                        AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes,
                        GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes,
                        GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas) {

                return new AplicacionCliente(
                                exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(
                                                gestionPacientes,
                                                "gestionPacientes no puede ser nula"),
                                Objects.requireNonNull(
                                                gestionParametros,
                                                "gestionParametros no puede ser nula"),
                                Objects.requireNonNull(
                                                solicitudes,
                                                "solicitudes no puede ser nula"),
                                Objects.requireNonNull(
                                                gestionIntegraciones,
                                                "gestionIntegraciones no puede ser nula"),
                                Objects.requireNonNull(
                                                gestionAgendas,
                                                "gestionAgendas no puede ser nula"));
        }

        public static AplicacionCliente conGestionCitasAdministrativas(
                        AutenticacionSSO autenticacion, GestionCitasAdministrativas gestionCitas) {
                return new AplicacionCliente(exigirAutenticacion(autenticacion), null, null, null, null, null,
                                Objects.requireNonNull(gestionCitas, "gestionCitas no puede ser nula"));
        }

        /** Compone las pantallas que participan en el flujo de citación. */
        public static AplicacionCliente conGestionCitasAdministrativas(
                        AutenticacionSSO autenticacion, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas) {
                return new AplicacionCliente(exigirAutenticacion(autenticacion),
                                Objects.requireNonNull(pacientes, "pacientes no puede ser nulo"), null,
                                Objects.requireNonNull(solicitudes, "solicitudes no puede ser nula"), null,
                                Objects.requireNonNull(agendas, "agendas no puede ser nula"),
                                Objects.requireNonNull(gestionCitas, "gestionCitas no puede ser nula"));
        }

        private static AutenticacionSSO exigirAutenticacion(AutenticacionSSO autenticacion) {
                return Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        }

        public void iniciar() {
                SwingUtilities.invokeLater(this::crearYMostrarVentana);
        }

        private void crearYMostrarVentana() {
                NavegadorAplicacion navegador = crearNavegador();
                JFrame ventana = new JFrame("Sistema de Radiodiagnóstico");
                ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                ventana.setContentPane(navegador.getPanelPrincipal());
                ventana.setMinimumSize(new Dimension(520, 390));
                ventana.pack();
                ventana.setLocationRelativeTo(null);
                ventana.setVisible(true);
        }

        /** Compone e inicializa las pantallas en el EDT. */
        NavegadorAplicacion crearNavegador() {
                VistaInicioSesion vistaInicioSesion = new VistaInicioSesion();
                NavegadorAplicacion navegador = new NavegadorAplicacion(vistaInicioSesion);
                ControladorAutenticacion controlador = new ControladorAutenticacion(autenticacion, vistaInicioSesion,
                                navegador);
                if (gestionPacientes != null) {
                        VistaGestionPacientes vistaPacientes = new VistaGestionPacientes();
                        ControladorGestionPacientes controladorPacientes = new ControladorGestionPacientes(
                                        vistaPacientes, gestionPacientes, controlador::getSesionActual);
                        navegador.registrarGestionPacientes(vistaPacientes,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.ADMINISTRATIVO,
                                        controladorPacientes::activar, controladorPacientes::desactivar);
                }
                if (gestionParametros != null) {
                        VistaConfiguracionParametros vistaParametros = new VistaConfiguracionParametros();
                        ControladorConfiguracionParametros controladorParametros = new ControladorConfiguracionParametros(
                                        vistaParametros, gestionParametros, controlador::getSesionActual);
                        navegador.registrarConfiguracionParametros(vistaParametros,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.ADMINISTRADOR,
                                        controladorParametros::activar, controladorParametros::desactivar);
                }

                if (gestionIntegraciones != null) {
                        VistaGestionIntegraciones vistaIntegraciones = new VistaGestionIntegraciones();
                        ControladorGestionIntegraciones controladorIntegraciones = new ControladorGestionIntegraciones(
                                        vistaIntegraciones, gestionIntegraciones, controlador::getSesionActual);
                        controladorIntegraciones.iniciar();
                        navegador.registrarGestionIntegraciones(vistaIntegraciones,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.ADMINISTRADOR,
                                        controladorIntegraciones::activar, controladorIntegraciones::desactivar);
                }

                if (solicitudes != null) {
                        VistaSolicitudPruebaDiagnostica vistaSolicitudes = new VistaSolicitudPruebaDiagnostica();
                        ControladorSolicitudesMedico controladorSolicitudes = new ControladorSolicitudesMedico(
                                        vistaSolicitudes, solicitudes, controlador::getSesionActual);
                        controladorSolicitudes.iniciar();
                        navegador.registrarSolicitudPruebaDiagnostica(vistaSolicitudes,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.MEDICO,
                                        controladorSolicitudes::activar, controladorSolicitudes::desactivar);
                }
                if (gestionAgendas != null) {

                        VistaGestionAgendas vistaAgendas = new VistaGestionAgendas();

                        ControladorGestionAgendas controladorAgendas = new ControladorGestionAgendas(
                                        vistaAgendas,
                                        gestionAgendas,
                                        controlador::getSesionActual);

                        navegador.registrarGestionAgendas(
                                        vistaAgendas,
                                        () -> controlador.getSesionActual()
                                                        .map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.ADMINISTRATIVO,
                                        controladorAgendas::activar,
                                        controladorAgendas::desactivar);
                }
                if (gestionCitas != null) {
                        VistaGestionCitasAdministrativas vistaCitas = new VistaGestionCitasAdministrativas();
                        ControladorGestionCitasAdministrativas controladorCitas = new ControladorGestionCitasAdministrativas(
                                        vistaCitas, gestionCitas, controlador::getSesionActual);
                        navegador.registrarGestionCitasAdministrativas(vistaCitas,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.ADMINISTRATIVO,
                                        controladorCitas::activar, controladorCitas::desactivar);
                }
                controlador.iniciar();
                return navegador;
        }
}
