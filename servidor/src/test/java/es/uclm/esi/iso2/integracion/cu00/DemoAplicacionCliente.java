package es.uclm.esi.iso2.integracion.cu00;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;

public final class DemoAplicacionCliente {

    private DemoAplicacionCliente() {
    }

    public static void main(String[] args) {
        var servicio = new AutenticacionSSOService(new ProveedorSSOMock());
        new AplicacionCliente(servicio).iniciar();
    }
}
