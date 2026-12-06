package es.uclm.esi.iso2.cliente.vista;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public final class VisorImagenDicom extends JPanel {
    private final Lienzo lienzo = new Lienzo();
    private final JScrollPane desplazamiento = new JScrollPane(lienzo);
    private final JButton reducir = new JButton("−");
    private final JButton ampliar = new JButton("+");
    private final JButton normal = new JButton("100 %");
    private final JButton ajustar = new JButton("Ajustar");
    private BufferedImage imagen;
    private int zoomManual;

    public VisorImagenDicom() {
        super(new BorderLayout());
        var controles = new JPanel();
        reducir.setToolTipText("Reducir zoom");
        ampliar.setToolTipText("Ampliar zoom");
        for (var boton : new JButton[] {reducir, ampliar, normal, ajustar}) {
            controles.add(boton);
        }
        reducir.addActionListener(evento -> cambiarZoom(false));
        ampliar.addActionListener(evento -> cambiarZoom(true));
        normal.addActionListener(evento -> zoom(100));
        ajustar.addActionListener(evento -> zoom(0));
        desplazamiento.setPreferredSize(new Dimension(320, 220));
        add(desplazamiento, BorderLayout.CENTER);
        add(controles, BorderLayout.SOUTH);
        mostrar(null);
    }

    public void mostrar(BufferedImage nuevaImagen) {
        imagen = nuevaImagen;
        zoom(0);
        desplazamiento.getViewport().setViewPosition(new java.awt.Point());
        for (var boton : new JButton[] {reducir, ampliar, normal, ajustar}) {
            boton.setEnabled(imagen != null);
        }
    }

    private void cambiarZoom(boolean aumentar) {
        double base = escala() * 4;
        int escalon = aumentar ? (int) Math.floor(base) + 1 : (int) Math.ceil(base) - 1;
        zoom(Math.clamp(escalon * 25, 25, 400));
    }

    private void zoom(int porcentaje) {
        zoomManual = porcentaje;
        lienzo.revalidate();
        lienzo.repaint();
    }

    double escala() {
        if (imagen == null) {
            return 0;
        }
        if (zoomManual != 0) {
            return zoomManual / 100.0;
        }
        Dimension area = desplazamiento.getViewport().getExtentSize();
        return Math.min(1, Math.min((double) area.width / imagen.getWidth(),
                (double) area.height / imagen.getHeight()));
    }

    private final class Lienzo extends JPanel implements javax.swing.Scrollable {
        @Override public Dimension getPreferredSize() {
            if (imagen == null || zoomManual == 0) {
                return new Dimension();
            }
            return new Dimension((int) Math.ceil(imagen.getWidth() * escala()),
                    (int) Math.ceil(imagen.getHeight() * escala()));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            double escala = escala();
            if (escala <= 0) {
                return;
            }
            var copia = (Graphics2D) graphics.create();
            try {
                copia.translate((getWidth() - imagen.getWidth() * escala) / 2,
                        (getHeight() - imagen.getHeight() * escala) / 2);
                copia.scale(escala, escala);
                copia.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                copia.drawImage(imagen, 0, 0, null);
            } finally {
                copia.dispose();
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(320, 220); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle area, int eje, int sentido) { return 16; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle area, int eje, int sentido) {
            return Math.max(16, (eje == javax.swing.SwingConstants.HORIZONTAL ? area.width : area.height) - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return zoomManual == 0 || getPreferredSize().width <= desplazamiento.getViewport().getWidth();
        }
        @Override public boolean getScrollableTracksViewportHeight() {
            return zoomManual == 0 || getPreferredSize().height <= desplazamiento.getViewport().getHeight();
        }
    }
}
