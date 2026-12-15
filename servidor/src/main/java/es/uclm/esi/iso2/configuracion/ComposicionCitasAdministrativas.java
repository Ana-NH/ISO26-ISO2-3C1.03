package es.uclm.esi.iso2.configuracion;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionAuditoria;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionInformesOperativos;
import es.uclm.esi.iso2.contratos.GestionEstadisticasGlobales;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.GestionRolesPermisos;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.Rol;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.controlador.ConsultaSeguimientoPacienteAdaptador;
import es.uclm.esi.iso2.controlador.ConsultaSolicitudesAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionCitasAdministrativasAdaptador;
import es.uclm.esi.iso2.controlador.GestionInformesImagenesAdaptador;
import es.uclm.esi.iso2.controlador.GestionListasEsperaAdaptador;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.controlador.GestionRealizacionPruebasAdaptador;
import es.uclm.esi.iso2.controlador.PrescripcionSeguimientoAdaptador;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.CatalogoTiposPrueba;
import es.uclm.esi.iso2.integracion.CatalogoImagenesSinteticas;
import es.uclm.esi.iso2.integracion.DirectorioMedicoCu09;
import es.uclm.esi.iso2.integracion.OrigenImagenesDicom;
import es.uclm.esi.iso2.integracion.ProveedorSSO;
import es.uclm.esi.iso2.integracion.ValidadorDicomDcm4che;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoria;
import es.uclm.esi.iso2.persistencia.RepositorioEventosAuditoriaEnMemoria;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.ComposicionSeguridad;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativoImpl;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;
import es.uclm.esi.iso2.servicio.ServicioInformesImagenes;
import es.uclm.esi.iso2.servicio.ServicioInformesOperativos;
import es.uclm.esi.iso2.servicio.ServicioEstadisticasGlobales;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.ProgramadorSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.RegistradorAuditoria;
import es.uclm.esi.iso2.servicio.SemillaSeguridad;
import es.uclm.esi.iso2.servicio.ServicioAuditoria;
import es.uclm.esi.iso2.servicio.ServicioConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.servicio.ServicioConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.servicio.ServicioListasEspera;
import es.uclm.esi.iso2.servicio.ServicioRealizacionPruebas;
import es.uclm.esi.iso2.servicio.ServicioSeguimientoPeriodico;
import es.uclm.esi.iso2.servicio.ServicioSesiones;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

