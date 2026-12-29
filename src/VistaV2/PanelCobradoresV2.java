package VistaV2;

import DaoV2.CobradorDaoV2;
import ServicioV2.CobradorTicketsServiceV2;
import ServicioV2.ConciliacionCobradorServiceV2;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/** UI moderna para cobradores y entrega/rendición de tickets. */
public final class PanelCobradoresV2 extends JPanel {
    private static final Color NAVY = PremiumUIV2.NAVY, BLUE = PremiumUIV2.AZUL, GREEN = PremiumUIV2.VERDE,
            BG = PremiumUIV2.FONDO, MUTED = PremiumUIV2.SUAVE, LINE = PremiumUIV2.LINEA, RED=new Color(179,58,62);
    private final CobradorDaoV2 dao=new CobradorDaoV2();
    private final CobradorTicketsServiceV2 tickets=new CobradorTicketsServiceV2();
    private final ConciliacionCobradorServiceV2 conciliacion=new ConciliacionCobradorServiceV2();
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(new Locale("es","AR"));
    private final DefaultTableModel model=new DefaultTableModel(new String[]{"COBRADOR","DNI","TELÉFONO","ZONA","ESTADO"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable tabla=tabla(model);
    private final JTextField buscar=new JTextField(22);
    private final JLabel registrados=new JLabel("0"),activos=new JLabel("0"),entregados=new JLabel("—"),pendientes=new JLabel("—");
    private List<CobradorDaoV2.Cobrador> filas=new ArrayList<>();

    public PanelCobradoresV2() { this(true); }
    PanelCobradoresV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0,16));setBackground(BG);setBorder(new EmptyBorder(20,22,20,22));
        JPanel header=new JPanel(new BorderLayout(0,16));header.setOpaque(false);
        JPanel heading=new JPanel(new BorderLayout());heading.setOpaque(false);
        JPanel texts=new JPanel(new GridLayout(2,1,0,3));texts.setOpaque(false);
        texts.add(label("COBRADORES  |  Gestión de recorridos",24,NAVY,true));
        texts.add(label("Entrega de tickets · Recepción de dinero · Historial de rendiciones",13,MUTED,false));
        
