package VistaV2;

import DaoV2.ClienteDaoV2;
import DaoV2.ClienteDaoV2.Cliente;
import java.awt.*;
import java.awt.event.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

public final class PanelClientesV2 extends JPanel {
    private static final Color NAVY = PremiumUIV2.NAVY, BLUE = PremiumUIV2.AZUL, GREEN = PremiumUIV2.VERDE, BG = PremiumUIV2.FONDO, MUTED = PremiumUIV2.SUAVE;
    private final ClienteDaoV2 dao=new ClienteDaoV2();
    private final JTextField buscar=field();
    private final JComboBox<String> filtro=new JComboBox<>(new String[]{"TODOS","ACTIVO","INACTIVO"});
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"ID","CLIENTE","DNI","TELÉFONO","ESTADO","VIGENTES","FINALIZADOS","SALDO CONTRACTUAL","MORA PENDIENTE"},0){@Override public boolean isCellEditable(int r,int c){return false;}@Override public Class<?> getColumnClass(int c){return c==0||c==5||c==6?Integer.class:c>=7?java.math.BigDecimal.class:String.class;}};
    private final JTable tabla=new JTable(modelo);
    private final JLabel resumen=new JLabel("Cargando clientes...");
    private final JLabel pie=new JLabel("Saldo contractual sin mora · Mora al día de consulta · REVISAR: cálculo incompleto");
    private final NumberFormat dinero=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private List<Cliente> clientes=new ArrayList<>();
    private javax.swing.Timer debounce;private int versionConsulta;
    public PanelClientesV2() { this(true); }
    PanelClientesV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0,16));setBackground(BG);setBorder(new EmptyBorder(4,12,8,12));
        JPanel top=new JPanel(new BorderLayout(0,13));top.setOpaque(false);
        JLabel titulo=new JLabel("CLIENTES  |  Administración");titulo.setFont(new Font("SansSerif",Font.BOLD,23));titulo.setForeground(NAVY);
        JLabel sub=new JLabel("Buscá, registrá y administrá los datos de tus clientes.");sub.setForeground(MUTED);
        JPanel head=new JPanel(new GridLayout(2,1,0,3));head.setOpaque(false);head.add(titulo);head.add(sub);
        JPanel acciones=new JPanel(new BorderLayout(12,0));acciones.setOpaque(false);
        JPanel filtros=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.LEFT,9,3));filtros.setOpaque(false);
        buscar.setPreferredSize(new Dimension(245,35));buscar.setToolTipText("Nombre, apellido, DNI, teléfono o ID");
        filtros.add(new JLabel("Buscar:"));filtros.add(buscar);filtros.add(new JLabel("Estado:"));
        filtro.setPreferredSize(new Dimension(132,38));filtro.setBackground(Color.WHITE);filtro.setFont(new Font("SansSerif",Font.PLAIN,13));filtros.add(filtro);
        filtros.add(button("↻  Actualizar",BLUE,()->cargar()));acciones.add(filtros,BorderLayout.WEST);
        JPanel botones=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.RIGHT,8,3));botones.setOpaque(false);
        botones.add(button("＋  Nuevo cliente",GREEN,()->editar(null)));
        botones.add(button("✎  Editar",BLUE,()->editarSeleccionado()));
        botones.add(button("Cobranzas",BLUE,()->{Cliente c=seleccionado();if(c!=null&&SwingUtilities.getWindowAncestor(this) instanceof PrincipalV2 principal)principal.abrirClienteCobranza(c.id());}));
        botones.add(button("✓ / ✕  Activar / desactivar",NAVY,()->cambiarEstado()));
        acciones.add(botones,BorderLayout.EAST);
        // En notebooks, ubicar las acciones debajo de los filtros para evitar superposiciones.
        DisenoAdaptativoV2.apilarAcciones(acciones, filtros, botones, 1050);
        top.add(acciones,BorderLayout.CENTER);
        resumen.setFont(new Font("SansSerif",Font.BOLD,12));resumen.setForeground(NAVY);top.add(resumen,BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
        tabla.setRowHeight(39);tabla.setFont(new Font("SansSerif",Font.PLAIN,13));tabla.setForeground(NAVY);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setSelectionBackground(new Color(215,235,251));tabla.setSelectionForeground(NAVY);
        tabla.setShowVerticalLines(false);tabla.setGridColor(new Color(226,235,246));
        JTableHeader th=tabla.getTableHeader();th.setBackground(NAVY);th.setForeground(Color.WHITE);th.setFont(new Font("SansSerif",Font.BOLD,12));th.setPreferredSize(new Dimension(0,42));th.setReorderingAllowed(false);
        tabla.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int c){
            super.getTableCellRendererComponent(t,v,sel,focus,r,c);setBorder(new EmptyBorder(0,11,0,8));
            if(!sel)setBackground(r%2==0?Color.WHITE:new Color(241,246,252));
            setForeground(c==4?("ACTIVO".equals(v)?GREEN:new Color(170,77,54)):NAVY);
            if(c==4)setFont(getFont().deriveFont(Font.BOLD));return this;
        }});
        tabla.getColumnModel().getColumn(0).setPreferredWidth(45);tabla.getColumnModel().getColumn(1).setPreferredWidth(220);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(150);tabla.getColumnModel().getColumn(8).setPreferredWidth(145);
        tabla.setDefaultRenderer(java.math.BigDecimal.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int c){super.getTableCellRendererComponent(t,v,sel,focus,r,c);setHorizontalAlignment(RIGHT);setText(v==null?"REVISAR":dinero.format(v));setForeground(v==null?new Color(173,109,26):NAVY);return this;}});
        tabla.setAutoCreateRowSorter(true);
        tabla.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)editarSeleccionado();}});
        JScrollPane scroll=new JScrollPane(tabla);scroll.setBorder(BorderFactory.createLineBorder(new Color(210,225,241)));
        scroll.getViewport().setBackground(Color.WHITE);add(scroll,BorderLayout.CENTER);
        pie.setForeground(MUTED);pie.setFont(new Font("SansSerif",Font.PLAIN,11));add(pie,BorderLayout.SOUTH);
        debounce=new javax.swing.Timer(300,e->cargar());debounce.setRepeats(false);
        buscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){debounce.restart();}public void removeUpdate(javax.swing.event.DocumentEvent e){debounce.restart();}public void changedUpdate(javax.swing.event.DocumentEvent e){debounce.restart();}});
        filtro.addActionListener(e->cargar());if(consultarDatos)cargar();
    }
    private static JTextField field(){JTextField t=new JTextField();t.setFont(new Font("SansSerif",Font.PLAIN,14));t.setBackground(Color.WHITE);t.setForeground(NAVY);t.setCaretColor(BLUE);t.setBorder(new CompoundBorder(new LineBorder(new Color(183,205,229),1,true),new EmptyBorder(7,11,7,11)));return t;}
    private static JButton button(String text,Color bg,Runnable action){JButton b=new JButton(text);b.setFont(new Font("SansSerif",Font.BOLD,12));b.setForeground(Color.WHITE);b.setBackground(bg);b.setOpaque(true);b.setBorder(new EmptyBorder(11,14,11,14));b.setFocusPainted(false);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.addActionListener(e->action.run());return b;}
    private void cargar(){
        String texto=buscar.getText(),estado=(String)filtro.getSelectedItem();final int version=++versionConsulta;
        resumen.setText("Consultando clientes...");
        new SwingWorker<List<Cliente>,Void>(){
            @Override protected List<Cliente> doInBackground()throws Exception{return dao.buscarCartera(texto,estado);}
            @Override protected void done(){try{
                // Evita que una búsqueda antigua sobrescriba el resultado más reciente.
                if(version!=versionConsulta||!Objects.equals(texto,buscar.getText())||!Objects.equals(estado,filtro.getSelectedItem()))return;
                clientes=get();modelo.setRowCount(0);int activos=0;
                for(Cliente c:clientes){if(!"INACTIVO".equalsIgnoreCase(c.estado()))activos++;modelo.addRow(new Object[]{c.id(),c.nombreCompleto(),c.dni(),c.telefono(),c.estado(),c.vigentes(),c.finalizados(),c.saldo(),c.mora()});}
                resumen.setText("Clientes encontrados: "+clientes.size()+"   |   Activos en la búsqueda: "+activos+"   |   Máximo 300 resultados");
            }catch(Exception ex){resumen.setText("No se pudo consultar clientes");error(ex);}}
        }.execute();
    }
    private Cliente seleccionado(){int row=tabla.getSelectedRow();if(row<0)return null;int id=(Integer)modelo.getValueAt(tabla.convertRowIndexToModel(row),0);return clientes.stream().filter(c->c.id()==id).findFirst().orElse(null);}
    private void editarSeleccionado(){Cliente c=seleccionado();if(c==null){JOptionPane.showMessageDialog(this,"Seleccioná un cliente de la tabla.");return;}editar(c);}
    private void editar(Cliente c){
        if(c==null && tabla.getSelectedRow()>=0){/* Nuevo cliente solicitado: no reutilizar selección */}
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),c==null?"Nuevo cliente":"Editar cliente #"+c.id(),Dialog.ModalityType.APPLICATION_MODAL);
        JPanel base=new JPanel(new BorderLayout(0,16));base.setBackground(BG);base.setBorder(new EmptyBorder(22,26,22,26));
        JLabel h=new JLabel(c==null?"＋  REGISTRAR CLIENTE":"✎  MODIFICAR CLIENTE");h.setFont(new Font("SansSerif",Font.BOLD,21));h.setForeground(NAVY);base.add(h,BorderLayout.NORTH);
        JPanel grid=new JPanel(new GridLayout(6,1,0,12));grid.setOpaque(false);
        String[] labels={"Nombre *","Apellido *","DNI","Teléfono","Correo electrónico","Dirección"};
        String[] vals=c==null?new String[6]:new String[]{c.nombre(),c.apellido(),c.dni(),c.telefono(),c.email(),c.direccion()};
        JTextField[] campos=new JTextField[6];
        for(int i=0;i<6;i++){JPanel grupo=new JPanel(new BorderLayout(0,5));grupo.setOpaque(false);JLabel l=new JLabel(labels[i]);l.setFont(new Font("SansSerif",Font.BOLD,12));l.setForeground(NAVY);grupo.add(l,BorderLayout.NORTH);campos[i]=field();campos[i].setPreferredSize(new Dimension(580,43));campos[i].setMinimumSize(new Dimension(200,43));campos[i].setText(vals[i]==null?"":vals[i]);grupo.add(campos[i],BorderLayout.CENTER);grid.add(grupo);}
        base.add(grid,BorderLayout.CENTER);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT,9,0));footer.setOpaque(false);
        footer.add(button("Cancelar",new Color(100,117,139),dialog::dispose));
        footer.add(button("✓  Guardar cliente",GREEN,()->{
            String[] v=Arrays.stream(campos).map(t->t.getText().trim()).toArray(String[]::new);
            if(v[0].isBlank()||v[1].isBlank()){JOptionPane.showMessageDialog(dialog,"Nombre y apellido son obligatorios.");return;}
            if(v[0].length()>30||v[1].length()>30||Arrays.stream(v).anyMatch(s->s.length()>30)){JOptionPane.showMessageDialog(dialog,"Cada campo admite como máximo 30 caracteres.");return;}
            try{dao.guardar(c==null?null:c.id(),v[0],v[1],v[2],v[3],v[4],v[5]);dialog.dispose();cargar();}
            catch(Exception ex){JOptionPane.showMessageDialog(dialog,ex.getMessage(),"No se pudo guardar",JOptionPane.ERROR_MESSAGE);}
        }));base.add(footer,BorderLayout.SOUTH);
        dialog.setContentPane(VentanasAdaptativasV2.formulario(base));VentanasAdaptativasV2.ajustar(dialog,this,720,680);dialog.setVisible(true);
    }
    private void cambiarEstado(){Cliente c=seleccionado();if(c==null){JOptionPane.showMessageDialog(this,"Seleccioná un cliente de la tabla.");return;}
        String nuevo="INACTIVO".equalsIgnoreCase(c.estado())?"ACTIVO":"INACTIVO";
        if(JOptionPane.showConfirmDialog(this,"¿Cambiar el estado de "+c.nombreCompleto()+" a "+nuevo+"?\nLos préstamos y pagos existentes no se modifican.","Confirmar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{dao.cambiarEstado(c.id(),nuevo);cargar();}catch(Exception ex){error(ex);}
    }
    private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Error de clientes",JOptionPane.ERROR_MESSAGE);}
}
