package Vistas;

import Modelo.Conexion;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.math.*;
import java.net.URL;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/** Prestamin V2 - Etapa 2: consulta, simulación y otorgamiento transaccional en base de pruebas. */
public class NuevoPrestamoV2 extends JInternalFrame {
    private static final Color AZUL=new Color(28,88,178), OSCURO=new Color(20,57,116),
        FONDO=new Color(243,247,253), BORDE=new Color(220,232,246), TEXTO=new Color(35,58,90),
        SUAVE=new Color(108,125,149), VERDE=new Color(19,139,107);
    private final JComboBox<Cliente> clientes=new JComboBox<>();
    private final JLabel clienteElegido=new JLabel("Ningún cliente seleccionado");
    private final JButton buscarClienteBoton=boton("Buscar cliente", "search", AZUL);
    private final JButton calendarioBoton=boton("Elegir fecha", "calendar", AZUL);
    private final JLabel avisoCliente=new JLabel("Seleccioná un cliente para consultar sus préstamos");
    private final java.util.List<Cliente> todosClientes=new ArrayList<>();
    private boolean cargando=false;
    private int prestamoGuardado=0;
    private Cliente clienteSimulado;
    private Plan planSimulado;
    private LocalDate fechaSimulada;
    private final JComboBox<Plan> planes=new JComboBox<>();
    private final JTextField capital=new JTextField("100000");
    private final JSpinner fecha=new JSpinner(new SpinnerDateModel());
    private final JLabel resumenCapital=new JLabel("—"), resumenInteres=new JLabel("—"),
        resumenTotal=new JLabel("—"), resumenCuota=new JLabel("—"), infoPlan=new JLabel("Elegí un plan financiero activo"),
        estado=new JLabel("Simulación sin guardar · Base: prestamin_pruebas"), cuenta=new JLabel("0 cuotas"),
        totalCuotas=new JLabel("Total de cuotas: —");
    private final DefaultTableModel modelo=new DefaultTableModel(new Object[]{"N°","Vencimiento","Capital","Interés","Importe cuota","Saldo restante","Estado"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable tabla=new JTable(modelo);
    private List<Fila> filas=new ArrayList<>();
    private BigDecimal montoCapital=BigDecimal.ZERO, montoInteres=BigDecimal.ZERO, montoTotal=BigDecimal.ZERO;
    private final DateTimeFormatter fechaFmt=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final java.text.NumberFormat pesos=java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("es","AR"));

    public NuevoPrestamoV2(){
        super("Nuevo préstamo V2 | Prestamin",true,true,true,true);
        setSize(1250,850);setMinimumSize(new Dimension(1020,710));
        setFrameIcon(new Icono("wallet",AZUL,18));
        getContentPane().setBackground(FONDO);setLayout(new BorderLayout());
        add(cabecera(),BorderLayout.NORTH);add(contenido(),BorderLayout.CENTER);add(pie(),BorderLayout.SOUTH);
        fecha.setEditor(new JSpinner.DateEditor(fecha,"dd/MM/yyyy"));
        configurarEventos();cargarDatos();
    }
    private JPanel cabecera(){
        JPanel p=new JPanel(new BorderLayout());p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,BORDE),new EmptyBorder(10,20,10,20)));
        JPanel izq=new JPanel(new GridLayout(2,1,0,5));izq.setOpaque(false);
        JLabel t=new JLabel("Nuevo préstamo",new Icono("wallet",AZUL,23),SwingConstants.LEFT);
        t.setIconTextGap(12);t.setFont(new Font("Segoe UI",Font.BOLD,22));t.setForeground(OSCURO);
        izq.add(t);izq.add(label("Seleccioná un cliente, elegí el plan y revisá el cronograma antes de otorgar",13,SUAVE));
        JLabel chip=label("  PRUEBAS · V2  ",10,AZUL);
        chip.setOpaque(true);chip.setBackground(new Color(229,239,254));chip.setBorder(new EmptyBorder(6,9,6,9));
        p.add(izq,BorderLayout.CENTER);p.add(chip,BorderLayout.EAST);return p;
    }
    private JPanel contenido(){
        JPanel base=new JPanel(new BorderLayout(0,8));base.setBackground(FONDO);
        base.setBorder(new EmptyBorder(9,16,9,16));
        JPanel arriba=new JPanel(new GridLayout(1,2,10,0));arriba.setOpaque(false);

        JPanel c=tarjeta("Cliente", "user");
        JPanel selectorCliente=new JPanel(new BorderLayout(0,5));selectorCliente.setOpaque(false);
        JPanel eleccion=new JPanel(new BorderLayout(9,0));eleccion.setOpaque(false);
        clienteElegido.setFont(new Font("Segoe UI",Font.BOLD,13));clienteElegido.setForeground(OSCURO);
        clienteElegido.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(8,10,8,10)));
        eleccion.add(clienteElegido,BorderLayout.CENTER);
        buscarClienteBoton.setPreferredSize(new Dimension(143,36));
        eleccion.add(buscarClienteBoton,BorderLayout.EAST);
        selectorCliente.add(campoEtiqueta("CLIENTE SELECCIONADO",eleccion),BorderLayout.CENTER);
        avisoCliente.setFont(new Font("Segoe UI",Font.BOLD,11));avisoCliente.setForeground(SUAVE);
        selectorCliente.add(avisoCliente,BorderLayout.SOUTH);
        c.add(selectorCliente,BorderLayout.CENTER);arriba.add(c);

        JPanel p=tarjeta("Plan y condiciones", "percent");
        JPanel dos=new JPanel(new BorderLayout(0,4));dos.setOpaque(false);
        planes.setPreferredSize(new Dimension(200,35));
        dos.add(campo("PLAN FINANCIERO",planes),BorderLayout.CENTER);
        infoPlan.setForeground(SUAVE);infoPlan.setFont(new Font("Segoe UI",Font.ITALIC,11));
        dos.add(infoPlan,BorderLayout.SOUTH);p.add(dos,BorderLayout.CENTER);arriba.add(p);

        JPanel form=tarjeta("Condiciones del préstamo", "calculator");
        JPanel campos=new JPanel(new GridLayout(1,2,12,0));campos.setOpaque(false);
        campos.add(campo("CAPITAL A PRESTAR ($)",capital));
        JPanel fechaYBoton=new JPanel(new BorderLayout(8,0));fechaYBoton.setOpaque(false);
        fechaYBoton.add(fecha,BorderLayout.CENTER);
        calendarioBoton.setPreferredSize(new Dimension(125,35));
        fechaYBoton.add(calendarioBoton,BorderLayout.EAST);
        campos.add(campoEtiqueta("FECHA DEL PRÉSTAMO (ADMITE FECHAS ANTERIORES)",fechaYBoton));
        form.add(campos,BorderLayout.CENTER);

        JPanel resumen=new JPanel(new GridLayout(1,4,9,0));resumen.setOpaque(false);
        resumen.add(indicador("CAPITAL",resumenCapital));resumen.add(indicador("INTERESES",resumenInteres));
        resumen.add(indicador("TOTAL A DEVOLVER",resumenTotal));resumen.add(indicador("IMPORTE POR CUOTA",resumenCuota));
        JPanel zonaSuperior=new JPanel(new BorderLayout(0,8));zonaSuperior.setOpaque(false);
        zonaSuperior.add(arriba,BorderLayout.NORTH);zonaSuperior.add(form,BorderLayout.CENTER);
        JPanel superior=new JPanel(new BorderLayout(0,8));superior.setOpaque(false);
        superior.add(zonaSuperior,BorderLayout.NORTH);superior.add(resumen,BorderLayout.SOUTH);
        base.add(superior,BorderLayout.NORTH);

        JPanel panelTabla=tarjeta("Cronograma de cuotas", "calendar");
        JPanel centro=new JPanel(new BorderLayout(0,7));centro.setOpaque(false);
        tabla.setFont(new Font("Segoe UI",Font.PLAIN,12));tabla.setRowHeight(29);tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0,0));tabla.setSelectionBackground(new Color(219,233,253));
        tabla.setSelectionForeground(OSCURO);tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        tabla.getTableHeader().setBackground(AZUL);tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.getTableHeader().setPreferredSize(new Dimension(0,35));
        tabla.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int col){
                super.getTableCellRendererComponent(t,v,sel,focus,r,col);
                setBorder(new EmptyBorder(0,10,0,10));
                if(!sel)setBackground(r%2==0?Color.WHITE:new Color(242,247,254));
                setForeground(col==6?VERDE:TEXTO);return this;
            }
        });
        JScrollPane scroll=new JScrollPane(tabla);scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        scroll.setPreferredSize(new Dimension(0,300));
        JPanel meta=new JPanel(new BorderLayout());meta.setOpaque(false);
        cuenta.setForeground(AZUL);cuenta.setFont(new Font("Segoe UI",Font.BOLD,12));
        totalCuotas.setForeground(SUAVE);totalCuotas.setFont(new Font("Segoe UI",Font.PLAIN,12));
        meta.add(cuenta,BorderLayout.WEST);meta.add(totalCuotas,BorderLayout.EAST);
        centro.add(scroll,BorderLayout.CENTER);centro.add(meta,BorderLayout.SOUTH);
        panelTabla.add(centro,BorderLayout.CENTER);
        base.add(panelTabla,BorderLayout.CENTER);

        JPanel botones=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));botones.setOpaque(false);
        JButton simular=boton("Simular cuotas","calculator",AZUL);
        JButton imprimir=boton("Imprimir · Jasper","printer",VERDE);
        JButton generar=boton("Generar préstamo","wallet",new Color(22,112,173));
        JButton limpiar=boton("Limpiar","refresh",new Color(105,124,151));
        simular.addActionListener(e->simular());imprimir.addActionListener(e->imprimir());
        generar.addActionListener(e->generarPrestamo());limpiar.addActionListener(e->limpiar());
        botones.add(limpiar);botones.add(simular);botones.add(generar);botones.add(imprimir);
        base.add(botones,BorderLayout.SOUTH);
        return base;
    }
    private JPanel campoEtiqueta(String nombre,JComponent contenido){
        JPanel p=new JPanel(new BorderLayout(0,5));p.setOpaque(false);
        p.add(label(nombre,10,AZUL),BorderLayout.NORTH);p.add(contenido,BorderLayout.CENTER);return p;
    }
    private JPanel tarjeta(String titulo,String ico){
        JPanel panel=new JPanel(new BorderLayout(0,7));panel.setBackground(Color.WHITE);
        panel.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(10,13,10,13)));
        JLabel label=new JLabel(titulo,new Icono(ico,AZUL,17),SwingConstants.LEFT);
        label.setIconTextGap(9);label.setFont(new Font("Segoe UI",Font.BOLD,15));label.setForeground(OSCURO);
        panel.add(label,BorderLayout.NORTH);return panel;
    }
    private JPanel campo(String nombre,JComponent entrada){
        JPanel p=new JPanel(new BorderLayout(0,5));p.setOpaque(false);
        p.add(label(nombre,10,AZUL),BorderLayout.NORTH);
        entrada.setFont(new Font("Segoe UI",Font.PLAIN,13));entrada.setPreferredSize(new Dimension(140,37));
        entrada.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(4,9,4,9)));
        if(entrada instanceof JComboBox)((JComboBox<?>)entrada).setBackground(Color.WHITE);
        p.add(entrada,BorderLayout.CENTER);return p;
    }
    private JPanel indicador(String nombre,JLabel valor){
        JPanel p=new JPanel(new GridLayout(2,1,0,5));p.setBackground(new Color(236,244,255));
        p.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(7,10,7,10)));
        p.add(label(nombre,10,SUAVE));valor.setFont(new Font("Segoe UI",Font.BOLD,17));valor.setForeground(OSCURO);p.add(valor);return p;
    }
    private JPanel pie(){
        JPanel p=new JPanel(new BorderLayout());p.setBackground(OSCURO);p.setBorder(new EmptyBorder(10,20,10,20));
        estado.setForeground(Color.WHITE);estado.setFont(new Font("Segoe UI",Font.PLAIN,11));
        p.add(estado,BorderLayout.WEST);p.add(label("PRESTAMIN  |  Nuevo préstamo V2",11,Color.WHITE),BorderLayout.EAST);return p;
    }
    private static JLabel label(String t,int size,Color c){JLabel l=new JLabel(t);l.setFont(new Font("Segoe UI",Font.PLAIN,size));l.setForeground(c);return l;}
    private JButton boton(String t,String ico,Color color){
        JButton b=new JButton(t,new Icono(ico,Color.WHITE,16));b.setFont(new Font("Segoe UI",Font.BOLD,12));
        b.setBackground(color);b.setForeground(Color.WHITE);b.setFocusPainted(false);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9,12,9,12));b.setIconTextGap(7);return b;
    }
    private void configurarEventos(){
        planes.addActionListener(e->{Plan p=(Plan)planes.getSelectedItem();infoPlan.setText(p==null?"Elegí un plan activo":
            "Versión "+p.version+"  ·  "+p.tasa.stripTrailingZeros().toPlainString()+"% total  ·  "+p.cuotas+" cuotas "+p.frecuencia.toLowerCase());
            vaciarResultado();});
        clientes.addActionListener(e->{if(!cargando){actualizarClienteElegido();vaciarResultado();consultarPrestamosCliente();}});
        buscarClienteBoton.addActionListener(e->abrirBuscadorClientes());
        calendarioBoton.addActionListener(e->abrirCalendario());
        capital.addActionListener(e->simular());
        capital.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            public void insertUpdate(javax.swing.event.DocumentEvent e){vaciarResultado();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){vaciarResultado();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){vaciarResultado();}
        });
        fecha.addChangeListener(e->vaciarResultado());
    }
    private void cargarDatos(){
        cargando=true;clientes.removeAllItems();todosClientes.clear();planes.removeAllItems();
        try(Connection cn=new Conexion().Conectar()){
            if(cn==null)throw new SQLException("Conexión no disponible");
            if(!"prestamin_pruebas".equalsIgnoreCase(cn.getCatalog()))throw new SQLException("Se bloqueó el acceso: la base debe ser prestamin_pruebas");
            try(PreparedStatement ps=cn.prepareStatement("SELECT id_cliente,nombre,apellido FROM cliente WHERE estado IS NULL OR UPPER(estado) NOT IN ('INACTIVO','BAJA') ORDER BY apellido,nombre");ResultSet rs=ps.executeQuery()){
                while(rs.next()){Cliente cl=new Cliente(rs.getInt(1),rs.getString(2),rs.getString(3));todosClientes.add(cl);clientes.addItem(cl);}
            }
            // Elegimos la última versión registrada por plan. Se validan vigencias antes de la integración transaccional.
            String sql="SELECT p.id_plan,p.nombre,p.tipo_producto,v.id_version,v.numero_version,v.tasa_porcentaje,v.periodo_tasa,v.metodo_calculo,v.frecuencia_pago,v.cantidad_cuotas " +
                "FROM plan_financiacion p JOIN plan_financiacion_version v ON v.id_plan=p.id_plan " +
                "WHERE p.activo=1 AND v.numero_version=(SELECT MAX(v2.numero_version) FROM plan_financiacion_version v2 WHERE v2.id_plan=p.id_plan) " +
                "ORDER BY p.nombre";
            try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
                while(rs.next()){
                    Plan p=new Plan(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getInt(4),rs.getInt(5),rs.getBigDecimal(6),rs.getString(7),rs.getString(8),rs.getString(9),rs.getInt(10));
                    if("TOTAL_PLAZO".equals(p.periodo)&&"INTERES_SIMPLE_FIJO".equals(p.metodo))planes.addItem(p);
                }
            }
            estado.setText("Listo · "+clientes.getItemCount()+" clientes · "+planes.getItemCount()+" planes · prestamin_pruebas");
            cargando=false;actualizarClienteElegido();consultarPrestamosCliente();
        }catch(Exception ex){estado.setText("Error al consultar datos: "+ex.getMessage());JOptionPane.showMessageDialog(this,ex.getMessage(),"Conexión / planes",JOptionPane.WARNING_MESSAGE);}
        finally{cargando=false;}
    }
    private void vaciarResultado(){prestamoGuardado=0;clienteSimulado=null;planSimulado=null;fechaSimulada=null;filas.clear();modelo.setRowCount(0);resumenCapital.setText("—");resumenInteres.setText("—");resumenTotal.setText("—");resumenCuota.setText("—");cuenta.setText("0 cuotas");totalCuotas.setText("Total de cuotas: —");}
    private void limpiar(){capital.setText("100000");fecha.setValue(new java.util.Date());vaciarResultado();}
    private static String normalizarImporte(String texto){
        String s=texto.trim().replace("$","").replace(" ","");
        if(s.contains(","))return s.replace(".","").replace(",",".");
        return s;
    }
    private void simular(){
        try{
            fecha.commitEdit();
            Plan p=(Plan)planes.getSelectedItem();if(p==null)throw new IllegalArgumentException("Seleccioná un plan activo");
            if(clientes.getSelectedItem()==null)throw new IllegalArgumentException("Seleccioná un cliente");
            BigDecimal c=new BigDecimal(normalizarImporte(capital.getText()));
            if(c.signum()<=0)throw new IllegalArgumentException("El capital debe ser mayor a cero");
            if(c.compareTo(new BigDecimal("999999999999"))>0)throw new IllegalArgumentException("Capital fuera de rango");
            c=c.setScale(2,RoundingMode.HALF_UP);
            BigDecimal interes=c.multiply(p.tasa).divide(new BigDecimal("100"),2,RoundingMode.HALF_UP);
            BigDecimal total=c.add(interes);
            LocalDate inicio=((java.util.Date)fecha.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if(p.cuotas<=0 || p.cuotas>520)throw new IllegalArgumentException("Cantidad de cuotas inválida");
            vaciarResultado();montoCapital=c;montoInteres=interes;montoTotal=total;
            BigDecimal cuotaBase=total.divide(BigDecimal.valueOf(p.cuotas),2,RoundingMode.DOWN);
            BigDecimal capBase=c.divide(BigDecimal.valueOf(p.cuotas),2,RoundingMode.DOWN);
            BigDecimal acumulado=BigDecimal.ZERO,capAcum=BigDecimal.ZERO;
            for(int i=1;i<=p.cuotas;i++){
                BigDecimal importe=i==p.cuotas?total.subtract(acumulado):cuotaBase;
                BigDecimal capParte=i==p.cuotas?c.subtract(capAcum):capBase;
                BigDecimal intParte=importe.subtract(capParte);
                acumulado=acumulado.add(importe);capAcum=capAcum.add(capParte);
                LocalDate vencimiento="MENSUAL".equals(p.frecuencia)?inicio.plusMonths(i):inicio.plusWeeks(i);
                BigDecimal saldo=total.subtract(acumulado);
                Fila f=new Fila(i,vencimiento,capParte,intParte,importe,saldo);filas.add(f);
                modelo.addRow(new Object[]{i,fechaFmt.format(vencimiento),pesos.format(capParte),pesos.format(intParte),pesos.format(importe),pesos.format(saldo),"PENDIENTE"});
            }
            resumenCapital.setText(pesos.format(c));resumenInteres.setText(pesos.format(interes));resumenTotal.setText(pesos.format(total));
            resumenCuota.setText(pesos.format(cuotaBase));cuenta.setText(p.cuotas+" cuotas "+p.frecuencia.toLowerCase());
            totalCuotas.setText("Suma de cuotas: "+pesos.format(acumulado)+" · Última ajustada por redondeo");
            clienteSimulado=(Cliente)clientes.getSelectedItem();planSimulado=p;fechaSimulada=inicio;
            estado.setText("Simulación calculada · Plan #"+p.id+" / versión #"+p.idVersion+" · NO OTORGADA");
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Revisar simulación",JOptionPane.WARNING_MESSAGE);}
    }

    private void actualizarClienteElegido(){
        Cliente c=(Cliente)clientes.getSelectedItem();
        clienteElegido.setText(c==null?"Ningún cliente seleccionado":c.toString());
    }
    private void abrirBuscadorClientes(){
        Window owner=SwingUtilities.getWindowAncestor(this);
        final JDialog dialog=new JDialog(owner,"Buscar cliente | Prestamin",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel raiz=new JPanel(new BorderLayout(0,12));raiz.setBackground(FONDO);
        raiz.setBorder(new EmptyBorder(15,17,15,17));
        JLabel titulo=new JLabel("  Buscar y seleccionar cliente",new Icono("search",AZUL,22),SwingConstants.LEFT);
        titulo.setFont(new Font("Segoe UI",Font.BOLD,19));titulo.setForeground(OSCURO);
        raiz.add(titulo,BorderLayout.NORTH);
        JPanel contenido=new JPanel(new BorderLayout(0,9));contenido.setOpaque(false);
        JTextField filtro=new JTextField();filtro.setFont(new Font("Segoe UI",Font.PLAIN,14));
        filtro.setBorder(new CompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(9,11,9,11)));
        contenido.add(campoEtiqueta("BUSCAR POR NOMBRE, APELLIDO, DNI O ID",filtro),BorderLayout.NORTH);
        DefaultTableModel datos=new DefaultTableModel(new Object[]{"ID","Apellido","Nombre","DNI","Estado"},0){
            @Override public boolean isCellEditable(int r,int c){return false;}
        };
        // Consultamos el DNI al abrir el diálogo: no se modifica ningún registro.
        try(Connection cn=new Conexion().Conectar()){
            exigirPruebas(cn);
            try(PreparedStatement ps=cn.prepareStatement("SELECT id_cliente,apellido,nombre,dni,estado FROM cliente ORDER BY apellido,nombre");
                ResultSet rs=ps.executeQuery()){
                while(rs.next())datos.addRow(new Object[]{rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)});
            }
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudieron consultar los clientes: "+ex.getMessage(),"Buscador",JOptionPane.ERROR_MESSAGE);return;}
        JTable t=new JTable(datos);t.setRowHeight(33);t.setFont(new Font("Segoe UI",Font.PLAIN,13));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.setShowGrid(false);
        t.setSelectionBackground(new Color(219,233,253));t.setSelectionForeground(OSCURO);
        t.getTableHeader().setBackground(AZUL);t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        t.getTableHeader().setPreferredSize(new Dimension(0,38));
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(table,value,selected,focus,row,col);
                setBorder(new EmptyBorder(0,9,0,9));
                if(!selected)setBackground(row%2==0?Color.WHITE:new Color(242,247,254));
                setForeground(TEXTO);return this;
            }
        });
        TableRowSorter<DefaultTableModel> sorter=new TableRowSorter<>(datos);t.setRowSorter(sorter);
        JLabel encontrados=label(datos.getRowCount()+" clientes encontrados",12,SUAVE);
        filtro.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            private void actualizar(){
                String q=filtro.getText().trim();
                sorter.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?iu)"+java.util.regex.Pattern.quote(q)));
                encontrados.setText(t.getRowCount()+" clientes encontrados");
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e){actualizar();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){actualizar();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){actualizar();}
        });
        JScrollPane scroll=new JScrollPane(t);scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        contenido.add(scroll,BorderLayout.CENTER);raiz.add(contenido,BorderLayout.CENTER);
        JPanel abajo=new JPanel(new BorderLayout());abajo.setOpaque(false);abajo.add(encontrados,BorderLayout.WEST);
        JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));acciones.setOpaque(false);
        JButton cancelar=boton("Cancelar","refresh",new Color(105,124,151));
        JButton elegir=boton("Seleccionar cliente","user",AZUL);
        Runnable seleccionar=()->{
            int fila=t.getSelectedRow();
            if(fila<0){JOptionPane.showMessageDialog(dialog,"Seleccioná un cliente de la tabla.");return;}
            int id=((Number)datos.getValueAt(t.convertRowIndexToModel(fila),0)).intValue();
            for(int i=0;i<clientes.getItemCount();i++){
                if(clientes.getItemAt(i).id==id){clientes.setSelectedIndex(i);break;}
            }
            actualizarClienteElegido();consultarPrestamosCliente();dialog.dispose();
        };
        cancelar.addActionListener(e->dialog.dispose());elegir.addActionListener(e->seleccionar.run());
        t.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)seleccionar.run();}});
        acciones.add(cancelar);acciones.add(elegir);abajo.add(acciones,BorderLayout.EAST);
        raiz.add(abajo,BorderLayout.SOUTH);dialog.setContentPane(raiz);
        dialog.setSize(790,520);dialog.setMinimumSize(new Dimension(650,420));
        dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
    private void abrirCalendario(){
        LocalDate actual=((java.util.Date)fecha.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        Window owner=SwingUtilities.getWindowAncestor(this);
        JDialog dialog=new JDialog(owner,"Elegir fecha del préstamo",Dialog.ModalityType.APPLICATION_MODAL);
        JPanel raiz=new JPanel(new BorderLayout(0,10));raiz.setBackground(Color.WHITE);
        raiz.setBorder(new EmptyBorder(15,17,15,17));
        JPanel superior=new JPanel(new BorderLayout());superior.setOpaque(false);
        JButton anterior=boton("‹","calendar",AZUL),siguiente=boton("›","calendar",AZUL);
        JLabel mes=label("",17,OSCURO);mes.setHorizontalAlignment(SwingConstants.CENTER);
        superior.add(anterior,BorderLayout.WEST);superior.add(mes,BorderLayout.CENTER);superior.add(siguiente,BorderLayout.EAST);
        raiz.add(superior,BorderLayout.NORTH);
        JPanel grilla=new JPanel(new GridLayout(0,7,4,4));grilla.setOpaque(false);
        raiz.add(grilla,BorderLayout.CENTER);
        final YearMonth[] visible={YearMonth.from(actual)};
        Runnable pintar=()->{
            grilla.removeAll();
            mes.setText(visible[0].getMonth().getDisplayName(java.time.format.TextStyle.FULL,new java.util.Locale("es","AR"))
                +" "+visible[0].getYear());
            for(String dia:new String[]{"Lu","Ma","Mi","Ju","Vi","Sa","Do"}){
                JLabel l=label(dia,12,AZUL);l.setHorizontalAlignment(SwingConstants.CENTER);grilla.add(l);
            }
            int offset=visible[0].atDay(1).getDayOfWeek().getValue()-1;
            for(int i=0;i<offset;i++)grilla.add(new JLabel());
            for(int n=1;n<=visible[0].lengthOfMonth();n++){
                final int dia=n;JButton b=new JButton(String.valueOf(n));
                b.setFont(new Font("Segoe UI",Font.PLAIN,13));b.setFocusPainted(false);
                b.setBackground(visible[0].atDay(n).equals(actual)?new Color(219,233,253):Color.WHITE);
                b.setForeground(OSCURO);b.setBorder(BorderFactory.createLineBorder(BORDE));
                b.addActionListener(e->{
                    LocalDate elegida=visible[0].atDay(dia);
                    fecha.setValue(java.util.Date.from(elegida.atStartOfDay(ZoneId.systemDefault()).toInstant()));
                    dialog.dispose();
                });grilla.add(b);
            }
            grilla.revalidate();grilla.repaint();
        };
        anterior.addActionListener(e->{visible[0]=visible[0].minusMonths(1);pintar.run();});
        siguiente.addActionListener(e->{visible[0]=visible[0].plusMonths(1);pintar.run();});
        pintar.run();
        JLabel nota=label("Podés elegir fechas anteriores para registrar préstamos históricos.",11,SUAVE);
        raiz.add(nota,BorderLayout.SOUTH);dialog.setContentPane(raiz);
        dialog.setSize(410,385);dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
    private void consultarPrestamosCliente(){
        Cliente c=(Cliente)clientes.getSelectedItem();
        if(c==null){avisoCliente.setText("Sin coincidencias. Probá otro nombre o apellido.");avisoCliente.setForeground(SUAVE);return;}
        String sql="SELECT COUNT(*) FROM prestamo p WHERE p.id_cliente=? AND (LOWER(COALESCE(p.estado_prestamo,'')) IN ('vigente','activo','pendiente') OR EXISTS (SELECT 1 FROM cuota q WHERE q.id_prestamo=p.id_prestamo AND (COALESCE(q.saldocuota,0)>0 OR LOWER(COALESCE(q.estado_cuota,'')) IN ('pendiente','vencida'))))";
        try(Connection cn=new Conexion().Conectar()){
            exigirPruebas(cn);
            try(PreparedStatement ps=cn.prepareStatement(sql)){
                ps.setInt(1,c.id);
                try(ResultSet rs=ps.executeQuery()){
                    int n=rs.next()?rs.getInt(1):0;
                    avisoCliente.setText(n>0?"⚠ Este cliente ya tiene "+n+" préstamo(s) vigente(s) o con cuotas pendientes":"✓ No se detectaron préstamos vigentes o con cuotas pendientes");
                    avisoCliente.setForeground(n>0?new Color(169,93,20):VERDE);
                }
            }
        }catch(Exception ex){avisoCliente.setText("No se pudo verificar la cartera: "+ex.getMessage());avisoCliente.setForeground(new Color(180,50,50));}
    }
    private static void exigirPruebas(Connection cn)throws SQLException{
        if(cn==null || !"prestamin_pruebas".equalsIgnoreCase(cn.getCatalog()))throw new SQLException("Operación bloqueada: solo se permite prestamin_pruebas");
    }
    private boolean simulacionVigente(){
        return !filas.isEmpty() && clienteSimulado!=null && planSimulado!=null && fechaSimulada!=null
            && clienteSimulado==clientes.getSelectedItem() && planSimulado==planes.getSelectedItem();
    }
    private void generarPrestamo(){
        try{fecha.commitEdit();}catch(java.text.ParseException ex){JOptionPane.showMessageDialog(this,"Revisá la fecha del préstamo.");return;}
        if(prestamoGuardado>0){JOptionPane.showMessageDialog(this,"Este préstamo ya fue registrado con ID #"+prestamoGuardado+". No se volverá a generar.");return;}
        if(!simulacionVigente()){
            JOptionPane.showMessageDialog(this,"Primero seleccioná el cliente, completá los datos y simulá las cuotas.","Revisar préstamo",JOptionPane.WARNING_MESSAGE);return;
        }
        Cliente c=clienteSimulado;Plan p=planSimulado;
        JPanel detalle=new JPanel(new GridLayout(0,1,0,8));detalle.setBorder(new EmptyBorder(12,16,12,16));
        detalle.add(label("¿Querés confirmar y generar este préstamo?",17,OSCURO));
        detalle.add(label("Cliente: "+c,13,TEXTO));
        detalle.add(label("Plan: "+p.nombre+" · versión "+p.version,13,TEXTO));
        detalle.add(label("Capital: "+pesos.format(montoCapital)+"  |  Total: "+pesos.format(montoTotal),13,TEXTO));
        detalle.add(label(p.cuotas+" cuotas "+p.frecuencia.toLowerCase()+" · "+p.tasa.stripTrailingZeros().toPlainString()+"% total",13,TEXTO));
        detalle.add(label("Se registrará en prestamin_pruebas. Esta acción no es una simulación.",12,new Color(165,91,18)));
        Object[] opciones={"Confirmar préstamo","Cancelar"};
        int r=JOptionPane.showOptionDialog(this,detalle,"Confirmar otorgamiento · Prestamin",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,
            new Icono("wallet",AZUL,34),opciones,opciones[1]);
        if(r!=0)return;
        try{
            int id=registrarPrestamo(c,p);
            prestamoGuardado=id;
            estado.setText("PRÉSTAMO OTORGADO #"+id+" · "+p.cuotas+" cuotas guardadas · prestamin_pruebas");
            consultarPrestamosCliente();
            int imprimirAhora=JOptionPane.showConfirmDialog(this,"Préstamo #"+id+" guardado correctamente.\n¿Querés abrir el comprobante Jasper para imprimir?",
                "Préstamo registrado",JOptionPane.YES_NO_OPTION,JOptionPane.INFORMATION_MESSAGE);
            if(imprimirAhora==JOptionPane.YES_OPTION)imprimir();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se registró el préstamo.\n"+ex.getMessage(),"Error de otorgamiento",JOptionPane.ERROR_MESSAGE);ex.printStackTrace();}
    }
    private int registrarPrestamo(Cliente c,Plan p)throws SQLException{
        try(Connection cn=new Conexion().Conectar()){
            exigirPruebas(cn);
            cn.setAutoCommit(false);
            try{
                // Bloqueo de cliente para serializar dos otorgamientos simultáneos del mismo cliente.
                try(PreparedStatement ps=cn.prepareStatement("SELECT id_cliente FROM cliente WHERE id_cliente=? FOR UPDATE")){
                    ps.setInt(1,c.id);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("El cliente ya no existe");}
                }
                // Revalidar que el plan no haya sido desactivado ni cambiado desde la simulación.
                String check="SELECT p.activo,v.id_version FROM plan_financiacion p JOIN plan_financiacion_version v ON v.id_plan=p.id_plan WHERE p.id_plan=? AND v.id_version=? AND v.numero_version=(SELECT MAX(z.numero_version) FROM plan_financiacion_version z WHERE z.id_plan=p.id_plan) FOR UPDATE";
                try(PreparedStatement ps=cn.prepareStatement(check)){
                    ps.setInt(1,p.id);ps.setInt(2,p.idVersion);
                    try(ResultSet rs=ps.executeQuery()){if(!rs.next()||rs.getInt(1)!=1)throw new SQLException("El plan fue modificado o desactivado. Volvé a cargar y simular.");}
                }
                int id;
                String sql="INSERT INTO prestamo (id_cliente,fechaInicio,totalpagar,monto,intereses,cantidad_cuotas,estado_prestamo,formapago,tipo_prestamo) VALUES (?,?,?,?,?,?,?,?,?)";
                try(PreparedStatement ps=cn.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,c.id);ps.setDate(2,java.sql.Date.valueOf(fechaSimulada));ps.setBigDecimal(3,montoTotal);ps.setBigDecimal(4,montoCapital);
                    ps.setBigDecimal(5,BigDecimal.ONE.add(p.tasa.divide(new BigDecimal("100"),8,RoundingMode.HALF_UP)));
                    ps.setInt(6,p.cuotas);ps.setString(7,"vigente");ps.setString(8,p.frecuencia.toLowerCase(java.util.Locale.ROOT));ps.setString(9,p.tipo);
                    if(ps.executeUpdate()!=1)throw new SQLException("No se insertó el préstamo");
                    try(ResultSet rs=ps.getGeneratedKeys()){if(!rs.next())throw new SQLException("No se obtuvo ID del préstamo");id=rs.getInt(1);}
                }
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cuota (id_prestamo,montocuota,fechapago,estado_cuota,numero_cuota,abonado,saldocuota,atraso) VALUES (?,?,?,'PENDIENTE',?,0,?,0)")){
                    for(Fila f:filas){ps.setInt(1,id);ps.setBigDecimal(2,f.importe);ps.setDate(3,java.sql.Date.valueOf(f.fecha));ps.setInt(4,f.numero);ps.setBigDecimal(5,f.importe);ps.addBatch();}
                    int[] resultado=ps.executeBatch();if(resultado.length!=filas.size())throw new SQLException("No se guardaron todas las cuotas");
                }
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO prestamo_condicion (id_prestamo,id_version,capital_original,tasa_aplicada,periodo_tasa,metodo_calculo,cantidad_cuotas,total_pactado) VALUES (?,?,?,?,?,?,?,?)")){
                    ps.setInt(1,id);ps.setInt(2,p.idVersion);ps.setBigDecimal(3,montoCapital);ps.setBigDecimal(4,p.tasa);ps.setString(5,p.periodo);
                    ps.setString(6,p.metodo);ps.setInt(7,p.cuotas);ps.setBigDecimal(8,montoTotal);
                    if(ps.executeUpdate()!=1)throw new SQLException("No se guardaron las condiciones históricas");
                }
                cn.commit();return id;
            }catch(Exception ex){cn.rollback();if(ex instanceof SQLException)throw (SQLException)ex;throw new SQLException("Se revirtió la operación: "+ex.getMessage(),ex);}
        }
    }

    /** Impresión Jasper de simulación o comprobante del préstamo registrado. */
    private void imprimir(){
        if(!simulacionVigente()){JOptionPane.showMessageDialog(this,"Primero simulá las cuotas para los datos seleccionados.");return;}
        try{
            URL recurso=getClass().getResource(prestamoGuardado>0?"/Reportes/ComprobantePrestamoV2.jrxml":"/Reportes/SimulacionPrestamoV2.jrxml");
            if(recurso==null)throw new IllegalStateException("Falta Reportes/SimulacionPrestamoV2.jrxml en src");
            Plan p=(Plan)planes.getSelectedItem();Cliente c=(Cliente)clientes.getSelectedItem();
            Map<String,Object> params=new HashMap<>();
            params.put("CLIENTE",c.toString());params.put("ID_PRESTAMO",String.valueOf(prestamoGuardado));params.put("PLAN",p.nombre+" (versión "+p.version+")");
            params.put("TASA",p.tasa.stripTrailingZeros().toPlainString()+"% total");
            params.put("CAPITAL",pesos.format(montoCapital));params.put("INTERESES",pesos.format(montoInteres));
            params.put("TOTAL",pesos.format(montoTotal));params.put("FECHA",fechaFmt.format(((java.util.Date)fecha.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate()));
            List<Map<String,?>> datos=new ArrayList<>();
            for(Fila f:filas){Map<String,Object> m=new HashMap<>();m.put("numero",String.valueOf(f.numero));m.put("vencimiento",fechaFmt.format(f.fecha));
                m.put("capital",pesos.format(f.capital));m.put("interes",pesos.format(f.interes));m.put("cuota",pesos.format(f.importe));m.put("saldo",pesos.format(f.saldo));datos.add(m);}
            // Reflection evita exigir la librería Jasper al compilar el panel. JasperReports debe estar en las Libraries de NetBeans.
            Class<?> compilador=Class.forName("net.sf.jasperreports.engine.JasperCompileManager");
            Object reporte=compilador.getMethod("compileReport",java.io.InputStream.class).invoke(null,recurso.openStream());
            Class<?> dsTipo=Class.forName("net.sf.jasperreports.engine.JRDataSource");
            Class<?> dsClase=Class.forName("net.sf.jasperreports.engine.data.JRMapCollectionDataSource");
            Object ds=dsClase.getConstructor(java.util.Collection.class).newInstance(datos);
            Class<?> reporteTipo=Class.forName("net.sf.jasperreports.engine.JasperReport");
            Object print=Class.forName("net.sf.jasperreports.engine.JasperFillManager")
                .getMethod("fillReport",reporteTipo,Map.class,dsTipo).invoke(null,reporte,params,ds);
            Class<?> printTipo=Class.forName("net.sf.jasperreports.engine.JasperPrint");
            Class.forName("net.sf.jasperreports.view.JasperViewer").getMethod("viewReport",printTipo,boolean.class).invoke(null,print,false);
        }catch(ClassNotFoundException ex){JOptionPane.showMessageDialog(this,"Agregá JasperReports a las librerías del proyecto.\n"+ex.getMessage(),"JasperReports",JOptionPane.WARNING_MESSAGE);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudo generar el reporte Jasper:\n"+ex.getMessage(),"Reporte",JOptionPane.ERROR_MESSAGE);ex.printStackTrace();}
    }
    private static class Cliente{final int id;final String nombre,apellido;Cliente(int i,String n,String a){id=i;nombre=n;apellido=a;}@Override public String toString(){return (apellido==null?"":apellido)+", "+(nombre==null?"":nombre)+"  (#"+id+")";}}
    private static class Plan{final int id,idVersion,version,cuotas;final String nombre,tipo,periodo,metodo,frecuencia;final BigDecimal tasa;
        Plan(int id,String nombre,String tipo,int idVersion,int version,BigDecimal tasa,String periodo,String metodo,String frecuencia,int cuotas){this.id=id;this.nombre=nombre;this.tipo=tipo;this.idVersion=idVersion;this.version=version;this.tasa=tasa;this.periodo=periodo;this.metodo=metodo;this.frecuencia=frecuencia;this.cuotas=cuotas;}
        @Override public String toString(){return nombre+"  ·  "+tasa.stripTrailingZeros().toPlainString()+"%  ·  "+cuotas+" cuotas";}}
    private static class Fila{final int numero;final LocalDate fecha;final BigDecimal capital,interes,importe,saldo;
        Fila(int n,LocalDate f,BigDecimal c,BigDecimal i,BigDecimal imp,BigDecimal s){numero=n;fecha=f;capital=c;interes=i;importe=imp;saldo=s;}}
    private static class Icono implements Icon{final String tipo;final Color color;final int size;
        Icono(String t,Color c,int s){tipo=t;color=c;size=s;}public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D a=(Graphics2D)g.create();a.translate(x,y);a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            a.setColor(color);a.setStroke(new BasicStroke(Math.max(1.5f,size/11f),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            int s=size;switch(tipo){
                case "search":a.drawOval(2,2,s*2/3,s*2/3);a.drawLine(s*2/3,s*2/3,s-2,s-2);break;
                case "user":a.drawOval(s/3,s/9,s/3,s/3);a.drawArc(s/6,s/2,s*2/3,s/2,0,180);break;
                case "wallet":a.drawRoundRect(1,s/4,s-3,s*2/3-2,3,3);a.drawLine(3,s/4,s-4,s/4);a.drawOval(s*2/3,s/2,2,2);break;
                case "percent":a.drawOval(2,2,s/4,s/4);a.drawOval(s*2/3,s*2/3,s/4,s/4);a.drawLine(s-3,3,3,s-3);break;
                case "calculator":a.drawRoundRect(2,1,s-5,s-3,2,2);a.drawLine(5,s/3,s-5,s/3);a.drawLine(5,s/2,s-5,s/2);a.drawLine(s/2,s/2,s/2,s-4);break;
                case "printer":a.drawRect(3,1,s-7,s/3);a.drawRoundRect(1,s/3,s-3,s/2,2,2);a.drawRect(4,s/2,s-9,s/2-2);break;
                case "calendar":a.drawRoundRect(2,3,s-5,s-6,2,2);a.drawLine(2,s/3,s-3,s/3);a.drawLine(s/3,1,s/3,5);a.drawLine(s*2/3,1,s*2/3,5);break;
                case "refresh":a.drawArc(2,2,s-5,s-5,45,290);a.drawLine(s-3,3,s-3,s/3);a.drawLine(s-3,3,s*2/3,3);break;
                default:a.drawOval(2,2,s-5,s-5);a.drawLine(s/2,4,s/2,s-5);
            }a.dispose();}
    }
}
