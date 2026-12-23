package VistaV2;
import java.awt.*;
import javax.swing.*;
/** Iconos vectoriales livianos para todos los submenús. */
public final class SubmenuIconoV2 implements Icon {
 private final String name;
 public SubmenuIconoV2(String name){this.name=name.toLowerCase(java.util.Locale.ROOT);}
 public int getIconWidth(){return 32;}public int getIconHeight(){return 19;}
 public void paintIcon(Component c,Graphics g,int x,int y){
  Graphics2D a=(Graphics2D)g.create();a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  a.setColor(new Color(171,216,255));a.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
  int px=x+9,py=y+3;
  if(name.contains("anterior")){a.drawOval(px,py+2,13,13);a.drawLine(px+6,py+8,px+6,py+4);a.drawLine(px+6,py+8,px+10,py+10);}
  else if(name.contains("nuevo")){a.drawRoundRect(px,py+2,14,13,3,3);a.drawLine(px+7,py+5,px+7,py+12);a.drawLine(px+4,py+8,px+10,py+8);}
  else if(name.contains("lista")){a.drawRoundRect(px,py+2,14,13,2,2);for(int i=0;i<3;i++)a.drawLine(px+4,py+5+i*4,px+11,py+5+i*4);}
  else if(name.contains("simulador")){a.drawRoundRect(px,py+2,14,13,2,2);a.drawLine(px+3,py+6,px+11,py+6);a.fillOval(px+4,py+9,2,2);a.fillOval(px+9,py+9,2,2);}
  else {a.drawRoundRect(px,py+3,14,12,3,3);a.drawLine(px+3,py+7,px+11,py+7);}
  a.dispose();
 }
}
