package VistaV2;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/** Estilo visual compartido; no realiza operaciones de base de datos. */
public final class PrestaminEstiloV2 {
    public static final Color AZUL = new Color(28,88,178);
    public static final Color OSCURO = new Color(20,57,116);
    public static final Color FONDO = new Color(243,247,253);
    public static final Color BORDE = new Color(220,232,246);
    public static final Color TEXTO = new Color(35,58,90);
    public static final Color VERDE = new Color(19,139,107);
    private PrestaminEstiloV2() {}
    public static JPanel tarjeta(LayoutManager layout) {
        JPanel p=new JPanel(layout);p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(15,17,15,17)));
        return p;
    }
    public static JButton boton(String texto, Color fondo) {
        JButton b=new JButton(texto);b.setFont(new Font("Segoe UI",Font.BOLD,12));
        b.setBackground(fondo);b.setForeground(Color.WHITE);b.setOpaque(true);
        b.setFocusPainted(false);b.setBorder(new EmptyBorder(11,16,11,16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
    public static void campo(JComponent c) {
        c.setFont(new Font("Segoe UI",Font.PLAIN,13));c.setBackground(Color.WHITE);
        c.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(7,9,7,9)));
    }
    public static void tabla(JTable t) {
        t.setFont(new Font("Segoe UI",Font.PLAIN,12));t.setRowHeight(36);
        t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));
        t.setSelectionBackground(new Color(213,232,254));t.setSelectionForeground(OSCURO);
        t.setFillsViewportHeight(true);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JTableHeader h=t.getTableHeader();h.setOpaque(true);h.setBackground(AZUL);
        h.setForeground(Color.WHITE);h.setFont(new Font("Segoe UI",Font.BOLD,12));
        h.setPreferredSize(new Dimension(0,39));h.setReorderingAllowed(false);
        DefaultTableCellRenderer header=new DefaultTableCellRenderer();
        header.setHorizontalAlignment(SwingConstants.CENTER);header.setOpaque(true);
        header.setBackground(AZUL);header.setForeground(Color.WHITE);
        header.setFont(new Font("Segoe UI",Font.BOLD,12));
        header.setBorder(new EmptyBorder(0,8,0,8));
        for(int i=0;i<t.getColumnCount();i++)t.getColumnModel().getColumn(i).setHeaderRenderer(header);
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column){
                super.getTableCellRendererComponent(table,value,selected,focus,row,column);
                setBorder(new EmptyBorder(0,11,0,11));
                if(!selected)setBackground(row%2==0?Color.WHITE:new Color(241,247,254));
                setForeground(TEXTO);return this;
            }
        });
    }
    public static JLabel titulo(String text){JLabel l=new JLabel(text);l.setForeground(OSCURO);l.setFont(new Font("Segoe UI",Font.BOLD,16));return l;}
}
