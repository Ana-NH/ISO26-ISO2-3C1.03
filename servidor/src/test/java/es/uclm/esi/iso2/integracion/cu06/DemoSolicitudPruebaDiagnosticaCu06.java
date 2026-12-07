package es.uclm.esi.iso2.integracion.cu06;

import java.util.Optional;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.controlador.SolicitudPruebaDiagnosticaAdaptador;
import es.uclm.esi.iso2.integracion.IdentidadMedico;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.persistencia.RepositorioSolicitudesMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioSolicitudesMedico;

/** Demostración de CU06 con identidad médica simulada y almacenamiento en memoria. */
public final class DemoSolicitudPruebaDiagnosticaCu06 {

    private DemoSolicitudPruebaDiagnosticaCu06() {
    }

    public static void main(String[] args) {
        var autenticacion = new AutenticacionSSOService(new ProveedorSSOMock());
        var repositorio = new RepositorioSolicitudesMock();
        var servicio = new ServicioSolicitudesMedico(repositorio);
        IdentidadMedico identidadSimulada = () -> Optional.of("MED-PRUEBA");
        var solicitudes = new SolicitudPruebaDiagnosticaAdaptador(servicio, identidadSimulada);

        AplicacionCliente.conSolicitudesMedico(autenticacion, solicitudes).iniciar();
    }
}
