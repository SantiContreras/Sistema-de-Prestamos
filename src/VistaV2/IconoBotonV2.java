package VistaV2;

import java.awt.*;
import javax.swing.*;

/** Iconos vectoriales nítidos, sin imágenes ni dependencias externas. */
public final class IconoBotonV2 implements Icon {
    public enum Tipo { BUSCAR, ACTUALIZAR, SIMULAR, CONFIRMAR, CALENDARIO }
    private final Tipo tipo;
    private final Color color;
    public IconoBotonV2(Tipo tipo, Color color) { this.tipo=tipo; this.color=color; }
    @Override public int getIconWidth() { return 18; }
    @Override public int getIconHeight() { return 18; }
    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D d=(Graphics2D)g.create();
        d.translate(x,y);
        d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        d.setColor(color);
        d.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch(tipo) {
            case BUSCAR -> { d.drawOval(2,2,10,10); d.drawLine(11,11,16,16); }
            case ACTUALIZAR -> { d.drawArc(2,2,14,14,35,285); d.drawLine(14,2,16,8); d.drawLine(14,2,9,4); }
            case SIMULAR -> { d.drawRoundRect(2,2,14,14,2,2); d.drawLine(5,6,13,6); d.drawLine(5,10,7,10); d.drawLine(10,10,13,10); d.drawLine(5,13,7,13); d.drawLine(10,13,13,13); }
            case CONFIRMAR -> { d.drawOval(2,2,14,14); d.drawLine(5,9,8,12); d.drawLine(8,12,13,6); }
            case CALENDARIO -> { d.drawRoundRect(2,4,14,12,2,2); d.drawLine(2,8,16,8); d.drawLine(6,2,6,6); d.drawLine(12,2,12,6); d.fillOval(6,10,2,2); d.fillOval(10,10,2,2); }
        }
        d.dispose();
    }
}
