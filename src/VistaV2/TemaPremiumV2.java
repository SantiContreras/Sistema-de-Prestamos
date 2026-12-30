package VistaV2;

import java.awt.*;
import java.awt.event.*;
import java.text.Normalizer;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.*;
import javax.swing.event.*;
import javax.swing.text.JTextComponent;
import static VistaV2.PremiumUIV2.*;

/** Tema de presentación V2. Conserva modelos, editores, listeners y reglas de negocio. */
public final class TemaPremiumV2 {
    private static final String HECHO="prestamin.premium";
    private static boolean instalado;
    private TemaPremiumV2(){}
    public static void instalar(){
        if(instalado)return;instalado=true;
        for(String k:new String[]{"Label","Button","ToggleButton","TextField","FormattedTextField","PasswordField","ComboBox","CheckBox","RadioButton","Table","List","TabbedPane","TextArea","Spinner","MenuItem","OptionPane"})
            UIManager.put(k+".font",fuente(Font.PLAIN,13));
        UIManager.put("Panel.background",FONDO);UIManager.put("OptionPane.background",FONDO);
        UIManager.put("Label.foreground",TEXTO);UIManager.put("TextField.foreground",TEXTO);
        UIManager.put("TextField.selectionBackground",SELECCION);UIManager.put("ComboBox.selectionBackground",SELECCION);
        UIManager.put("List.selectionBackground",SELECCION);UIManager.put("Table.selectionBackground",SELECCION);
        UIManager.put("TabbedPane.selected",BLANCO);UIManager.put("TabbedPane.contentAreaColor",BLANCO);
        UIManager.put("ToolTip.background",BLANCO);UIManager.put("ToolTip.foreground",TEXTO);
        if(!GraphicsEnvironment.isHeadless()) Toolkit.getDefaultToolkit().addAWTEventListener(e->{
            if(e instanceof WindowEvent w && w.getID()==WindowEvent.WINDOW_OPENED && w.getWindow() instanceof JDialog d){
                d.setIconImage(imagenMarca(48));aplicar(d.getContentPane());
                Rectangle area=d.getGraphicsConfiguration().getBounds();Insets in=Toolkit.getDefaultToolkit().getScreenInsets(d.getGraphicsConfiguration());
                int anchoUtil=area.width-in.left-in.right-28,h=area.height-in.top-in.bottom-28;
                if(d.getWidth()>anchoUtil||d.getHeight()>h)VentanasAdaptativasV2.ajustar(d,d.getOwner(),d.getWidth(),d.getHeight());
            }
        },AWTEvent.WINDOW_EVENT_MASK);
    }
    static String normal(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
    private static boolean contiene(String s,String... opciones){for(String o:opciones)if(s.contains(o))return true;return false;}
    public static String iconoPara(String texto){
        String s=normal(texto);
        if(contiene(s,"imprim","ticket","recibo")) return "imprimir";
        if(contiene(s,"export","excel","descargar","pdf"))return "exportar";
        if(contiene(s,"anular","eliminar","cancelar","cerrar","quitar","inactivo"))return "cerrar";
        if(contiene(s,"buscar","consultar","filtrar"))return "buscar";
        if(contiene(s,"editar","modificar"))return "editar";
        if(contiene(s,"actualiz","recargar","refresc"))return "actualizar";
        if(contiene(s,"fecha","vencim","semana","periodo","desde","hasta"))return "calendario";
        if(contiene(s,"mora","interes","tasa","porcent","comision"))return "porcentaje";
        if(contiene(s,"estado de cuenta","historial","historico","historia"))return "historia";
        if(contiene(s,"activar","desactivar"))return "cambio";
        if(contiene(s,"estado","confirm","guardar","aceptar","aplicar","pagada"))return "confirmar";
        if(contiene(s,"cliente","cobrador"))return "clientes";
        if(contiene(s,"usuario","sesion","operador"))return "usuario";
        if(contiene(s,"dni","documento","detalle","listado","lista","referencia","codigo","numero","cuota"))return "lista";
        if(contiene(s,"cobranza","cobrar","pagar","pago","abonado","cobro"))return "cobro";
        if(contiene(s,"capital","importe","monto","total","saldo","deuda","dinero"))return "dinero";
        if(contiene(s,"config","plan","version","financiacion"))return "config";
        if(contiene(s,"ganancia","rentabilidad","finanzas"))return "ganancias";
        if(contiene(s,"control","resumen","dashboard"))return "dashboard";
        if(contiene(s,"nuevo","crear","agregar","alta","prestamo"))return "nuevo";
        if(contiene(s,"telefono","celular"))return "telefono";
        if(contiene(s,"correo","email"))return "correo";
        if(contiene(s,"clave","contrasena","permiso"))return "candado";
        if(contiene(s,"volver","regresar"))return "cambio";
        if(contiene(s,"nombre","apellido"))return "usuario";
        return "info";
    }
    public static JPanel encabezado(String titulo,String subtitulo){
        JPanel afuera=limpio(new BorderLayout());afuera.setBorder(new EmptyBorder(2,10,1,10));
        JPanel p=tarjeta(new BorderLayout(12,0),BLANCO,true,5,17);
        p.add(medallon(iconoPara(titulo),38,new Color(232,224,251),VIOLETA),BorderLayout.WEST);
        JPanel t=limpio(new BorderLayout(0,1));
        t.add(etiqueta(titulo,24,Font.BOLD,TEXTO),BorderLayout.NORTH);t.add(etiqueta(subtitulo,12,Font.PLAIN,SUAVE),BorderLayout.SOUTH);
        p.add(t,BorderLayout.CENTER);afuera.add(p);return afuera;
    }
    public static void aplicar(Component c){aplicar(c,true);}
    private static void aplicar(Component c,boolean root){
        if(c==null || c instanceof PanelNuevoPrestamoV2 || c instanceof net.sf.jasperreports.view.JRViewer || c instanceof JFileChooser || c instanceof JTableHeader)return;
        if(c instanceof JTable t){tabla(t);return;}
        if(c instanceof JComponent jc){
            if(jc.getClientProperty(HECHO)==null){
                jc.putClientProperty(HECHO,Boolean.TRUE);
                if(jc instanceof JButton b)boton(b);
                else if(jc instanceof JTextComponent t && !(t instanceof JEditorPane)){
                    if(t.isEditable() && !(t instanceof JTextArea)){
                        t.setBackground(BLANCO);t.setForeground(TEXTO);t.setCaretColor(TEXTO);
                        t.setSelectionColor(SELECCION);
                        Border original=t.getBorder();
                        Insets i=original==null?new Insets(3,5,3,5):original.getBorderInsets(t);
                        t.setBorder(new CompoundBorder(new LineBorder(LINEA,1,true),new EmptyBorder(Math.max(2,i.top-1),Math.max(5,i.left-1),Math.max(2,i.bottom-1),Math.max(5,i.right-1))));
                    }
                }else if(jc instanceof JComboBox<?> cb){cb.setBackground(BLANCO);cb.setForeground(TEXTO);}
                else if(jc instanceof JScrollPane sp){
                    sp.getViewport().setBackground(BLANCO);ScrollbarModernaV2.aplicar(sp,BLANCO);
                    if(sp.getViewport().getView() instanceof JTable t && t.getTableHeader()!=null && sp.getColumnHeader()==null)sp.setColumnHeaderView(t.getTableHeader());
                    if(sp.getViewport().getView() instanceof JTable)sp.setBorder(new LineBorder(LINEA,1,true));
                }else if(jc instanceof JPanel p && p.isOpaque()){
                    Color bg=p.getBackground();
                    if(root){p.setBackground(FONDO);}
                    else if(p.getClass()==JPanel.class && neutro(bg) && p.getBorder()!=null && !(p.getBorder() instanceof TitledBorder) && !(p.getParent() instanceof JViewport)){
                        Insets i=p.getBorder().getBorderInsets(p);
                        // Se respeta el espacio reservado por el diseño anterior.
                        p.setBorder(new TarjetaBorde(i,bg));p.setOpaque(false);
                    } else if(neutro(bg))p.setBackground(bg.getRed()>248&&bg.getGreen()>248&&bg.getBlue()>248?BLANCO:FONDO);
                }
                if(jc instanceof JLabel l && l.getIcon()==null && l.getFont()!=null && l.getFont().isBold() && l.getFont().getSize()>=15 && l.getFont().getSize()<=22 && l.getText()!=null && l.getText().length()>3 && !l.getText().matches(".*[0-9$].*") && !l.getText().startsWith("<html>")){
                    l.setIcon(icono(iconoPara(l.getText()),17,VIOLETA));l.setIconTextGap(7);
                }
                if(jc instanceof JPanel p && p.getLayout() instanceof FlowLayout f && !(f instanceof Flujo) && !(p.getParent() instanceof JViewport) && requiereFlujo(p)){
                    p.setLayout(new Flujo(f.getAlignment(),f.getHgap(),f.getVgap()));
                    p.addComponentListener(new ComponentAdapter(){public void componentResized(ComponentEvent e){p.revalidate();}});
                }
                if(jc instanceof JPanel || jc instanceof JTabbedPane || jc instanceof JViewport){
                    jc.addContainerListener(new ContainerAdapter(){public void componentAdded(ContainerEvent e){
                        Component hijo=e.getChild();SwingUtilities.invokeLater(()->{if(hijo.getParent()!=null)aplicar(hijo,false);});
                    }});
                }
            }
            // Evitar tocar el editor interno de un combo/calendario, botones de selección, etc.
            if(jc instanceof JComboBox || jc instanceof JTextComponent || jc instanceof AbstractButton || jc instanceof JSpinner)return;
        }
        if(c instanceof Container con)for(Component hijo:con.getComponents())aplicar(hijo,false);
    }
    private static boolean requiereFlujo(JPanel p){
        int n=0;for(Component c:p.getComponents())if(c instanceof JButton b && b.getText()!=null && b.getText().length()>2)n++;
        return n>=2;
    }
    private static boolean neutro(Color c){return c!=null && c.getRed()>219 && c.getGreen()>224 && c.getBlue()>228 && Math.max(c.getRed(),Math.max(c.getGreen(),c.getBlue()))-Math.min(c.getRed(),Math.min(c.getGreen(),c.getBlue()))<35;}
    private static class TarjetaBorde extends AbstractBorder{
        final Insets in;final Color fondo;TarjetaBorde(Insets i,Color bg){fondo=bg.getRed()<243?bg:BLANCO;in=new Insets(Math.max(5,i.top),Math.max(7,i.left),Math.max(6,i.bottom),Math.max(7,i.right));}
        public Insets getBorderInsets(Component c,Insets i){i.set(in.top,in.left,in.bottom,in.right);return i;}
        public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){
            Graphics2D a=graficos(g);a.translate(x,y);a.setColor(new Color(44,55,100,13));a.fillRoundRect(1,3,w-2,h-4,15,15);
            a.setColor(fondo);a.fillRoundRect(1,1,w-3,h-5,15,15);a.setColor(LINEA);a.drawRoundRect(1,1,w-3,h-5,15,15);a.dispose();
        }
    }
    private static Color accion(String s,Color bg){
        if(contiene(s,"anular","eliminar","dar de baja"))return new Color(176,46,65);
        if(contiene(s,"guardar","confirmar","registrar pago","cobrar","pagar","aceptar","otorgar"))return VERDE;
        if(contiene(s,"nuevo","crear","agregar","export","imprim","distribu","simular"))return VIOLETA;
        if(bg!=null && bg.getGreen()>bg.getRed()+25 && bg.getGreen()>bg.getBlue()+15 && bg.getGreen()<210)return VERDE;
        if(bg!=null && bg.getRed()>bg.getGreen()+35&&bg.getRed()>bg.getBlue()+30)return new Color(176,46,65);
        return AZUL;
    }
    private static void boton(JButton b){
        String t=b.getText();if(t==null||t.isBlank()||t.startsWith("<html>")||t.trim().length()<3)return;
        // Los botones premium ya poseen su propio pintado y los botones de icono conservan su función.
        if(b.getClass().getName().startsWith("VistaV2.PremiumUIV2$"))return;
        if(b.getIcon()!=null && b.getIcon() instanceof ImageIcon)return;
        Color color=accion(normal(t),b.getBackground());
        b.setUI(new BotonUI(color));b.setForeground(Color.WHITE);b.setBackground(color);b.setFont(fuente(Font.BOLD,12));
        b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(5,10,7,10));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // Los glifos de fuente no siempre existen en Windows/Linux; sustituirlos por trazos.
        String limpio=t.replaceFirst("^[↻⟳⌕✓✎▣＋+✔×✕/\\s]+","").replaceFirst("\\s+[↻⟳]$","").trim();
        if(!limpio.isBlank() && !limpio.equals(t)){
            String comando=b.getActionCommand();b.setText(limpio);b.setActionCommand(comando);
        }
        b.setIcon(icono(iconoPara(limpio),16,Color.WHITE));
        b.setDisabledIcon(icono(iconoPara(limpio),16,new Color(66,81,112)));
        b.setIconTextGap(5);
        if(b.isPreferredSizeSet()){
            Dimension d=b.getPreferredSize();
            int requerido=b.getFontMetrics(b.getFont()).stringWidth(b.getText())+(b.getIcon()==null?22:43);
            b.setPreferredSize(new Dimension(Math.max(d.width,requerido),Math.max(32,d.height)));
        }
    }
    private static final class BotonUI extends BasicButtonUI{
        final Color color;BotonUI(Color color){this.color=color;}
        @Override public void paint(Graphics g,JComponent c){
            AbstractButton b=(AbstractButton)c;Graphics2D a=graficos(g);
            Color base=!b.isEnabled()?new Color(193,202,220):b.getModel().isPressed()?color.darker():b.getModel().isRollover()?color.brighter():color;
            int w=b.getWidth(),h=b.getHeight();a.setColor(new Color(33,44,88,28));a.fillRoundRect(1,3,w-2,h-3,11,11);
            a.setPaint(new GradientPaint(0,0,b.isEnabled()?base.brighter():new Color(211,217,232),w,h,base));a.fillRoundRect(0,0,w-1,h-3,11,11);
            if(b.hasFocus()){a.setColor(new Color(224,224,255));a.drawRoundRect(2,2,w-5,h-7,8,8);}a.dispose();super.paint(g,c);
        }
        @Override protected void paintButtonPressed(Graphics g,AbstractButton b){}
        @Override protected void paintText(Graphics g,AbstractButton b,Rectangle r,String texto){
            FontMetrics fm=g.getFontMetrics(b.getFont());
            g.setColor(b.isEnabled()?Color.WHITE:new Color(31,44,70));
            javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(g,texto,b.getDisplayedMnemonicIndex(),r.x,r.y+fm.getAscent());
        }
    }
    public static void tabla(JTable t){
        if(t.getClientProperty(HECHO)==null){
            t.putClientProperty(HECHO,Boolean.TRUE);
            t.setFont(fuente(Font.PLAIN,12));t.setRowHeight(Math.max(30,t.getRowHeight()));t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));
            t.setSelectionBackground(SELECCION);t.setSelectionForeground(TEXTO);t.setBackground(BLANCO);t.setFillsViewportHeight(true);
            JTableHeader h=t.getTableHeader();if(h!=null){h.setBackground(NAVY);h.setForeground(Color.WHITE);h.setFont(fuente(Font.BOLD,12));h.setPreferredSize(new Dimension(0,34));}
            t.getColumnModel().addColumnModelListener(new TableColumnModelListener(){
                public void columnAdded(TableColumnModelEvent e){SwingUtilities.invokeLater(()->columnas(t));}
                public void columnRemoved(TableColumnModelEvent e){}public void columnMoved(TableColumnModelEvent e){}
                public void columnMarginChanged(ChangeEvent e){}public void columnSelectionChanged(ListSelectionEvent e){}
            });
            t.addPropertyChangeListener("columnModel",e->SwingUtilities.invokeLater(()->columnas(t)));
            if(t.getParent() instanceof JViewport vp){
                final int original=t.getAutoResizeMode();
                if(original!=JTable.AUTO_RESIZE_OFF)vp.addComponentListener(new ComponentAdapter(){public void componentResized(ComponentEvent e){
                    int suma=0;for(int i=0;i<t.getColumnCount();i++)suma+=t.getColumnModel().getColumn(i).getMinWidth();
                    int modo=suma>vp.getWidth()?JTable.AUTO_RESIZE_OFF:original;
                    if(t.getAutoResizeMode()!=modo)t.setAutoResizeMode(modo);
                }});
            }
        }
        columnas(t);
    }
    private static void columnas(JTable t){
        for(int i=0;i<t.getColumnCount();i++){
            TableColumn col=t.getColumnModel().getColumn(i);if(col.getMaxWidth()==0)continue;
            if(!(col.getCellRenderer() instanceof Decorador))col.setCellRenderer(new Decorador(col.getCellRenderer()));
            if(!(col.getHeaderRenderer() instanceof Cabecera))col.setHeaderRenderer(new Cabecera());
            String s=String.valueOf(col.getHeaderValue());
            int min=normal(s).matches("id|n[°ºo.]?|#")?35:Math.min(108,Math.max(56,s.length()*5+13));
            col.setMinWidth(Math.min(col.getMaxWidth(),Math.max(col.getMinWidth(),min)));
        }
    }
    private static final class Decorador implements TableCellRenderer{
        final TableCellRenderer original;Decorador(TableCellRenderer r){original=r;}
        public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){
            TableCellRenderer r=original==null?t.getDefaultRenderer(t.getColumnClass(col)):original;
            Component c=r.getTableCellRendererComponent(t,v,selected,focus,row,col);
            if(selected){c.setBackground(SELECCION);}
            else if(neutro(c.getBackground()) || Color.WHITE.equals(c.getBackground()))c.setBackground(row%2==0?BLANCO:FILA);
            if(t.getClientProperty("prestamin.agenda.columna") instanceof Integer idx){
                Object situacion=t.getModel().getValueAt(t.convertRowIndexToModel(row),idx);
                Color fondo=switch(String.valueOf(situacion)){
                    case "VENCIDA"->new Color(255,230,231);
                    case "VENCE HOY"->new Color(185,215,255);
                    case "ESTA SEMANA","VENCIDA · ESTA SEMANA"->new Color(235,224,255);
                    case "ESTE MES"->new Color(233,242,255);
                    case "SALDADA"->new Color(230,246,235);
                    case "REVISAR"->new Color(255,239,204);
                    default->null;
                };c.setBackground(fondo!=null?fondo:row%2==0?BLANCO:FILA);
                if(c instanceof JComponent jc){
                    jc.setBorder(selected?BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(2,col==0?3:0,2,col==t.getColumnCount()-1?2:0,new Color(46,103,203)),
                        new EmptyBorder(0,5,0,5)):new EmptyBorder(2,8,2,7));
                }
            }
            if(c instanceof JLabel l && l.getText()!=null){
                String s=normal(l.getText().trim());
                if(s.matches("pagad[ao]|finalizado|vigente|confirmado|activo|cobrad[ao]|sin mora|al dia"))l.setForeground(new Color(16,112,53));
                else if(s.matches("vencid[ao]( · esta semana)?|anulad[ao]|moros[ao]|inactivo|rechazad[ao]"))l.setForeground(new Color(167,38,57));
                else if(s.matches("parcial|pendiente|mora pendiente|por vencer|revisar")||s.contains("revisar cierre")||s.contains("no concilia")||s.contains("por revisar")||s.contains("finalizado con deuda"))l.setForeground(new Color(147,89,18));
            }
            return c;
        }
    }
    private static final class Cabecera extends DefaultTableCellRenderer{
        Cabecera(){setOpaque(true);setHorizontalAlignment(CENTER);}
        @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean sel,boolean focus,int row,int col){
            super.getTableCellRendererComponent(t,value,sel,focus,row,col);
            String s=String.valueOf(value);setText(s);setBackground(NAVY);setForeground(Color.WHITE);
            setFont(fuente(Font.BOLD,12));setBorder(new EmptyBorder(0,4,0,4));setToolTipText(s);setIconTextGap(4);
            String orden="";if(t.getRowSorter()!=null)for(RowSorter.SortKey k:t.getRowSorter().getSortKeys())if(k.getColumn()==t.convertColumnIndexToModel(col)){orden=k.getSortOrder()==SortOrder.ASCENDING?" ↑":k.getSortOrder()==SortOrder.DESCENDING?" ↓":"";break;}
            setText(s+orden);
            boolean cabe=t.getColumnModel().getColumn(col).getWidth()>=getFontMetrics(getFont()).stringWidth(s+orden)+28;
            setIcon(cabe?icono(iconoPara(s),14,new Color(200,190,255)):null);return this;
        }
    }
    /** FlowLayout que calcula también el alto de las líneas adicionales. */
    static final class Flujo extends FlowLayout{
        Flujo(int align,int h,int v){super(align,h,v);}
        @Override public Dimension preferredLayoutSize(Container target){
            synchronized(target.getTreeLock()){
                int ancho=target.getWidth();if(ancho<=0 && target.getParent()!=null)ancho=target.getParent().getWidth();
                if(ancho<=0)return super.preferredLayoutSize(target);
                Insets i=target.getInsets();int max=Math.max(1,ancho-i.left-i.right-2*getHgap()),x=0,y=0,line=0,mayor=0;
                for(Component c:target.getComponents())if(c.isVisible()){
                    Dimension d=c.getPreferredSize();int next=x==0?d.width:x+getHgap()+d.width;
                    if(x>0&&next>max){mayor=Math.max(mayor,x);y+=line+getVgap();x=0;line=0;}
                    x=x==0?d.width:x+getHgap()+d.width;line=Math.max(line,d.height);
                }
                return new Dimension(Math.max(mayor,x)+i.left+i.right+2*getHgap(),y+line+i.top+i.bottom+2*getVgap());
            }
        }
    }
}
