package es.uclm.esi.iso2.cliente.vista;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;

final class CamposFormulario {
    private CamposFormulario() {
    }

    static void agregar(JPanel panel, int fila, String texto, Component campo) {
        var restricciones = new GridBagConstraints();
        restricciones.gridy = fila;
        restricciones.anchor = GridBagConstraints.LINE_START;
        restricciones.insets = new Insets(3, 6, 3, 6);
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        restricciones.gridx = 0;
        panel.add(etiqueta, restricciones);
        restricciones.gridx = 1;
        restricciones.weightx = 1;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, restricciones);
    }
}
