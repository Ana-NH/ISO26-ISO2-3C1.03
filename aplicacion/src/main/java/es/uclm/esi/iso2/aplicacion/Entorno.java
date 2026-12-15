package es.uclm.esi.iso2.aplicacion;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.configuracion.ComposicionCitasAdministrativas;
import es.uclm.esi.iso2.configuracion.ComposicionIncidenciasEncuestasPaciente;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionIntegraciones;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.controlador.ConsultaSeguimientoPacienteAdaptador;
import es.uclm.esi.iso2.controlador.ConsultaSolicitudesAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionEstadisticasMedicoAdaptador;
import es.uclm.esi.iso2.controlador.GestionInformesImagenesAdaptador;
import es.uclm.esi.iso2.controlador.GestionIntegracionesAdaptador;
import es.uclm.esi.iso2.controlador.GestionListasEsperaAdaptador;
import es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador;
import es.uclm.esi.iso2.controlador.GestionRealizacionPruebasAdaptador;
import es.uclm.esi.iso2.controlador.HistorialPruebasPacienteAdaptador;
import es.uclm.esi.iso2.controlador.NotificacionesPacienteAdaptador;
import es.uclm.esi.iso2.controlador.PrescripcionSeguimientoAdaptador;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.integracion.OrigenImagenesDicom;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.integracion.ValidadorDicomDcm4che;
import es.uclm.esi.iso2.modelo.Notificacion;
import es.uclm.esi.iso2.modelo.TipoNotificacion;
import es.uclm.esi.iso2.persistencia.AlmacenNotificacionesDoble;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoriaEnMemoria;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;
import es.uclm.esi.iso2.servicio.GestionHistorialPruebasPacienteService;
import es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl;
import es.uclm.esi.iso2.servicio.ProgramadorSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.ServicioAuditoria;
import es.uclm.esi.iso2.servicio.ServicioConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.servicio.ServicioConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasGlobales;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasMedico;
import es.uclm.esi.iso2.servicio.ServicioInformesImagenes;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;
import es.uclm.esi.iso2.servicio.ServicioRealizacionPruebas;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;

