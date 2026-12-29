package VistaV2;

import Config.ConexionV2;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Ventana principal de Prestamin V2. Solo utiliza ConexionV2 (prestamin_v2).
 */
public class PrincipalV2 extends JFrame {

    private static final Color NAVY = PremiumUIV2.NAVY, NAVY2 = new Color(10,26,54);
    private static final Color BLUE = PremiumUIV2.VIOLETA, GREEN = PremiumUIV2.VERDE;
    private static final Color BG = PremiumUIV2.FONDO, TEXT = PremiumUIV2.TEXTO;
    private final JPanel menu = new JPanel();
    private final JPanel content = new JPanel(new BorderLayout());
    private final JPanel root = new JPanel(new BorderLayout());
    private JScrollPane lateral;
    private JPanel barraSuperior;
    private String menuActivo = "Dashboard";
    private boolean maximizada;
    private Rectangle boundsRestaurados;
    private JButton botonMaximizar;
    private boolean avisoSesionPendiente=true;
    private final String horaSesion=java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    private final JLabel heading = new JLabel("Panel de control");
    private final JLabel subheading = new JLabel("Resumen general de tu financiera");
    private final JLabel avatar = new JLabel();
    private final JLabel username = new JLabel();
    private final String nombreUsuario;
    private final String avatarTipo;
    private final java.util.Map<String, JButton> buttons = new java.util.LinkedHashMap<>();
    private boolean prestamosVisible = true;
    private static final int ICON_SIZE = 25;

    public PrincipalV2(String nombreUsuario) {
        this(nombreUsuario, "HOMBRE");
    }

