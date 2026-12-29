package VistaV2;

import Config.ConexionV2;
import DaoV2.UsuarioDaoV2;
import SeguridadV2.SesionV2;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;

/** Panel de usuarios Prestamin V2. No modifica la lógica de autenticación. */
public final class PanelUsuariosV2 extends JPanel {
    private static final Color NAVY = PremiumUIV2.NAVY, BLUE = PremiumUIV2.AZUL,
        BG = PremiumUIV2.FONDO, WHITE=Color.WHITE, MUTED = PremiumUIV2.SUAVE,
        GREEN = PremiumUIV2.VERDE, LINE = PremiumUIV2.LINEA, RED=new Color(185,54,66);
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"ID","USUARIO","NOMBRE","APELLIDO","ROL","AVATAR","ESTADO","ÚLTIMO ACCESO"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable tabla=new JTable(modelo);
    private final JTextField buscar=new JTextField();
    private final JLabel contador=new JLabel("0 usuarios");
    private TableRowSorter<DefaultTableModel> sorter;

    public PanelUsuariosV2() { this(true); }
    PanelUsuariosV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0,18));setBackground(BG);setBorder(new EmptyBorder(5,12,8,12));
        JPanel top=new JPanel(new BorderLayout(16,12));top.setOpaque(false);
        JPanel titulos=new JPanel(new GridLayout(2,1,0,3));titulos.setOpaque(false);
        JLabel titulo=new JLabel("Administración de usuarios");titulo.setFont(font(23,Font.BOLD));titulo.setForeground(NAVY);
        JLabel subtitulo=new JLabel("Gestioná los accesos y permisos de Prestamin V2");subtitulo.setFont(font(12,Font.PLAIN));subtitulo.setForeground(MUTED);
        titulos.add(titulo);titulos.add(subtitulo);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,9,0));actions.setOpaque(false);
        RoundButton actualizar=new RoundButton("⟳  Actualizar",BLUE);
        RoundButton nuevo=new RoundButton("＋  Crear usuario",GREEN);
        actions.add(actualizar);actions.add(nuevo);top.add(actions,BorderLayout.EAST);
        add(top,BorderLayout.NORTH);

        RoundPanel card=new RoundPanel(16,WHITE);card.setLayout(new BorderLayout(0,12));card.setBorder(new EmptyBorder(18,18,18,18));
        JPanel toolbar=new JPanel(new BorderLayout(12,0));toolbar.setOpaque(false);
        JLabel lista=new JLabel("Usuarios registrados");lista.setForeground(NAVY);lista.setFont(font(16,Font.BOLD));
        JPanel searchPanel=new JPanel(new BorderLayout(8,0));searchPanel.setOpaque(false);
        buscar.setColumns(23);buscar.setFont(font(13,Font.PLAIN));buscar.setToolTipText("Buscar por usuario, nombre, apellido o rol");
        buscar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(8,12,8,12)));
        searchPanel.add(new JLabel("Buscar:"),BorderLayout.WEST);searchPanel.add(buscar,BorderLayout.CENTER);
        toolbar.add(lista,BorderLayout.WEST);toolbar.add(searchPanel,BorderLayout.EAST);
        card.add(toolbar,BorderLayout.NORTH);

        tabla.setRowHeight(43);tabla.setFont(font(13,Font.PLAIN));tabla.setForeground(NAVY);
        tabla.setBackground(WHITE);tabla.setSelectionBackground(new Color(215,232,254));tabla.setSelectionForeground(NAVY);
        tabla.setShowGrid(false);tabla.setShowHorizontalLines(true);tabla.setGridColor(new Color(235,241,248));
        tabla.setIntercellSpacing(new Dimension(0,1));tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setPreferredSize(new Dimension(0,43));
        tabla.getTableHeader().setBackground(BLUE);tabla.getTableHeader().setForeground(WHITE);
        tabla.getTableHeader().setFont(font(12,Font.BOLD));tabla.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer header=new DefaultTableCellRenderer();header.setOpaque(true);header.setBackground(BLUE);header.setForeground(WHITE);
        header.setFont(font(12,Font.BOLD));header.setBorder(new EmptyBorder(0,12,0,8));
        for(int i=0;i<tabla.getColumnCount();i++)tabla.getColumnModel().getColumn(i).setHeaderRenderer(header);
        DefaultTableCellRenderer normal=new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                setBorder(new EmptyBorder(0,12,0,8));setFont(font(13,Font.PLAIN));
                if(!selected){setBackground(row%2==0?WHITE:new Color(247,250,254));setForeground(NAVY);}
                if(col==4 || col==6){setFont(font(12,Font.BOLD));if(!selected)setForeground(col==6?("Sí".equals(String.valueOf(value))?GREEN:RED):BLUE);}
                return this;
            }
        };
        for(int i=0;i<tabla.getColumnCount();i++)tabla.getColumnModel().getColumn(i).setCellRenderer(normal);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(55);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(145);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(165);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(165);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(95);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(85);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(85);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(190);
        sorter=new TableRowSorter<>(modelo);tabla.setRowSorter(sorter);
        buscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            public void insertUpdate(javax.swing.event.DocumentEvent e){filtrar();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){filtrar();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){filtrar();}
        });
        JScrollPane scroll=new JScrollPane(tabla);scroll.setBorder(BorderFactory.createLineBorder(LINE));scroll.getViewport().setBackground(WHITE);
        card.add(scroll,BorderLayout.CENTER);
        contador.setForeground(MUTED);contador.setFont(font(12,Font.PLAIN));card.add(contador,BorderLayout.SOUTH);
        add(card,BorderLayout.CENTER);
        nuevo.addActionListener(e->crear());actualizar.addActionListener(e->cargar());if(consultarDatos)cargar();
    }
    private static Font font(int size,int style){return new Font("SansSerif",style,size);}
    private void filtrar(){String q=buscar.getText().trim();sorter.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?i)"+java.util.regex.Pattern.quote(q)));actualizarContador();}
    private void actualizarContador(){contador.setText(tabla.getRowCount()+" usuario(s) mostrado(s)");}
    private void cargar(){
        modelo.setRowCount(0);
        try(Connection c=ConexionV2.obtenerConexion();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id_usuario,usuario,nombre,apellido,rol,avatar_tipo,activo,ultimo_acceso FROM usuario_v2 ORDER BY id_usuario")){
            while(r.next())modelo.addRow(new Object[]{r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getBoolean(7)?"Sí":"No",r.getTimestamp(8)});
            actualizarContador();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Error al cargar usuarios",JOptionPane.ERROR_MESSAGE);}
    }
    private void crear(){
        if(!SesionV2.exigir().administrador()){JOptionPane.showMessageDialog(this,"Solo los administradores pueden crear usuarios.");return;}
        Window owner=SwingUtilities.getWindowAncestor(this);
        JDialog dialog=new JDialog(owner,"Crear usuario · Prestamin V2",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        RoundPanel base=new RoundPanel(18,WHITE);base.setLayout(new BorderLayout(0,18));base.setBorder(new EmptyBorder(23,27,22,27));
        JPanel heading=new JPanel(new GridLayout(2,1,0,5));heading.setOpaque(false);
        JLabel h=new JLabel("Nuevo usuario");h.setFont(font(22,Font.BOLD));h.setForeground(NAVY);
        JLabel sub=new JLabel("Completá los datos para habilitar un acceso seguro");sub.setFont(font(12,Font.PLAIN));sub.setForeground(MUTED);
        heading.add(h);heading.add(sub);base.add(heading,BorderLayout.NORTH);
        JTextField u=field(),n=field(),a=field();JPasswordField pass=password(),confirm=password();
        JComboBox<String> rol=new JComboBox<>(new String[]{"OPERADOR","ADMIN"});rol.setFont(font(13,Font.PLAIN));rol.setBackground(WHITE);
        JComboBox<String> avatarTipo=new JComboBox<>(new String[]{"HOMBRE","MUJER"});avatarTipo.setFont(font(13,Font.PLAIN));avatarTipo.setBackground(WHITE);
        JPanel fields=new JPanel(new GridBagLayout());fields.setOpaque(false);GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.fill=GridBagConstraints.HORIZONTAL;g.weightx=1;g.insets=new Insets(0,0,5,0);
        int row=0;row=addField(fields,g,row,"Usuario",u);row=addField(fields,g,row,"Nombre",n);row=addField(fields,g,row,"Apellido",a);
        row=addField(fields,g,row,"Rol de acceso",rol);row=addField(fields,g,row,"Avatar de usuario",avatarTipo);row=addField(fields,g,row,"Contraseña (mínimo 12 caracteres)",pass);row=addField(fields,g,row,"Confirmar contraseña",confirm);
        base.add(fields,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(10,0));footer.setOpaque(false);
        JLabel help=new JLabel("Solo ADMIN puede crear usuarios");help.setFont(font(11,Font.PLAIN));help.setForeground(MUTED);footer.add(help,BorderLayout.WEST);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));buttons.setOpaque(false);
        RoundButton cancelar=new RoundButton("Cancelar",MUTED),guardar=new RoundButton("✓  Guardar usuario",GREEN);
        buttons.add(cancelar);buttons.add(guardar);footer.add(buttons,BorderLayout.EAST);base.add(footer,BorderLayout.SOUTH);
        cancelar.addActionListener(e->dialog.dispose());
        guardar.addActionListener(e->{
            char[] x=pass.getPassword(),y=confirm.getPassword();
            try{
                if(u.getText().trim().isEmpty()||n.getText().trim().isEmpty()||a.getText().trim().isEmpty())throw new IllegalArgumentException("Completá usuario, nombre y apellido.");
                if(x.length<12)throw new IllegalArgumentException("La contraseña debe tener al menos 12 caracteres.");
                if(!Arrays.equals(x,y))throw new IllegalArgumentException("Las contraseñas no coinciden.");
                new UsuarioDaoV2().crearOperador(u.getText(),n.getText(),a.getText(),x,(String)rol.getSelectedItem(),(String)avatarTipo.getSelectedItem());
                dialog.dispose();cargar();JOptionPane.showMessageDialog(this,"El usuario se creó correctamente.","Usuario registrado",JOptionPane.INFORMATION_MESSAGE);
            }catch(Exception ex){JOptionPane.showMessageDialog(dialog,ex.getMessage(),"Revisar datos",JOptionPane.WARNING_MESSAGE);}
            finally{Arrays.fill(x,'\0');Arrays.fill(y,'\0');}
        });
        dialog.setContentPane(VentanasAdaptativasV2.formulario(base));VentanasAdaptativasV2.ajustar(dialog,this,535,745);dialog.setVisible(true);
    }
    private static int addField(JPanel p,GridBagConstraints g,int row,String label,JComponent component){
        JLabel l=new JLabel(label);l.setForeground(NAVY);l.setFont(font(12,Font.BOLD));
        g.gridy=row++;g.insets=new Insets(5,0,5,0);p.add(l,g);
        g.gridy=row++;g.insets=new Insets(0,0,10,0);component.setPreferredSize(new Dimension(430,36));p.add(component,g);return row;
    }
    private static JTextField field(){JTextField f=new JTextField();f.setFont(font(13,Font.PLAIN));f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(7,11,7,11)));return f;}
    private static JPasswordField password(){JPasswordField f=new JPasswordField();f.setFont(font(13,Font.PLAIN));f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),new EmptyBorder(7,11,7,11)));return f;}
    private static final class RoundPanel extends JPanel{
        final int radius;final Color bg;RoundPanel(int radius,Color bg){this.radius=radius;this.bg=bg;setOpaque(false);}
        @Override protected void paintComponent(Graphics gr){Graphics2D g=(Graphics2D)gr.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(bg);g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radius,radius);g.dispose();super.paintComponent(gr);}
    }
    private static final class RoundButton extends JButton{
        final Color color;RoundButton(String label,Color color){super(label);this.color=color;setFont(font(12,Font.BOLD));setForeground(WHITE);setBorder(new EmptyBorder(11,16,11,16));setContentAreaFilled(false);setFocusPainted(false);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));}
        @Override protected void paintComponent(Graphics gr){Graphics2D g=(Graphics2D)gr.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(getModel().isPressed()?color.darker():getModel().isRollover()?color.brighter():color);g.fillRoundRect(0,0,getWidth(),getHeight(),11,11);g.dispose();super.paintComponent(gr);}
    }
}
