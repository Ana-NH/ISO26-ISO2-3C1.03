package es.uclm.esi.iso2.cliente.controlador;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;

import javax.swing.SwingWorker;

import es.uclm.esi.iso2.cliente.modelo.SesionUsuario;
import es.uclm.esi.iso2.cliente.navegacion.NavegadorAplicacion;
import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.IncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.NotificacionesPaciente;
import es.uclm.esi.iso2.contratos.EstadisticasSolicitudesMedicoDto;
import es.uclm.esi.iso2.contratos.FiltroEstadisticasMedicoDto;
import es.uclm.esi.iso2.contratos.GestionEstadisticasMedico;
import es.uclm.esi.iso2.contratos.Rol;

public class ControladorAutenticacion {

    private static final String ERROR_CAMPOS_OBLIGATORIOS =
            "Introduzca el DNI y la contraseña.";
    private static final String ERROR_CREDENCIALES =
            "No se ha podido iniciar sesión. Compruebe sus credenciales.";
    private static final String ERROR_TECNICO =
            "No se ha podido completar el inicio de sesión. Inténtelo más tarde.";
    private static final String ERROR_REVOCACION =
            "Se cerró el acceso local. No se pudo confirmar la revocación en el servidor.";

    private final AutenticacionSSO autenticacion;
    private final GestionSesiones sesiones;
    private final Function<String, CitasPaciente> vincularCitas;
    private final Function<String, GestionRolesPermisos> vincularRolesPermisos;
    private final Function<String, GestionAuditoria> vincularAuditoria;
    private final Function<String, GestionInformesOperativos> vincularInformesOperativos;
    private final Function<String, GestionEstadisticasGlobales> vincularEstadisticasGlobales;
    private final Function<String, GestionListasEspera> vincularListasEspera;
    private final Function<String, GestionSeguimientoPeriodico> vincularSeguimiento;
    private final Function<String, GestionRealizacionPruebas> vincularRealizacion;
    private final Function<String, GestionInformesImagenes> vincularInformes;
    private final Function<String, ConsultaSolicitudesAgendas> vincularConsulta;
    private final Function<String, NotificacionesPaciente> vincularNotificaciones;
    private final Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento;
    private final Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas;
    private final Function<String, GestionEstadisticasMedico> vincularEstadisticas;
    private final VistaInicioSesion vista;
    private final NavegadorAplicacion navegador;

    private boolean autenticacionEnCurso;
    private boolean iniciado;
    private Acceso acceso;
    private long intento;
    private int revocaciones;
    private Runnable salidaPendiente;

