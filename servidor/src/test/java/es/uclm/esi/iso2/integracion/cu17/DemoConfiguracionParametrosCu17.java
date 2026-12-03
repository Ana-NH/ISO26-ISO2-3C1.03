package es.uclm.esi.iso2.integracion.cu17;

import es.uclm.esi.iso2.cliente.configuracion.AplicacionCliente;
import es.uclm.esi.iso2.contratos.AutenticacionSSO;
import es.uclm.esi.iso2.contratos.GestionParametrosSistema;
import es.uclm.esi.iso2.controlador.GestionParametrosSistemaAdaptador;
import es.uclm.esi.iso2.integracion.ProveedorSSOMock;
import es.uclm.esi.iso2.persistencia.RepositorioParametrosSistema;
import es.uclm.esi.iso2.servicio.AutenticacionSSOService;
import es.uclm.esi.iso2.servicio.GestionParametrosSistemaImpl;

/**
 * Lanzador de demostración gráfica en entorno de pruebas para CU17 (no incluido en producción).
 */
public final class DemoConfiguracionParametrosCu17 {

    private DemoConfiguracionParametrosCu17() {
    }

    public static void main(String[] args) {
        AutenticacionSSO autenticacion = new AutenticacionSSOService(new ProveedorSSOMock());
        RepositorioParametrosSistema repositorio = new RepositorioParametrosSistema();
        GestionParametrosSistema gestionParametros =
                new GestionParametrosSistemaAdaptador(new GestionParametrosSistemaImpl(repositorio));

        new AplicacionCliente(autenticacion, gestionParametros).iniciar();
    }
}