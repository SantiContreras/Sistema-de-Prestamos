package VistaV2;

import java.awt.*;
import javax.swing.*;

/** Ventanas centradas y contenidas dentro del área útil del monitor. */
public final class VentanasAdaptativasV2 {
    private VentanasAdaptativasV2() {}
    public static void ajustar(Window ventana, Component referencia, int ancho, int alto) {
        if(ventana instanceof JDialog d){ d.setIconImage(PremiumUIV2.imagenMarca(48)); TemaPremiumV2.aplicar(d.getContentPane()); }
        GraphicsConfiguration gc = referencia == null ? null : referencia.getGraphicsConfiguration();
        if (gc == null) gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle area = new Rectangle(gc.getBounds());
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        area.x += insets.left; area.y += insets.top;
        area.width -= insets.left + insets.right;
        area.height -= insets.top + insets.bottom;
        int w = Math.max(320, Math.min(ancho, area.width - 28));
        int h = Math.max(260, Math.min(alto, area.height - 28));
        ventana.setMinimumSize(new Dimension(Math.min(w, 360), Math.min(h, 300)));
        ventana.setSize(w, h);
        ventana.setLocation(area.x + (area.width - w)/2, area.y + (area.height - h)/2);
    }
    /** Scroll vertical de formulario, sin ocultar botones al reducir la altura. */
    public static JScrollPane formulario(JComponent contenido) {
        JScrollPane scroll = new JScrollPane(contenido,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        return scroll;
    }
}