    public PrincipalV2(String nombreUsuario, String avatarTipo) {
        super("PRESTAMIN V2 | Sistema de Gestion Financiera");
        this.nombreUsuario = nombreUsuario == null || nombreUsuario.isBlank() ? "Usuario" : nombreUsuario.trim();
        this.avatarTipo = "MUJER".equals(avatarTipo) ? "MUJER" : "HOMBRE";
        setUndecorated(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImages(java.util.List.of(PremiumUIV2.imagenMarca(16),PremiumUIV2.imagenMarca(32),PremiumUIV2.imagenMarca(64)));
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(900,area.width),Math.min(580,area.height)));
        setSize(Math.min(1440,area.width),Math.min(850,area.height));
        setLocationRelativeTo(null);
        root.setBackground(NAVY);
        setContentPane(root);
        barraSuperior=crearCabecera();root.add(barraSuperior,BorderLayout.NORTH);
        lateral=crearLateral();root.add(lateral,BorderLayout.WEST);
        content.setBackground(BG);root.add(content,BorderLayout.CENTER);
        configurarResize();
        addComponentListener(new ComponentAdapter(){
            @Override public void componentResized(ComponentEvent e){ajustarMenu();}
        });
        cambiarMaximizado();
        mostrarDashboard();
        seleccionar(buttons.get("Dashboard"));
    }

    public PrincipalV2() {
        this(SeguridadV2.SesionV2.exigir().nombre);
    }

    private JPanel crearCabecera() {
        JPanel bar=new JPanel(new BorderLayout(0,0)){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=PremiumUIV2.graficos(g);
                a.setPaint(new GradientPaint(0,0,new Color(7,18,39),getWidth()*.60f,getHeight(),new Color(19,39,76)));
                a.fillRect(0,0,getWidth(),getHeight());
                int x=Math.min(330,getWidth()/3);
                a.setPaint(new GradientPaint(x-35,0,new Color(46,39,127,10),x+18,0,new Color(111,54,219,185)));
                a.fillPolygon(new int[]{x-95,x+25,x-2,x-122},new int[]{0,0,getHeight(),getHeight()},4);
                a.dispose();
            }
        };
        bar.setOpaque(false);bar.setPreferredSize(new Dimension(100,69));
        bar.setBorder(new EmptyBorder(5,20,5,9));
        JPanel brand=PremiumUIV2.limpio(new FlowLayout(FlowLayout.LEFT,12,0));
        JLabel logo=new JLabel(PremiumUIV2.marca(50));brand.add(logo);
        JPanel texts=PremiumUIV2.limpio(new GridLayout(2,1,0,0));
        texts.add(PremiumUIV2.etiqueta("Prestamin V2",22,Font.BOLD,Color.WHITE));
        texts.add(PremiumUIV2.etiqueta("Sistema de Gestión Financiera",12,Font.PLAIN,new Color(213,220,241)));
        brand.add(texts);bar.add(brand,BorderLayout.WEST);
        JPanel derecha=PremiumUIV2.limpio(new FlowLayout(FlowLayout.RIGHT,12,4));
        avatar.setIcon(new AvatarFotoIcon(47,avatarTipo));
        SeguridadV2.SesionV2.UsuarioActual actual=SeguridadV2.SesionV2.exigir();
        username.setText(actual.nombre==null||actual.nombre.isBlank()?this.nombreUsuario:actual.nombre);
        username.setForeground(Color.WHITE);username.setFont(PremiumUIV2.fuente(Font.BOLD,14));
        username.setToolTipText(username.getText());
        JPanel user=PremiumUIV2.limpio(new GridLayout(2,1,0,0));
        user.add(username);
        user.add(PremiumUIV2.etiqueta(actual.administrador()?"ADMINISTRADOR":actual.rol,11,Font.PLAIN,new Color(204,215,238)));
        derecha.add(avatar);derecha.add(user);
        JButton campana=controlVentana("campana","Notificaciones de sesión",()->{});
        campana.setPreferredSize(new Dimension(43,42));
        campana.setIcon(new Icon(){
            public int getIconWidth(){return 31;}public int getIconHeight(){return 31;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                PremiumUIV2.icono("campana",27,Color.WHITE).paintIcon(c,g,x,y+4);
                if(avisoSesionPendiente){Graphics2D a=PremiumUIV2.graficos(g);a.setColor(new Color(132,61,225));a.fillOval(x+20,y,11,11);a.dispose();}
            }
        });
        campana.addActionListener(e->{
            avisoSesionPendiente=false;campana.repaint();
            JPopupMenu avisos=new JPopupMenu();
            JPanel p=PremiumUIV2.limpio(new GridLayout(3,1,0,5));p.setBorder(new EmptyBorder(10,13,10,13));
            p.add(PremiumUIV2.etiqueta("Notificaciones",15,Font.BOLD,TEXT));
            p.add(PremiumUIV2.etiqueta("Sesión iniciada · "+horaSesion,13,Font.PLAIN,TEXT));
            p.add(PremiumUIV2.etiqueta("No hay avisos financieros configurados.",12,Font.PLAIN,PremiumUIV2.SUAVE));
            avisos.add(p);avisos.show(campana,Math.min(0,campana.getWidth()-p.getPreferredSize().width),campana.getHeight());
        });
        derecha.add(campana);
        JPanel separador=new JPanel();separador.setBackground(new Color(58,73,111));separador.setPreferredSize(new Dimension(1,35));derecha.add(separador);
        JPanel controles=PremiumUIV2.limpio(new FlowLayout(FlowLayout.RIGHT,4,0));
        controles.add(controlVentana("minimizar","Minimizar",()->setState(Frame.ICONIFIED)));
        botonMaximizar=controlVentana("maximizar","Maximizar",this::cambiarMaximizado);controles.add(botonMaximizar);
        controles.add(controlVentana("cerrar","Cerrar",()->dispatchEvent(new WindowEvent(this,WindowEvent.WINDOW_CLOSING))));
        derecha.add(controles);bar.add(derecha,BorderLayout.EAST);
        // Mantener visibles nombre, rol y controles; un nombre extenso se abre completo en tooltip.
        username.setPreferredSize(new Dimension(Math.min(270,username.getPreferredSize().width),22));
        MouseAdapter mover=new MouseAdapter(){
            private Point origen;
            @Override public void mousePressed(MouseEvent e){if(SwingUtilities.isLeftMouseButton(e))origen=e.getLocationOnScreen();}
            @Override public void mouseReleased(MouseEvent e){origen=null;}
            @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e))cambiarMaximizado();}
            @Override public void mouseDragged(MouseEvent e){
                if(origen==null)return;Point ahora=e.getLocationOnScreen();
                if(maximizada){double frac=(ahora.x-getX())/(double)Math.max(1,getWidth());cambiarMaximizado();setLocation(ahora.x-(int)(frac*getWidth()),ahora.y-18);}
                else setLocation(getX()+ahora.x-origen.x,getY()+ahora.y-origen.y);
                origen=ahora;
            }
        };
        for(Component c:new Component[]{bar,brand,logo,texts,texts.getComponent(0),texts.getComponent(1)}){c.addMouseListener(mover);c.addMouseMotionListener(mover);}
        return bar;
    }
    private JButton controlVentana(String icono,String ayuda,Runnable accion){
        JButton b=new JButton(PremiumUIV2.icono(icono,19,new Color(218,226,248))){
            @Override protected void paintComponent(Graphics g){
                if(getModel().isRollover()||hasFocus()){
                    Graphics2D a=PremiumUIV2.graficos(g);a.setColor("cerrar".equals(icono)?new Color(178,45,68):new Color(42,59,101));a.fillRoundRect(0,0,getWidth(),getHeight(),9,9);a.dispose();
                }
                super.paintComponent(g);
            }
        };
        b.setPreferredSize(new Dimension(32,41));b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);b.setToolTipText(ayuda);b.getAccessibleContext().setAccessibleName(ayuda);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.addActionListener(e->accion.run());return b;
    }
    private void cambiarMaximizado(){
        if(!maximizada){
            boundsRestaurados=getBounds();
            Rectangle r=getGraphicsConfiguration().getBounds();
            Insets i=Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
            r=new Rectangle(r.x+i.left,r.y+i.top,r.width-i.left-i.right,r.height-i.top-i.bottom);
            maximizada=true;root.setBorder(null);setBounds(r);
        }else{
            maximizada=false;root.setBorder(new EmptyBorder(5,5,5,5));
            if(boundsRestaurados!=null)setBounds(boundsRestaurados);
        }
        if(botonMaximizar!=null){
            botonMaximizar.setIcon(PremiumUIV2.icono(maximizada?"restaurar":"maximizar",19,new Color(218,226,248)));
            botonMaximizar.setToolTipText(maximizada?"Restaurar":"Maximizar");
            botonMaximizar.getAccessibleContext().setAccessibleName(botonMaximizar.getToolTipText());
        }
        root.revalidate();root.repaint();
    }
    private void configurarResize(){
        MouseAdapter resize=new MouseAdapter(){
            Point punto;Rectangle inicial;int lados;
            private int borde(Point p){
                if(maximizada)return 0;int b=0;
                if(p.x<6)b|=1;if(p.x>=root.getWidth()-6)b|=2;
                if(p.y<6)b|=4;if(p.y>=root.getHeight()-6)b|=8;return b;
            }
            private int cursor(int b){return switch(b){case 1,2->Cursor.E_RESIZE_CURSOR;case 4,8->Cursor.N_RESIZE_CURSOR;case 5,10->Cursor.NW_RESIZE_CURSOR;case 6,9->Cursor.NE_RESIZE_CURSOR;default->Cursor.DEFAULT_CURSOR;};}
            @Override public void mouseMoved(MouseEvent e){root.setCursor(Cursor.getPredefinedCursor(cursor(borde(e.getPoint()))));}
            @Override public void mouseExited(MouseEvent e){if(punto==null)root.setCursor(Cursor.getDefaultCursor());}
            @Override public void mousePressed(MouseEvent e){if(!SwingUtilities.isLeftMouseButton(e))return;lados=borde(e.getPoint());if(lados!=0){punto=e.getLocationOnScreen();inicial=getBounds();}}
            @Override public void mouseReleased(MouseEvent e){punto=null;}
            @Override public void mouseDragged(MouseEvent e){
                if(punto==null)return;Point q=e.getLocationOnScreen();int dx=q.x-punto.x,dy=q.y-punto.y;
                Rectangle r=new Rectangle(inicial);Dimension min=getMinimumSize();
                if((lados&1)!=0){int w=Math.max(min.width,r.width-dx);r.x+=r.width-w;r.width=w;}
                if((lados&2)!=0)r.width=Math.max(min.width,r.width+dx);
                if((lados&4)!=0){int h=Math.max(min.height,r.height-dy);r.y+=r.height-h;r.height=h;}
                if((lados&8)!=0)r.height=Math.max(min.height,r.height+dy);
                setBounds(r);
            }
        };root.addMouseListener(resize);root.addMouseMotionListener(resize);
    }
    private void ajustarMenu(){
        if(lateral==null)return;int w=getWidth();
        int ancho=w>=1600?Math.round(w*.176f):w>=1300?235:w>=1050?212:195;
        if(lateral.getPreferredSize().width!=ancho){lateral.setPreferredSize(new Dimension(ancho,100));root.revalidate();}
        int altoBarra=w>=1530?80:69;
        if(barraSuperior!=null&&barraSuperior.getPreferredSize().height!=altoBarra)barraSuperior.setPreferredSize(new Dimension(100,altoBarra));
        // Tipografía y ancho adaptativos; el menú conserva desplazamiento vertical.
        for(var entrada:buttons.entrySet()){
            String name=entrada.getKey();JButton b=entrada.getValue();
            boolean sub=java.util.Set.of("Nuevo préstamo","Cargar préstamo anterior","Lista de préstamos","Simulador","Cobranza rápida").contains(name);
            b.setFont(PremiumUIV2.fuente(sub?Font.PLAIN:Font.BOLD,sub?(w<1100?11:w>=1530?14:12):(w<1100?13:w>=1530?16:14)));
            b.setIconTextGap(sub?(w<1100?7:11):13);
            b.setBorder(new EmptyBorder(0,sub?(w<1100?10:19):14,0,name.equals("Préstamos")?27:7));
            int alto=sub?(w>=1530?38:34):(w>=1530?52:44);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE,alto));b.setPreferredSize(new Dimension(175,alto));
        }
        // Compactar la cabecera de sesión en ventanas pequeñas.
        username.setMaximumSize(new Dimension(w<1100?165:270,24));
        int max=w<1100?165:270;
        int nombre=Math.min(max,username.getFontMetrics(username.getFont()).stringWidth(username.getText())+3);
        username.setPreferredSize(new Dimension(nombre,22));
    }

    private JScrollPane crearLateral(){
        menu.setLayout(new BoxLayout(menu,BoxLayout.Y_AXIS));menu.setBackground(NAVY2);
        menu.setBorder(new EmptyBorder(12,9,12,9));reconstruirMenu();
        JScrollPane scroll=new JScrollPane(menu,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(235,100));scroll.getViewport().setBackground(NAVY2);
        ScrollbarModernaV2.aplicar(scroll,NAVY2);scroll.getVerticalScrollBar().setUnitIncrement(17);return scroll;
    }
    private void reconstruirMenu(){
        menu.removeAll();buttons.clear();
        menuButton("Dashboard","dashboard",this::mostrarDashboard,false);
        menuButton("Préstamos","tarjeta",()->{prestamosVisible=!prestamosVisible;reconstruirMenu();},false);
        if(prestamosVisible){
            if(SeguridadV2.SesionV2.exigir().administrador())menuButton("Nuevo préstamo","nuevo",this::mostrarNuevoPrestamo,true);
            if(SeguridadV2.SesionV2.exigir().administrador())menuButton("Cargar préstamo anterior","historia",this::mostrarHistorico,true);
            menuButton("Lista de préstamos","lista",this::mostrarListaPrestamos,true);

        }
        menuButton("Clientes","clientes",()->abrir("Clientes","Administración de clientes",new PanelClientesV2()),false);
        menuButton("Cobranzas","cobro",()->abrir("Cobranzas","Registro y seguimiento de cobros",new PanelCobranzaRapidaV2()),false);
        menuButton("Agenda de cobros","calendario",this::abrirAgenda,true);
        menuButton("Tickets","ticket",()->abrir("Tickets semanales","Generación, impresión y reimpresión",new PanelTicketsV2()),false);
        if(SeguridadV2.SesionV2.exigir().administrador())menuButton("Finanzas","finanzas",this::mostrarGanancias,false);
        menuButton("Cobradores","usuario",()->abrir("Cobradores","Personal, cartera y rendiciones",new PanelCobradoresV2()),false);

        menuButton("Estado de cuenta","lista",()->abrir("Estado de cuenta","Consulta y reportes",new PanelEstadoCuentaV2()),false);
        if(SeguridadV2.SesionV2.exigir().administrador())menuButton("Configuración","config",this::mostrarConfiguracionFinanciera,false);
        if(SeguridadV2.SesionV2.exigir().administrador())menuButton("Usuarios","usuario",()->abrir("Usuarios","Gestión de accesos",new PanelUsuariosV2()),false);
        menuButton("Cerrar sesión","salir",()->{SeguridadV2.SesionV2.cerrar();new LoginV2().setVisible(true);dispose();},false);
        menu.add(Box.createVerticalGlue());ajustarMenu();menu.revalidate();menu.repaint();
    }
    private boolean prestamoActivo(){return java.util.Set.of("Nuevo préstamo","Cargar préstamo anterior","Lista de préstamos","Simulador").contains(menuActivo);}
    private void menuButton(String name,String glyph,Runnable action,boolean sub){
        JButton b=new JButton(name){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=PremiumUIV2.graficos(g);boolean elegido=name.equals(menuActivo),grupo=name.equals("Préstamos")&&prestamoActivo();
                if(elegido){
                    a.setPaint(new GradientPaint(0,0,new Color(127,65,224),getWidth(),getHeight(),new Color(91,54,191)));
                    a.fillRoundRect(0,0,getWidth(),getHeight(),13,13);
                }else if(grupo||name.equals("Préstamos")&&prestamosVisible||getModel().isRollover()||hasFocus()){
                    a.setPaint(new GradientPaint(0,0,new Color(24,55,107),getWidth(),getHeight(),new Color(18,42,83)));
                    a.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
                }
                a.dispose();super.paintComponent(g);
                if(name.equals("Préstamos"))PremiumUIV2.icono(prestamosVisible?"abajo":"derecha",15,Color.WHITE).paintIcon(this,g,getWidth()-25,(getHeight()-15)/2);
            }
        };
        b.setIcon(PremiumUIV2.icono(glyph,sub?20:ICON_SIZE,Color.WHITE));b.setIconTextGap(sub?11:15);
        b.setFont(PremiumUIV2.fuente(sub?Font.PLAIN:Font.BOLD,sub?12:14));b.setForeground(new Color(244,247,255));
        b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);b.setBorder(new EmptyBorder(0,sub?19:14,0,name.equals("Préstamos")?27:7));
        b.setToolTipText(name);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        int height=sub?34:46;
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE,height));b.setPreferredSize(new Dimension(175,height));b.setMinimumSize(new Dimension(0,height));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addActionListener(e->{if(!name.equals("Préstamos"))seleccionar(b);action.run();});
        menu.add(b);menu.add(Box.createVerticalStrut(sub?2:3));buttons.put(name,b);
    }
    private void seleccionar(JButton chosen){if(chosen!=null){menuActivo=chosen.getText();menu.repaint();}}

    private void mostrarHistorico() {
        abrir("Cargar préstamo anterior", "Migración de cartera y pagos históricos", new PanelPrestamoHistoricoV2());
    }

    private void mostrarNuevoPrestamo() {
        abrir("Nuevo préstamo", "Simulación de crédito y cronograma de cuotas", new PanelNuevoPrestamoV2());
    }

    private void mostrarListaPrestamos() {
        abrir("Lista de préstamos", "Consulta de créditos otorgados", new PanelListaPrestamosV2());
    }

    private void abrir(String titulo, String descripcion, JPanel panel) {
        heading.setText(titulo);
        subheading.setText(descripcion);
        content.removeAll();
        if(!(panel instanceof PanelNuevoPrestamoV2)) content.add(encabezadoContenido(), BorderLayout.NORTH);
        // Aplicar el mismo estilo de barras a los JScrollPane de cada módulo.
        if(!(panel instanceof PanelNuevoPrestamoV2)) { EstiloResponsivoV2.aplicarScrolls(panel); TemaPremiumV2.aplicar(panel); }
        content.add(panel, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    /**
     * Muestra el módulo financiero V2 dentro del área central, sin ventanas
     * externas.
     */
    private void mostrarConfiguracionFinanciera() {

        PanelConfiguracionFinancieraV2 panel
                = new PanelConfiguracionFinancieraV2();

        // Contenedor compatible con el método abrir()
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setBackground(BG);

        // Escritorio para alojar el JInternalFrame
        JDesktopPane escritorio = new JDesktopPane();
        escritorio.setBackground(BG);
        escritorio.setLayout(null);

        contenedor.add(escritorio, BorderLayout.CENTER);

        panel.setBorder(null);
        escritorio.add(panel);
        panel.setVisible(true);

        // Ajustar el módulo al tamaño disponible
        Runnable ajustar = () -> {
            panel.setBounds(
                    0,
                    0,
                    escritorio.getWidth(),
                    escritorio.getHeight()
            );
        };

        escritorio.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                ajustar.run();
            }
        });

        // Abrir dentro del área central de PrincipalV2
        abrir(
                "Configuración financiera",
                "Planes, tasas y versiones de financiación",
                contenedor
        );

        SwingUtilities.invokeLater(ajustar);
    }

    private JPanel encabezadoContenido() {
        return TemaPremiumV2.encabezado(heading.getText(), subheading.getText());
    }

    private void pendiente(String titulo, String mensaje) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        JPanel msg = new JPanel(new GridLayout(2, 1, 0, 15));
        msg.setOpaque(false);
        JLabel a = new JLabel(titulo, SwingConstants.CENTER);
        a.setFont(new Font("SansSerif", Font.BOLD, 24));
        a.setForeground(TEXT);
        JLabel b = new JLabel(mensaje, SwingConstants.CENTER);
        b.setForeground(new Color(102, 119, 139));
        msg.add(a);
        msg.add(b);
        p.add(msg);
        abrir(titulo, "Módulo en preparación", p);
    }

    private void mostrarDashboard() {
        abrir("Panel de control", "Resumen general de tu financiera", new PanelDashboardPremiumV2());
    }

    void abrirCobranza(int prestamo){seleccionar(buttons.get("Cobranzas"));abrir("Cobranzas","Registro y seguimiento",new PanelCobranzaRapidaV2(prestamo));}
    void abrirAgenda(){seleccionar(buttons.get("Agenda de cobros"));abrir("Agenda de cobros","Prioridades y próximos vencimientos",new PanelAgendaCobrosV2(this::abrirCobranzaDesdeAgenda));}
    private void abrirCobranzaDesdeAgenda(int prestamo,int cuota){seleccionar(buttons.get("Cobranzas"));abrir("Cobranzas","Registro de pago del préstamo seleccionado",new PanelCobranzaRapidaV2(prestamo,cuota));}
    void abrirClienteCobranza(int cliente){seleccionar(buttons.get("Cobranzas"));abrir("Cobranzas","Registro y seguimiento",PanelCobranzaRapidaV2.paraCliente(cliente));}
    private void mostrarGanancias() {
        abrir("Finanzas", "Tablero financiero V2 · préstamos, cobros y cartera", new PanelGananciasV2());
    }

    private static class GraficoPrestamos extends JPanel {

        private int[] valores = new int[7];

        GraficoPrestamos() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 230));
        }

        void setValores(int[] v) {
            valores = v.clone();
            repaint();
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D q = (Graphics2D) g.create();
            q.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), left = 42, right = w - 20, top = 22, bottom = h - 38;
            if (right <= left || bottom <= top) {
                q.dispose();
                return;
            }
            int max = 1;
            for (int n : valores) {
                max = Math.max(max, n);
            }
            q.setColor(new Color(226, 235, 244));
            for (int i = 0; i <= 4; i++) {
                int y = top + (bottom - top) * i / 4;
                q.drawLine(left, y, right, y);
            }
            java.awt.geom.Path2D line = new java.awt.geom.Path2D.Double();
            java.awt.geom.Path2D fill = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < 7; i++) {
                int x = left + (right - left) * i / 6;
                int y = bottom - (int) ((bottom - top) * valores[i] / (double) max);
                if (i == 0) {
                    line.moveTo(x, y);
                    fill.moveTo(x, bottom);
                    fill.lineTo(x, y);
                } else {
                    line.lineTo(x, y);
                    fill.lineTo(x, y);
                }
            }
            fill.lineTo(right, bottom);
            fill.closePath();
            q.setColor(new Color(221, 238, 251));
            q.fill(fill);
            q.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            q.setColor(new Color(39, 123, 190));
            q.draw(line);
            q.setFont(new Font("SansSerif", Font.PLAIN, 11));
            q.setColor(new Color(94, 112, 133));
            java.time.LocalDate first = java.time.LocalDate.now().minusDays(6);
            for (int i = 0; i < 7; i++) {
                String day = first.plusDays(i).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));
                int x = left + (right - left) * i / 6;
                q.drawString(day, x - 13, bottom + 20);
            }
            q.dispose();
        }
    }

    private JLabel stat(JPanel parent, String name, String value, Color accent) {
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(221, 230, 240)), new EmptyBorder(17, 19, 17, 19)));
        JLabel t = new JLabel(name);
        t.setFont(new Font("SansSerif", Font.BOLD, 11));
        t.setForeground(new Color(108, 125, 146));
        JLabel v = new JLabel(value);
        v.setFont(new Font("SansSerif", Font.BOLD, 23));
        v.setForeground(accent);
        box.add(t, BorderLayout.NORTH);
        box.add(v, BorderLayout.CENTER);
        parent.add(box);
        return v;
    }

    private static BigDecimal scalarMoney(Statement s, String sql) throws SQLException {
        try (ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    private static long scalarLong(Statement s, String sql) throws SQLException {
        try (ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getLong(1) : 0;
        }
    }

    private static String money(BigDecimal n) {
        return NumberFormat.getCurrencyInstance(new Locale("es", "AR")).format(n);
    }

    /**
     * Avatar fotográfico circular tomado de la referencia aprobada.
     */
    private static class AvatarFotoIcon implements Icon {

        private final int size;
        private final Image foto;

        AvatarFotoIcon(int size, String avatarTipo) {
            this.size = size;
            java.net.URL recurso = PrincipalV2.class.getResource("MUJER".equals(avatarTipo) ? "/VistaV2/avatar_mujer.png" : "/VistaV2/avatar_usuario.png");
            foto = recurso == null ? null : new ImageIcon(recurso).getImage();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D z = (Graphics2D) g.create();
            try {
                z.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                z.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                int margen = 2;
                int diametro = size - 2 * margen;
                java.awt.geom.Ellipse2D.Float circulo = new java.awt.geom.Ellipse2D.Float(
                        x + margen, y + margen, diametro, diametro);
                z.setColor(Color.WHITE);
                z.fill(circulo);
                java.awt.Shape clipAnterior = z.getClip();
                z.clip(circulo);
                if (foto != null) {
                    z.drawImage(foto, x + margen, y + margen, diametro, diametro, null);
                } else {
                    z.setColor(new Color(36, 94, 154));
                    z.fillOval(x + margen, y + margen, diametro, diametro);
                    z.setColor(Color.WHITE);
                    z.setFont(new Font("SansSerif", Font.BOLD, 22));
                    z.drawString("U", x + size / 2 - 8, y + size / 2 + 8);
                }
                z.setClip(clipAnterior);
                z.setColor(new Color(160,184,233));
                z.setStroke(new BasicStroke(2f));
                z.draw(circulo);
            } finally {
                z.dispose();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { TemaPremiumV2.instalar(); new LoginV2().setVisible(true); });
    }
}
