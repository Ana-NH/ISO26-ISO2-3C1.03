package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Objects;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Acciones comunes de los informes operativos y las estadísticas globales. */
final class CabeceraInforme extends JPanel {
    private final JButton actualizar = new JButton("Actualizar");
    private Runnable accionActualizar = () -> { };
    private Runnable accionVolver = () -> { };
    private Runnable accionCerrarSesion = () -> { };

    CabeceraInforme(String texto, Color principal) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        var titulo = new JLabel(texto);
        titulo.setForeground(principal);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.WEST);

        var volver = new JButton("Volver");
        var cerrarSesion = new JButton("Cerrar sesión");
        actualizar.setBackground(principal);
        actualizar.setForeground(Color.WHITE);
        actualizar.addActionListener(evento -> accionActualizar.run());
        volver.addActionListener(evento -> accionVolver.run());
        cerrarSesion.addActionListener(evento -> accionCerrarSesion.run());

        var acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(volver);
        acciones.add(cerrarSesion);
        acciones.add(actualizar);
        add(acciones, BorderLayout.EAST);
    }

    void alActualizar(Runnable accion) {
        accionActualizar = Objects.requireNonNull(accion);
    }

    void alVolver(Runnable accion) {
        accionVolver = Objects.requireNonNull(accion);
    }

    void alCerrarSesion(Runnable accion) {
        accionCerrarSesion = Objects.requireNonNull(accion);
    }

    void permitirActualizar(boolean permitir) {
        actualizar.setEnabled(permitir);
    }
}
