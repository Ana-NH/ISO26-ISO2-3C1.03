
package es.uclm.esi.iso2.integracion.cu14;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;

import es.uclm.esi.iso2.controlador.GestionAgendasAdaptador;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador;
import es.uclm.esi.iso2.controlador.GestionIntegracionesAdaptador;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;

import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;

import es.uclm.esi.iso2.modelo.EstadoHueco;
import es.uclm.esi.iso2.modelo.HuecoAgenda;

import es.uclm.esi.iso2.persistencia.RepositorioAgendasMedicos;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;

import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.GestionAgendasMedicosImpl;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;
import es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;

/**
 * Demostración conjunta de los casos de uso de la
 * iteración 1 de Elaboración.
 *
 * Permite comprobar especialmente la convivencia
 * de CU12 y CU14 en el área administrativa.
 *
 * Lanzador exclusivo del entorno de pruebas.
 */
public final class DemoNavegacionAdministrativaCu14 {

    private DemoNavegacionAdministrativaCu14() {
    }

    public static void main(String[] args) {

        // CU00: Autenticación.

        var autenticacion = new AutenticacionSSOService(
                new ProveedorSSOMock());

        // CU12: Gestión de pacientes.

        var repositorioPacientes =
                new RepositorioPacientes();

        var servicioPacientes =
                new GestionPacientesAdministrativoImpl(
                        repositorioPacientes);

        var gestionPacientes =
                new GestionPacientesAdaptador(
                        servicioPacientes);

        // CU17: Configuración de parámetros.

        var repositorioParametros =
                new RepositorioParametrosSistema();

        var servicioParametros =
                new GestionParametrosSistemaImpl(
                        repositorioParametros);

        var gestionParametros =
                new GestionParametrosSistemaAdaptador(
                        servicioParametros);

        // CU06: Solicitudes de pruebas diagnósticas.

        var repositorioSolicitudes =
                new RepositorioSolicitudesMock();

        var servicioSolicitudes =
                new ServicioSolicitudesMedico(
                        repositorioSolicitudes);

        IdentidadMedico identidadSimulada =
                () -> Optional.of("MED-PRUEBA");

        var solicitudes =
                new SolicitudPruebaDiagnosticaAdaptador(
                        servicioSolicitudes,
                        identidadSimulada);

        // CU20: Gestión de integraciones.

        var integracionExterna =
                new IntegracionHospitalariaDoble();

        var servicioIntegraciones =
                new ServicioIntegracionHospitalaria(
                        integracionExterna);

        var gestionIntegraciones =
                new GestionIntegracionesAdaptador(
                        servicioIntegraciones);

        // CU14: Gestión de agendas.

        var repositorioAgendas =
                new RepositorioAgendasMedicos();

        cargarDatosDemostracion(repositorioAgendas);

        var servicioAgendas =
                new GestionAgendasMedicosImpl(
                        repositorioAgendas);

        var gestionAgendas =
                new GestionAgendasAdaptador(
                        servicioAgendas);

        // Composición conjunta mediante la aplicación común.

        AplicacionCliente.conGestionAgendas(
                autenticacion,
                gestionPacientes,
                gestionParametros,
                solicitudes,
                gestionIntegraciones,
                gestionAgendas
        ).iniciar();
    }

    private static void cargarDatosDemostracion(
            RepositorioAgendasMedicos repositorio) {

        LocalDate fecha = LocalDate.of(2026, 12, 4);

        guardarHueco(
                repositorio,
                "H-001",
                "MED-101",
                fecha,
                "09:00",
                "09:30",
                EstadoHueco.DISPONIBLE);

        guardarHueco(
                repositorio,
                "H-002",
                "MED-101",
                fecha,
                "09:30",
                "10:00",
                EstadoHueco.OCUPADO);

        guardarHueco(
                repositorio,
                "H-003",
                "MED-101",
                fecha,
                "10:00",
                "10:30",
                EstadoHueco.BLOQUEADO);
    }

    private static void guardarHueco(
            RepositorioAgendasMedicos repositorio,
            String idHueco,
            String idMedico,
            LocalDate fecha,
            String inicio,
            String fin,
            EstadoHueco estado) {

        HuecoAgenda hueco = new HuecoAgenda(
                idHueco,
                idMedico,
                fecha,
                LocalTime.parse(inicio),
                LocalTime.parse(fin));

        hueco.setEstado(estado);

        repositorio.guardar(hueco);
    }
}
