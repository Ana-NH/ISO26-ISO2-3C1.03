package es.uclm.esi.iso2.cliente.configuracion;

import javax.swing.JPanel;

public final class PanelIntegrado {
    private PanelIntegrado() {
    }

    public static JPanel crear(AplicacionCliente aplicacion) {
        return aplicacion.crearNavegador().getPanelPrincipal();
    }
}
