package es.uclm.esi.iso2.integracion.cu12;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.controlador.GestionPacientesAdaptador;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.persistencia.RepositorioPacientes;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.GestionPacientesAdministrativoImpl;

public final class DemoGestionPacientesCu12 {

    private DemoGestionPacientesCu12() {
    }

    public static void main(String[] args) {
        var autenticacion = new AutenticacionSSOService(new ProveedorSSOMock());
        var servicioPacientes = new GestionPacientesAdministrativoImpl(new RepositorioPacientes());
        var contratosPacientes = new GestionPacientesAdaptador(servicioPacientes);
        new AplicacionCliente(autenticacion, contratosPacientes).iniciar();
    }
}