        JButton nuevo=boton("+ Nuevo cobrador",GREEN);nuevo.addActionListener(e->editar(null));heading.add(nuevo,BorderLayout.EAST);
        header.add(heading,BorderLayout.NORTH);
        JPanel cards=new JPanel(new GridLayout(1,4,12,0));cards.setOpaque(false);
        cards.add(card("COBRADORES REGISTRADOS",registrados,new Color(227,238,250)));
        cards.add(card("COBRADORES ACTIVOS",activos,new Color(225,244,237)));
        cards.add(card("TICKETS ENTREGADOS",entregados,new Color(235,239,250)));
        cards.add(card("RENDICIONES PENDIENTES",pendientes,new Color(252,238,226)));
        header.add(cards,BorderLayout.SOUTH);add(header,BorderLayout.NORTH);
        JPanel content=new JPanel(new BorderLayout(0,10));content.setBackground(Color.WHITE);
        content.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(12,12,12,12)));
        JPanel actions=new JPanel(new BorderLayout(8,8));actions.setOpaque(false);
        JPanel search=new JPanel(new FlowLayout(FlowLayout.LEFT,9,0));search.setOpaque(false);
        search.add(label("Buscar cobrador",12,NAVY,true));buscar.setPreferredSize(new Dimension(235,36));search.add(buscar);
        JButton btnBuscar=boton("Buscar",BLUE);search.add(btnBuscar);btnBuscar.addActionListener(e->cargar());buscar.addActionListener(e->cargar());
        actions.add(search,BorderLayout.NORTH);
        // Las operaciones financieras se muestran como una secuencia vertical,
        // separada de las tareas de administración.
        JPanel admin=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));admin.setOpaque(false);
        JButton editar=boton("Editar datos",BLUE),estado=boton("Activar / desactivar",NAVY),historial=boton("Ver historial",MUTED);
        admin.add(label("ADMINISTRACIÓN",12,NAVY,true));admin.add(editar);admin.add(estado);admin.add(historial);
        editar.addActionListener(e->{CobradorDaoV2.Cobrador x=seleccion();if(x!=null)editar(x);});
        estado.addActionListener(e->estado());historial.addActionListener(e->historial());
        actions.add(admin,BorderLayout.SOUTH);content.add(actions,BorderLayout.NORTH);
        JPanel workspace=new JPanel(new BorderLayout(14,0));workspace.setOpaque(false);
        workspace.add(new JScrollPane(tabla),BorderLayout.CENTER);
        JPanel guia=new JPanel(new BorderLayout(0,10));guia.setBackground(new Color(247,250,253));
        guia.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(14,12,14,12)));
        guia.setPreferredSize(new Dimension(345,100));
        JPanel guiaHead=new JPanel(new GridLayout(3,1,0,4));guiaHead.setOpaque(false);
        guiaHead.add(label("GUÍA DE TRABAJO",16,NAVY,true));
        guiaHead.add(label("Seleccioná un cobrador y seguí el orden",12,MUTED,false));
        JLabel seleccionadoLabel=label("Cobrador: ninguno seleccionado",12,BLUE,true);
        guiaHead.add(seleccionadoLabel);guia.add(guiaHead,BorderLayout.NORTH);
        JPanel pasos=new JPanel(new GridLayout(5,1,0,10));pasos.setOpaque(false);
        JButton preparar=paso("1", "Entregar tickets", "Asignar los tickets de una semana",BLUE);
        JButton recibir=paso("2", "Recibir cobranza", "Registrar tickets y efectivo recibido",BLUE);
        JButton conciliar=paso("3", "Conciliar pagos", "Aplicar cuota, mora y comisiones",BLUE);
        JButton liquidar=paso("4-5", "Liquidaciones y pagos", "Preparar comisión y confirmar pago real",GREEN);
        JButton consultar=paso("?", "Consultar historial", "Ver rendiciones y sus estados",MUTED);
        for(JButton b:new JButton[]{preparar,recibir,conciliar,liquidar,consultar})pasos.add(b);
        preparar.addActionListener(e->entregar());recibir.addActionListener(e->recibir());
        conciliar.addActionListener(e->conciliar());liquidar.addActionListener(e->comisiones());
        consultar.addActionListener(e->historial());
        guia.add(pasos,BorderLayout.CENTER);
        JLabel advertencia=label("Una rendición no paga cuotas. Liquidar no paga comisiones.",11,RED,false);
        advertencia.setBorder(new EmptyBorder(10,0,0,0));
        guia.add(advertencia,BorderLayout.SOUTH);
        workspace.add(guia,BorderLayout.EAST);content.add(workspace,BorderLayout.CENTER);
        JLabel help=label("ORDEN: Tickets  →  Recepción  →  Conciliación  →  Liquidación  →  Pago confirmado",12,MUTED,false);
        help.setBorder(new EmptyBorder(6,4,0,4));content.add(help,BorderLayout.SOUTH);add(content,BorderLayout.CENTER);
        JButton[] operativos={preparar,recibir,conciliar,liquidar,consultar};
        for(JButton b:operativos)b.setEnabled(false);
        tabla.getSelectionModel().addListSelectionListener(e->{
            if(e.getValueIsAdjusting())return;
            int row=tabla.getSelectedRow();boolean elegido=row>=0;
            for(JButton b:operativos)b.setEnabled(elegido);
            if(!elegido){seleccionadoLabel.setText("Cobrador: ninguno seleccionado");return;}
            CobradorDaoV2.Cobrador x=filas.get(tabla.convertRowIndexToModel(row));
            seleccionadoLabel.setText("Cobrador: "+x.apellido+", "+x.nombre);
            boolean activo="ACTIVO".equals(x.estado);
            preparar.setEnabled(activo);recibir.setEnabled(activo);
            conciliar.setEnabled(activo);liquidar.setEnabled(activo&&SeguridadV2.SesionV2.obtener()!=null&&SeguridadV2.SesionV2.obtener().administrador());
        });
        DisenoAdaptativoV2.columnas(cards, 900, 4, 2, 2, 10);
        workspace.addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean reducido;
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                boolean estrecho = workspace.getWidth() < 850;
                if (estrecho == reducido) return;
                reducido = estrecho;
                workspace.remove(guia);
                if (estrecho) {
                    workspace.setLayout(new BorderLayout(0, 12));
                    guia.setPreferredSize(new Dimension(100, 420));
                    workspace.add(guia, BorderLayout.SOUTH);
                } else {
                    workspace.setLayout(new BorderLayout(14, 0));
                    guia.setPreferredSize(new Dimension(345, 100));
                    workspace.add(guia, BorderLayout.EAST);
                }
                workspace.revalidate(); workspace.repaint();
            }
        });
        DisenoAdaptativoV2.contenidoDesplazable(this, 560);
        if(consultarDatos) cargar();
    }
    private static JButton paso(String numero,String titulo,String detalle,Color color){
        JButton b=boton("<html><div style='text-align:left'><b>"+numero+". " + titulo +
                "</b><br><span style='font-weight:normal;font-size:10px'>"+detalle+"</span></div></html>",color);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMargin(new Insets(8,12,8,12));
        b.setToolTipText(detalle);
        return b;
    }
    private static JLabel label(String t,int size,Color color,boolean bold){JLabel l=new JLabel(t);l.setForeground(color);l.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));return l;}
    private static JButton boton(String text,Color color){JButton b=new JButton(text);b.setBackground(color);b.setForeground(Color.WHITE);b.setOpaque(true);b.setFocusPainted(false);b.setBorder(new EmptyBorder(11,16,11,16));b.setFont(new Font("SansSerif",Font.BOLD,12));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;}
    private static JPanel card(String text,JLabel value,Color color){JPanel p=new JPanel(new BorderLayout(0,9));p.setBackground(color);p.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(14,16,14,16)));p.add(label(text,11,NAVY,true),BorderLayout.NORTH);value.setFont(new Font("SansSerif",Font.BOLD,23));value.setForeground(NAVY);p.add(value,BorderLayout.CENTER);return p;}
    private static JTable tabla(DefaultTableModel m){JTable t=new JTable(m);t.setRowHeight(40);t.setFont(new Font("SansSerif",Font.PLAIN,13));t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.setShowVerticalLines(false);t.setGridColor(LINE);t.setSelectionBackground(new Color(210,228,246));t.setSelectionForeground(NAVY);t.getTableHeader().setBackground(NAVY);t.getTableHeader().setForeground(Color.WHITE);t.getTableHeader().setFont(new Font("SansSerif",Font.BOLD,12));t.getTableHeader().setPreferredSize(new Dimension(1,42));t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable tab,Object value,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(tab,value,sel,focus,row,col);setBorder(new EmptyBorder(0,10,0,10));if(!sel){setBackground(row%2==0?Color.WHITE:new Color(246,249,253));setForeground(value!=null&&"ACTIVO".equals(value.toString())?GREEN:value!=null&&"INACTIVO".equals(value.toString())?RED:NAVY);}return this;}});return t;}
    private static DefaultTableModel modelo(String... cols){return new DefaultTableModel(cols,0){@Override public boolean isCellEditable(int r,int c){return false;}};}
    private void cargar(){try{filas=dao.listar(buscar.getText());model.setRowCount(0);int count=0;for(CobradorDaoV2.Cobrador c:filas){model.addRow(new Object[]{c.apellido+", "+c.nombre,c.dni,c.telefono,c.zona,c.estado});if("ACTIVO".equals(c.estado))count++;}registrados.setText(""+filas.size());activos.setText(""+count);entregados.setText("Ver cobrador");pendientes.setText("Ver historial");}catch(Exception ex){error(ex);}}
    private CobradorDaoV2.Cobrador seleccion(){int r=tabla.getSelectedRow();if(r<0){aviso("Seleccioná primero un cobrador de la tabla.");return null;}return filas.get(tabla.convertRowIndexToModel(r));}
    private void aviso(String m){JOptionPane.showMessageDialog(this,m,"Prestamin",JOptionPane.INFORMATION_MESSAGE);}
    private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Prestamin · Error",JOptionPane.ERROR_MESSAGE);}
    private static JDialog dialogo(Component parent,String title,JPanel content,int width,int height){Window w=SwingUtilities.getWindowAncestor(parent);JDialog d=new JDialog(w,title,Dialog.ModalityType.APPLICATION_MODAL);d.setContentPane(content);VentanasAdaptativasV2.ajustar(d,parent,width,height);return d;}
    private void editar(CobradorDaoV2.Cobrador x){
        JTextField[] f={new JTextField(x==null?"":x.nombre),new JTextField(x==null?"":x.apellido),new JTextField(x==null?"":x.dni),new JTextField(x==null?"":x.telefono),new JTextField(x==null?"":x.zona)};
        String[] names={"Nombre","Apellido","DNI","Teléfono","Zona de cobranza"};
        JPanel body=new JPanel(new BorderLayout(0,18));body.setBackground(Color.WHITE);body.setBorder(new EmptyBorder(22,28,22,28));
        body.add(label(x==null?"Registrar nuevo cobrador":"Editar datos del cobrador",21,NAVY,true),BorderLayout.NORTH);
        JPanel fields=new JPanel(new GridLayout(5,2,14,14));fields.setOpaque(false);
        for(int i=0;i<f.length;i++){fields.add(label(names[i],13,NAVY,true));f[i].setFont(new Font("SansSerif",Font.PLAIN,14));fields.add(f[i]);}body.add(fields,BorderLayout.CENTER);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));footer.setOpaque(false);
        JButton cancel=boton("Cancelar",MUTED),save=boton("Guardar cobrador",GREEN);footer.add(cancel);footer.add(save);body.add(footer,BorderLayout.SOUTH);
        JDialog d=dialogo(this,"Prestamin · Cobrador",body,570,440);cancel.addActionListener(e->d.dispose());
        save.addActionListener(e->{if(f[0].getText().trim().isEmpty()||f[1].getText().trim().isEmpty()||f[2].getText().trim().isEmpty()){aviso("Nombre, apellido y DNI son obligatorios.");return;}try{dao.guardar(x==null?null:x.id,f[0].getText().trim(),f[1].getText().trim(),f[2].getText().trim(),f[3].getText().trim(),f[4].getText().trim());d.dispose();cargar();}catch(Exception ex){error(ex);}});d.setVisible(true);
    }
    private void estado(){CobradorDaoV2.Cobrador x=seleccion();if(x==null)return;String nuevo="ACTIVO".equals(x.estado)?"INACTIVO":"ACTIVO";if(JOptionPane.showConfirmDialog(this,"¿Cambiar a "+nuevo+" a "+x+"?","Confirmar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;try{dao.estado(x.id,nuevo);cargar();}catch(Exception ex){error(ex);}}
    private static final class ListaTickets {
        final DefaultTableModel model=modelo("SELECCIONAR","TICKET / CLIENTE / CUOTA","SALDO");
        final JTable tabla=tabla(model);final List<CobradorTicketsServiceV2.Item> items;
        ListaTickets(List<CobradorTicketsServiceV2.Item> items){this.items=items;for(CobradorTicketsServiceV2.Item x:items)model.addRow(new Object[]{Boolean.FALSE,x.texto,x.saldo});tabla.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(new JCheckBox()));tabla.getColumnModel().getColumn(0).setCellRenderer(tabla.getDefaultRenderer(Boolean.class));tabla.getColumnModel().getColumn(0).setPreferredWidth(85);tabla.getColumnModel().getColumn(1).setPreferredWidth(690);tabla.getColumnModel().getColumn(2).setPreferredWidth(130);model.addTableModelListener(e->{});}
    }
    private void entregar(){
        CobradorDaoV2.Cobrador c=seleccion();if(c==null)return;
        if(!"ACTIVO".equals(c.estado)){aviso("El cobrador debe estar activo.");return;}
        JPanel root=new JPanel(new BorderLayout(0,14));root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20,24,20,24));
        JPanel top=new JPanel(new BorderLayout(0,12));top.setOpaque(false);
        JPanel heading=new JPanel(new GridLayout(2,1,0,4));heading.setOpaque(false);
        heading.add(label("ENTREGA DE TICKETS  ·  "+c.apellido+", "+c.nombre,21,NAVY,true));
        heading.add(label("Paso 1: Elegí la semana   ·   Paso 2: Marcá los tickets   ·   Paso 3: Confirmá la entrega",12,MUTED,false));
        top.add(heading,BorderLayout.NORTH);
        JPanel filters=new JPanel(new FlowLayout(FlowLayout.LEFT,12,8));filters.setBackground(new Color(238,245,252));
        filters.setBorder(new EmptyBorder(6,10,6,10));
        filters.add(label("SEMANA DE COBRANZA",12,NAVY,true));
        LocalDate hoy=LocalDate.now();LocalDate domingo=hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        JSpinner fecha=new JSpinner(new SpinnerDateModel(java.sql.Date.valueOf(domingo),null,null,java.util.Calendar.DAY_OF_MONTH));
        fecha.setEditor(new JSpinner.DateEditor(fecha,"dd/MM/yyyy"));fecha.setPreferredSize(new Dimension(125,36));filters.add(fecha);
        JButton consultar=boton("Consultar semana",BLUE);filters.add(consultar);
        JLabel rango=label("",12,MUTED,true);filters.add(rango);
        top.add(filters,BorderLayout.CENTER);
        JPanel metrics=new JPanel(new GridLayout(1,2,12,0));metrics.setOpaque(false);
        JLabel cantidad=label("0",24,NAVY,true),total=label(moneda.format(BigDecimal.ZERO),24,GREEN,true);
        metrics.add(card("TICKETS DISPONIBLES",cantidad,new Color(227,238,250)));
        metrics.add(card("SALDO DISPONIBLE",total,new Color(225,244,237)));
        top.add(metrics,BorderLayout.SOUTH);root.add(top,BorderLayout.NORTH);
        DefaultTableModel tm=new DefaultTableModel(new String[]{"ENTREGAR","TICKET / CLIENTE / CUOTA","SALDO"},0){
            @Override public Class<?> getColumnClass(int col){return col==0?Boolean.class:Object.class;}
            @Override public boolean isCellEditable(int row,int col){return col==0;}
        };
        JTable t=tabla(tm);t.setRowHeight(43);t.getColumnModel().getColumn(0).setMaxWidth(95);
        t.getColumnModel().getColumn(2).setPreferredWidth(150);
        root.add(new JScrollPane(t),BorderLayout.CENTER);
        JPanel foot=new JPanel(new BorderLayout(0,12));foot.setOpaque(false);
        JLabel seleccionados=label("0 tickets seleccionados  ·  $ 0,00",14,NAVY,true);
        foot.add(seleccionados,BorderLayout.NORTH);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,0));actions.setOpaque(false);
        JButton todos=boton("Seleccionar todos",BLUE),cancelar=boton("Cancelar",MUTED),confirmar=boton("Confirmar entrega",GREEN);
        actions.add(todos);actions.add(cancelar);actions.add(confirmar);foot.add(actions,BorderLayout.SOUTH);
        root.add(foot,BorderLayout.SOUTH);
        JDialog d=dialogo(this,"Prestamin · Entrega semanal de tickets",root,1090,690);
        final List<CobradorTicketsServiceV2.Item>[] disponibles=new List[]{new ArrayList<>()};
        Runnable actualizar=()->{
            int n=0;BigDecimal suma=BigDecimal.ZERO;
            for(int i=0;i<tm.getRowCount();i++)if(Boolean.TRUE.equals(tm.getValueAt(i,0))){n++;suma=suma.add(disponibles[0].get(i).saldo);}
            seleccionados.setText(n+" tickets seleccionados  ·  "+moneda.format(suma));
            confirmar.setEnabled(n>0);
        };
        tm.addTableModelListener(e->actualizar.run());
        Runnable cargarSemana=()->{
            try{
                java.util.Date valor=(java.util.Date)fecha.getValue();
                LocalDate referencia=new java.sql.Date(valor.getTime()).toLocalDate();
                LocalDate ini=referencia.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
                LocalDate fin=ini.plusDays(6);
                DateTimeFormatter formato=DateTimeFormatter.ofPattern("dd/MM/yyyy");
                rango.setText(ini.format(formato)+"  —  "+fin.format(formato));
                List<CobradorTicketsServiceV2.Item> lista=tickets.ticketsDisponibles(ini,fin);
                disponibles[0]=lista;tm.setRowCount(0);BigDecimal suma=BigDecimal.ZERO;
                for(CobradorTicketsServiceV2.Item item:lista){tm.addRow(new Object[]{false,item.texto,moneda.format(item.saldo)});suma=suma.add(item.saldo);}
                cantidad.setText(String.valueOf(lista.size()));total.setText(moneda.format(suma));actualizar.run();
            }catch(Exception ex){error(ex);}
        };
        consultar.addActionListener(e->cargarSemana.run());
        todos.addActionListener(e->{boolean marcar=false;for(int i=0;i<tm.getRowCount();i++)if(!Boolean.TRUE.equals(tm.getValueAt(i,0))){marcar=true;break;}
            for(int i=0;i<tm.getRowCount();i++)tm.setValueAt(marcar,i,0);});
        cancelar.addActionListener(e->d.dispose());
        confirmar.addActionListener(e->{
            List<Long> ids=new ArrayList<>();BigDecimal suma=BigDecimal.ZERO;
            for(int i=0;i<tm.getRowCount();i++)if(Boolean.TRUE.equals(tm.getValueAt(i,0))){
                ids.add(disponibles[0].get(i).id);suma=suma.add(disponibles[0].get(i).saldo);
            }
            if(ids.isEmpty()){aviso("Marcá al menos un ticket.");return;}
            int ok=JOptionPane.showConfirmDialog(d,"Cobrador: "+c.apellido+", "+c.nombre+
                "\nTickets: "+ids.size()+"\nSaldo total: "+moneda.format(suma)+
                "\n\n¿Confirmar la entrega?", "Confirmar entrega",JOptionPane.YES_NO_OPTION,JOptionPane.QUESTION_MESSAGE);
            if(ok!=JOptionPane.YES_OPTION)return;
            try{long n=tickets.entregar(c.id,ids);d.dispose();aviso("Entrega registrada correctamente.\nTickets: "+ids.size()+"\nReferencia: "+n);cargar();}
            catch(Exception ex){error(ex);cargarSemana.run();}
        });
        cargarSemana.run();d.setVisible(true);
    }
    private void recibir(){CobradorDaoV2.Cobrador c=seleccion();if(c==null)return;
        try{
            List<CobradorTicketsServiceV2.Item> items=tickets.ticketsDelCobrador(c.id);
            if(items.isEmpty()){aviso("Este cobrador no tiene tickets entregados pendientes de rendir.");return;}
            JPanel root=new JPanel(new BorderLayout(0,12));root.setBackground(Color.WHITE);root.setBorder(new EmptyBorder(18,20,18,20));
            JPanel top=new JPanel(new GridLayout(2,1,0,5));top.setOpaque(false);top.add(label("Recibir cobranza de "+c.apellido+", "+c.nombre,21,NAVY,true));top.add(label("Marcá los tickets que trajo cobrados. Podés modificar el importe si el pago fue parcial.",12,MUTED,false));root.add(top,BorderLayout.NORTH);
            DefaultTableModel tm=new DefaultTableModel(new String[]{"COBRADO","TICKET / CLIENTE / CUOTA","IMPORTE RECIBIDO"},0){@Override public Class<?> getColumnClass(int col){return col==0?Boolean.class:String.class;}@Override public boolean isCellEditable(int r,int col){return col==0||col==2;}};
            for(CobradorTicketsServiceV2.Item x:items)tm.addRow(new Object[]{false,x.texto,x.saldo.toPlainString()});
            JTable t=tabla(tm);t.getColumnModel().getColumn(0).setMaxWidth(90);t.getColumnModel().getColumn(2).setPreferredWidth(160);root.add(new JScrollPane(t),BorderLayout.CENTER);
            JPanel bottom=new JPanel(new BorderLayout(8,8));bottom.setOpaque(false);
            JPanel cash=new JPanel(new FlowLayout(FlowLayout.LEFT,12,8));cash.setOpaque(false);cash.add(label("EFECTIVO ENTREGADO",12,NAVY,true));JTextField efectivo=new JTextField("0.00",13);efectivo.setFont(new Font("SansSerif",Font.BOLD,16));cash.add(efectivo);bottom.add(cash,BorderLayout.NORTH);
            JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT));buttons.setOpaque(false);JButton cancelar=boton("Cancelar",MUTED),confirmar=boton("Registrar rendición",GREEN);buttons.add(cancelar);buttons.add(confirmar);bottom.add(buttons,BorderLayout.SOUTH);root.add(bottom,BorderLayout.SOUTH);
            JDialog d=dialogo(this,"Prestamin · Recibir cobranza",root,1080,650);cancelar.addActionListener(e->d.dispose());
            confirmar.addActionListener(e->{try{
                List<CobradorTicketsServiceV2.RecepcionItem> cobros=new ArrayList<>();BigDecimal suma=BigDecimal.ZERO;
                for(int i=0;i<tm.getRowCount();i++)if(Boolean.TRUE.equals(tm.getValueAt(i,0))){BigDecimal monto=importe(String.valueOf(tm.getValueAt(i,2)));cobros.add(new CobradorTicketsServiceV2.RecepcionItem(items.get(i).id,monto));suma=suma.add(monto);}
                if(cobros.isEmpty()){aviso("Marcá al menos un ticket cobrado.");return;}
                BigDecimal caja=importe(efectivo.getText());
                String mensaje="Importe declarado: "+moneda.format(suma)+"\nEfectivo recibido: "+moneda.format(caja)+"\nDiferencia: "+moneda.format(caja.subtract(suma))+"\n\nEsta rendición NO modifica cuotas ni pagos. ¿Guardar?";
                if(JOptionPane.showConfirmDialog(d,mensaje,"Confirmar rendición",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                long n=tickets.recibir(c.id,cobros,caja);d.dispose();aviso("Rendición presentada correctamente.\nReferencia: "+n+"\nPendiente de conciliación y aplicación de pagos.");
            }catch(Exception ex){error(ex);}});d.setVisible(true);
        }catch(Exception ex){error(ex);}
    }
    private static BigDecimal importe(String s){String x=s.trim().replace("$","").replace(" ","");if(x.contains(",")){x=x.replace(".","").replace(",",".");}return new BigDecimal(x).setScale(2,java.math.RoundingMode.UNNECESSARY);}
    private void historial(){CobradorDaoV2.Cobrador c=seleccion();if(c==null)return;try{
        DefaultTableModel m=modelo("REFERENCIA","FECHA","ESTADO","DECLARADO","ENTREGADO","DIFERENCIA");
        for(Object[] x:tickets.historial(c.id))m.addRow(x);
        JTable t=tabla(m);JPanel root=new JPanel(new BorderLayout(0,12));root.setBorder(new EmptyBorder(18,18,18,18));root.add(label("Historial de rendiciones · "+c.apellido+", "+c.nombre,20,NAVY,true),BorderLayout.NORTH);root.add(new JScrollPane(t),BorderLayout.CENTER);
        JDialog d=dialogo(this,"Prestamin · Historial",root,1000,560);d.setVisible(true);
    }catch(Exception ex){error(ex);}}
    private void conciliar(){
        CobradorDaoV2.Cobrador c=seleccion();if(c==null)return;
        try{
            java.util.List<ConciliacionCobradorServiceV2.Fila> pendientes=conciliacion.pendientes(c.id);
            if(pendientes.isEmpty()){aviso("No hay cobros declarados pendientes de conciliación.");return;}
            DefaultTableModel m=new DefaultTableModel(new String[]{"DETALLE","CLIENTE / TICKET","DECLARADO"},0){@Override public boolean isCellEditable(int r,int col){return false;}};
            for(ConciliacionCobradorServiceV2.Fila x:pendientes)m.addRow(new Object[]{x.idDetalle,x.cliente,moneda.format(x.importe)});
            JTable t=tabla(m);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            JPanel root=new JPanel(new BorderLayout(0,12));root.setBorder(new EmptyBorder(20,20,20,20));root.setBackground(Color.WHITE);
            root.add(label("Conciliar pagos · "+c.apellido+", "+c.nombre,21,NAVY,true),BorderLayout.NORTH);
            root.add(new JScrollPane(t),BorderLayout.CENTER);
            JButton aplicar=boton("Conciliar seleccionado",GREEN),cerrar=boton("Cerrar",MUTED);
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.add(cerrar);actions.add(aplicar);root.add(actions,BorderLayout.SOUTH);
            JDialog d=dialogo(this,"Prestamin · Conciliación",root,850,530);cerrar.addActionListener(e->d.dispose());
            aplicar.addActionListener(e->{int r=t.getSelectedRow();if(r<0){aviso("Seleccioná un cobro.");return;}
                ConciliacionCobradorServiceV2.Fila x=pendientes.get(t.convertRowIndexToModel(r));
                if(JOptionPane.showConfirmDialog(d,"¿Confirmás el pago de "+moneda.format(x.importe)+"?\nSe actualizará la cuota y se devengará la comisión.","Conciliar pago",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                try{long pago=conciliacion.conciliar(c.id,x.idDetalle);d.dispose();aviso("Pago #"+pago+" conciliado correctamente.");}catch(Exception ex){error(ex);}
            });d.setVisible(true);
        }catch(Exception ex){error(ex);}
    }
    private void comisiones(){
        CobradorDaoV2.Cobrador c=seleccion();if(c==null)return;
        try{
            BigDecimal pct=conciliacion.porcentaje(c.id), disponible=conciliacion.pendiente(c.id);
            java.util.List<Object[]> sinPagar=conciliacion.liquidacionesPendientes(c.id);
            BigDecimal porPagar=BigDecimal.ZERO;
            for(Object[] liq:sinPagar)porPagar=porPagar.add((BigDecimal)liq[2]);
            JPanel root=new JPanel(new BorderLayout(0,14));root.setBorder(new EmptyBorder(20,24,20,24));root.setBackground(Color.WHITE);
            JPanel head=new JPanel(new GridLayout(2,1,0,3));head.setOpaque(false);
            head.add(label("Liquidaciones y pagos · "+c.apellido+", "+c.nombre,21,NAVY,true));
            head.add(label("Primero se prepara la liquidación; después se confirma el pago real al cobrador.",12,MUTED,false));
            root.add(head,BorderLayout.NORTH);
            JPanel center=new JPanel(new BorderLayout(0,12));center.setOpaque(false);
            JPanel config=new JPanel(new FlowLayout(FlowLayout.LEFT,12,4));config.setOpaque(false);
            config.add(label("Comisión sobre pagos conciliados:",13,NAVY,true));
            JTextField porcentaje=new JTextField(pct.toPlainString(),8);config.add(porcentaje);
            JButton guardar=boton("Guardar porcentaje",BLUE);config.add(guardar);center.add(config,BorderLayout.NORTH);
            JPanel steps=new JPanel(new GridLayout(2,1,0,12));steps.setOpaque(false);
            JPanel primero=new JPanel(new BorderLayout(10,8));primero.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(15,16,15,16)));primero.setBackground(new Color(236,245,251));
            JPanel firstText=new JPanel(new GridLayout(3,1,0,4));firstText.setOpaque(false);
            firstText.add(label("PASO 1 · PREPARAR LIQUIDACIÓN",14,NAVY,true));
            firstText.add(label("Comisiones conciliadas que aún NO están en una liquidación",12,MUTED,false));
            firstText.add(label(moneda.format(disponible),23,GREEN,true));primero.add(firstText,BorderLayout.CENTER);
            JButton liquidar=boton("Preparar liquidación",GREEN);liquidar.setEnabled(disponible.signum()>0);primero.add(liquidar,BorderLayout.EAST);steps.add(primero);
            JPanel segundo=new JPanel(new BorderLayout(10,8));segundo.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(15,16,15,16)));segundo.setBackground(new Color(245,247,252));
            JPanel secondText=new JPanel(new GridLayout(3,1,0,4));secondText.setOpaque(false);
            secondText.add(label("PASO 2 · CONFIRMAR PAGO AL COBRADOR",14,NAVY,true));
            secondText.add(label(sinPagar.size()+" liquidación(es) preparadas, todavía sin pagar",12,MUTED,false));
            secondText.add(label(moneda.format(porPagar),23,NAVY,true));segundo.add(secondText,BorderLayout.CENTER);
            JButton pagar=boton("Confirmar pago realizado",BLUE);pagar.setEnabled(!sinPagar.isEmpty());segundo.add(pagar,BorderLayout.EAST);steps.add(segundo);
            center.add(steps,BorderLayout.CENTER);
            JLabel nota=label("IMPORTANTE: preparar no paga; confirmar pago no transfiere dinero ni genera automáticamente un egreso contable.",12,RED,false);
            center.add(nota,BorderLayout.SOUTH);root.add(center,BorderLayout.CENTER);
            JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT));footer.setOpaque(false);
            JButton cerrar=boton("Cerrar",MUTED);footer.add(cerrar);root.add(footer,BorderLayout.SOUTH);
            JDialog d=dialogo(this,"Prestamin · Liquidaciones y pagos",root,900,510);cerrar.addActionListener(e->d.dispose());
            guardar.addActionListener(e->{try{
                conciliacion.configurar(c.id,new BigDecimal(porcentaje.getText().trim().replace(',','.')));
                d.dispose();aviso("Porcentaje guardado. Se aplicará a futuras conciliaciones.");
            }catch(Exception ex){error(ex);}});
            liquidar.addActionListener(e->{
                if(JOptionPane.showConfirmDialog(d,"Vas a PREPARAR una liquidación por "+moneda.format(disponible)+".\n\n"+
                    "Esto reserva las comisiones y crea una deuda pendiente de pago.\nNO registra entrega de dinero.\n\n¿Continuar?",
                    "Paso 1 de 2 · Preparar liquidación",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                try{long id=conciliacion.liquidar(c.id);d.dispose();aviso("Liquidación #"+id+" preparada correctamente.\n"+
                    "Estado: PENDIENTE DE PAGO.\n\nCuando le entregues el dinero al cobrador, ingresá nuevamente a Liquidaciones y pagos.");}
                catch(Exception ex){error(ex);}
            });
            pagar.addActionListener(e->{try{
                java.util.List<Object[]> ls=conciliacion.liquidacionesPendientes(c.id);
                if(ls.isEmpty()){aviso("No hay liquidaciones pendientes de pago.");return;}
                String[] opts=new String[ls.size()];
                for(int i=0;i<ls.size();i++)opts[i]="Liquidación #"+ls.get(i)[0]+"  |  "+moneda.format(ls.get(i)[2])+"  |  "+ls.get(i)[1];
                String elegido=(String)JOptionPane.showInputDialog(d,"Elegí cuál liquidación YA pagaste al cobrador:",
                    "Paso 2 de 2 · Confirmar pago",JOptionPane.QUESTION_MESSAGE,null,opts,opts[0]);
                if(elegido==null)return;
                int idx=java.util.Arrays.asList(opts).indexOf(elegido);
                long id=((Number)ls.get(idx)[0]).longValue();BigDecimal total=(BigDecimal)ls.get(idx)[2];
                String ref=JOptionPane.showInputDialog(d,"Ingresá la referencia del pago REALIZADO\n"+
                    "(número de transferencia, recibo o comprobante):");
                if(ref==null)return;
                ref=ref.trim();if(ref.isEmpty()){aviso("La referencia es obligatoria.");return;}
                if(JOptionPane.showConfirmDialog(d,"Cobrador: "+c.apellido+", "+c.nombre+"\nLiquidación #"+id+
                    "\nImporte: "+moneda.format(total)+"\nReferencia: "+ref+
                    "\n\n¿Confirmás que YA le entregaste ese dinero?\nEsta acción NO realiza una transferencia bancaria.",
                    "Confirmación definitiva del pago",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
                conciliacion.registrarPagoLiquidacion(id,ref);d.dispose();
                aviso("Pago de liquidación #"+id+" registrado.\nGuardá el comprobante y verificá el egreso contable por separado.");
            }catch(Exception ex){error(ex);}});
            d.setVisible(true);
        }catch(Exception ex){error(ex);}
    }

}
