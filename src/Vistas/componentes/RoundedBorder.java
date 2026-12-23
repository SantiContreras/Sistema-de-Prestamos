package Vistas.componentes;
import java.awt.*;
import javax.swing.border.AbstractBorder;
public class RoundedBorder extends AbstractBorder {
    private final Color color; private final int radius;
    public RoundedBorder(Color color,int radius){this.color=color;this.radius=radius;}
    @Override public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g2.setColor(color);g2.drawRoundRect(x,y,w-1,h-1,radius,radius);g2.dispose();}
    @Override public Insets getBorderInsets(Component c){return new Insets(7,10,7,10);}
}