    public ControladorAutenticacion(
            AutenticacionSSO autenticacion,
            VistaInicioSesion vista,
            NavegadorAplicacion navegador) {
        this(Objects.requireNonNull(autenticacion, "autenticacion no puede ser nula"),
                null, null, null, null, null, null, null, null, null,
                vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera, VistaInicioSesion vista,
            NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, vincularListasEspera, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento, VistaInicioSesion vista,
            NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, vincularListasEspera, vincularSeguimiento, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), Objects.requireNonNull(vincularCitas), vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, null, null, null, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion,
                vincularInformes, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones),
                Objects.requireNonNull(vincularCitas), vincularListasEspera,
                vincularSeguimiento, vincularRealizacion,
                vincularInformes, vincularConsulta, null, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, vincularListasEspera, vincularSeguimiento, vincularRealizacion,
                vincularInformes, vincularConsulta, vincularNotificaciones, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
            Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento,
                vincularIncidenciasEncuestas, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
            Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
            Function<String, GestionRolesPermisos> vincularRolesPermisos,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                vincularRolesPermisos, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(sesiones, vincularCitas, vincularListasEspera, vincularSeguimiento, vincularRealizacion,
                vincularInformes, vincularConsulta, vincularNotificaciones, vincularConsultaSeguimiento,
                vincularIncidenciasEncuestas, vincularRolesPermisos, vincularAuditoria, null, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos,
                vincularEstadisticas, vista, navegador);
    }

    public ControladorAutenticacion(GestionSesiones sesiones, Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(null, Objects.requireNonNull(sesiones), vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos,
                vincularEstadisticas, vincularEstadisticasGlobales, vista, navegador);
    }

    private ControladorAutenticacion(AutenticacionSSO autenticacion, GestionSesiones sesiones,
            Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(autenticacion, sesiones, vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, null, null, null, null, vista, navegador);
    }

    private ControladorAutenticacion(AutenticacionSSO autenticacion, GestionSesiones sesiones,
            Function<String, CitasPaciente> vincularCitas,
            Function<String, GestionListasEspera> vincularListasEspera,
            Function<String, GestionSeguimientoPeriodico> vincularSeguimiento,
            Function<String, GestionRealizacionPruebas> vincularRealizacion,
            Function<String, GestionInformesImagenes> vincularInformes,
            Function<String, ConsultaSolicitudesAgendas> vincularConsulta,
            Function<String, NotificacionesPaciente> vincularNotificaciones,
            Function<String, ConsultaSeguimientoPaciente> vincularConsultaSeguimiento,
            Function<String, IncidenciasEncuestasPaciente> vincularIncidenciasEncuestas,
            Function<String, GestionRolesPermisos> vincularRolesPermisos,
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(autenticacion, sesiones, vincularCitas, vincularListasEspera, vincularSeguimiento,
                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                vincularConsultaSeguimiento, vincularIncidenciasEncuestas, vincularRolesPermisos, null, null,
                vista, navegador);
    }

    private ControladorAutenticacion(AutenticacionSSO autenticacion, GestionSesiones sesiones,
            Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(autenticacion, sesiones, vincularCitas, vincularListasEspera, vincularSeguimiento,
                vincularRealizacion, vincularInformes, vincularConsulta, vincularNotificaciones,
                vincularConsultaSeguimiento, vincularIncidenciasEncuestas, vincularRolesPermisos,
                vincularAuditoria, vincularInformesOperativos, null, vista, navegador);
    }

    private ControladorAutenticacion(AutenticacionSSO autenticacion, GestionSesiones sesiones,
            Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this(autenticacion, sesiones, vincularCitas, vincularListasEspera,
                vincularSeguimiento, vincularRealizacion, vincularInformes, vincularConsulta,
                vincularNotificaciones, vincularConsultaSeguimiento, vincularIncidenciasEncuestas,
                vincularRolesPermisos, vincularAuditoria, vincularInformesOperativos,
                vincularEstadisticas, null, vista, navegador);
    }

    private ControladorAutenticacion(AutenticacionSSO autenticacion, GestionSesiones sesiones,
            Function<String, CitasPaciente> vincularCitas,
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
            VistaInicioSesion vista, NavegadorAplicacion navegador) {
        this.autenticacion = autenticacion;
        this.sesiones = sesiones;
        this.vincularCitas = vincularCitas;
        this.vincularRolesPermisos = vincularRolesPermisos;
        this.vincularAuditoria = vincularAuditoria;
        this.vincularInformesOperativos = vincularInformesOperativos;
        this.vincularEstadisticasGlobales = vincularEstadisticasGlobales;
        this.vincularListasEspera = vincularListasEspera;
        this.vincularSeguimiento = vincularSeguimiento;
        this.vincularRealizacion = vincularRealizacion;
        this.vincularInformes = vincularInformes;
        this.vincularConsulta = vincularConsulta;
        this.vincularNotificaciones = vincularNotificaciones;
        this.vincularConsultaSeguimiento = vincularConsultaSeguimiento;
        this.vincularIncidenciasEncuestas = vincularIncidenciasEncuestas;
        this.vincularEstadisticas = vincularEstadisticas;
        this.vista = Objects.requireNonNull(vista, "vista no puede ser nula");
        this.navegador = Objects.requireNonNull(navegador, "navegador no puede ser nulo");
    }

    public void iniciar() {
        if (iniciado) {
            return;
        }
        iniciado = true;
        vista.agregarListenerInicioSesion(evento -> solicitarAutenticacion());
        if (sesiones != null) {
            navegador.registrarCierreSesion(this::cerrarSesion);
        }
        navegador.mostrarInicioSesion();
    }

    public Optional<SesionUsuario> getSesionActual() {
        return Optional.ofNullable(acceso).map(Acceso::usuario);
    }

    public Optional<GestionRolesPermisos> rolesPermisosDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.rolesPermisos()) : Optional.empty();
    }

    public Optional<GestionAuditoria> auditoriaDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.auditoria()) : Optional.empty();
    }

    public Optional<GestionInformesOperativos> informesOperativosDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.informesOperativos()) : Optional.empty();
    }

    public Optional<GestionEstadisticasGlobales> estadisticasGlobalesDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                && usuario.rol() == Rol.ADMINISTRADOR
                ? Optional.ofNullable(acceso.estadisticasGlobales())
                : Optional.empty();
    }

    public Optional<CitasPaciente> citasDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.citas()) : Optional.empty();
    }

    public Optional<NotificacionesPaciente> notificacionesDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.notificaciones()) : Optional.empty();
    }

    public Optional<ConsultaSeguimientoPaciente> consultaSeguimientoDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.consultaSeguimiento()) : Optional.empty();
    }

    /**
     * Devuelve el contrato del CU04 exclusivamente para
     * la sesión vigente de un paciente autenticado.
     */
    public Optional<IncidenciasEncuestasPaciente> incidenciasEncuestasDe(SesionUsuario usuario) {
        return acceso != null
                && acceso.usuario() == usuario
                && usuario.rol() == Rol.PACIENTE
                ? Optional.ofNullable(acceso.incidenciasEncuestas())
                : Optional.empty();
    }

    public Optional<GestionListasEspera> listasEsperaDe(SesionUsuario usuario) {
        return acceso != null && acceso.usuario() == usuario
                ? Optional.ofNullable(acceso.listasEspera()) : Optional.empty();
    }

    public Optional<GestionSeguimientoPeriodico> seguimientoDe(SesionUsuario sesion) {
        return acceso != null && acceso.usuario() == sesion
                ? Optional.ofNullable(acceso.seguimiento()) : Optional.empty();
    }

    public Optional<GestionRealizacionPruebas> realizacionDe(SesionUsuario sesion) {
        return acceso != null && acceso.usuario() == sesion
                ? Optional.ofNullable(acceso.realizacion()) : Optional.empty();
    }

    public void cerrarSesion() {
        cerrarAcceso(null);
    }

    public Optional<GestionInformesImagenes> informesDe(SesionUsuario sesion) {
        return acceso != null && acceso.usuario() == sesion
                ? Optional.ofNullable(acceso.informes()) : Optional.empty();
    }

    public Optional<ConsultaSolicitudesAgendas> consultaDe(SesionUsuario sesion) {
        return acceso != null
                && acceso.usuario() == sesion
                && sesion.rol() == Rol.MEDICO
                ? Optional.ofNullable(acceso.consulta())
                : Optional.empty();
    }

    public Optional<Function<FiltroEstadisticasMedicoDto, EstadisticasSolicitudesMedicoDto>> estadisticasDe(
            SesionUsuario sesion) {
        Acceso accesoActual = acceso;
        return accesoActual != null
                && accesoActual.usuario() == sesion
                && sesion.rol() == Rol.MEDICO
                && accesoActual.referencia() != null
                && !accesoActual.referencia().isBlank()
                && accesoActual.estadisticas() != null
                ? Optional.of(filtro -> accesoActual.estadisticas()
                        .consultarEstadisticasMedico(
                                accesoActual.referencia(),
                                Objects.requireNonNull(filtro, "filtro no puede ser nulo")))
                : Optional.empty();
    }

    public void accesoInformesTerminado(SesionUsuario usuario, boolean operacionCompletada) {
        terminarAcceso(usuario, operacionCompletada, "Se ha denegado el acceso. Vuelva a iniciar sesión.");
    }

    public void accesoCitasTerminado(SesionUsuario usuario, boolean operacionCompletada) {
        accesoAutenticadoTerminado(usuario, operacionCompletada);
    }

    public void accesoAutenticadoTerminado(SesionUsuario usuario, boolean operacionCompletada) {
        String aviso = acceso != null && acceso.seguimiento() != null
                ? "Se ha denegado el acceso al seguimiento periódico. Vuelva a iniciar sesión."
                : "La sesión ha finalizado. Vuelva a iniciar sesión.";
        terminarAcceso(usuario, operacionCompletada, aviso);
    }

    public void accesoRealizacionTerminado(SesionUsuario usuario, boolean operacionCompletada) {
        terminarAcceso(usuario, operacionCompletada, "Se ha denegado el acceso. Vuelva a iniciar sesión.");
    }

    public void accesoEstadisticasTerminado(SesionUsuario usuario, boolean operacionCompletada) {
        terminarAcceso(usuario, operacionCompletada, "Se ha denegado el acceso. Vuelva a iniciar sesión.");
    }

    private void terminarAcceso(SesionUsuario usuario, boolean operacionCompletada, String avisoDenegacion) {
        if (acceso != null && acceso.usuario() == usuario) {
            cerrarAcceso(operacionCompletada
                    ? "La operación se completó. Vuelva a iniciar sesión para consultar el resultado."
                    : avisoDenegacion);
        }
    }

    public void cerrarAplicacion(Runnable salir) {
        if (salidaPendiente == null) {
            salidaPendiente = Objects.requireNonNull(salir);
            cerrarAcceso(null);
            completarSalida();
        }
    }

    private void cerrarAcceso(String aviso) {
        Acceso anterior = acceso;
        acceso = null;
        intento++;
        navegador.mostrarInicioSesion();
        vista.limpiarContrasena();
        vista.limpiarMensaje();
        if (aviso != null) {
            vista.mostrarErrorAutenticacion(aviso);
        }
        revocar(anterior);
    }

    private void revocar(Acceso anterior) {
        if (anterior == null || anterior.referencia() == null) {
            return;
        }
        long contexto = intento;
        revocaciones++;
        actualizarDisponibilidadEntrada();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                sesiones.cerrarSesion(anterior.referencia());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException fallo) {
                    Thread.currentThread().interrupt();
                    informarRevocacionFallida(contexto);
                } catch (ExecutionException fallo) {
                    informarRevocacionFallida(contexto);
                } finally {
                    revocaciones--;
                    actualizarDisponibilidadEntrada();
                    completarSalida();
                }
            }
        }.execute();
    }

    private void informarRevocacionFallida(long contexto) {
        boolean cerrando = salidaPendiente != null;
        salidaPendiente = null;
        if (cerrando || contexto == intento && acceso == null) {
            vista.mostrarErrorTecnico(ERROR_REVOCACION);
        }
    }

    private void completarSalida() {
        if (salidaPendiente != null && !autenticacionEnCurso && revocaciones == 0) {
            Runnable salir = salidaPendiente;
            salidaPendiente = null;
            salir.run();
        }
    }

    private void solicitarAutenticacion() {
        if (autenticacionEnCurso || revocaciones > 0 || salidaPendiente != null) {
            vista.limpiarContrasena();
            return;
        }

        String dni = vista.getDniIntroducido();
        char[] contrasena = vista.getContrasenaIntroducida();
        if (dni == null || dni.isBlank() || esBlanca(contrasena)) {
            limpiarArray(contrasena);
            vista.limpiarContrasena();
            vista.mostrarErrorValidacion(ERROR_CAMPOS_OBLIGATORIOS);
            return;
        }

        vista.limpiarMensaje();
        vista.limpiarContrasena();
        vista.establecerAutenticacionEnCurso(true);
        autenticacionEnCurso = true;

        long contexto = ++intento;
        new SwingWorker<Acceso, Void>() {
            @Override
            protected Acceso doInBackground() {
                try {
                    return autenticar(dni, new String(contrasena));
                } finally {
                    Arrays.fill(contrasena, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    Acceso resultado = get();
                    if (contexto == intento) {
                        procesarResultado(resultado);
                    } else {
                        revocar(resultado);
                    }
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    if (contexto == intento) {
                        vista.mostrarErrorTecnico(ERROR_TECNICO);
                    }
                } catch (ExecutionException excepcion) {
                    if (excepcion.getCause() instanceof RevocacionFallida) {
                        informarRevocacionFallida(contexto);
                    } else if (contexto != intento) {
                        return;
                    } else if (excepcion.getCause() instanceof IllegalArgumentException) {
                        vista.mostrarErrorValidacion(ERROR_CAMPOS_OBLIGATORIOS);
                    } else {
                        vista.mostrarErrorTecnico(ERROR_TECNICO);
                    }
                } finally {
                    finalizarAutenticacion();
                    completarSalida();
                }
            }
        }.execute();
    }

    private Acceso autenticar(String dni, String contrasena) {
        if (sesiones == null) {
            Rol rol = autenticacion.autenticar(dni, contrasena);
            return rol == null ? null : new Acceso(
                    new SesionUsuario(rol), null, null, null, null, null, null, null, null, null, null, null, null,
                    null, null, null);
        }

        var emitida = sesiones.abrirSesion(dni, contrasena).orElse(null);

        if (emitida == null) {
            return null;
        }

        try {
            CitasPaciente citas = emitida.rol() == Rol.PACIENTE && vincularCitas != null
                    ? Objects.requireNonNull(vincularCitas.apply(emitida.referencia())) : null;

            NotificacionesPaciente notificaciones = emitida.rol() == Rol.PACIENTE && vincularNotificaciones != null
                    ? enlazarNotificaciones(emitida.referencia()) : null;

            ConsultaSeguimientoPaciente consultaSeguimiento =
                    emitida.rol() == Rol.PACIENTE && vincularConsultaSeguimiento != null
                            ? enlazarConsultaSeguimiento(emitida.referencia()) : null;

            IncidenciasEncuestasPaciente incidenciasEncuestas =
                    emitida.rol() == Rol.PACIENTE && vincularIncidenciasEncuestas != null
                            ? enlazarIncidenciasEncuestas(emitida.referencia()) : null;

            GestionListasEspera listasEspera = emitida.rol() == Rol.ADMINISTRATIVO && vincularListasEspera != null
                    ? Objects.requireNonNull(vincularListasEspera.apply(emitida.referencia())) : null;

            GestionSeguimientoPeriodico seguimiento = emitida.rol() == Rol.MEDICO && vincularSeguimiento != null
                    ? Objects.requireNonNull(vincularSeguimiento.apply(emitida.referencia())) : null;

            GestionRealizacionPruebas realizacion = emitida.rol() == Rol.MEDICO && vincularRealizacion != null
                    ? enlazarRealizacion(emitida.referencia()) : null;

            GestionInformesImagenes informes = emitida.rol() == Rol.MEDICO && vincularInformes != null
                    ? Objects.requireNonNull(vincularInformes.apply(emitida.referencia())) : null;

            ConsultaSolicitudesAgendas consulta = emitida.rol() == Rol.MEDICO && vincularConsulta != null
                    ? enlazarConsulta(emitida.referencia()) : null;

            GestionEstadisticasMedico estadisticas =
                    emitida.rol() == Rol.MEDICO && vincularEstadisticas != null
                            ? enlazarEstadisticas(emitida.referencia()) : null;

            GestionRolesPermisos rolesPermisos = emitida.rol() == Rol.ADMINISTRADOR && vincularRolesPermisos != null
                    ? Objects.requireNonNull(vincularRolesPermisos.apply(emitida.referencia())) : null;

            GestionAuditoria auditoria = emitida.rol() == Rol.ADMINISTRADOR && vincularAuditoria != null
                    ? Objects.requireNonNull(vincularAuditoria.apply(emitida.referencia())) : null;

            GestionInformesOperativos informesOperativos =
                    emitida.rol() == Rol.ADMINISTRATIVO && vincularInformesOperativos != null
                            ? Objects.requireNonNull(vincularInformesOperativos.apply(emitida.referencia())) : null;

            GestionEstadisticasGlobales estadisticasGlobales =
                    emitida.rol() == Rol.ADMINISTRADOR && vincularEstadisticasGlobales != null
                            ? enlazarEstadisticasGlobales(emitida.referencia()) : null;

            return new Acceso(new SesionUsuario(emitida.rol()),
                    emitida.referencia(), citas, listasEspera,
                    seguimiento, realizacion, informes, consulta, notificaciones, consultaSeguimiento,
                    incidenciasEncuestas, rolesPermisos, auditoria, informesOperativos, estadisticas,
                    estadisticasGlobales);

        } catch (RuntimeException fallo) {
            try {
                sesiones.cerrarSesion(emitida.referencia());
            } catch (RuntimeException falloRevocacion) {
                throw new RevocacionFallida();
            }
            throw fallo;
        }
    }

    private GestionRealizacionPruebas enlazarRealizacion(String referencia) {
        try {
            return Objects.requireNonNull(vincularRealizacion.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            // Un fallo de composición de CU10 no representa un error de los campos de login.
            throw new IllegalStateException("No se pudo vincular el registro de realizaciones.", fallo);
        }
    }

    private ConsultaSolicitudesAgendas enlazarConsulta(String referencia) {
        try {
            return Objects.requireNonNull(vincularConsulta.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException(
                    "No se pudo vincular la consulta de solicitudes y agendas.", fallo);
        }
    }

    private GestionEstadisticasMedico enlazarEstadisticas(String referencia) {
        try {
            return Objects.requireNonNull(vincularEstadisticas.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException(
                    "No se pudo vincular la consulta de estadísticas médicas.", fallo);
        }
    }

    private GestionEstadisticasGlobales enlazarEstadisticasGlobales(String referencia) {
        try {
            return Objects.requireNonNull(vincularEstadisticasGlobales.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException(
                    "No se pudo vincular la consulta de estadísticas globales.", fallo);
        }
    }

    private NotificacionesPaciente enlazarNotificaciones(String referencia) {
        try {
            return Objects.requireNonNull(vincularNotificaciones.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException("No se pudieron vincular las notificaciones del paciente.", fallo);
        }
    }

    private ConsultaSeguimientoPaciente enlazarConsultaSeguimiento(String referencia) {
        try {
            return Objects.requireNonNull(vincularConsultaSeguimiento.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException("No se pudo vincular la consulta de seguimientos.", fallo);
        }
    }

    private IncidenciasEncuestasPaciente enlazarIncidenciasEncuestas(String referencia) {
        try {
            return Objects.requireNonNull(vincularIncidenciasEncuestas.apply(referencia));
        } catch (IllegalArgumentException fallo) {
            throw new IllegalStateException(
                    "No se pudieron vincular las incidencias y encuestas del paciente.", fallo);
        }
    }

    private void procesarResultado(Acceso resultado) {
        if (resultado == null) {
            vista.mostrarErrorAutenticacion(ERROR_CREDENCIALES);
            return;
        }

        acceso = resultado;
        if (!navegador.mostrarVistaSegunRol(resultado.usuario().rol())) {
            acceso = null;
            revocar(resultado);
            vista.mostrarErrorTecnico(ERROR_TECNICO);
            navegador.mostrarInicioSesion();
            return;
        }

        vista.limpiarMensaje();
    }

    private void finalizarAutenticacion() {
        autenticacionEnCurso = false;
        actualizarDisponibilidadEntrada();
    }

    private void actualizarDisponibilidadEntrada() {
        vista.habilitarEntrada(!autenticacionEnCurso && revocaciones == 0 && salidaPendiente == null);
    }

    private static boolean esBlanca(char[] valor) {
        if (valor == null || valor.length == 0) {
            return true;
        }
        for (char caracter : valor) {
            if (!Character.isWhitespace(caracter)) {
                return false;
            }
        }
        return true;
    }

    private static void limpiarArray(char[] valor) {
        if (valor != null) {
            Arrays.fill(valor, '\0');
        }
    }

    private record Acceso(SesionUsuario usuario, String referencia, CitasPaciente citas,
            GestionListasEspera listasEspera, GestionSeguimientoPeriodico seguimiento,
            GestionRealizacionPruebas realizacion, GestionInformesImagenes informes,
            ConsultaSolicitudesAgendas consulta, NotificacionesPaciente notificaciones,
            ConsultaSeguimientoPaciente consultaSeguimiento,
            IncidenciasEncuestasPaciente incidenciasEncuestas, GestionRolesPermisos rolesPermisos,
            GestionAuditoria auditoria, GestionInformesOperativos informesOperativos,
            GestionEstadisticasMedico estadisticas,
            GestionEstadisticasGlobales estadisticasGlobales) { }

    private static final class RevocacionFallida extends RuntimeException { }
}