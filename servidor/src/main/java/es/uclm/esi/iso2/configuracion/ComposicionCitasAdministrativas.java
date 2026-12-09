package es.uclm.esi.iso2.configuracion;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSeguimientoPaciente;
import es.uclm.esi.iso2.contratos.ConsultaSolicitudesAgendas;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionInformesImagenes;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionRealizacionPruebas;
import es.uclm.esi.iso2.contratos.GestionSeguimientoPeriodico;
import es.uclm.esi.iso2.contratos.GestionSesiones;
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
import es.uclm.esi.iso2.integracion.ValidadorDicomDcm4che;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadConsulta;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadProfesional;
import es.uclm.esi.iso2.integracion.ResolutorIdentidadRealizacion;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioPrescripcionesSeguimiento;
import es.uclm.esi.iso2.persistencia.RepositorioPruebasRealizadas;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativoImpl;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;
import es.uclm.esi.iso2.servicio.ServicioInformesImagenes;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.ProgramadorSeguimientoPeriodico;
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
        var informes = new ServicioInformesImagenes(flujo.repositorioSolicitudes(), flujo.realizaciones(),
                directorio, catalogo, origen, new ValidadorDicomDcm4che(), reloj);
        return new ConInformesImagenes(flujo, sesiones, directorio, realizacion, informes);
    }

    private static Flujo crearFlujo(IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        Objects.requireNonNull(identidadMedico);
        var pacientes = new RepositorioPacientes();
        var agendas = new RepositorioAgendasMedicos();
        var solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, catalogoTiposPrueba);
        var operaciones = new OperacionesCitas(new RepositorioCitas(), solicitudes, agendas);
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
                servicioAgendas, operaciones, new RepositorioPruebasRealizadas());
    }

    private record Flujo(ComposicionCitasAdministrativas administrativa, GestionCitasPacienteService paciente,
            ServicioListasEspera listasEspera, RepositorioSolicitudesEnMemoria repositorioSolicitudes,
            ServicioSolicitudesMedico servicioSolicitudes, GestionAgendasMedicosImpl servicioAgendas,
            OperacionesCitas operaciones, RepositorioPruebasRealizadas realizaciones) {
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
