package Vistas.componentes;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

public class EstadoCellRenderer extends DefaultTableCellRenderer {
    @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column){
        JLabel c=(JLabel)super.getTableCellRendererComponent(table,value,selected,focus,row,column);
        c.setHorizontalAlignment(SwingConstants.CENTER);
        c.setFont(new Font("Segoe UI",Font.BOLD,12));
        if(!selected){
            String s=value==null?"":value.toString().trim().toUpperCase();
            boolean ok=s.contains("PAG")||s.contains("ACTIV")||s.contains("VIGENTE")||s.contains("HABILIT")||s.contains("CANCELADO")||s.contains("AL DÍA");
            boolean blue=s.contains("SIN VENCIM");
            boolean bad=s.contains("PEND")||(!blue && s.contains("VENC"))||s.contains("INACT")||s.contains("BLOQ")||s.contains("MOROS")||s.contains("ATRAS");
            c.setForeground(blue?new Color(3,105,161):ok?new Color(5,120,87):bad?new Color(185,28,28):TemaPrestamin.TEXTO);
            c.setBackground(blue?new Color(224,242,254):ok?new Color(236,253,245):bad?new Color(254,242,242):Color.WHITE);
        }
        return c;
    }
}
