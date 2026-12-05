package es.uclm.esi.iso2.configuracion;

import java.util.Objects;
import java.util.function.Predicate;

import es.uclm.esi.iso2.contratos.CitasPaciente;
import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionListasEspera;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.GestionSesiones;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.controlador.CitasPacienteAdaptador;
import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionCitasAdministrativasAdaptador;
import es.uclm.esi.iso2.controlador.GestionListasEsperaAdaptador;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativoImpl;
import es.uclm.esi.iso2.servicio.GestionCitasPacienteService;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;
import es.uclm.esi.iso2.servicio.OperacionesCitas;
import es.uclm.esi.iso2.servicio.ServicioListasEspera;
import es.uclm.esi.iso2.servicio.ServicioSesiones;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

/** Contratos del flujo de citación respaldados por un conjunto común de repositorios. */
public record ComposicionCitasAdministrativas(GestionCitasAdministrativas citas,
        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas) {

    public static ComposicionCitasAdministrativas enMemoria(
            IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        return crearFlujo(identidadMedico, catalogoTiposPrueba).administrativa();
    }

    /** Ensamblaje de servidor de los contratos de citación y de sesión en una JVM. */
    public static ConCitasPaciente enMemoriaConCitasPaciente(
            IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba, ServicioSesiones sesiones) {
        return new ConCitasPaciente(crearFlujo(identidadMedico, catalogoTiposPrueba), sesiones);
    }

    private static Flujo crearFlujo(IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        Objects.requireNonNull(identidadMedico);
        var pacientes = new RepositorioPacientes();
        var agendas = new RepositorioAgendasMedicos();
        var solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, catalogoTiposPrueba);
        var operaciones = new OperacionesCitas(new RepositorioCitas(), solicitudes, agendas);
        var servicioCitas = new GestionCitasAdministrativoImpl(operaciones, pacientes);
        var servicioListasEspera = new ServicioListasEspera(solicitudes, servicioCitas);

        var administrativa = new ComposicionCitasAdministrativas(
                new GestionCitasAdministrativasAdaptador(
                        servicioCitas),
                new SolicitudPruebaDiagnosticaAdaptador(new ServicioSolicitudesMedico(solicitudes), identidadMedico),
                new GestionPacientesAdaptador(new GestionPacientesAdministrativoImpl(pacientes)),
                new GestionAgendasAdaptador(new GestionAgendasMedicosImpl(agendas)));
        var servicioPaciente = new GestionCitasPacienteService(operaciones);
        return new Flujo(administrativa, servicioPaciente, servicioListasEspera);
    }

    private record Flujo(ComposicionCitasAdministrativas administrativa, GestionCitasPacienteService paciente,
            ServicioListasEspera listasEspera) {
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
    }
}
