package es.uclm.esi.iso2.cliente.configuracion;

import javax.swing.JPanel;

/** Permite montar la composición real sin ventana y sin ampliar la API de producción. */
public final class PanelClienteCu07Prueba {
    private PanelClienteCu07Prueba() { }

    public static JPanel montar(AplicacionCliente aplicacion) {
        return aplicacion.crearNavegador().getPanelPrincipal();
    }
}
