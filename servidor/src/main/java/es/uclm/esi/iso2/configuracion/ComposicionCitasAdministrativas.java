package es.uclm.esi.iso2.configuracion;

import java.util.Objects;
import java.util.function.Predicate;

import es.uclm.esi.iso2.contratos.GestionAgendas;
import es.uclm.esi.iso2.contratos.GestionCitasAdministrativas;
import es.uclm.esi.iso2.contratos.GestionPacientes;
import es.uclm.esi.iso2.contratos.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionCitasAdministrativasAdaptador;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioCitas;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesEnMemoria;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionCitasAdministrativoImpl;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

/** Contratos del flujo de citación respaldados por un conjunto común de repositorios. */
public record ComposicionCitasAdministrativas(GestionCitasAdministrativas citas,
        SolicitudPruebaDiagnostica solicitudes, GestionPacientes pacientes, GestionAgendas agendas) {

    public static ComposicionCitasAdministrativas enMemoria(
            IdentidadMedico identidadMedico, Predicate<String> catalogoTiposPrueba) {
        Objects.requireNonNull(identidadMedico);
        var pacientes = new RepositorioPacientes();
        var agendas = new RepositorioAgendasMedicos();
        var solicitudes = new RepositorioSolicitudesEnMemoria(pacientes, catalogoTiposPrueba);
        var citas = new RepositorioCitas();

        return new ComposicionCitasAdministrativas(
                new GestionCitasAdministrativasAdaptador(
                        new GestionCitasAdministrativoImpl(citas, solicitudes, pacientes, agendas)),
                new SolicitudPruebaDiagnosticaAdaptador(new ServicioSolicitudesMedico(solicitudes), identidadMedico),
                new GestionPacientesAdaptador(new GestionPacientesAdministrativoImpl(pacientes)),
                new GestionAgendasAdaptador(new GestionAgendasMedicosImpl(agendas)));
    }
}
