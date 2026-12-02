package es.uclm.esi.iso2.cliente.navegacion;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import es.uclm.esi.iso2.cliente.vista.VistaInicioSesion;
import es.uclm.esi.iso2.contratos.Rol;

public class NavegadorAplicacion {

    private static final String TARJETA_INICIO_SESION = "inicio-sesion";

    private final CardLayout gestorTarjetas;
    private final JPanel panelPrincipal;
    private final Map<Rol, String> tarjetasPorRol;

    public NavegadorAplicacion(VistaInicioSesion vistaInicioSesion) {
        gestorTarjetas = new CardLayout();
        panelPrincipal = new JPanel(gestorTarjetas);
        tarjetasPorRol = new EnumMap<>(Rol.class);
        panelPrincipal.add(vistaInicioSesion, TARJETA_INICIO_SESION);

        for (Rol rol : Rol.values()) {
            String nombreTarjeta = "destino-" + rol.name();
            panelPrincipal.add(crearDestinoInicial(rol), nombreTarjeta);
            tarjetasPorRol.put(rol, nombreTarjeta);
        }

        mostrarInicioSesion();
    }

    public JPanel getPanelPrincipal() {
        return panelPrincipal;
    }

    public void mostrarInicioSesion() {
        gestorTarjetas.show(panelPrincipal, TARJETA_INICIO_SESION);
    }

    public boolean mostrarVistaSegunRol(Rol rol) {
        String nombreTarjeta = tarjetasPorRol.get(rol);
        if (nombreTarjeta == null) {
            return false;
        }
        gestorTarjetas.show(panelPrincipal, nombreTarjeta);
        return true;
    }

    private JPanel crearDestinoInicial(Rol rol) {
        JPanel destino = new JPanel(new BorderLayout());
        destino.setBackground(Color.WHITE);

        JLabel titulo = new JLabel("Área inicial: " + rol.name(), SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(new Color(31, 78, 95));
        destino.add(titulo, BorderLayout.CENTER);

        return destino;
    }
}
