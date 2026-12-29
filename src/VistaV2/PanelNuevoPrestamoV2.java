package VistaV2;

import DaoV2.PrestamoConsultaDaoV2;
import DaoV2.PrestamoConsultaDaoV2.Cliente;
import DaoV2.PrestamoConsultaDaoV2.Plan;
import ServicioV2.SimuladorPrestamoServiceV2;
import ServicioV2.CalculadoraPrestamoV2;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

/** Otorgamiento V2: interfaz premium y simulación previa a la persistencia. */
public class PanelNuevoPrestamoV2 extends JPanel {
    private final PrestamoConsultaDaoV2 dao=new PrestamoConsultaDaoV2();
    private final SimuladorPrestamoServiceV2 service=new SimuladorPrestamoServiceV2();
    private final JComboBox<Cliente> cliente=new JComboBox<>();
    private final JComboBox<Plan> plan=new JComboBox<>();
    private final JTextField capital=new JTextField("1000000");
    private LocalDate fechaPrimeraCuota=LocalDate.now().plusWeeks(1);
    private final JButton primeraCuota=new JButton();
    private static final DateTimeFormatter FECHA_FORMATO=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JButton seleccionarCliente=botonRedondo("Buscar cliente", PremiumUIV2.AZUL);
    private final JButton confirmar=botonRedondo("Confirmar préstamo", PremiumUIV2.VERDE);
    private boolean simulacionValida=false;
    private boolean otorgando=false;
    private ServicioV2.BienFinanciadoV2 bienSeleccionado=null;
    private final JLabel resumen=new JLabel("Selecciona un cliente y un plan para simular");
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"Cuota","Vencimiento","Capital","Interés","Importe","Saldo"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable tabla=new JTable(model);
    private static final Color NAVY=PremiumUIV2.TEXTO;
    private final JLabel tarjetaCapital=new ValorAjustable(), tarjetaInteres=new ValorAjustable(), tarjetaTotal=new ValorAjustable(), tarjetaCuotas=new ValorAjustable();
    /** Ajusta solo la representación de importes largos, nunca su valor. */
    private static final class ValorAjustable extends JLabel {
        ValorAjustable(){super("—");}
        @Override public void setText(String texto){super.setText(texto);setToolTipText(texto);}
        @Override protected void paintComponent(Graphics g){
            Font f=getFont();if(f==null){super.paintComponent(g);return;}
            int ancho=getWidth()-getInsets().left-getInsets().right;
            int size=f.getSize();
            while(size>11&&getFontMetrics(f.deriveFont((float)size)).stringWidth(getText())>ancho)size--;
            if(size==f.getSize()){super.paintComponent(g);return;}
            // Pintado del valor ajustado sin cambiar tamaño, modelo ni layout del JLabel.
            Graphics2D a=PremiumUIV2.graficos(g);a.setFont(f.deriveFont((float)size));a.setColor(getForeground());
            FontMetrics fm=a.getFontMetrics();a.drawString(getText(),getInsets().left,(getHeight()-fm.getHeight())/2+fm.getAscent());a.dispose();
        }
    }
    private static final Color BLUE = PremiumUIV2.AZUL;
    private static final Color GREEN = PremiumUIV2.VERDE;
    private final JPanel contenido = PremiumUIV2.fondo(new BorderLayout());
    private final JPanel cabecera = PremiumUIV2.limpio(new BorderLayout(10,8));
    private final JPanel modos = PremiumUIV2.tarjeta(new GridLayout(1,2,5,0), new Color(238,240,251), false,5);
    private final JToggleButton dinero = modoBoton("Préstamo de dinero","dinero");
    private final JToggleButton bien = modoBoton("Financiación de bien","bien");
    private final JPanel chipsPlan = PremiumUIV2.limpio(new GridLayout(1,4,5,0));
    private JLabel etiquetaCapital, tituloPrincipal, subtituloPrincipal;
    private int tamTabla=13;
    private final JLabel chipTasa = new JLabel(), chipCuotas = new JLabel(), chipFrecuencia = new JLabel(), chipTipo = new JLabel();
    private final java.util.Map<Integer,String> moraCache = new java.util.HashMap<>();
    private boolean modoFiltroBien=false, actualizandoPlanes=false, cargaInicial=true;
    private final JPanel superiorResponsive = new JPanel();
    private final JPanel accionesResponsive = new JPanel();
    private final JPanel indicadoresResponsive = PremiumUIV2.tarjeta(new GridLayout(1,4,7,7),PremiumUIV2.BLANCO,true,4);
    private final JButton actualizar = botonRedondo("Actualizar datos", BLUE);
    private final JButton simular = botonRedondo("Simular cuotas", BLUE);
    private final JLabel detallePlan = new JLabel("Seleccioná un plan para consultar sus condiciones");
    private final JLabel planResumen = new JLabel("Seleccioná un plan financiero");
    private final JButton elegirPlan = botonRedondo("Cambiar plan", BLUE);
    private JScrollPane scrollPrincipal;
    private JScrollPane scrollCronograma;
    private JPanel cronogramaPanel;
    private JPanel panelDatos, panelPlanes;
    private final JPanel panelBien = PremiumUIV2.tarjeta(new BorderLayout(0,5),PremiumUIV2.BLANCO,true,10);
    private final JTextField producto = new JTextField(), marca = new JTextField(), modelo = new JTextField(), identificacion = new JTextField(), estadoBien = new JTextField(), observaciones = new JTextField(), precioBien = new JTextField(), anticipoBien = new JTextField("0");
    private final JLabel longitudBien = new JLabel();
    private final JPanel camposBien = new JPanel();
    private JTextField[] entradasBien(){return new JTextField[]{producto,marca,modelo,identificacion,estadoBien,observaciones,precioBien,anticipoBien};}
    private boolean modoBien(){return modoFiltroBien;}
    private boolean esBien(Plan p){return p!=null && "BIEN".equalsIgnoreCase(p.tipo);}
    private String descripcionBien(){
        StringBuilder b=new StringBuilder(producto.getText().trim());
        String[] etiquetas={"Marca", "Modelo", "Identificación", "Estado", "Detalle"};
        JTextField[] campos={marca,modelo,identificacion,estadoBien,observaciones};
        for(int i=0;i<campos.length;i++)if(!campos[i].getText().trim().isEmpty())b.append(" | ").append(etiquetas[i]).append(": ").append(campos[i].getText().trim());
        return b.toString();
    }
    private void refrescarBien(){
        invalidar(); bienSeleccionado=null;
        longitudBien.setText("Descripción guardada: "+descripcionBien().length()+" / 250 caracteres · Capital = precio menos anticipo");
        if(modoBien()){
            try{BigDecimal a=parseImporte(precioBien.getText()), b=parseImporte(anticipoBien.getText());
                capital.setText(a.signum()>0 && b.signum()>=0 && a.compareTo(b)>0 && a.scale()<=2 && b.scale()<=2?formatoCapital(a.subtract(b)):"");
            }catch(NumberFormatException ex){capital.setText("");}
        }
    }
    private void cambiarModoBien(){
        boolean antes=panelBien.isVisible(), ahora=modoBien();
        panelBien.setVisible(ahora); capital.setEditable(!ahora);
        if(etiquetaCapital!=null)etiquetaCapital.setText(ahora?"Capital financiado *":"Capital solicitado *");
        capital.setToolTipText(ahora?"Capital calculado: precio de contado menos anticipo":"Ejemplo: 500000 o 500.000,00");
        if(ahora)refrescarBien();else if(antes)capital.setText("");
        if(scrollPrincipal!=null)SwingUtilities.invokeLater(()->ajustarAncho(Math.max(420,scrollPrincipal.getViewport().getWidth())));
    }
    private void prepararBien(){
        panelBien.setOpaque(false);
        JLabel titulo=new JLabel("Identificación del producto y condiciones de venta");titulo.setFont(PremiumUIV2.fuente(Font.BOLD,14));titulo.setForeground(NAVY);
        panelBien.add(titulo,BorderLayout.NORTH);camposBien.setOpaque(false);panelBien.add(camposBien,BorderLayout.CENTER);panelBien.add(longitudBien,BorderLayout.SOUTH);
        longitudBien.setFont(PremiumUIV2.fuente(Font.PLAIN,11));longitudBien.setForeground(NAVY);
        for(JTextField f:entradasBien()){PremiumUIV2.campo(f);f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){refrescarBien();}public void removeUpdate(javax.swing.event.DocumentEvent e){refrescarBien();}public void changedUpdate(javax.swing.event.DocumentEvent e){refrescarBien();}});}
        panelBien.setVisible(false);
    }
    private int ultimoAncho = -1, ultimoAlto = -1;

    public PanelNuevoPrestamoV2() { this(true); }
    // Constructor de prueba visual sin consulta ni escritura en la base.
    PanelNuevoPrestamoV2(boolean consultarDatos) {
        setLayout(new BorderLayout());setBackground(PremiumUIV2.FONDO);
        PremiumUIV2.campo(cliente);PremiumUIV2.campo(capital);PremiumUIV2.campo(primeraCuota);
        cliente.setFont(PremiumUIV2.fuente(Font.PLAIN,13));
        cliente.setUI(new javax.swing.plaf.basic.BasicComboBoxUI(){
            @Override protected JButton createArrowButton(){
                JButton b=new JButton(PremiumUIV2.icono("mas",18,BLUE));b.setToolTipText("Lista de clientes");
                b.setForeground(BLUE);b.setBackground(new Color(235,239,251));
                b.setBorder(new EmptyBorder(0,6,0,6));b.setFocusPainted(false);return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus){
                g.setColor(new Color(250,251,255));g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);
            }
        });
        cliente.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean focus){
                JLabel label=(JLabel)super.getListCellRendererComponent(l,v,i,sel,focus);
                label.setFont(PremiumUIV2.fuente(Font.PLAIN,13));
                label.setBorder(new EmptyBorder(4,5,4,5));label.setForeground(sel&&i>=0?Color.WHITE:NAVY);
                if(!sel||i<0){label.setBackground(PremiumUIV2.BLANCO);label.setOpaque(true);}return label;
            }
        });
        primeraCuota.setText(fechaPrimeraCuota.format(FECHA_FORMATO));
        primeraCuota.setFont(PremiumUIV2.fuente(Font.BOLD,15));primeraCuota.setFocusPainted(false);
        primeraCuota.setHorizontalAlignment(SwingConstants.LEFT);
        primeraCuota.setIcon(PremiumUIV2.icono("calendario",18,BLUE));
        primeraCuota.addActionListener(e->abrirCalendario());
        seleccionarCliente.setIcon(PremiumUIV2.icono("buscar",20,Color.WHITE));
        seleccionarCliente.addActionListener(e->buscarCliente());
        confirmar.setIcon(PremiumUIV2.icono("confirmar",21,Color.WHITE));confirmar.setEnabled(false);
        confirmar.addActionListener(e->confirmarPrestamo());
        actualizar.setIcon(PremiumUIV2.icono("actualizar",21,Color.WHITE));actualizar.addActionListener(e->cargar());
        simular.setIcon(PremiumUIV2.icono("calculadora",20,Color.WHITE));simular.addActionListener(e->simular());
        elegirPlan.setIcon(PremiumUIV2.icono("cambio",19,Color.WHITE));elegirPlan.addActionListener(e->abrirSelectorPlanes());
        cliente.addActionListener(e->{invalidar();Cliente c=(Cliente)cliente.getSelectedItem();cliente.setToolTipText(c==null?null:c.toString());});
        plan.addActionListener(e->{
            if(actualizandoPlanes)return;
            invalidar();bienSeleccionado=null;
            Plan seleccionado=(Plan)plan.getSelectedItem();
            if(seleccionado!=null)modoFiltroBien=esBien(seleccionado);
            actualizarTarjetasPlan();cambiarModoBien();sincronizarModo();
        });
        capital.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            public void insertUpdate(javax.swing.event.DocumentEvent e){invalidar();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){invalidar();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){invalidar();}
        });
        ButtonGroup grupo=new ButtonGroup();grupo.add(dinero);grupo.add(bien);dinero.setSelected(true);
        dinero.addActionListener(e->cambiarTipo(false));bien.addActionListener(e->cambiarTipo(true));
        modos.add(dinero);modos.add(bien);
        panelDatos=crearDatos();panelPlanes=crearPlanes();
        superiorResponsive.setOpaque(false);accionesResponsive.setOpaque(false);
        indicadoresResponsive.setOpaque(false);
        contenido.setBorder(new EmptyBorder(10,13,10,13));
        contenido.setLayout(new BoxLayout(contenido,BoxLayout.Y_AXIS));
        armarCabecera();
        contenido.add(cabecera);contenido.add(Box.createVerticalStrut(8));
        contenido.add(superiorResponsive);prepararBien();contenido.add(panelBien);
        contenido.add(Box.createVerticalStrut(8));contenido.add(indicadoresResponsive);
        contenido.add(Box.createVerticalStrut(4));contenido.add(accionesResponsive);
        contenido.add(Box.createVerticalStrut(5));cronogramaPanel=crearCronograma();contenido.add(cronogramaPanel);
        for(Component c:contenido.getComponents())if(c instanceof JComponent j)j.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollPrincipal=new JScrollPane(contenido,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPrincipal.setBorder(null);scrollPrincipal.getViewport().setBackground(PremiumUIV2.FONDO);
        ScrollbarModernaV2.aplicar(scrollPrincipal,PremiumUIV2.FONDO);
        add(scrollPrincipal,BorderLayout.CENTER);
        scrollPrincipal.getViewport().addChangeListener(e->{
            int w=scrollPrincipal.getViewport().getWidth(),h=scrollPrincipal.getViewport().getHeight();
            if(w>0&&(Math.abs(w-ultimoAncho)>=6||Math.abs(h-ultimoAlto)>=6)){
                ultimoAncho=w;ultimoAlto=h;SwingUtilities.invokeLater(()->ajustarAncho(w));
            }
        });
        ajustarAncho(1050);
        if(consultarDatos)cargar();
    }

    private void armarCabecera(){
        JPanel titulo=PremiumUIV2.limpio(new BorderLayout(11,0));
        JLabel icono=new JLabel(PremiumUIV2.marca(54));
        // El símbolo de monedas representa el otorgamiento, no la marca del sistema.
        JPanel cuadro=PremiumUIV2.tarjeta(new BorderLayout(),new Color(100,63,216),new Color(65,40,173),false,7,16);
        icono.setIcon(PremiumUIV2.icono("monedas",33,Color.WHITE));
        icono.setHorizontalAlignment(SwingConstants.CENTER);cuadro.setPreferredSize(new Dimension(57,57));cuadro.add(icono);
        titulo.add(cuadro,BorderLayout.WEST);
        JPanel textos=PremiumUIV2.limpio(new GridLayout(2,1,0,0));
        tituloPrincipal=PremiumUIV2.etiqueta("Nuevo Préstamo",27,Font.BOLD,NAVY);
        subtituloPrincipal=PremiumUIV2.etiqueta("Simulación, otorgamiento y cronograma de cuotas",13,Font.PLAIN,NAVY);
        textos.add(tituloPrincipal);textos.add(subtituloPrincipal);
        titulo.add(textos,BorderLayout.CENTER);
        cabecera.add(titulo,BorderLayout.CENTER);cabecera.add(modos,BorderLayout.EAST);
    }

    private static JToggleButton modoBoton(String texto,String icono){
        JToggleButton b=new JToggleButton(texto){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=PremiumUIV2.graficos(g);
                if(isSelected()){
                    a.setPaint(new GradientPaint(0,0,new Color(93,60,213),getWidth(),getHeight(),new Color(64,38,181)));
                    a.fillRoundRect(0,0,getWidth()-1,getHeight()-1,22,22);
                }else if(getModel().isRollover()){a.setColor(new Color(224,223,246));a.fillRoundRect(0,0,getWidth()-1,getHeight()-1,20,20);}
                if(hasFocus()){a.setColor(new Color(132,117,224));a.drawRoundRect(1,1,getWidth()-3,getHeight()-3,20,20);}
                a.dispose();super.paintComponent(g);
            }
        };
        b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8,9,8,9));b.setFont(PremiumUIV2.fuente(Font.BOLD,13));b.setIconTextGap(8);
        b.setIcon(PremiumUIV2.icono(icono,23,NAVY));b.setSelectedIcon(PremiumUIV2.icono(icono,23,Color.WHITE));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addItemListener(e->{b.setForeground(b.isSelected()?Color.WHITE:NAVY);b.repaint();});
        return b;
    }
    private void sincronizarModo(){dinero.setSelected(!modoFiltroBien);bien.setSelected(modoFiltroBien);}
    private void cambiarTipo(boolean nuevo){
        if(otorgando){sincronizarModo();return;}
        if(modoFiltroBien==nuevo){sincronizarModo();return;}
        modoFiltroBien=nuevo;
        seleccionarTipoDePlan(null);
        invalidar();actualizarTarjetasPlan();cambiarModoBien();sincronizarModo();
    }
    private void seleccionarTipoDePlan(Plan conservar){
        actualizandoPlanes=true;
        try{
            Plan elegido=null;
            for(int i=0;i<plan.getItemCount();i++){
                Plan p=plan.getItemAt(i);
                if(esBien(p)==modoFiltroBien){
                    if(elegido==null)elegido=p;
                    if(conservar!=null&&p.idVersion==conservar.idVersion){elegido=p;break;}
                }
            }
            plan.setSelectedItem(elegido);
        }finally{actualizandoPlanes=false;}
    }

    private JPanel crearDatos(){
        JPanel p=PremiumUIV2.tarjeta(new BorderLayout(),PremiumUIV2.BLANCO,true,11);
        JPanel cuerpo=PremiumUIV2.limpio(new GridLayout(2,1,0,8));
        JPanel selector=PremiumUIV2.limpio(new BorderLayout(8,0));
        cliente.setPreferredSize(new Dimension(230,35));cliente.setMinimumSize(new Dimension(100,35));
        seleccionarCliente.setPreferredSize(new Dimension(147,36));
        selector.add(cliente,BorderLayout.CENTER);selector.add(seleccionarCliente,BorderLayout.EAST);
        cuerpo.add(campoIcono("Cliente *",selector,"usuario"));
        JPanel fila=PremiumUIV2.limpio(new GridLayout(1,2,13,0));
        JPanel entradaCapital=PremiumUIV2.limpio(new BorderLayout(4,0));
        JLabel peso=PremiumUIV2.etiqueta("$",17,Font.BOLD,NAVY);
        capital.setFont(PremiumUIV2.fuente(Font.BOLD,16));
        capital.setToolTipText("Ejemplo: 500000 o 500.000,00");
        JPanel capitalCaja=PremiumUIV2.limpio(new BorderLayout(5,0));
        capitalCaja.setOpaque(true);capitalCaja.setBackground(new Color(250,251,255));
        capitalCaja.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PremiumUIV2.LINEA,1,true),new EmptyBorder(0,9,0,4)));
        capital.setBorder(new EmptyBorder(4,0,4,0));
        capitalCaja.add(peso,BorderLayout.WEST);capitalCaja.add(capital,BorderLayout.CENTER);
        entradaCapital.add(capitalCaja);
        fila.add(campoIcono("Capital solicitado *",entradaCapital,"dinero"));
        fila.add(campoIcono("Primer vencimiento *",primeraCuota,"calendario"));
        cuerpo.add(fila);p.add(cuerpo);return p;
    }
    private JPanel campoIcono(String etiqueta,JComponent comp,String icono){
        JPanel p=PremiumUIV2.limpio(new BorderLayout(8,0));
        JLabel i=new JLabel(PremiumUIV2.icono(icono,26,PremiumUIV2.VIOLETA),SwingConstants.CENTER);
        i.setPreferredSize(new Dimension(28,36));p.add(i,BorderLayout.WEST);p.add(campo(etiqueta,comp));return p;
    }

    private JPanel crearPlanes(){
        JPanel p=PremiumUIV2.tarjeta(new BorderLayout(),PremiumUIV2.BLANCO,true,7);
        JPanel cuerpo=PremiumUIV2.tarjeta(new BorderLayout(0,6),new Color(249,245,255),new Color(228,217,250),false,10,15);
        JPanel arriba=PremiumUIV2.limpio(new BorderLayout(5,0));
        JLabel titulo=PremiumUIV2.etiqueta("Plan financiero",16,Font.BOLD,NAVY);
        titulo.setIcon(PremiumUIV2.icono("capas",25,PremiumUIV2.VIOLETA));titulo.setIconTextGap(9);
        elegirPlan.setPreferredSize(new Dimension(143,36));arriba.add(titulo);arriba.add(elegirPlan,BorderLayout.EAST);
        cuerpo.add(arriba,BorderLayout.NORTH);
        planResumen.setFont(PremiumUIV2.fuente(Font.BOLD,17));planResumen.setForeground(NAVY);
        detallePlan.setFont(PremiumUIV2.fuente(Font.PLAIN,12));detallePlan.setForeground(PremiumUIV2.SUAVE);
        JPanel texto=PremiumUIV2.limpio(new BorderLayout(0,1));
        texto.add(planResumen,BorderLayout.NORTH);texto.add(detallePlan,BorderLayout.SOUTH);
        cuerpo.add(texto,BorderLayout.CENTER);
        chipsPlan.add(chip(chipTasa,"porcentaje",true));chipsPlan.add(chip(chipCuotas,"calendario",false));
        chipsPlan.add(chip(chipFrecuencia,"calendario",false));chipsPlan.add(chip(chipTipo,"confirmar",false));
        cuerpo.add(chipsPlan,BorderLayout.SOUTH);p.add(cuerpo);return p;
    }
    private JPanel chip(JLabel l,String icono,boolean color){
        JPanel p=PremiumUIV2.tarjeta(new BorderLayout(),color?new Color(226,210,252):new Color(246,242,255),false,4,25);
        l.setForeground(color?new Color(75,36,173):NAVY);l.setFont(PremiumUIV2.fuente(Font.BOLD,11));
        l.setIcon(PremiumUIV2.icono(icono,15,color?PremiumUIV2.VIOLETA:NAVY));l.setIconTextGap(4);l.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(l);p.setPreferredSize(new Dimension(100,30));return p;
    }

    private void abrirSelectorPlanes() {
        Window owner=SwingUtilities.getWindowAncestor(this);
        JDialog dialog=new JDialog(owner,"Elegir plan financiero",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(10,10));
        JPanel cabecera=new JPanel(new BorderLayout(0,5));
        cabecera.setBorder(new EmptyBorder(14,16,8,16));cabecera.setBackground(Color.WHITE);
        JLabel titulo=new JLabel("Seleccioná un plan financiero");
        titulo.setFont(new Font("Segoe UI",Font.BOLD,19));titulo.setForeground(NAVY);
        cabecera.add(titulo,BorderLayout.NORTH);
        cabecera.add(new JLabel("Consultá las condiciones completas antes de simular."),BorderLayout.SOUTH);
        dialog.add(cabecera,BorderLayout.NORTH);
        DefaultListModel<Plan> listaModel=new DefaultListModel<>();
        for(int i=0;i<plan.getItemCount();i++)if(esBien(plan.getItemAt(i))==modoFiltroBien)listaModel.addElement(plan.getItemAt(i));
        if(listaModel.isEmpty()){JOptionPane.showMessageDialog(this,"No hay planes vigentes para este tipo de financiación.","Plan financiero",JOptionPane.INFORMATION_MESSAGE);dialog.dispose();return;}
        JList<Plan> lista=new JList<>(listaModel);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setFixedCellHeight(70);
        lista.setCellRenderer((list,value,index,selected,focus)->{
            JPanel item=new JPanel(new BorderLayout(8,3));
            item.setBorder(new EmptyBorder(9,12,9,12));
            item.setBackground(selected?new Color(218,241,229):(index%2==0?Color.WHITE:new Color(239,246,255)));
            JLabel nombre=new JLabel(value.nombre==null?"Plan financiero":value.nombre);
            nombre.setFont(PremiumUIV2.fuente(Font.BOLD,14));nombre.setForeground(NAVY);
            JLabel detalle=new JLabel(value.tasa.stripTrailingZeros().toPlainString()+"%  ·  "+value.cuotas+" cuotas  ·  "+value.frecuencia+"  ·  "+value.tipo+"  ·  v"+value.numeroVersion);
            detalle.setFont(new Font("Segoe UI",Font.PLAIN,12));detalle.setForeground(selected?GREEN:new Color(70,95,125));
            JLabel mora=new JLabel(moraDelPlan(value));mora.setFont(new Font("Segoe UI",Font.BOLD,11));mora.setForeground(mora.getText().startsWith("CON MORA")?GREEN:new Color(135,90,65));
            JPanel lineas=new JPanel(new GridLayout(2,1,0,2));lineas.setOpaque(false);lineas.add(detalle);lineas.add(mora);
            item.add(nombre,BorderLayout.NORTH);item.add(lineas,BorderLayout.CENTER);
            return item;
        });
        for(int i=0;i<listaModel.size();i++)if(listaModel.get(i)==plan.getSelectedItem()){lista.setSelectedIndex(i);break;}
        JScrollPane desplazamiento=new JScrollPane(lista);
        desplazamiento.setBorder(new EmptyBorder(0,12,0,12));
        dialog.add(desplazamiento,BorderLayout.CENTER);
        JPanel pie=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,8));
        JButton cancelar=botonRedondo("Cancelar",new Color(91,105,123));
        JButton aceptar=botonRedondo("Seleccionar plan",GREEN);
        cancelar.addActionListener(e->dialog.dispose());
        aceptar.addActionListener(e->{if(lista.getSelectedValue()!=null){plan.setSelectedItem(lista.getSelectedValue());dialog.dispose();}});
        lista.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)aceptar.doClick();}});
        pie.add(cancelar);pie.add(aceptar);dialog.add(pie,BorderLayout.SOUTH);
        Dimension pantalla=Toolkit.getDefaultToolkit().getScreenSize();
        dialog.setSize(Math.min(660,pantalla.width-70),Math.min(520,pantalla.height-90));
        dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }

    private JPanel crearCronograma(){
        JPanel p=PremiumUIV2.tarjeta(new BorderLayout(0,8),PremiumUIV2.BLANCO,true,12);
        JLabel titulo=PremiumUIV2.etiqueta("Cronograma de cuotas (simulación)",18,Font.BOLD,NAVY);
        titulo.setIcon(PremiumUIV2.icono("lista",24,PremiumUIV2.VIOLETA));titulo.setIconTextGap(10);
        p.add(titulo,BorderLayout.NORTH);
        tabla.setFont(PremiumUIV2.fuente(Font.PLAIN,13));tabla.setRowHeight(32);tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0,0));tabla.setFillsViewportHeight(true);
        tabla.setBackground(PremiumUIV2.BLANCO);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setSelectionBackground(PremiumUIV2.SELECCION);tabla.setSelectionForeground(NAVY);
        javax.swing.table.JTableHeader h=new javax.swing.table.JTableHeader(tabla.getColumnModel()){
            @Override protected void paintComponent(Graphics g){
                Graphics2D a=PremiumUIV2.graficos(g);
                a.setPaint(new GradientPaint(0,0,new Color(28,62,141),getWidth(),getHeight(),new Color(18,48,116)));
                a.fillRoundRect(0,0,getWidth(),getHeight(),12,12);a.dispose();super.paintComponent(g);
            }
        };
        tabla.setTableHeader(h);h.setOpaque(false);h.setReorderingAllowed(false);h.setPreferredSize(new Dimension(0,37));
        String[] iconos={null,"calendario","monedas","porcentaje","tarjeta","saldo"};
        int[] widths={70,130,145,145,145,145};
        for(int i=0;i<tabla.getColumnCount();i++){
            final int columna=i;
            tabla.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            tabla.getColumnModel().getColumn(i).setMinWidth(i==0?48:i==1?90:95);
            tabla.getColumnModel().getColumn(i).setHeaderRenderer((t,v,sel,focus,r,c)->{
                JLabel l=PremiumUIV2.etiqueta(String.valueOf(v),tamTabla,Font.BOLD,Color.WHITE);
                l.setHorizontalAlignment(SwingConstants.CENTER);l.setIconTextGap(6);
                if(iconos[columna]!=null)l.setIcon(PremiumUIV2.icono(iconos[columna],17,Color.WHITE));
                return l;
            });
            tabla.getColumnModel().getColumn(i).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer(){
                private Color color;private int col;
                @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int c){
                    super.getTableCellRendererComponent(t,v,sel,focus,row,c);
                    col=c;color=sel?PremiumUIV2.SELECCION:row%2==0?PremiumUIV2.FILA:PremiumUIV2.BLANCO;
                    setOpaque(false);setForeground(NAVY);setHorizontalAlignment(SwingConstants.CENTER);
                    setFont(PremiumUIV2.fuente(c==4?Font.BOLD:Font.PLAIN,tamTabla));setBorder(new EmptyBorder(0,4,0,4));return this;
                }
                @Override protected void paintComponent(Graphics g){
                    Graphics2D a=PremiumUIV2.graficos(g);a.setColor(color==null?PremiumUIV2.BLANCO:color);
                    int w=getWidth(),ht=getHeight()-2;
                    if(col==0){a.fillRoundRect(0,1,w,ht,9,9);a.fillRect(w/2,1,w-w/2,ht);}
                    else if(col==tabla.getColumnCount()-1){a.fillRoundRect(0,1,w,ht,9,9);a.fillRect(0,1,w/2,ht);}
                    else a.fillRect(0,1,w,ht);
                    a.dispose();super.paintComponent(g);
                }
            });
        }
        scrollCronograma=new JScrollPane(tabla,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollCronograma.setColumnHeaderView(h);scrollCronograma.getColumnHeader().setBackground(PremiumUIV2.BLANCO);
        scrollCronograma.setBorder(null);scrollCronograma.getViewport().setBackground(PremiumUIV2.BLANCO);
        ScrollbarModernaV2.aplicar(scrollCronograma,PremiumUIV2.BLANCO);
        p.add(scrollCronograma,BorderLayout.CENTER);
        resumen.setFont(PremiumUIV2.fuente(Font.PLAIN,13));resumen.setForeground(NAVY);resumen.setIcon(PremiumUIV2.icono("info",21,PremiumUIV2.VIOLETA));resumen.setIconTextGap(9);
        resumen.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(231,233,246)),new EmptyBorder(7,1,0,1)));
        p.add(resumen,BorderLayout.SOUTH);return p;
    }

    private JPanel campo(String etiqueta,JComponent comp){
        JPanel p=PremiumUIV2.limpio(new BorderLayout(0,3));
        JLabel l=PremiumUIV2.etiqueta(etiqueta,13,Font.BOLD,NAVY);
        if("Capital solicitado *".equals(etiqueta))etiquetaCapital=l;
        p.add(l,BorderLayout.NORTH);p.add(comp,BorderLayout.CENTER);return p;
    }
    private JPanel indicador(String titulo,JLabel valor,Color fondo,Color tinta,String icono,boolean compacto){
        JPanel p=PremiumUIV2.tarjeta(new BorderLayout(9,0),fondo,false,7,15);
        p.add(PremiumUIV2.medallon(icono,compacto?34:48,new Color(tinta.getRed(),tinta.getGreen(),tinta.getBlue(),27),tinta),BorderLayout.WEST);
        JPanel textos=PremiumUIV2.limpio(new GridLayout(2,1,0,0));
        textos.add(PremiumUIV2.etiqueta(titulo,compacto?11:13,Font.BOLD,NAVY));
        valor.setFont(PremiumUIV2.fuente(Font.BOLD,compacto?16:22));valor.setForeground(titulo.equals("Total a devolver")?tinta:NAVY);
        textos.add(valor);p.add(textos);return p;
    }
    private String moraDelPlan(Plan p){return moraCache.computeIfAbsent(p.idVersion,SelectorPrestaminV2::mora);}
    private String textoCorto(String t){return t==null?"—":t.isBlank()?"—":t.substring(0,1).toUpperCase(Locale.ROOT)+t.substring(1).toLowerCase(Locale.ROOT);}
    private void actualizarTarjetasPlan(){
        Plan p=(Plan)plan.getSelectedItem();
        if(p==null){
            planResumen.setText("Sin plan seleccionado");detallePlan.setText("Elegí un plan vigente para continuar");
            for(JLabel l:new JLabel[]{chipTasa,chipCuotas,chipFrecuencia,chipTipo}){l.setText("—");l.setToolTipText(null);}
            planResumen.setToolTipText(null);detallePlan.setToolTipText(null);return;
        }
        String mora=moraDelPlan(p);
        String estado=mora.startsWith("CON MORA")?"CON MORA":mora.startsWith("SIN MORA")?"SIN MORA":"MORA NO DISPONIBLE";
        String nombre=(p.nombre==null?"Plan financiero":p.nombre)+" — "+estado;
        planResumen.setText(nombre);planResumen.setToolTipText(nombre);
        detallePlan.setText(mora);detallePlan.setToolTipText("Versión "+p.numeroVersion+" | "+p.metodo+" | "+mora);
        chipTasa.setText(p.tasa.stripTrailingZeros().toPlainString()+"% interés");chipCuotas.setText(p.cuotas+" cuotas");
        chipFrecuencia.setText(textoCorto(p.frecuencia));chipTipo.setText(textoCorto(p.tipo));
        for(JLabel l:new JLabel[]{chipTasa,chipCuotas,chipFrecuencia,chipTipo})l.setToolTipText(l.getText());
    }

    private void ajustarAncho(int ancho){
        if(scrollPrincipal==null)return;
        int actual=scrollPrincipal.getViewport().getWidth();
        if(actual>0)ancho=actual;
        int util=Math.max(500,ancho-contenido.getInsets().left-contenido.getInsets().right);
        boolean amplio=util>=765;
        boolean estrecho=util<1000;
        seleccionarCliente.setText(estrecho?"Buscar":"Buscar cliente");
        seleccionarCliente.setToolTipText("Buscar cliente");
        seleccionarCliente.setPreferredSize(new Dimension(estrecho?105:147,36));
        seleccionarCliente.setFont(PremiumUIV2.fuente(Font.BOLD,estrecho?11:13));
        seleccionarCliente.setIcon(PremiumUIV2.icono("buscar",estrecho?17:20,Color.WHITE));
        boolean gran=util>=1250;
        tituloPrincipal.setFont(PremiumUIV2.fuente(Font.BOLD,gran?31:27));
        subtituloPrincipal.setFont(PremiumUIV2.fuente(Font.PLAIN,gran?14:13));
        tamTabla=gran?15:estrecho?12:14;
        tabla.setRowHeight(gran?34:32);
        tabla.getTableHeader().setPreferredSize(new Dimension(0,gran?40:36));
        tabla.getTableHeader().repaint();tabla.repaint();
        cabecera.remove(modos);
        cabecera.add(modos,util>=840?BorderLayout.EAST:BorderLayout.SOUTH);
        modos.setPreferredSize(new Dimension(util>=840?Math.min(530,util/2):util,46));
        fijar(cabecera,util,util>=840?(gran?68:60):109);
        camposBien.removeAll();int colsBien=util>=760?4:2;
        camposBien.setLayout(new GridLayout(8/colsBien,colsBien,8,6));
        String[] etiquetas={"Producto *","Marca","Modelo / año","Serie / chasis / código","Estado / color","Detalle / accesorios","Precio de contado *","Anticipo *"};
        JTextField[] entradas=entradasBien();
        for(int i=0;i<entradas.length;i++)camposBien.add(campo(etiquetas[i],entradas[i]));
        panelBien.setPreferredSize(null);panelBien.setMinimumSize(null);panelBien.setMaximumSize(null);
        fijar(panelBien,util,panelBien.getPreferredSize().height+4);
        superiorResponsive.removeAll();superiorResponsive.setLayout(new GridLayout(amplio?1:2,amplio?2:1,5,3));
        superiorResponsive.add(panelDatos);superiorResponsive.add(panelPlanes);
        chipsPlan.setLayout(new GridLayout(amplio&&estrecho?2:1,amplio&&estrecho?2:4,5,3));
        fijar(superiorResponsive,util,amplio?(estrecho?195:gran?177:170):338);
        indicadoresResponsive.removeAll();int cols=util>=765?4:2;
        indicadoresResponsive.setLayout(new GridLayout(4/cols,cols,7,7));
        indicadoresResponsive.add(indicador("Capital",tarjetaCapital,new Color(225,236,254),new Color(19,86,213),"monedas",estrecho));
        indicadoresResponsive.add(indicador("Intereses",tarjetaInteres,new Color(239,230,253),new Color(120,47,202),"porcentaje",estrecho));
        indicadoresResponsive.add(indicador("Total a devolver",tarjetaTotal,new Color(220,246,228),GREEN,"billetera",estrecho));
        indicadoresResponsive.add(indicador("Cantidad de cuotas",tarjetaCuotas,new Color(226,236,253),new Color(29,70,198),"calendario",estrecho));
        fijar(indicadoresResponsive,util,cols==4?(gran?95:82):156);
        accionesResponsive.removeAll();accionesResponsive.setLayout(new FlowLayout(FlowLayout.RIGHT,7,0));
        actualizar.setPreferredSize(new Dimension(183,40));simular.setPreferredSize(new Dimension(177,40));confirmar.setPreferredSize(new Dimension(210,40));
        accionesResponsive.add(actualizar);accionesResponsive.add(simular);accionesResponsive.add(confirmar);
        fijar(accionesResponsive,util,util>=600?44:88);
        int fijo=contenido.getInsets().top+contenido.getInsets().bottom;
        for(Component c:contenido.getComponents())if(c!=cronogramaPanel&&c.isVisible())fijo+=c.getPreferredSize().height;
        int disponible=scrollPrincipal.getViewport().getHeight();
        int tablaAlto=Math.max(228,disponible-fijo);
        fijar(cronogramaPanel,util,tablaAlto);
        contenido.setPreferredSize(new Dimension(util+contenido.getInsets().left+contenido.getInsets().right,fijo+tablaAlto));
        contenido.revalidate();contenido.repaint();
    }
    private static void fijar(JComponent c,int w,int h){
        c.setPreferredSize(new Dimension(w,h));c.setMinimumSize(new Dimension(0,h));c.setMaximumSize(new Dimension(Integer.MAX_VALUE,h));
    }
    private void cargar(){
        if(otorgando)return;
        Plan anterior=(Plan)plan.getSelectedItem();Cliente clienteAnterior=(Cliente)cliente.getSelectedItem();
        try{
            java.util.List<Cliente> clientes=dao.clientes();java.util.List<Plan> planes=dao.planesVigentes(LocalDate.now());
            moraCache.clear();actualizandoPlanes=true;
            try{
                cliente.removeAllItems();for(Cliente c:clientes){cliente.addItem(c);if(clienteAnterior!=null&&c.id==clienteAnterior.id)cliente.setSelectedItem(c);}
                plan.removeAllItems();for(Plan p:planes)plan.addItem(p);
            }finally{actualizandoPlanes=false;}
            // En el primer ingreso, si solo existen planes de bienes, abrir ese tipo.
            if(cargaInicial&&!planes.isEmpty()&&planes.stream().noneMatch(p->esBien(p)==modoFiltroBien))modoFiltroBien=esBien(planes.get(0));
            cargaInicial=false;
            seleccionarTipoDePlan(anterior);actualizarTarjetasPlan();cambiarModoBien();sincronizarModo();
            invalidar();resumen.setText("Listo: "+clientes.size()+" clientes, "+planes.size()+" planes vigentes");
        }catch(Exception e){invalidar();error(e);}
    }
    private static String formatoCapital(BigDecimal n){return String.format(new Locale("es","AR"),"%,.2f",n);}
    private static BigDecimal parseImporte(String texto){
        String s=texto.trim();
        // Solo el formato agrupado inequívoco con coma decimal se desagrupa.
        if(s.matches("[0-9]{1,3}(\\.[0-9]{3})+,[0-9]{1,2}"))s=s.replace(".","");
        return new BigDecimal(s.replace(",","."));
    }
    private void simular(){
        if(otorgando)return;
        invalidar();
        try{
            Cliente c=(Cliente)cliente.getSelectedItem();if(c==null)throw new IllegalArgumentException("Selecciona un cliente");
            Plan p=(Plan)plan.getSelectedItem();
            BigDecimal monto=capitalParaSimulacion(p);
            LocalDate fecha=fechaSeleccionada();
            if(fecha.isBefore(LocalDate.now()))throw new IllegalArgumentException("El primer vencimiento no puede estar en el pasado");
            SimuladorPrestamoServiceV2.Resultado r=service.simular(c.id,p,monto,fecha);
            model.setRowCount(0);
            BigDecimal saldo = r.total;
            BigDecimal capitalAcumulado = BigDecimal.ZERO;
            BigDecimal interesAcumulado = BigDecimal.ZERO;
            for (int i = 0; i < r.cuotas.size(); i++) {
                CalculadoraPrestamoV2.CuotaCalculada q = r.cuotas.get(i);
                // Distribución informativa proporcional; el importe de cuota proviene del simulador.
                BigDecimal parteCapital = i == r.cuotas.size() - 1
                        ? r.capital.subtract(capitalAcumulado)
                        : q.getImporte().multiply(r.capital).divide(r.total, 2, java.math.RoundingMode.HALF_UP);
                BigDecimal parteInteres = q.getImporte().subtract(parteCapital);
                if (i == r.cuotas.size() - 1) parteInteres = r.interes.subtract(interesAcumulado);
                capitalAcumulado = capitalAcumulado.add(parteCapital);
                interesAcumulado = interesAcumulado.add(parteInteres);
                saldo = saldo.subtract(q.getImporte());
                model.addRow(new Object[]{q.getNumero(), q.getVencimiento().format(FECHA_FORMATO),
                    money(parteCapital), money(parteInteres), money(q.getImporte()), money(saldo.max(BigDecimal.ZERO))});
            }
            tarjetaCapital.setText(money(r.capital));tarjetaInteres.setText(money(r.interes));
            tarjetaTotal.setText(money(r.total));tarjetaCuotas.setText(r.cuotas.size() + " cuotas");
            resumen.setText("Simulación lista · Revisá los vencimientos antes de confirmar");
            if(tabla.getRowCount()>0)tabla.setRowSelectionInterval(0,0);
            simulacionValida=true;
            confirmar.setEnabled(true);
            confirmar.setToolTipText("Confirmar préstamo simulado");
        }catch(Exception e){error(e);}
    }
    private BigDecimal capitalParaSimulacion(Plan p){
        if(p==null)throw new IllegalArgumentException("Seleccioná un plan financiero.");
        if(!"BIEN".equalsIgnoreCase(p.tipo))return parseImporte(capital.getText());
        if(producto.getText().trim().length()<3)throw new IllegalArgumentException("Identificá el producto (mínimo 3 caracteres).");
        ServicioV2.BienFinanciadoV2 bien=new ServicioV2.BienFinanciadoV2(descripcionBien(),parseImporte(precioBien.getText()),parseImporte(anticipoBien.getText()));
        bien.validar(); bienSeleccionado=bien; return bien.capitalFinanciado();
    }
    private LocalDate fechaSeleccionada(){return fechaPrimeraCuota;}
    private void abrirCalendario(){
        LocalDate elegida=CalendarioFechaV2.seleccionar(this, fechaPrimeraCuota);
        if(elegida!=null && !elegida.equals(fechaPrimeraCuota)){
            fechaPrimeraCuota=elegida;
            primeraCuota.setText(elegida.format(FECHA_FORMATO));
            invalidar();
        }
    }
    private void invalidar(){
        boolean habia=simulacionValida||model.getRowCount()>0;
        simulacionValida=false;confirmar.setEnabled(false);
        if(habia){model.setRowCount(0);limpiarIndicadores();resumen.setText("Datos modificados · Simulá las cuotas nuevamente");}
    }
    private void buscarCliente(){
        java.util.List<Cliente> clientes = new java.util.ArrayList<>();
        for (int i = 0; i < cliente.getItemCount(); i++) {
            clientes.add(cliente.getItemAt(i));
        }
        if (clientes.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No hay clientes disponibles. Probá actualizar los datos.",
                    "Buscar cliente", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Cliente seleccionado = DialogBuscarClienteV2.mostrar(this, clientes);
        if (seleccionado != null) {
            cliente.setSelectedItem(seleccionado);
            invalidar();
        }
    }
    private void confirmarPrestamo() {
        if (!simulacionValida || otorgando) return;
        try {
            final Cliente c = (Cliente) cliente.getSelectedItem();
            final Plan p = (Plan) plan.getSelectedItem();
            if (c == null || p == null) throw new IllegalArgumentException("Seleccioná cliente y plan");
            final boolean esBien="BIEN".equalsIgnoreCase(p.tipo);
            final ServicioV2.BienFinanciadoV2 bienFinal=esBien?bienSeleccionado:null;
            if(esBien && bienFinal==null)throw new IllegalArgumentException("Primero completá los datos del bien y simulá las cuotas.");
            final BigDecimal monto = esBien?bienFinal.capitalFinanciado():parseImporte(capital.getText());
            final LocalDate fecha = fechaSeleccionada();
            if (fecha.isBefore(LocalDate.now()))
                throw new IllegalArgumentException("El primer vencimiento no puede estar en el pasado.");
            final ServicioV2.PreAuditoriaPrestamoV2.Evaluacion evaluacion =
                    new ServicioV2.PreAuditoriaPrestamoV2().consultar(c.id);
            String motivoAprobacion = null;
            if (evaluacion.requiereJustificacion()) {
                String detalle = "PREAUDITORÍA DE CRÉDITO\n"
                        + "Préstamos vigentes o con deuda: " + evaluacion.prestamosActivos + "\n"
                        + "Deuda actual: " + money(evaluacion.deudaActual) + "\n"
                        + "Cuotas vencidas sin cancelar: " + evaluacion.cuotasVencidas + "\n\n"
                        + "El otorgamiento requiere evaluación y justificación.\n"
                        + "Escribí el motivo de aprobación (mínimo 15 caracteres):";
                JTextArea area = new JTextArea(4, 38);
                area.setLineWrap(true); area.setWrapStyleWord(true);
                JPanel panel = new JPanel(new BorderLayout(0, 8));
                panel.add(new JLabel("<html>" + detalle.replace("\n", "<br>") + "</html>"), BorderLayout.NORTH);
                panel.add(new JScrollPane(area), BorderLayout.CENTER);
                if (JOptionPane.showConfirmDialog(this, panel, "Preauditoría del cliente",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) return;
                motivoAprobacion = area.getText().trim();
                if (motivoAprobacion.length() < 15 || motivoAprobacion.length() > 500) {
                    JOptionPane.showMessageDialog(this, "Ingresá un motivo entre 15 y 500 caracteres.",
                            "Aprobación requerida", JOptionPane.WARNING_MESSAGE); return;
                }
            }
            final String justificacionFinal = motivoAprobacion;
            final String mensaje = "Cliente: " + c.nombre
                    + "\nPlan: " + p.nombre + " (versión " + p.numeroVersion + ")"
                    + (esBien?"\nBien: "+bienFinal.descripcion+"\nPrecio: "+money(bienFinal.precio)+"\nAnticipo: "+money(bienFinal.anticipo):"")
                    + "\nCapital: " + money(monto)
                    + "\nTotal: " + tarjetaTotal.getText()
                    + "\nCuotas: " + p.cuotas
                    + "\nPrimer vencimiento: " + fecha.format(FECHA_FORMATO)
                    + "\n\nEsta acción registrará el préstamo y sus cuotas en prestamin_v2. ¿Confirmás?";
            if (JOptionPane.showConfirmDialog(this, mensaje, "Confirmar otorgamiento",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;

            otorgando = true;
            dinero.setEnabled(false);bien.setEnabled(false);
            confirmar.setEnabled(false);
            seleccionarCliente.setEnabled(false);
            cliente.setEnabled(false);
            plan.setEnabled(false);
            elegirPlan.setEnabled(false);
            capital.setEnabled(false);
            for(JTextField f:entradasBien())f.setEnabled(false); actualizar.setEnabled(false); simular.setEnabled(false);
            primeraCuota.setEnabled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            resumen.setText("Registrando préstamo... No cierres esta ventana.");

            new SwingWorker<Integer, Void>() {
                @Override protected Integer doInBackground() throws Exception {
                    return new ServicioV2.PrestamoServiceV2().registrarPrestamo(
                            c.id, p.idVersion, monto, LocalDate.now(), fecha, justificacionFinal, bienFinal);
                }
                @Override protected void done() {
                    otorgando = false;
                    dinero.setEnabled(true);bien.setEnabled(true);
                    seleccionarCliente.setEnabled(true);
                    cliente.setEnabled(true);
                    plan.setEnabled(true);
                    elegirPlan.setEnabled(true);
                    capital.setEnabled(true);
                    for(JTextField f:entradasBien())f.setEnabled(true); actualizar.setEnabled(true); simular.setEnabled(true);
                    primeraCuota.setEnabled(true);
                    setCursor(Cursor.getDefaultCursor());
                    try {
                        final int id = get();
                        invalidar();
                        resumen.setText("Préstamo N.º " + id + " otorgado correctamente.");
                        int opcion = JOptionPane.showConfirmDialog(PanelNuevoPrestamoV2.this,
                                "Préstamo N.º " + id + " registrado correctamente."
                                + "\n¿Querés visualizar o imprimir el comprobante?",
                                "Otorgamiento confirmado", JOptionPane.YES_NO_OPTION,
                                JOptionPane.INFORMATION_MESSAGE);
                        if (opcion == JOptionPane.YES_OPTION) imprimirComprobante(id);
                    } catch (Exception ex) {
                        // Ante resultado incierto no reactivar: verificar listado para evitar duplicados.
                        invalidar();
                        Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                        resumen.setText("No se pudo confirmar el resultado del otorgamiento.");
                        JOptionPane.showMessageDialog(PanelNuevoPrestamoV2.this,
                                "No se pudo confirmar el otorgamiento: " + causa.getMessage()
                                + "\nVerificá el listado antes de intentar nuevamente.",
                                "Error de otorgamiento", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        } catch (Exception ex) {
            if(simulacionValida)confirmar.setEnabled(true);
            error(ex);
        }
    }

    private void imprimirComprobante(final int idPrestamo) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                return new ServicioV2.ReporteOtorgamientoV2().generarReporte(idPrestamo);
            }
            @Override protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    JasperPrint impresion = get();
                    VisorReportePremiumV2.mostrar(impresion, false);
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(PanelNuevoPrestamoV2.this,
                            "El préstamo N.º " + idPrestamo + " YA ESTÁ REGISTRADO."
                            + "\nFalló únicamente la generación del comprobante: " + causa.getMessage()
                            + "\nNo vuelvas a otorgarlo. El reporte se puede generar nuevamente por su ID.",
                            "Error al imprimir", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
    private void limpiarIndicadores(){tarjetaCapital.setText("—");tarjetaInteres.setText("—");tarjetaTotal.setText("—");tarjetaCuotas.setText("—");}
    private static String money(BigDecimal n){return NumberFormat.getCurrencyInstance(new Locale("es","AR")).format(n);}
    private void error(Exception e){JOptionPane.showMessageDialog(this,e.getMessage(),"Nuevo prestamo V2",JOptionPane.ERROR_MESSAGE);}
    private static JButton botonRedondo(String texto,Color color){return PremiumUIV2.boton(texto,color,null);}
}