/** Raíz de composición local. Solo los contratos cruzan la frontera de Swing. */
record Entorno(AplicacionCliente.Servicios servicios, ProgramadorSeguimientoPeriodico programador)
        implements AutoCloseable {

    static Entorno crear() {
        Clock reloj = Clock.system(ZoneId.of("Europe/Madrid"));
        var flujo = ComposicionCitasAdministrativas.crearFlujo(
                () -> Optional.of(Datos.MEDICO), Datos.TIPOS::containsKey);
        var auditoria = new ServicioAuditoria(new RepositorioEventosAuditoriaEnMemoria());
        return ComposicionSeguridad.ensamblarCompleto(new ProveedorSSOMock(), Datos.identidades(),
                flujo.paciente(), auditoria, reloj, Clock.systemUTC(), System::nanoTime,
                new ServicioInformesOperativos(flujo.operaciones(), flujo.realizaciones()),
                new ServicioEstadisticasGlobales(flujo.operaciones(), flujo.realizaciones()),
                (seguridad, sesiones) -> componer(flujo, seguridad, sesiones, auditoria, reloj));
    }

    private static Entorno componer(ComposicionCitasAdministrativas.Flujo flujo,
            ComposicionSeguridad seguridad, ServicioSesiones sesiones, ServicioAuditoria auditoria, Clock reloj) {
        var acceso = new SesionEscritorio(sesiones);
        var admin = flujo.administrativa();
        var directorio = new DirectorioMedicoCu09(Map.of(Datos.LOGIN_MEDICO, Datos.MEDICO));
        CatalogoTiposPrueba tipos = codigo -> Optional.ofNullable(Datos.TIPOS.get(codigo));
        var prescripciones = new RepositorioPrescripcionesSeguimiento();
        var seguimiento = new ServicioSeguimientoPeriodico(prescripciones, flujo.repositorioSolicitudes(),
                reloj, flujo.servicioSolicitudes(), auditoria, reloj);
        var consulta = new ServicioConsultaSeguimientoPaciente(prescripciones, flujo.operaciones(),
                flujo.realizaciones(), 100);
        var estadisticas = new GestionEstadisticasMedicoAdaptador(
                new ServicioEstadisticasMedico(flujo.repositorioSolicitudes(), flujo.citas(),
                        flujo.realizaciones(), prescripciones, tipos),
                sesiones, directorio::resolverIdMedicoAutorizado);
        var realizacion = new ServicioRealizacionPruebas(flujo.operaciones(), flujo.realizaciones(), tipos, reloj);
        var catalogo = new CatalogoImagenesSinteticas(Map.of());
        var imagen = Datos.poblar(admin, realizacion, catalogo, reloj);
        var informes = new ServicioInformesImagenes(flujo.repositorioSolicitudes(), flujo.realizaciones(),
                directorio, catalogo, ref -> new OrigenImagenesDicom.Entrada(Datos.PROVEEDOR,
                        new ByteArrayInputStream(imagen)), new ValidadorDicomDcm4che(), reloj);
        var solicitudes = new ServicioConsultaSolicitudesAgendas(flujo.servicioSolicitudes(), flujo.servicioAgendas());
        var identidad = new ResolutorIdentidadConsulta() {
            public Optional<String> resolverIdMedicoSolicitudes(String dni) {
                return directorio.resolverIdMedicoAutorizado(dni);
            }

            public Optional<String> resolverIdMedicoAgenda(String dni) {
                return directorio.resolverIdMedicoAutorizado(dni);
            }
        };
        var incidencias = ComposicionIncidenciasEncuestasPaciente.enMemoria(sesiones, reloj);
        var historial = new GestionHistorialPruebasPacienteService(flujo.realizaciones());
        var avisos = new AlmacenNotificacionesDoble(List.of(new Notificacion("N-1", Datos.PACIENTE,
                TipoNotificacion.RECORDATORIO_CITA, "Consulte su próxima cita", LocalDateTime.now(reloj))));
        var parametros = new GestionParametrosSistemaAdaptador(
                new GestionParametrosSistemaImpl(new RepositorioParametrosSistema()));
        var integraciones = new GestionIntegracionesAdaptador(
                new ServicioIntegracionHospitalaria(new IntegracionHospitalariaDoble()));
        var contratos = new AplicacionCliente.Servicios(
                acceso,
                seguridad::citasPaciente,
                ref -> NotificacionesPacienteAdaptador.paraSesion(sesiones, ref, avisos),
                new HistorialPruebasPacienteAdaptador(historial, acceso::paciente),
                incidencias::incidenciasEncuestasPaciente,
                ref -> new ConsultaSeguimientoPacienteAdaptador(consulta, sesiones, ref),
                new SolicitudPruebaDiagnosticaAdaptador(flujo.servicioSolicitudes(),
                        () -> acceso.medico().flatMap(directorio::resolverIdMedicoAutorizado)),
                ref -> new PrescripcionSeguimientoAdaptador(seguimiento, sesiones,
                        directorio::resolverIdMedicoAutorizado, ref, auditoria, reloj),
                ref -> new ConsultaSolicitudesAgendasAdaptador(solicitudes, sesiones, identidad, ref),
                ref -> new GestionInformesImagenesAdaptador(informes, sesiones, directorio, ref, auditoria, reloj),
                ref -> new GestionRealizacionPruebasAdaptador(realizacion, sesiones, directorio, ref),
                ref -> estadisticas,
                acceso.proteger(GestionPacientes.class, Rol.ADMINISTRATIVO, admin.pacientes()),
                acceso.proteger(GestionCitasAdministrativas.class, Rol.ADMINISTRATIVO, admin.citas()),
                acceso.proteger(GestionAgendas.class, Rol.ADMINISTRATIVO, admin.agendas()),
                ref -> new GestionListasEsperaAdaptador(flujo.listasEspera(), sesiones, ref),
                seguridad::informesOperativos,
                acceso.proteger(GestionParametrosSistema.class, Rol.ADMINISTRADOR, parametros),
                seguridad::rolesPermisos,
                seguridad::auditoria,
                acceso.proteger(GestionIntegraciones.class, Rol.ADMINISTRADOR, integraciones),
                seguridad::estadisticasGlobales);
        return new Entorno(contratos, new ProgramadorSeguimientoPeriodico(seguimiento, Duration.ofMinutes(1)));
    }

    void iniciar() {
        var cliente = AplicacionCliente.completa(servicios);
        programador.iniciar();
        cliente.iniciar(this::close);
    }

    @Override
    public void close() {
        programador.close();
    }
}
