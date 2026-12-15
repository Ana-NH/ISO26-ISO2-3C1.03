package es.uclm.esi.iso2.cliente.configuracion;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import es.uclm.esi.iso2.cliente.controlador.ControladorHistorialPruebasPaciente;
import es.uclm.esi.iso2.cliente.controlador.ControladorAutenticacion;
import es.uclm.esi.iso2.cliente.controlador.ControladorRolesPermisos;
import es.uclm.esi.iso2.cliente.controlador.ControladorIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.cliente.controlador.ControladorConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.controlador.ControladorConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.cliente.controlador.ControladorCitasPaciente;
import es.uclm.esi.iso2.cliente.controlador.ControladorConfiguracionParametros;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionIntegraciones;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionListasEspera;
import es.uclm.esi.iso2.cliente.controlador.ControladorGestionPacientes;
import es.uclm.esi.iso2.cliente.controlador.ControladorNotificacionesPaciente;
import es.uclm.esi.iso2.cliente.controlador.ControladorRealizacionPruebas;
import es.uclm.esi.iso2.cliente.controlador.ControladorEstadisticasMedico;
import es.uclm.esi.iso2.cliente.controlador.ControladorInformesImagenes;
import es.uclm.esi.iso2.cliente.controlador.ControladorInformesOperativos;
import es.uclm.esi.iso2.cliente.controlador.ControladorEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.modelo.DecodificadorImagenDicom;
import es.uclm.esi.iso2.cliente.controlador.ControladorSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.controlador.ControladorSolicitudesMedico;
import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaHistorialPruebasPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaConfiguracionParametros;
import es.uclm.esi.iso2.cliente.vista.VistaCitasPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaGestionCitasAdministrativas;
import es.uclm.esi.iso2.cliente.vista.VistaGestionIntegraciones;
import es.uclm.esi.iso2.cliente.vista.VistaGestionListasEspera;
import es.uclm.esi.iso2.cliente.vista.VistaGestionPacientes;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.cliente.vista.VistaRolesPermisos;
import es.uclm.esi.iso2.cliente.vista.VistaIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaNotificacionesPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.cliente.vista.VistaConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.cliente.vista.VistaRealizacionPruebas;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasMedico;
import es.uclm.esi.iso2.cliente.vista.VistaInformesImagenes;
import es.uclm.esi.iso2.cliente.vista.VistaInformesOperativos;
import es.uclm.esi.iso2.cliente.vista.VistaEstadisticasGlobales;
import es.uclm.esi.iso2.cliente.vista.VistaSeguimientoPeriodico;
import es.uclm.esi.iso2.cliente.vista.VistaSolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.contratos.HistorialPruebasPaciente;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.cliente.controlador.ControladorAuditoria;
import es.uclm.esi.iso2.cliente.vista.VistaAuditoria;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.GestionEstadisticasMedico;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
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
        private final GestionSesiones sesiones;
        private final HistorialPruebasPaciente historial;
        private final Function<String, CitasPaciente> vincularCitas;
        private final Function<String, GestionRolesPermisos> vincularRolesPermisos;
        private final Function<String, GestionAuditoria> vincularAuditoria;
        private final Function<String, GestionInformesOperativos> vincularInformesOperativos;
        private final Function<String, GestionListasEspera> vincularListasEspera;
        private final Function<String, GestionSeguimientoPeriodico> vincularSeguimiento;
        private final Function<String, GestionRealizacionPruebas> vincularRealizacion;
        private final Function<String, GestionInformesImagenes> vincularInformes;
        private final Function<String, ConsultaSolicitudesAgendas> vincularConsulta;
        private final Function<String, NotificacionesPaciente> vincularNotificaciones;
        private final Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento;
        private final Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas;
        private final Function<String, GestionEstadisticasMedico> vincularEstadisticas;
        private final Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales;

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
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, gestionCitas, null, null, null, null, null, null, null, null, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento) {
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes,
                                gestionIntegraciones, gestionAgendas, gestionCitas,
                                sesiones, vincularCitas, vincularListasEspera,
                                vincularSeguimiento, vincularRealizacion, vincularInformes,
                                vincularConsulta, vincularNotificaciones,
                                vincularConsultaSeguimiento, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas) {
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, gestionCitas, sesiones, vincularCitas, vincularListasEspera,
                                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos) {
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, gestionCitas, sesiones, vincularCitas, vincularListasEspera,
                                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                                vincularRolesPermisos, null, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos) {
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, gestionCitas, sesiones, vincularCitas, vincularListasEspera,
                                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas) {
                this(autenticacion, gestionPacientes, gestionParametros, solicitudes, gestionIntegraciones,
                                gestionAgendas, gestionCitas, sesiones, vincularCitas, vincularListasEspera,
                                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos,
                                vincularEstadisticas, null, null);
        }

        private AplicacionCliente(AutenticacionSSO autenticacion,
                        GestionPacientes gestionPacientes, GestionParametrosSistema gestionParametros,
                        SolicitudPruebaDiagnostica solicitudes, GestionIntegraciones gestionIntegraciones,
                        GestionAgendas gestionAgendas, GestionCitasAdministrativas gestionCitas,
                        GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas,
                        Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales,
                        HistorialPruebasPaciente historial) {
                this.historial = historial;
                this.autenticacion = autenticacion;
                this.gestionPacientes = gestionPacientes;
                this.gestionParametros = gestionParametros;
                this.solicitudes = solicitudes;
                this.gestionIntegraciones = gestionIntegraciones;
                this.gestionAgendas = gestionAgendas;
                this.gestionCitas = gestionCitas;
                this.sesiones = sesiones;
                this.vincularCitas = vincularCitas;
                this.vincularRolesPermisos = vincularRolesPermisos;
                this.vincularAuditoria = vincularAuditoria;
                this.vincularInformesOperativos = vincularInformesOperativos;
                this.vincularListasEspera = vincularListasEspera;
                this.vincularSeguimiento = vincularSeguimiento;
                this.vincularRealizacion = vincularRealizacion;
                this.vincularInformes = vincularInformes;
                this.vincularConsulta = vincularConsulta;
                this.vincularNotificaciones = vincularNotificaciones;
                this.vincularConsultaSeguimiento = vincularConsultaSeguimiento;
                this.vincularIncidenciasEncuestas = vincularIncidenciasEncuestas;
                this.vincularEstadisticas = vincularEstadisticas;
                this.vincularEstadisticasGlobales = vincularEstadisticasGlobales;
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

        /**
         * Compatibilidad con la firma anterior a CU03, que no recibe un historial.
         * El lanzador usa {@link #completa(Servicios)} y exige ese contrato.
         */
        public static AplicacionCliente completa(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas,
                        Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales) {
                return new AplicacionCliente(null,
                                Objects.requireNonNull(pacientes, "pacientes"),
                                Objects.requireNonNull(parametros, "parametros"),
                                Objects.requireNonNull(solicitudes, "solicitudes"),
                                Objects.requireNonNull(integraciones, "integraciones"),
                                Objects.requireNonNull(agendas, "agendas"),
                                Objects.requireNonNull(gestionCitas, "gestionCitas"),
                                Objects.requireNonNull(sesiones, "sesiones"),
                                Objects.requireNonNull(vincularCitas, "vincularCitas"),
                                Objects.requireNonNull(vincularListasEspera, "vincularListasEspera"),
                                Objects.requireNonNull(vincularSeguimiento, "vincularSeguimiento"),
                                Objects.requireNonNull(vincularRealizacion, "vincularRealizacion"),
                                Objects.requireNonNull(vincularInformes, "vincularInformes"),
                                Objects.requireNonNull(vincularConsulta, "vincularConsulta"),
                                Objects.requireNonNull(vincularNotificaciones, "vincularNotificaciones"),
                                Objects.requireNonNull(vincularConsultaSeguimiento, "vincularConsultaSeguimiento"),
                                Objects.requireNonNull(vincularIncidenciasEncuestas, "vincularIncidenciasEncuestas"),
                                Objects.requireNonNull(vincularRolesPermisos, "vincularRolesPermisos"),
                                Objects.requireNonNull(vincularAuditoria, "vincularAuditoria"),
                                Objects.requireNonNull(vincularInformesOperativos, "vincularInformesOperativos"),
                                Objects.requireNonNull(vincularEstadisticas, "vincularEstadisticas"),
                                Objects.requireNonNull(vincularEstadisticasGlobales, "vincularEstadisticasGlobales"), null);
        }

        /** Recibe únicamente contratos y el enlace de citas de la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                null, null);
        }

        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, null);
        }

        /** El enlace de listas de espera habilita CU15 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, null);
        }

        /** El enlace de seguimiento habilita CU07 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, vincularSeguimiento, null);
        }

        /** El enlace de realización habilita CU10 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, null);
        }

        /** El enlace de informes habilita CU09 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes,
                                pacientes, agendas, parametros, integraciones,
                                vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, null);
        }

        /** El enlace de consulta habilita CU08 en la composicion autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, null);
        }

        /** El enlace de notificaciones habilita CU02 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones, null);
        }

        /** El proveedor de consulta habilita CU05 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento) {
                return new AplicacionCliente(null, pacientes, parametros, solicitudes, integraciones,
                                agendas, gestionCitas, Objects.requireNonNull(sesiones),
                                Objects.requireNonNull(vincularCitas), vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                                vincularConsultaSeguimiento);
        }

        /** El proveedor de incidencias y encuestas habilita CU04 en la composición autenticada. */
        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas) {
                return conCitasPaciente(sesiones, vincularCitas, gestionCitas, solicitudes, pacientes, agendas,
                                parametros, integraciones, vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                                vincularConsultaSeguimiento, vincularIncidenciasEncuestas, null);
        }

        public static AplicacionCliente conCitasPaciente(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas) {
                return new AplicacionCliente(null, pacientes, parametros, solicitudes, integraciones,
                                agendas, gestionCitas, Objects.requireNonNull(sesiones),
                                Objects.requireNonNull(vincularCitas), vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                                vincularConsultaSeguimiento, vincularIncidenciasEncuestas, null, null, null,
                                vincularEstadisticas);
        }

        /** Compone CU11 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conEstadisticasMedico(
                        GestionSesiones sesiones,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas) {
                return new AplicacionCliente(
                                null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones, "sesiones no puede ser nula"),
                                null, null, null, null, null, null, null, null, null,
                                null, null, null,
                                Objects.requireNonNull(vincularEstadisticas,
                                                "vincularEstadisticas no puede ser nulo"));
        }

        public static AplicacionCliente conAuditoria(GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas, GestionCitasAdministrativas gestionCitas,
                        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas,
                        GestionParametrosSistema parametros, GestionIntegraciones integraciones,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria) {
                return new AplicacionCliente(null, pacientes, parametros, solicitudes, integraciones,
                                agendas, gestionCitas, Objects.requireNonNull(sesiones),
                                Objects.requireNonNull(vincularCitas), vincularListasEspera, vincularSeguimiento,
                                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                                vincularConsultaSeguimiento, vincularIncidenciasEncuestas, vincularRolesPermisos,
                                Objects.requireNonNull(vincularAuditoria), null);
        }

        /** Compone CU16 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conInformesOperativos(GestionSesiones sesiones,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos) {
                return conInformesOperativos(sesiones, vincularInformesOperativos, null, null, null, null);
        }

        /** Compone CU16 junto con las operaciones que se habiliten en el área administrativa. */
        public static AplicacionCliente conInformesOperativos(GestionSesiones sesiones,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos,
                        GestionPacientes pacientes, GestionAgendas agendas, GestionCitasAdministrativas citas,
                        Function<String, GestionListasEspera> vincularListasEspera) {
                return new AplicacionCliente(null, pacientes, null, null, null, agendas, citas,
                                Objects.requireNonNull(sesiones), null, vincularListasEspera, null, null, null, null, null,
                                null, null, null, null, Objects.requireNonNull(vincularInformesOperativos));
        }

        /** Compone CU21 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conEstadisticasGlobales(GestionSesiones sesiones,
                        Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales) {
                return new AplicacionCliente(null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones), null, null, null, null, null, null,
                                null, null, null, null, null, null, null,
                                Objects.requireNonNull(vincularEstadisticasGlobales), null);
        }

        /** Compone CU02 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conNotificacionesPaciente(GestionSesiones sesiones,
                        Function<String, NotificacionesPaciente> vincularNotificaciones) {
                return new AplicacionCliente(null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones), null, null, null, null, null, null,
                                Objects.requireNonNull(vincularNotificaciones), null);
        }

        /** Compone CU05 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conConsultaSeguimientoPaciente(GestionSesiones sesiones,
                        Function<String, ConsultaSeguimientoPaciente> proveedor) {
                return new AplicacionCliente(null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones), null, null, null, null, null, null,
                                null, Objects.requireNonNull(proveedor));
        }

        /** Compone CU04 con el inicio de sesión y la navegación comunes. */
        public static AplicacionCliente conIncidenciasEncuestasPaciente(GestionSesiones sesiones,
                        Function<String, IncidenciasEncuestasPaciente> proveedor) {
                return new AplicacionCliente(null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones), null, null, null, null, null, null,
                                null, null, Objects.requireNonNull(proveedor));
        }

        /** Compone CU18 con una sesión y un proveedor de contratos de la misma composición protegida. */
        public static AplicacionCliente conRolesPermisos(GestionSesiones sesiones,
                        Function<String, GestionRolesPermisos> proveedor) {
                return new AplicacionCliente(null, null, null, null, null, null, null,
                                Objects.requireNonNull(sesiones), null, null, null, null, null, null,
                                null, null, null, Objects.requireNonNull(proveedor));
        }

        private static AutenticacionSSO exigirAutenticacion(AutenticacionSSO autenticacion) {
                return Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula");
        }

        /** Contratos obligatorios del montaje integrado. */
        public record Servicios(
                        GestionSesiones sesiones,
                        Function<String, CitasPaciente> vincularCitas,
                        Function<String, NotificacionesPaciente> vincularNotificaciones,
                        HistorialPruebasPaciente historial,
                        Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
                        Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
                        SolicitudPruebaDiagnostica solicitudes,
                        Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
                        Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
                        Function<String, GestionInformesImagenes> vincularInformes,
                        Function<String, GestionRealizacionPruebas> vincularRealizacion,
                        Function<String, GestionEstadisticasMedico> vincularEstadisticas,
                        GestionPacientes gestionPacientes,
                        GestionCitasAdministrativas gestionCitas,
                        GestionAgendas gestionAgendas,
                        Function<String, GestionListasEspera> vincularListasEspera,
                        Function<String, GestionInformesOperativos> vincularInformesOperativos,
                        GestionParametrosSistema gestionParametros,
                        Function<String, GestionRolesPermisos> vincularRolesPermisos,
                        Function<String, GestionAuditoria> vincularAuditoria,
                        GestionIntegraciones gestionIntegraciones,
                        Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales) {
                public Servicios {
                        Objects.requireNonNull(sesiones, "sesiones");
                        Objects.requireNonNull(vincularCitas, "vincularCitas");
                        Objects.requireNonNull(vincularNotificaciones, "vincularNotificaciones");
                        Objects.requireNonNull(historial, "historial");
                        Objects.requireNonNull(vincularIncidenciasEncuestas, "vincularIncidenciasEncuestas");
                        Objects.requireNonNull(vincularConsultaSeguimiento, "vincularConsultaSeguimiento");
                        Objects.requireNonNull(solicitudes, "solicitudes");
                        Objects.requireNonNull(vincularSeguimiento, "vincularSeguimiento");
                        Objects.requireNonNull(vincularConsulta, "vincularConsulta");
                        Objects.requireNonNull(vincularInformes, "vincularInformes");
                        Objects.requireNonNull(vincularRealizacion, "vincularRealizacion");
                        Objects.requireNonNull(vincularEstadisticas, "vincularEstadisticas");
                        Objects.requireNonNull(gestionPacientes, "gestionPacientes");
                        Objects.requireNonNull(gestionCitas, "gestionCitas");
                        Objects.requireNonNull(gestionAgendas, "gestionAgendas");
                        Objects.requireNonNull(vincularListasEspera, "vincularListasEspera");
                        Objects.requireNonNull(vincularInformesOperativos, "vincularInformesOperativos");
                        Objects.requireNonNull(gestionParametros, "gestionParametros");
                        Objects.requireNonNull(vincularRolesPermisos, "vincularRolesPermisos");
                        Objects.requireNonNull(vincularAuditoria, "vincularAuditoria");
                        Objects.requireNonNull(gestionIntegraciones, "gestionIntegraciones");
                        Objects.requireNonNull(vincularEstadisticasGlobales, "vincularEstadisticasGlobales");
                }
        }

        public static AplicacionCliente completa(Servicios servicios) {
                return new AplicacionCliente(null,
                                servicios.gestionPacientes(),
                                servicios.gestionParametros(),
                                servicios.solicitudes(),
                                servicios.gestionIntegraciones(),
                                servicios.gestionAgendas(),
                                servicios.gestionCitas(),
                                servicios.sesiones(),
                                servicios.vincularCitas(),
                                servicios.vincularListasEspera(),
                                servicios.vincularSeguimiento(),
                                servicios.vincularRealizacion(),
                                servicios.vincularInformes(),
                                servicios.vincularConsulta(),
                                servicios.vincularNotificaciones(),
                                servicios.vincularConsultaSeguimiento(),
                                servicios.vincularIncidenciasEncuestas(),
                                servicios.vincularRolesPermisos(),
                                servicios.vincularAuditoria(),
                                servicios.vincularInformesOperativos(),
                                servicios.vincularEstadisticas(),
                                servicios.vincularEstadisticasGlobales(),
                                servicios.historial());
        }

        public void iniciar() {
                iniciar(() -> {});
        }

        public void iniciar(Runnable alCerrar) {
                SwingUtilities.invokeLater(() -> {
                        try {
                                crearYMostrarVentana(alCerrar);
                        } catch (RuntimeException | Error fallo) {
                                alCerrar.run();
                                throw fallo;
                        }
                });
        }

        private void crearYMostrarVentana(Runnable alCerrar) {
                var interfaz = crearInterfaz();
                NavegadorAplicacion navegador = interfaz.navegador();
                JFrame ventana = new JFrame("Sistema de Radiodiagnóstico");
                ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                if (sesiones != null) {
                        ventana.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
                        ventana.addWindowListener(new WindowAdapter() {
                                @Override public void windowClosed(WindowEvent evento) {
                                        alCerrar.run();
                                }

                                @Override public void windowClosing(WindowEvent evento) {
                                        interfaz.autenticacion().cerrarAplicacion(ventana::dispose);
                                }
                        });
                }
                var panel = navegador.getPanelPrincipal();
                ventana.setContentPane(historial == null ? panel : new JScrollPane(panel));
                ventana.setMinimumSize(new Dimension(520, 390));
                ventana.pack();
                var area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                ventana.setSize(Math.min(ventana.getWidth(), area.width),
                                Math.min(ventana.getHeight(), area.height));
                ventana.setLocationRelativeTo(null);
                ventana.setVisible(true);
        }

        /** Compone e inicializa las pantallas en el EDT. */
        NavegadorAplicacion crearNavegador() {
                return crearInterfaz().navegador();
        }

        NavegadorAplicacion crearNavegadorConVistaRoles(Supplier<VistaRolesPermisos> crearVistaRoles) {
                return crearInterfaz(crearVistaRoles).navegador();
        }

        private InterfazCliente crearInterfaz() {
                return crearInterfaz(VistaRolesPermisos::new);
        }

        private InterfazCliente crearInterfaz(Supplier<VistaRolesPermisos> crearVistaRoles) {
                VistaInicioSesion vistaInicioSesion = new VistaInicioSesion();
                NavegadorAplicacion navegador = new NavegadorAplicacion(vistaInicioSesion);
                ControladorAutenticacion controlador = sesiones == null
                                ? new ControladorAutenticacion(autenticacion, vistaInicioSesion, navegador)
                                : new ControladorAutenticacion(sesiones, vincularCitas, vincularListasEspera,
                                                vincularSeguimiento, vincularRealizacion, vincularInformes,
                                                vincularConsulta, vincularNotificaciones, vincularConsultaSeguimiento,
                                                vincularIncidenciasEncuestas, vincularRolesPermisos, vincularAuditoria,
                                                vincularInformesOperativos, vincularEstadisticas, vincularEstadisticasGlobales, vistaInicioSesion,
                                                navegador);
                if (vincularAuditoria != null) {
                        var vistaAuditoria = new VistaAuditoria();
                        var auditoria = new ControladorAuditoria(
                                        vistaAuditoria, controlador::getSesionActual, controlador::auditoriaDe);
                        navegador.registrarAuditoria(vistaAuditoria, auditoria::disponible,
                                        auditoria::activar, auditoria::desactivar, controlador::cerrarSesion);
                }
                if (vincularRolesPermisos != null) {
                        VistaRolesPermisos vistaRoles = crearVistaRoles.get();
                        ControladorRolesPermisos controladorRoles = new ControladorRolesPermisos(
                                        vistaRoles, controlador::getSesionActual, controlador::rolesPermisosDe);
                        navegador.registrarRolesPermisos(vistaRoles, controladorRoles::disponible,
                                        controladorRoles::activar, controladorRoles::desactivar,
                                        controlador::cerrarSesion);
                }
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
                if (historial != null) {
                        var vista = new VistaHistorialPruebasPaciente();
                        var control = new ControladorHistorialPruebasPaciente(
                                        vista, historial, controlador::getSesionActual);
                        navegador.registrarHistorialPruebasPaciente(vista,
                                        () -> controlador.getSesionActual().map(SesionUsuario::rol)
                                                        .orElse(null) == Rol.PACIENTE,
                                        control::activar, control::desactivar);
                }
                if (vincularCitas != null) {
                        var vistaCitasPaciente = new VistaCitasPaciente();
                        var controladorPaciente = new ControladorCitasPaciente(vistaCitasPaciente,
                                        controlador::getSesionActual, controlador::citasDe,
                                        controlador::accesoCitasTerminado);
                        controladorPaciente.iniciar();
                        navegador.registrarCitasPaciente(vistaCitasPaciente,
                                        () -> controlador.getSesionActual().flatMap(controlador::citasDe).isPresent(),
                                        controladorPaciente::activar, controladorPaciente::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularNotificaciones != null) {
                        var vistaNotificaciones = new VistaNotificacionesPaciente();
                        var controladorNotificaciones = new ControladorNotificacionesPaciente(vistaNotificaciones,
                                        controlador::getSesionActual, controlador::notificacionesDe,
                                        controlador::accesoAutenticadoTerminado,
                                        () -> navegador.mostrarVistaSegunRol(Rol.PACIENTE));
                        controladorNotificaciones.iniciar();
                        navegador.registrarNotificacionesPaciente(vistaNotificaciones,
                                        () -> controlador.getSesionActual()
                                                        .flatMap(controlador::notificacionesDe).isPresent(),
                                        controladorNotificaciones::activar, controladorNotificaciones::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularConsultaSeguimiento != null) {
                        var vistaSeguimientos = new VistaConsultaSeguimientoPaciente();
                        var controladorSeguimientos = new ControladorConsultaSeguimientoPaciente(vistaSeguimientos,
                                        controlador::getSesionActual, controlador::consultaSeguimientoDe,
                                        controlador::accesoAutenticadoTerminado,
                                        () -> navegador.mostrarVistaSegunRol(Rol.PACIENTE));
                        controladorSeguimientos.iniciar();
                        navegador.registrarConsultaSeguimientoPaciente(vistaSeguimientos,
                                        () -> controlador.getSesionActual()
                                                        .flatMap(controlador::consultaSeguimientoDe).isPresent(),
                                        controladorSeguimientos::activar, controladorSeguimientos::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularIncidenciasEncuestas != null) {
                        var vistaIncidenciasEncuestas = new VistaIncidenciasEncuestasPaciente();
                        var controladorIncidenciasEncuestas = new ControladorIncidenciasEncuestasPaciente(
                                        vistaIncidenciasEncuestas,
                                        controlador::getSesionActual,
                                        controlador::incidenciasEncuestasDe,
                                        controlador::accesoAutenticadoTerminado,
                                        () -> navegador.mostrarVistaSegunRol(Rol.PACIENTE));
                        controladorIncidenciasEncuestas.iniciar();
                        navegador.registrarIncidenciasEncuestasPaciente(vistaIncidenciasEncuestas,
                                        () -> controlador.getSesionActual()
                                                        .flatMap(controlador::incidenciasEncuestasDe).isPresent(),
                                        controladorIncidenciasEncuestas::activar,
                                        controladorIncidenciasEncuestas::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularListasEspera != null) {
                        var vistaListasEspera = new VistaGestionListasEspera();
                        var controladorListasEspera = new ControladorGestionListasEspera(vistaListasEspera,
                                        controlador::getSesionActual, controlador::listasEsperaDe,
                                        controlador::accesoAutenticadoTerminado);
                        navegador.registrarGestionListasEspera(vistaListasEspera,
                                        () -> controlador.getSesionActual()
                                                        .flatMap(controlador::listasEsperaDe).isPresent(),
                                        controladorListasEspera::activar, controladorListasEspera::desactivar);
                }
                if (vincularEstadisticasGlobales != null) {
                        var vistaEstadisticasGlobales = new VistaEstadisticasGlobales();
                        var controladorEstadisticasGlobales = new ControladorEstadisticasGlobales(
                                        vistaEstadisticasGlobales, controlador::getSesionActual,
                                        controlador::estadisticasGlobalesDe, navegador::volverDeEstadisticasGlobales,
                                        controlador::cerrarSesion);
                        navegador.registrarEstadisticasGlobales(vistaEstadisticasGlobales,
                                        controladorEstadisticasGlobales::disponible,
                                        controladorEstadisticasGlobales::activar,
                                        controladorEstadisticasGlobales::desactivar);
                }
                if (vincularInformesOperativos != null) {
                        var vistaInformesOperativos = new VistaInformesOperativos();
                        var controladorInformesOperativos = new ControladorInformesOperativos(
                                        vistaInformesOperativos, controlador::getSesionActual,
                                        controlador::informesOperativosDe, navegador::volverDeInformesOperativos,
                                        controlador::cerrarSesion);
                        navegador.registrarInformesOperativos(vistaInformesOperativos,
                                        controladorInformesOperativos::disponible,
                                        controladorInformesOperativos::activar, controladorInformesOperativos::desactivar);
                }
                if (vincularSeguimiento != null) {
                        var vistaSeguimiento = new VistaSeguimientoPeriodico();
                        var controladorSeguimiento = new ControladorSeguimientoPeriodico(vistaSeguimiento,
                                        controlador::getSesionActual, controlador::seguimientoDe,
                                        controlador::accesoAutenticadoTerminado);
                        controladorSeguimiento.iniciar();
                        navegador.registrarSeguimientoPeriodico(vistaSeguimiento,
                                        () -> controlador.getSesionActual().filter(sesion -> sesion.rol() == Rol.MEDICO)
                                                        .flatMap(controlador::seguimientoDe).isPresent(),
                                        controladorSeguimiento::activar, controladorSeguimiento::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularRealizacion != null) {
                        var vistaRealizacion = new VistaRealizacionPruebas();
                        var controladorRealizacion = new ControladorRealizacionPruebas(vistaRealizacion,
                                        controlador::getSesionActual, controlador::realizacionDe,
                                        controlador::accesoRealizacionTerminado, Clock.systemUTC());
                        controladorRealizacion.iniciar();
                        navegador.registrarRealizacionPruebas(vistaRealizacion,
                                        () -> controlador.getSesionActual().filter(sesion -> sesion.rol() == Rol.MEDICO)
                                                        .flatMap(controlador::realizacionDe).isPresent(),
                                        controladorRealizacion::activar, controladorRealizacion::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularInformes != null) {
                        var vistaInformes = new VistaInformesImagenes();
                        var controladorInformes = new ControladorInformesImagenes(vistaInformes,
                                        controlador::getSesionActual, controlador::informesDe,
                                        controlador::accesoInformesTerminado, DecodificadorImagenDicom.imageIo());
                        navegador.registrarInformesImagenes(vistaInformes,
                                        () -> controlador.getSesionActual().flatMap(controlador::informesDe).isPresent(),
                                        controladorInformes::activar, controladorInformes::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularConsulta != null) {
                        var vistaConsulta = new VistaConsultaSolicitudesAgendas();
                        var controladorConsulta = new ControladorConsultaSolicitudesAgendas(
                                        vistaConsulta,
                                        controlador::getSesionActual,
                                        controlador::consultaDe,
                                        Clock.system(ZoneId.of("Europe/Madrid")));
                        controladorConsulta.iniciar();
                        navegador.registrarConsultaSolicitudesAgendas(
                                        vistaConsulta,
                                        () -> controlador.getSesionActual()
                                                        .filter(sesion -> sesion.rol() == Rol.MEDICO)
                                                        .flatMap(controlador::consultaDe).isPresent(),
                                        controladorConsulta::activar,
                                        controladorConsulta::desactivar,
                                        controlador::cerrarSesion);
                }
                if (vincularEstadisticas != null) {
                        var vistaEstadisticas = new VistaEstadisticasMedico();
                        var controladorEstadisticas = new ControladorEstadisticasMedico(
                                        vistaEstadisticas,
                                        controlador::getSesionActual,
                                        controlador::estadisticasDe,
                                        controlador::accesoEstadisticasTerminado);
                        controladorEstadisticas.iniciar();
                        navegador.registrarEstadisticasMedico(
                                        vistaEstadisticas,
                                        () -> controlador.getSesionActual()
                                                        .filter(sesion -> sesion.rol() == Rol.MEDICO)
                                                        .flatMap(controlador::estadisticasDe).isPresent(),
                                        controladorEstadisticas::activar,
                                        controladorEstadisticas::desactivar,
                                        controlador::cerrarSesion);
                }
                controlador.iniciar();
                return new InterfazCliente(navegador, controlador);
        }

        private record InterfazCliente(NavegadorAplicacion navegador, ControladorAutenticacion autenticacion) { }
}
