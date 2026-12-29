package VistaV2;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Recursos gráficos locales de Prestamin. Sin dependencias ni acceso a datos. */
public final class PremiumUIV2 {
    public static final Color FONDO = new Color(239,242,252), BLANCO = new Color(250,250,254),
            TEXTO = new Color(12,26,62), SUAVE = new Color(80,91,119),
            AZUL = new Color(22,55,126), VIOLETA = new Color(80,45,194),
            VERDE = new Color(5,128,35), NAVY = new Color(10,24,50),
            LINEA = new Color(207,214,235), FILA = new Color(239,241,251),
            SELECCION = new Color(220,211,250);
    private static final String FAMILIA = elegirFuente();
    private static String elegirFuente(){
        java.util.List<String> fuentes=java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        return fuentes.contains("Segoe UI")?"Segoe UI":fuentes.contains("Open Sans")?"Open Sans":"SansSerif";
    }
    private PremiumUIV2() {}
    public static Font fuente(int estilo,int puntos) { return new Font(FAMILIA,estilo,puntos); }
    public static Graphics2D graficos(Graphics g) {
        Graphics2D a=(Graphics2D)g.create();
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        a.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return a;
    }
    public static JLabel etiqueta(String texto,int size,int style,Color color) {
        JLabel l=new JLabel(texto);l.setFont(fuente(style,size));l.setForeground(color);return l;
    }
    public static JPanel limpio(LayoutManager l) { JPanel p=new JPanel(l);p.setOpaque(false);return p; }
    public static JPanel fondo(LayoutManager l) {
        JPanel p=new JPanel(l) {
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=graficos(g);
                a.setPaint(new GradientPaint(0,0,new Color(242,244,253), getWidth(),getHeight(),new Color(233,236,249)));
                a.fillRect(0,0,getWidth(),getHeight());a.dispose();
            }
        };
        p.setOpaque(false);return p;
    }
    /** Tarjetas con sombra pintada dentro del componente: no requiere transparencia de ventana. */
    public static JPanel tarjeta(LayoutManager l,Color color,boolean sombra,int padding) {
        return tarjeta(l,color,color,sombra,padding,18);
    }
    public static JPanel tarjeta(LayoutManager l,Color color,boolean sombra,int padding,int radio) {return tarjeta(l,color,color,sombra,padding,radio);}
    public static JPanel tarjeta(LayoutManager l,Color color,Color finalColor,boolean sombra,int padding,int radio) {
        JPanel p=new JPanel(l){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=graficos(g);
                int inset=sombra?5:1, w=getWidth()-inset*2, h=getHeight()-inset*2-(sombra?3:0);
                if(w<=0||h<=0){a.dispose();return;}
                if(sombra){
                    for(int i=5;i>=1;i--){
                        a.setColor(new Color(39,49,98,5+(5-i)*3));
                        a.fillRoundRect(inset-i, inset+3-i,w+2*i,h+2*i,radio+i*2,radio+i*2);
                    }
                }
                a.setPaint(new GradientPaint(0,0,color,getWidth(),getHeight(),finalColor));
                a.fillRoundRect(inset,inset,w,h,radio,radio);
                a.setColor(new Color(110,123,174,30));a.drawRoundRect(inset,inset,w-1,h-1,radio,radio);
                a.dispose();
            }
        };
        int extra=sombra?5:1;
        p.setOpaque(false);p.setBorder(new EmptyBorder(padding+extra,padding+extra,padding+extra+(sombra?3:0),padding+extra));
        return p;
    }
    public static JButton boton(String texto,Color color,String icono) {
        JButton b=new JButton(texto){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=graficos(g);
                Color base=!isEnabled()?new Color(154,165,186):getModel().isPressed()?color.darker():getModel().isRollover()?color.brighter():color;
                if(isEnabled()){a.setColor(new Color(26,39,91,30));a.fillRoundRect(1,4,getWidth()-2,getHeight()-4,12,12);}
                a.setPaint(new GradientPaint(0,0,base.brighter(),getWidth(),getHeight(),base));
                a.fillRoundRect(0,0,getWidth()-1,getHeight()-3,12,12);
                if(hasFocus()){a.setColor(new Color(210,217,255));a.setStroke(new BasicStroke(2));a.drawRoundRect(2,2,getWidth()-5,getHeight()-7,9,9);}
                a.dispose();super.paintComponent(g);
            }
        };
        b.setFont(fuente(Font.BOLD,13));b.setForeground(Color.WHITE);
        b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6,12,8,12));b.setIconTextGap(8);
        if(icono!=null)b.setIcon(icono(icono,20,Color.WHITE));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
    public static void campo(JComponent c) {
        c.setFont(fuente(Font.PLAIN,13));c.setForeground(TEXTO);c.setBackground(new Color(250,251,255));
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINEA,1,true),new EmptyBorder(6,9,6,9)));
        c.setPreferredSize(new Dimension(130,34));c.setMinimumSize(new Dimension(80,34));
    }
    public static JLabel medallon(String icono,int size,Color fondo,Color color) {
        JLabel l=new JLabel(icono(icono,(int)(size*.58),color),SwingConstants.CENTER){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=graficos(g);a.setColor(fondo);int d=Math.min(getWidth(),getHeight());
                a.fillOval((getWidth()-d)/2,(getHeight()-d)/2,d,d);a.dispose();super.paintComponent(g);
            }
        };
        l.setPreferredSize(new Dimension(size,size));return l;
    }
    public static Icon icono(String tipo,int size,Color color){return new Trazo(tipo,size,color);}
    public static Icon marca(int size){
        return new Icon(){
            public int getIconWidth(){return size;}public int getIconHeight(){return size;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                Graphics2D a=graficos(g);a.translate(x,y);
                a.setPaint(new GradientPaint(0,0,new Color(92,59,220),size,size,new Color(37,44,132)));
                a.fillRoundRect(0,0,size,size,size/3,size/3);
                new Trazo("marca",size*3/4,Color.WHITE).paintIcon(c,a,size/8,size/8);a.dispose();
            }
        };
    }
    public static Image imagenMarca(int size){
        BufferedImage i=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=i.createGraphics();marca(size).paintIcon(null,g,0,0);g.dispose();return i;
    }
    /** Iconos vectoriales originales, trazos coherentes de 24x24. */
    private static class Trazo implements Icon {
        final String tipo; final int size; final Color color;
        Trazo(String tipo,int size,Color color){this.tipo=tipo;this.size=size;this.color=color;}
        public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        private void lines(Graphics2D a,double... xy){Path2D p=new Path2D.Double();p.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);a.draw(p);}
        private void box(Graphics2D a,int x,int y,int w,int h){a.drawRoundRect(x,y,w,h,3,3);}
        public void paintIcon(Component c,Graphics g,int x,int y){
            Graphics2D a=graficos(g);a.translate(x,y);a.scale(size/24.0,size/24.0);a.setColor(color);
            a.setStroke(new BasicStroke(1.85f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(tipo){
                case "marca": lines(a,4,18,4,6,11,6,14,9,11,12,4,12);lines(a,12,18,16,14,19,16,21,10);break;
                case "dashboard": for(int r=0;r<2;r++)for(int k=0;k<2;k++)box(a,3+k*10,3+r*10,8,8);break;
                case "dinero": case "tarjeta": box(a,2,5,20,14);if(tipo.equals("dinero")){a.drawOval(9,9,6,6);lines(a,5,9,5,11);lines(a,19,13,19,15);}else{lines(a,2,10,22,10);lines(a,5,15,10,15);}break;
                case "monedas":
                    a.drawOval(3,2,18,6);for(int k=0;k<3;k++){int yy=5+k*5;lines(a,3,yy,3,yy+4);lines(a,21,yy,21,yy+4);a.drawArc(3,yy+1,18,6,180,180);}break;
                case "capas": lines(a,2,7,12,2,22,7,12,12,2,7);lines(a,2,12,12,17,22,12);lines(a,2,17,12,22,22,17);break;
                case "bien": lines(a,12,2,22,7,22,17,12,22,2,17,2,7,12,2,12,12,22,7);lines(a,2,7,12,12,12,22);break;
                case "usuario": a.drawOval(8,2,8,8);a.drawArc(3,12,18,13,0,180);lines(a,3,18,3,22,21,22,21,18);break;
                case "clientes":a.drawOval(8,3,8,8);a.drawArc(5,13,14,11,0,180);a.drawArc(0,11,7,10,20,160);a.drawArc(17,11,7,10,0,160);a.drawArc(1,4,6,7,50,260);a.drawArc(17,4,6,7,-130,260);break;
                case "calendario": box(a,3,5,18,16);lines(a,3,10,21,10);lines(a,7,2,7,7);lines(a,17,2,17,7);lines(a,7,15,9,15);lines(a,14,15,16,15);break;
                case "historia":a.drawOval(3,3,18,18);lines(a,12,6,12,12,16,14);lines(a,2,3,2,9,8,9);break;
                case "lista":case "ticket":box(a,4,2,16,20);for(int k=0;k<3;k++){int yy=7+k*5;lines(a,8,yy,16,yy);}break;
                case "calculadora":box(a,4,2,16,20);box(a,7,5,10,4);for(int j=0;j<2;j++)for(int k=0;k<3;k++)a.fillOval(7+k*4,12+j*4,2,2);break;
                case "buscar":a.drawOval(3,3,13,13);lines(a,14,14,22,22);break;
                case "cambio":lines(a,3,7,21,7,17,3);lines(a,21,17,3,17,7,21);break;
                case "actualizar":a.drawArc(3,3,18,18,35,300);lines(a,15,6,21,6,21,1);break;
                case "confirmar":a.drawOval(2,2,20,20);lines(a,7,12,10,16,17,8);break;
                case "porcentaje":a.drawOval(3,3,6,6);a.drawOval(15,15,6,6);lines(a,20,4,4,20);break;
                case "billetera":box(a,2,5,19,16);lines(a,3,5,16,2,18,5);box(a,14,10,8,7);a.fillOval(16,12,2,2);break;
                case "saldo":a.drawOval(2,2,20,20);lines(a,7,8,16,8,13,5);lines(a,17,16,8,16,11,19);break;
                case "info":a.drawOval(2,2,20,20);a.fillOval(11,6,2,2);lines(a,12,10,12,18);break;
                case "nuevo":box(a,3,3,18,18);lines(a,7,12,17,12);lines(a,12,7,12,17);break;
                case "cobro":a.drawOval(10,2,10,10);lines(a,15,4,15,10);lines(a,12,7,18,7);lines(a,2,15,7,15,11,12,16,15,21,14,23,16,14,22,7,22,2,19,2,15);break;
                case "finanzas":case "ganancias":lines(a,2,22,22,22);for(int k=0;k<4;k++){int xx=3+k*5;int yy=15-k*4;lines(a,xx,21,xx,yy,xx+2,yy,xx+2,21);}if(tipo.equals("ganancias"))lines(a,2,11,8,5,13,8,21,1);break;
                case "config":a.drawOval(8,8,8,8);for(int k=0;k<8;k++){double t=k*Math.PI/4;lines(a,12+8*Math.cos(t),12+8*Math.sin(t),12+11*Math.cos(t),12+11*Math.sin(t));}a.drawOval(4,4,16,16);break;
                case "salir":lines(a,12,3,3,3,3,21,12,21);lines(a,9,12,22,12,17,7);lines(a,22,12,17,17);break;
                case "campana":{Path2D p=new Path2D.Double();p.moveTo(3,18);p.quadTo(6,15,6,10);p.curveTo(6,1,18,1,18,10);p.quadTo(18,15,21,18);p.closePath();a.draw(p);a.drawArc(9,18,6,5,180,180);break;}
                case "imprimir": box(a,5,2,14,6);box(a,2,8,20,10);box(a,6,14,12,8);lines(a,17,11,19,11);break;
                case "exportar": box(a,4,2,16,20);lines(a,12,5,12,16,8,12);lines(a,12,16,16,12);break;
                case "editar": lines(a,4,15,15,4,20,9,9,20,3,21,4,15);lines(a,13,6,18,11);break;
                case "telefono": lines(a,5,3,9,3,11,8,8,11,13,16,16,13,21,15,21,19,18,22,11,19,5,13,2,6,5,3);break;
                case "correo": box(a,2,5,20,14);lines(a,2,6,12,13,22,6);break;
                case "candado": box(a,4,10,16,12);a.drawArc(7,2,10,14,0,180);lines(a,12,15,12,18);break;
                case "minimizar":lines(a,5,12,19,12);break;
                case "maximizar":box(a,5,5,14,14);break;
                case "restaurar":box(a,4,8,12,12);lines(a,8,4,20,4,20,16);break;
                case "cerrar":lines(a,5,5,19,19);lines(a,19,5,5,19);break;
                case "mas":for(int k=0;k<3;k++)a.fillOval(4+k*7,11,3,3);break;
                case "abajo":lines(a,5,9,12,16,19,9);break;
                case "derecha":lines(a,9,5,16,12,9,19);break;
                default:box(a,3,3,18,18);
            }a.dispose();
        }
    }
}
