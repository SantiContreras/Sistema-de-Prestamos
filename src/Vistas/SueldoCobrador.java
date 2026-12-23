package Vistas;

import Modelo.Conexion;
import java.awt.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.*;

/** Liquidación semanal de cobranzas; consulta los pagos registrados sin modificarlos. */
public class SueldoCobrador extends JInternalFrame {
    private final JTextField cobrador = new JTextField(18);
    private final JTextField porcentaje = new JTextField("8",6);
    private final JTextField combustible = new JTextField("0",9);
    private final JTextField otros = new JTextField("0",9);
    private final com.toedter.calendar.JDateChooser desde = new com.toedter.calendar.JDateChooser();
    private final com.toedter.calendar.JDateChooser hasta = new com.toedter.calendar.JDateChooser();
    private final DefaultTableModel modelo = new DefaultTableModel(new String[]{"CLIENTE ID","CUOTA ID","N° CUOTA","FECHA","COBRADO"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel total = new JLabel("$ 0");
    private final JLabel comision = new JLabel("$ 0");
    private final JLabel neto = new JLabel("$ 0");
    private final JLabel resultado = new JLabel("Sin calcular");
    private double totalCalculado, comisionCalculada, combustibleCalculado, otrosCalculados;
    private final DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public SueldoCobrador(){
        super("Liquidación de cobrador",true,true,true,true);
        setSize(1060,720);
        setLayout(new BorderLayout(0,14));
        getContentPane().setBackground(new Color(245,248,253));
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);header.setBorder(BorderFactory.createEmptyBorder(18,22,0,22));
        JLabel titulo=new JLabel("▣  Liquidación semanal de cobrador");titulo.setFont(new Font("Segoe UI",Font.BOLD,23));titulo.setForeground(new Color(25,45,75));
        header.add(titulo,BorderLayout.NORTH);
        JLabel sub=new JLabel("Calculá recaudación, comisión y gastos; imprimí el detalle de la semana.");sub.setForeground(new Color(90,107,128));header.add(sub,BorderLayout.SOUTH);add(header,BorderLayout.NORTH);
        JPanel centro=new JPanel(new BorderLayout(0,14));centro.setOpaque(false);centro.setBorder(BorderFactory.createEmptyBorder(0,22,0,22));add(centro,BorderLayout.CENTER);
        JPanel filtros=new JPanel(new GridLayout(2,5,12,6));filtros.setBackground(Color.WHITE);filtros.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(219,228,240)),BorderFactory.createEmptyBorder(14,16,14,16)));
        for(String txt:new String[]{"Cobrador","Desde","Hasta","Comisión (%)","Nafta ($)"})filtros.add(etiqueta(txt));
        filtros.add(cobrador);filtros.add(desde);filtros.add(hasta);filtros.add(porcentaje);filtros.add(combustible);
        JPanel filtrosWrap=new JPanel(new BorderLayout(0,8));filtrosWrap.setOpaque(false);filtrosWrap.add(filtros,BorderLayout.CENTER);
        JPanel extra=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,4));extra.setOpaque(false);extra.add(etiqueta("Otros gastos ($)"));extra.add(otros);
        JButton calcular=boton("Calcular semana");JButton imprimir=boton("Imprimir liquidación");extra.add(calcular);extra.add(imprimir);filtrosWrap.add(extra,BorderLayout.SOUTH);centro.add(filtrosWrap,BorderLayout.NORTH);
        tabla.setRowHeight(34);tabla.setFont(new Font("Segoe UI",Font.PLAIN,12));tabla.setSelectionBackground(new Color(215,232,255));
        tabla.getTableHeader().setBackground(new Color(30,78,145));tabla.getTableHeader().setForeground(Color.WHITE);tabla.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));tabla.getTableHeader().setPreferredSize(new Dimension(0,38));
        DefaultTableCellRenderer renderer=new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,selected,focus,row,col);setHorizontalAlignment(CENTER);if(!selected)setBackground(row%2==0?Color.WHITE:new Color(240,246,255));return this;}};
        for(int i=0;i<tabla.getColumnCount();i++)tabla.getColumnModel().getColumn(i).setCellRenderer(renderer);
        centro.add(new JScrollPane(tabla),BorderLayout.CENTER);
        JPanel pie=new JPanel(new BorderLayout(0,12));pie.setOpaque(false);pie.setBorder(BorderFactory.createEmptyBorder(0,22,20,22));
        JPanel tarjetas=new JPanel(new GridLayout(1,3,12,0));tarjetas.setOpaque(false);tarjetas.add(tarjeta("TOTAL COBRADO",total));tarjetas.add(tarjeta("COMISIÓN COBRADOR",comision));tarjetas.add(tarjeta("NETO DESPUÉS DE GASTOS",neto));pie.add(tarjetas,BorderLayout.CENTER);
        resultado.setForeground(new Color(90,107,128));pie.add(resultado,BorderLayout.SOUTH);add(pie,BorderLayout.SOUTH);
        LocalDate hoy=LocalDate.now();desde.setDate(java.sql.Date.valueOf(hoy.minusDays(6)));hasta.setDate(java.sql.Date.valueOf(hoy));
        calcular.addActionListener(e->calcular());imprimir.addActionListener(e->imprimir());
    }
    private JLabel etiqueta(String s){JLabel l=new JLabel(s);l.setFont(new Font("Segoe UI",Font.BOLD,12));l.setForeground(new Color(55,77,103));return l;}
    private JButton boton(String s){JButton b=new JButton(s);b.setBackground(new Color(38,99,214));b.setForeground(Color.WHITE);b.setFont(new Font("Segoe UI",Font.BOLD,12));b.setFocusPainted(false);return b;}
    private JPanel tarjeta(String titulo,JLabel valor){JPanel p=new JPanel(new BorderLayout(0,7));p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(219,228,240)),BorderFactory.createEmptyBorder(12,15,12,15)));p.add(etiqueta(titulo),BorderLayout.NORTH);valor.setFont(new Font("Segoe UI",Font.BOLD,20));valor.setForeground(new Color(28,55,92));p.add(valor,BorderLayout.CENTER);return p;}
    private String dinero(double v){return java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("es","AR")).format(v);}
    private double valor(JTextField f,String nombre){try{double d=Double.parseDouble(f.getText().trim().replace(",","."));if(!Double.isFinite(d)||d<0)throw new Exception();return d;}catch(Exception e){throw new IllegalArgumentException("Ingresá un valor válido para "+nombre);}}
    private void calcular(){
        try{
            if(desde.getDate()==null||hasta.getDate()==null)throw new IllegalArgumentException("Elegí ambas fechas.");
            LocalDate ini=new java.sql.Date(desde.getDate().getTime()).toLocalDate();LocalDate fin=new java.sql.Date(hasta.getDate().getTime()).toLocalDate();
            if(fin.isBefore(ini))throw new IllegalArgumentException("La fecha Hasta debe ser posterior a Desde.");
            double pct=valor(porcentaje,"comisión");if(pct>100)throw new IllegalArgumentException("La comisión no puede superar el 100%.");
            combustibleCalculado=valor(combustible,"nafta");otrosCalculados=valor(otros,"otros gastos");
            modelo.setRowCount(0);totalCalculado=0;
            String sql="SELECT idcliente,idcuota,nrocuota,fechapago,abonado FROM pagos WHERE fechapago >= ? AND fechapago < ? ORDER BY fechapago,idcliente";
            try(Connection c=new Conexion().Conectar();PreparedStatement ps=c.prepareStatement(sql)){
                ps.setString(1,ini.toString());ps.setString(2,fin.plusDays(1).toString());
                try(ResultSet rs=ps.executeQuery()){while(rs.next()){
                    double importe=rs.getDouble("abonado");totalCalculado+=importe;
                    modelo.addRow(new Object[]{rs.getInt("idcliente"),rs.getInt("idcuota"),rs.getInt("nrocuota"),rs.getString("fechapago"),dinero(importe)});
                }}
            }
            comisionCalculada=totalCalculado*pct/100.0;
            total.setText(dinero(totalCalculado));comision.setText(dinero(comisionCalculada));
            neto.setText(dinero(totalCalculado-comisionCalculada-combustibleCalculado-otrosCalculados));
            resultado.setText("Período: "+ini.format(formato)+" al "+fin.format(formato)+"  ·  "+modelo.getRowCount()+" pagos  ·  Nafta: "+dinero(combustibleCalculado)+"  ·  Otros gastos: "+dinero(otrosCalculados));
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se pudo calcular",JOptionPane.WARNING_MESSAGE);}
    }
    private void imprimir(){
        if(modelo.getRowCount()==0){JOptionPane.showMessageDialog(this,"Primero calculá una semana con pagos.");return;}
        try{tabla.print(JTable.PrintMode.FIT_WIDTH,new java.text.MessageFormat("Prestamin | Cobrador: "+cobrador.getText()+" | "+resultado.getText()),new java.text.MessageFormat("Cobrado: "+total.getText()+" | Comisión: "+comision.getText()+" | Neto: "+neto.getText()+" | Página {0}"));}
        catch(java.awt.print.PrinterException e){JOptionPane.showMessageDialog(this,"Error de impresión: "+e.getMessage());}
    }
}
