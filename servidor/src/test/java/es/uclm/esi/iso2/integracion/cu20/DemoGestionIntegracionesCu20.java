package es.uclm.esi.iso2.integracion.cu20;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.controlador.GestionIntegracionesAdaptador;
import es.uclm.esi.iso2.integracion.IntegracionHospitalariaDoble;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.ServicioIntegracionHospitalaria;

/** Lanzador de demostración gráfica de CU20 con una integración externa simulada. */
public final class DemoGestionIntegracionesCu20 {

    private DemoGestionIntegracionesCu20() {
    }

    public static void main(String[] args) {
        var autenticacion = new AutenticacionSSOService(new ProveedorSSOMock());
        var integracionExterna = new IntegracionHospitalariaDoble();
        var servicio = new ServicioIntegracionHospitalaria(integracionExterna);
        var gestionIntegraciones = new GestionIntegracionesAdaptador(servicio);

        AplicacionCliente.conGestionIntegraciones(autenticacion, gestionIntegraciones).iniciar();
    }
}