/** Contratos del flujo de citación respaldados por un conjunto común de repositorios. */
public record ComposicionCitasAdministrativas(GestionCitasAdministrativas citas,
        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas) {

    private static final int MAX_OCURRENCIAS_POR_PAGINA_PREDETERMINADO = 100;

    public static ComposicionCitasAdministrativas enMemoria(
            IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        return crearFlujo(identidadMedico, catalogoTiposPrueba).administrativa();
    }

    public static ConInformesOperativos enMemoriaConInformesOperativos(IdentidadMedico identidadMedico,
            Predicate<String> catalogoTiposPrueba, ProveedorSSO proveedor, SemillaSeguridad semilla) {
        var flujo = crearFlujo(identidadMedico, catalogoTiposPrueba);
        var informes = new ServicioInformesOperativos(flujo.operaciones(), flujo.realizaciones());
        return ComposicionSeguridad.ensamblarConInformesOperativos(proveedor, semilla, flujo.paciente(), informes,
                (seguridad, sesiones) -> new ConInformesOperativos(flujo, seguridad, sesiones));
    }

        /**
     * Ensambla CU21 y CU16 sobre los repositorios
     * compartidos del flujo de citación.
     */
    public static ConEstadisticasGlobales enMemoriaConEstadisticasGlobales(
            IdentidadMedico identidadMedico,
            Predicate<String> catalogoTiposPrueba,
            ProveedorSSO proveedor,
            SemillaSeguridad semilla) {

        var flujo = crearFlujo(
                identidadMedico,
                catalogoTiposPrueba);

        var informes = new ServicioInformesOperativos(
                flujo.operaciones(),
                flujo.realizaciones());

        var estadisticas = new ServicioEstadisticasGlobales(
                flujo.operaciones(),
                flujo.realizaciones());

        return ComposicionSeguridad.ensamblarConEstadisticasGlobales(
                proveedor,
                semilla,
                flujo.paciente(),
                informes,
                estadisticas,
                (seguridad, sesiones) ->
                        new ConEstadisticasGlobales(
                                flujo, seguridad, sesiones));
    }

    /** Ensamblaje de servidor de los contratos de citación y de sesión en una JVM. */
    public static ConCitasPaciente enMemoriaConCitasPaciente(
            IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba, ServicioSesiones sesiones) {
        return new ConCitasPaciente(crearFlujo(identidadMedico, catalogoTiposPrueba), sesiones);
    }

    /**
     * Ensambla CU07 y CU05 en el mismo flujo de citación. El entorno propietario llama
     * a iniciar y cierra la composición al terminar.
     *
     * @param relojClinico reloj para las fechas del SESCAM, con zona Europe/Madrid en ejecución
     */
    public static ConSeguimientoPeriodico enMemoriaConSeguimientoPeriodico(IdentidadMedico identidadMedico,
            Predicate<String> catalogoTiposPrueba, ServicioSesiones sesiones,
            ResolutorIdentidadProfesional resolutor, Clock relojClinico, Duration frecuencia) {
        return enMemoriaConSeguimientoPeriodico(identidadMedico, catalogoTiposPrueba, sesiones, resolutor,
                relojClinico, frecuencia, MAX_OCURRENCIAS_POR_PAGINA_PREDETERMINADO);
    }

    /** Ensambla CU07 y CU05 con un máximo de ocurrencias por página configurable. */
    public static ConSeguimientoPeriodico enMemoriaConSeguimientoPeriodico(IdentidadMedico identidadMedico,
            Predicate<String> catalogoTiposPrueba, ServicioSesiones sesiones,
            ResolutorIdentidadProfesional resolutor, Clock relojClinico, Duration frecuencia,
            int maxOcurrenciasPorPagina) {
        Objects.requireNonNull(resolutor, "El resolutor de identidad profesional es obligatorio.");
        var flujo = crearFlujo(identidadMedico, catalogoTiposPrueba);
        var citasConSesiones = new ConCitasPaciente(flujo, sesiones);
        var prescripciones = new RepositorioPrescripcionesSeguimiento();
        var seguimiento = new ServicioSeguimientoPeriodico(prescripciones,
                flujo.repositorioSolicitudes(), relojClinico, flujo.servicioSolicitudes());
        var consulta = new ServicioConsultaSeguimientoPaciente(prescripciones, flujo.operaciones(),
                flujo.realizaciones(), maxOcurrenciasPorPagina);
        var programador = new ProgramadorSeguimientoPeriodico(seguimiento, frecuencia);
        return new ConSeguimientoPeriodico(citasConSesiones, resolutor, seguimiento, consulta, programador);
    }

    /**
     * CU09 usa un flujo nuevo, con CU06 y CU10 ligados al mismo directorio sintético.
     * Este ensamblaje no acredita registros importados de otros espacios de identidad.
     */
    public static ConInformesImagenes enMemoriaConInformesImagenes(ServicioSesiones sesiones,
            DirectorioMedicoCu09 directorio, CatalogoTiposPrueba tipos, Clock reloj,
            CatalogoImagenesSinteticas catalogo, OrigenImagenesDicom origen) {
        var flujo = crearFlujo(Optional::empty, codigo -> tipos.buscarPorCodigo(codigo).isPresent());
        var realizacion = new ConRealizacionPruebas(flujo, sesiones, directorio, tipos, reloj);
        var informes = crearInformes(flujo, directorio, catalogo, origen, reloj);
        return new ConInformesImagenes(flujo, sesiones, directorio, realizacion, informes);
    }

    public static ConAuditoria enMemoriaConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla,
            DirectorioMedicoCu09 directorio, CatalogoTiposPrueba tipos, CatalogoImagenesSinteticas catalogoImagenes,
            OrigenImagenesDicom origen, Clock relojClinico, Clock relojAuditoria, Duration frecuencia) {
        return enMemoriaConAuditoria(proveedor, semilla, directorio, tipos, catalogoImagenes, origen,
                relojClinico, relojAuditoria, frecuencia, new RepositorioEventosAuditoriaEnMemoria(), null);
    }

    static ConAuditoria enMemoriaConAuditoria(ProveedorSSO proveedor, SemillaSeguridad semilla,
            DirectorioMedicoCu09 directorio, CatalogoTiposPrueba tipos, CatalogoImagenesSinteticas catalogoImagenes,
            OrigenImagenesDicom origen, Clock relojClinico, Clock relojAuditoria, Duration frecuencia,
            RepositorioEventosAuditoria repositorio, PreparacionClinica preparacion) {
        Objects.requireNonNull(tipos);
        var auditoria = new ServicioAuditoria(repositorio);
        var flujo = crearFlujo(Optional::empty, codigo -> tipos.buscarPorCodigo(codigo).isPresent());
        return ComposicionSeguridad.ensamblarConAuditoria(proveedor, semilla, flujo.paciente(), auditoria,
                relojAuditoria, (seguridad, sesiones) -> {
                    validarDirectorioProfesional(semilla, directorio);
                    var seguimiento = crearSeguimiento(flujo, relojClinico, auditoria, relojAuditoria);
                    var informes = crearInformes(flujo, directorio, catalogoImagenes, origen, relojClinico);
                    Function<String, GestionSeguimientoPeriodico> prescripciones =
                            referencia -> new PrescripcionSeguimientoAdaptador(seguimiento, sesiones,
                                    directorio::resolverIdMedicoAutorizado, referencia, auditoria, relojAuditoria);
                    if (preparacion != null) {
                        var realizacion = new ConRealizacionPruebas(flujo, sesiones, directorio, tipos, relojClinico);
                        preparacion.preparar(flujo.administrativa(), prescripciones,
                                realizacion::realizacionPruebas, seguridad.sesiones());
                    }
                    var programador = new ProgramadorSeguimientoPeriodico(seguimiento, frecuencia);
                    return new ConAuditoria(seguridad, prescripciones,
                            referencia -> new GestionInformesImagenesAdaptador(informes, sesiones, directorio,
                                    referencia, auditoria, relojAuditoria),
                            programador);
                });
    }

    private static void validarDirectorioProfesional(SemillaSeguridad semilla, DirectorioMedicoCu09 directorio) {
        Objects.requireNonNull(directorio);
        for (var identidad : semilla.identidades()) {
            String clave = identidad.claveProfesional();
            if (clave == null) {
                if (identidad.habilitado() && identidad.rol() == Rol.MEDICO) {
                    throw new IllegalArgumentException("La identidad médica habilitada requiere un vínculo profesional.");
                }
            } else if (directorio.resolverIdMedicoAutorizado(identidad.loginCanonico()).filter(clave::equals).isEmpty()) {
                throw new IllegalArgumentException("La semilla y el directorio profesional son incoherentes.");
            }
        }
    }

    private static ServicioSeguimientoPeriodico crearSeguimiento(Flujo flujo, Clock relojClinico,
            RegistradorAuditoria auditoria, Clock relojAuditoria) {
        return new ServicioSeguimientoPeriodico(new RepositorioPrescripcionesSeguimiento(),
                flujo.repositorioSolicitudes(), relojClinico, flujo.servicioSolicitudes(), auditoria, relojAuditoria);
    }

    private static ServicioInformesImagenes crearInformes(Flujo flujo, DirectorioMedicoCu09 directorio,
            CatalogoImagenesSinteticas catalogo, OrigenImagenesDicom origen, Clock relojClinico) {
        return new ServicioInformesImagenes(flujo.repositorioSolicitudes(), flujo.realizaciones(),
                directorio, catalogo, origen, new ValidadorDicomDcm4che(), relojClinico);
    }

    @FunctionalInterface
    interface PreparacionClinica {
        void preparar(ComposicionCitasAdministrativas administrativa,
                Function<String, GestionSeguimientoPeriodico> prescripciones,
                Function<String, GestionRealizacionPruebas> realizaciones, GestionSesiones sesiones);
    }

    public static final class ConAuditoria implements AutoCloseable {
        private final ComposicionSeguridad seguridad;
        private final Function<String, GestionSeguimientoPeriodico> prescripciones;
        private final Function<String, GestionInformesImagenes> informes;
        private final ProgramadorSeguimientoPeriodico programador;

        private ConAuditoria(ComposicionSeguridad seguridad, Function<String, GestionSeguimientoPeriodico> prescripciones,
                Function<String, GestionInformesImagenes> informes, ProgramadorSeguimientoPeriodico programador) {
            this.seguridad = seguridad;
            this.prescripciones = prescripciones;
            this.informes = informes;
            this.programador = programador;
        }

        public GestionSesiones sesiones() {
            return seguridad.sesiones();
        }

        public CitasPaciente citasPaciente(String referencia) {
            return seguridad.citasPaciente(referencia);
        }

        public GestionRolesPermisos rolesPermisos(String referencia) {
            return seguridad.rolesPermisos(referencia);
        }

        public GestionSeguimientoPeriodico seguimientoPeriodico(String referencia) {
            return prescripciones.apply(referencia);
        }

        public GestionInformesImagenes informesImagenes(String referencia) {
            return informes.apply(referencia);
        }

        public GestionAuditoria auditoria(String referencia) {
            return seguridad.auditoria(referencia);
        }

        public void iniciar() {
            programador.iniciar();
        }

        @Override
        public void close() {
            programador.close();
        }
    }

    public static Flujo crearFlujo(IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        Objects.requireNonNull(identidadMedico);
        var pacientes = new RepositorioPacientes();
        var agendas = new RepositorioAgendasMedicos();
        var solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, catalogoTiposPrueba);
        var citas = new RepositorioCitas();
        var operaciones = new OperacionesCitas(citas, solicitudes, agendas);
        var servicioCitas = new GestionCitasAdministrativoImpl(operaciones, pacientes);
        var servicioListasEspera = new ServicioListasEspera(solicitudes, servicioCitas);
        var servicioSolicitudes = new ServicioSolicitudesMedico(solicitudes);
        var servicioAgendas = new GestionAgendasMedicosImpl(agendas);

        var administrativa = new ComposicionCitasAdministrativas(
                new GestionCitasAdministrativasAdaptador(
                        servicioCitas),
                new SolicitudPruebaDiagnosticaAdaptador(servicioSolicitudes, identidadMedico),
                new GestionPacientesAdaptador(new GestionPacientesAdministrativoImpl(pacientes)),
                new GestionAgendasAdaptador(servicioAgendas));

        var servicioPaciente = new GestionCitasPacienteService(operaciones);

        return new Flujo(administrativa, servicioPaciente, servicioListasEspera, solicitudes, servicioSolicitudes,
                servicioAgendas, operaciones, new RepositorioPruebasRealizadas(), citas);
    }

    public record Flujo(ComposicionCitasAdministrativas administrativa, GestionCitasPacienteService paciente,
            ServicioListasEspera listasEspera, RepositorioSolicitudesEnMemoria repositorioSolicitudes,
            ServicioSolicitudesMedico servicioSolicitudes, GestionAgendasMedicosImpl servicioAgendas,
            OperacionesCitas operaciones, RepositorioPruebasRealizadas realizaciones, RepositorioCitas citas) {
    }

        /**
     * Composición del CU21 sobre los repositorios
     * compartidos y la seguridad del servidor.
     */
    public static final class ConEstadisticasGlobales {

        private final Flujo flujo;
        private final ComposicionSeguridad seguridad;
        private final ServicioSesiones sesiones;

        private ConEstadisticasGlobales(
                Flujo flujo,
                ComposicionSeguridad seguridad,
                ServicioSesiones sesiones) {

            this.flujo = flujo;
            this.seguridad = seguridad;
            this.sesiones = sesiones;
        }

        public ComposicionCitasAdministrativas administrativa() {
            return flujo.administrativa();
        }

        public GestionSesiones sesiones() {
            return seguridad.sesiones();
        }

        public CitasPaciente citasPaciente(String referencia) {
            return seguridad.citasPaciente(referencia);
        }

        public GestionRolesPermisos rolesPermisos(String referencia) {
            return seguridad.rolesPermisos(referencia);
        }

        public ConRealizacionPruebas conRealizacionPruebas(
                ResolutorIdentidadRealizacion resolutor,
                CatalogoTiposPrueba catalogo,
                Clock relojClinico) {

            return new ConRealizacionPruebas(
                    flujo,
                    sesiones,
                    resolutor,
                    catalogo,
                    relojClinico);
        }

        public GestionInformesOperativos informesOperativos(
                String referencia) {

            return seguridad.informesOperativos(referencia);
        }

        public GestionEstadisticasGlobales estadisticasGlobales(
                String referencia) {

            return seguridad.estadisticasGlobales(referencia);
        }
    }

    public static final class ConInformesOperativos {
        private final Flujo flujo;
        private final ComposicionSeguridad seguridad;
        private final ServicioSesiones sesiones;

        private ConInformesOperativos(Flujo flujo, ComposicionSeguridad seguridad, ServicioSesiones sesiones) {
            this.flujo = flujo;
            this.seguridad = seguridad;
            this.sesiones = sesiones;
        }

        public ComposicionCitasAdministrativas administrativa() {
            return flujo.administrativa();
        }

        public GestionSesiones sesiones() {
            return seguridad.sesiones();
        }

        public CitasPaciente citasPaciente(String referencia) {
            return seguridad.citasPaciente(referencia);
        }

        public GestionRolesPermisos rolesPermisos(String referencia) {
            return seguridad.rolesPermisos(referencia);
        }

        public ConRealizacionPruebas conRealizacionPruebas(ResolutorIdentidadRealizacion resolutor,
                CatalogoTiposPrueba catalogo, Clock relojClinico) {
            return new ConRealizacionPruebas(flujo, sesiones, resolutor, catalogo, relojClinico);
        }

        public GestionInformesOperativos informesOperativos(String referencia) {
            return seguridad.informesOperativos(referencia);
        }
    }

    public static final class ConCitasPaciente {
        private final Flujo flujo;
        private final ServicioSesiones sesiones;

        private ConCitasPaciente(Flujo flujo, ServicioSesiones sesiones) {
            this.flujo = flujo;
            this.sesiones = Objects.requireNonNull(sesiones);
        }

        public ComposicionCitasAdministrativas administrativa() {
            return flujo.administrativa();
        }

        public GestionSesiones sesiones() {
            return sesiones;
        }

        public CitasPaciente citasPaciente(String referencia) {
            return new CitasPacienteAdaptador(flujo.paciente(), () -> sesiones.admitirPaciente(referencia));
        }

        public GestionListasEspera listasEspera(String referencia) {
            return new GestionListasEsperaAdaptador(flujo.listasEspera(), sesiones, referencia);
        }

        /**
         * Habilita CU08 en el mismo flujo de citación,
         * reutilizando los servicios y las sesiones existentes.
         *
         * @param resolutor resolutor de identidad autorizada
         * @return composición de consultas del CU08
         */
        public ConConsultaSolicitudesAgendas conConsultaSolicitudesAgendas(
                ResolutorIdentidadConsulta resolutor) {
            return new ConConsultaSolicitudesAgendas(flujo, sesiones, resolutor);
        }

        /**
         * Habilita CU10 en este flujo, también disponible desde la composición de CU07.
         * El catálogo inyectado debe consultar datos locales previamente disponibles,
         * sin red, E/S ni bloqueos incompatibles con la coordinación de los almacenes.
         * Cumplir esa condición es responsabilidad del proveedor.
         */
        public ConRealizacionPruebas conRealizacionPruebas(ResolutorIdentidadRealizacion resolutor,
                CatalogoTiposPrueba catalogo, Clock relojClinico) {
            return new ConRealizacionPruebas(flujo, sesiones, resolutor, catalogo, relojClinico);
        }
    }

    /**
     * Composición del CU08 sobre los servicios compartidos
     * del flujo de citación.
     */
    public static final class ConConsultaSolicitudesAgendas {

        private final ServicioSesiones sesiones;
        private final ResolutorIdentidadConsulta resolutor;
        private final ServicioConsultaSolicitudesAgendas servicio;

        private ConConsultaSolicitudesAgendas(
                Flujo flujo,
                ServicioSesiones sesiones,
                ResolutorIdentidadConsulta resolutor) {

            this.sesiones = Objects.requireNonNull(sesiones);

            this.resolutor = Objects.requireNonNull(
                    resolutor,
                    "El resolutor de identidad es obligatorio.");

            this.servicio = new ServicioConsultaSolicitudesAgendas(
                    flujo.servicioSolicitudes(),
                    flujo.servicioAgendas());
        }

        /**
         * Obtiene el contrato de consultas vinculado
         * a una sesión autenticada.
         *
         * @param referenciaSesion referencia de la sesión
         * @return contrato de consultas del CU08
         */
        public ConsultaSolicitudesAgendas consultaSolicitudesAgendas(
                String referenciaSesion) {

            return new ConsultaSolicitudesAgendasAdaptador(
                    servicio,
                    sesiones,
                    resolutor,
                    referenciaSesion);
        }
    }

    public static final class ConRealizacionPruebas {
        private final ServicioSesiones sesiones;
        private final ResolutorIdentidadRealizacion resolutor;
        private final ServicioRealizacionPruebas servicio;

        private ConRealizacionPruebas(Flujo flujo, ServicioSesiones sesiones, ResolutorIdentidadRealizacion resolutor,
                CatalogoTiposPrueba catalogo, Clock relojClinico) {
            this.sesiones = sesiones;
            this.resolutor = Objects.requireNonNull(resolutor);
            this.servicio = new ServicioRealizacionPruebas(flujo.operaciones(), flujo.realizaciones(),
                    catalogo, relojClinico);
        }

        public GestionRealizacionPruebas realizacionPruebas(String referenciaSesion) {
            return new GestionRealizacionPruebasAdaptador(servicio, sesiones, resolutor, referenciaSesion);
        }
    }

    public static final class ConInformesImagenes {
        private final Flujo flujo;
        private final ServicioSesiones sesiones;
        private final DirectorioMedicoCu09 directorio;
        private final ConRealizacionPruebas realizacion;
        private final ServicioInformesImagenes informes;

        private ConInformesImagenes(Flujo flujo, ServicioSesiones sesiones, DirectorioMedicoCu09 directorio,
                ConRealizacionPruebas realizacion, ServicioInformesImagenes informes) {
            this.flujo = flujo;
            this.sesiones = sesiones;
            this.directorio = directorio;
            this.realizacion = realizacion;
            this.informes = informes;
        }

        public ComposicionCitasAdministrativas administrativa() {
            return flujo.administrativa();
        }

        public GestionSesiones sesiones() {
            return sesiones;
        }

        public SolicitudPruebaDiagnostica solicitudes(String referencia) {
            return new SolicitudPruebaDiagnosticaAdaptador(flujo.servicioSolicitudes(),
                    () -> sesiones.admitirMedico(referencia).flatMap(directorio::resolverIdMedicoAutorizado));
        }

        public GestionRealizacionPruebas realizacionPruebas(String referencia) {
            return realizacion.realizacionPruebas(referencia);
        }

        public GestionInformesImagenes informesImagenes(String referencia) {
            return new GestionInformesImagenesAdaptador(informes, sesiones, directorio, referencia);
        }
    }

    public static final class ConSeguimientoPeriodico implements AutoCloseable {
        private final ConCitasPaciente citasConSesiones;
        private final ResolutorIdentidadProfesional resolutor;
        private final ServicioSeguimientoPeriodico seguimiento;
        private final ServicioConsultaSeguimientoPaciente consulta;
        private final ProgramadorSeguimientoPeriodico programador;

        private ConSeguimientoPeriodico(ConCitasPaciente citasConSesiones, ResolutorIdentidadProfesional resolutor,
                ServicioSeguimientoPeriodico seguimiento, ServicioConsultaSeguimientoPaciente consulta,
                ProgramadorSeguimientoPeriodico programador) {
            this.citasConSesiones = citasConSesiones;
            this.resolutor = resolutor;
            this.seguimiento = seguimiento;
            this.consulta = consulta;
            this.programador = programador;
        }

        public ConCitasPaciente citasConSesiones() {
            return citasConSesiones;
        }

        public GestionSeguimientoPeriodico seguimientoPeriodico(String referenciaSesion) {
            return new PrescripcionSeguimientoAdaptador(seguimiento, () -> citasConSesiones.sesiones
                    .admitirMedico(referenciaSesion)
                    .flatMap(resolutor::resolverIdMedicoAutorizado));
        }

        public ConsultaSeguimientoPaciente consultaSeguimientoPaciente(String referenciaSesion) {
            return new ConsultaSeguimientoPacienteAdaptador(consulta, citasConSesiones.sesiones, referenciaSesion);
        }

        public void iniciar() {
            programador.iniciar();
        }

        @Override
        public void close() {
            programador.close();
        }
    }
}
