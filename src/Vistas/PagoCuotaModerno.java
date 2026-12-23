package Vistas;

import Modelo.Conexion;
import Servicio.PagoCuotaService;
import Vistas.componentes.*;
import java.awt.*;
import java.sql.*;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class PagoCuotaModerno extends JInternalFrame {
    private final Conexion conexion=new Conexion(); private final PagoCuotaService servicio=new PagoCuotaService();
    private final CampoRedondeado buscar=new CampoRedondeado("DNI, nombre o apellido...");
    private final DefaultTableModel modelo=new DefaultTableModel(new Object[]{"ID cuota","Cliente","DNI","Préstamo","Cuota","Vencimiento","Importe","Abonado","Saldo","Estado"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable tabla=new JTable(modelo); private final CampoRedondeado importe=new CampoRedondeado("Importe a abonar");
    private final JLabel seleccionado=TemaPrestamin.subtitulo("Seleccioná una cuota pendiente para registrar el cobro.");
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(new Locale("es","AR"));

    public PagoCuotaModerno(){super("Registrar pago de cuota",true,true,true,true); construir(); cargar("");}
    private void construir(){setSize(1180,700); JPanel raiz=new JPanel(new BorderLayout(0,18));raiz.setBackground(TemaPrestamin.FONDO);raiz.setBorder(BorderFactory.createEmptyBorder(22,24,24,24));
        JPanel cab=new JPanel(new BorderLayout());cab.setOpaque(false);JPanel tt=new JPanel();tt.setOpaque(false);tt.setLayout(new BoxLayout(tt,BoxLayout.Y_AXIS));tt.add(TemaPrestamin.titulo("Cobro de cuotas"));tt.add(TemaPrestamin.subtitulo("Buscá al cliente, elegí la cuota y confirmá el importe. El registro se realiza de forma transaccional."));cab.add(tt,BorderLayout.WEST);buscar.setPreferredSize(new Dimension(320,40));cab.add(buscar,BorderLayout.EAST);raiz.add(cab,BorderLayout.NORTH);
        PanelRedondeado card=new PanelRedondeado(new BorderLayout(0,12));card.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));TemaPrestamin.aplicarTabla(tabla); estilizarTabla();tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);card.add(TemaPrestamin.scrollTabla(tabla),BorderLayout.CENTER);
        JPanel pago=new JPanel(new BorderLayout(12,0));pago.setOpaque(false);pago.add(seleccionado,BorderLayout.CENTER);JPanel der=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,0));der.setOpaque(false);importe.setPreferredSize(new Dimension(190,40));BotonModerno btn=new BotonModerno("Registrar pago");btn.estiloVerde();btn.setPreferredSize(new Dimension(150,40));der.add(importe);der.add(btn);pago.add(der,BorderLayout.EAST);card.add(pago,BorderLayout.SOUTH);raiz.add(card,BorderLayout.CENTER);setContentPane(raiz);
        javax.swing.Timer demora=new javax.swing.Timer(280,e->cargar(buscar.getText().trim()));
        demora.setRepeats(false);
        buscar.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){demora.restart();}
            public void removeUpdate(DocumentEvent e){demora.restart();}
            public void changedUpdate(DocumentEvent e){demora.restart();}
        }); btn.addActionListener(e->pagar()); tabla.getSelectionModel().addListSelectionListener(e->actualizarSeleccion()); }
    private void cargar(String q){modelo.setRowCount(0);String like="%"+q+"%";String sql="SELECT cu.id_cuota,CONCAT(c.apellido,', ',c.nombre),c.dni,p.id_prestamo,cu.numero_cuota,cu.fechapago,cu.montocuota,COALESCE(cu.abonado,0),CASE WHEN COALESCE(cu.saldocuota,0)>0 THEN cu.saldocuota ELSE GREATEST(cu.montocuota-COALESCE(cu.abonado,0),0) END,cu.estado_cuota FROM cuota cu JOIN prestamo p ON p.id_prestamo=cu.id_prestamo JOIN cliente c ON c.id_cliente=p.id_cliente WHERE UPPER(cu.estado_cuota)<> 'PAGADA' AND (c.dni LIKE ? OR c.nombre LIKE ? OR c.apellido LIKE ?) ORDER BY cu.fechapago,c.apellido,c.nombre";try(Connection con=conexion.Conectar();PreparedStatement ps=con.prepareStatement(sql)){ps.setString(1,like);ps.setString(2,like);ps.setString(3,like);try(ResultSet rs=ps.executeQuery()){while(rs.next())modelo.addRow(new Object[]{rs.getInt(1),rs.getString(2),rs.getString(3),rs.getInt(4),rs.getInt(5),rs.getDate(6),rs.getDouble(7),rs.getDouble(8),rs.getDouble(9),rs.getString(10)});}}catch(Exception e){error("No se pudieron cargar las cuotas: "+e.getMessage());}}
    private void actualizarSeleccion(){int v=tabla.getSelectedRow();if(v<0){seleccionado.setText("Seleccioná una cuota pendiente para registrar el cobro.");return;}int r=tabla.convertRowIndexToModel(v);seleccionado.setText(modelo.getValueAt(r,1)+" · Cuota "+modelo.getValueAt(r,4)+" · Saldo "+moneda.format((Double)modelo.getValueAt(r,8)));importe.setText(String.valueOf(modelo.getValueAt(r,8)));}
    private void estilizarTabla(){
        JTableHeader h=tabla.getTableHeader();
        h.setDefaultRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col){
                JLabel l=(JLabel)super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                l.setOpaque(true);l.setBackground(new Color(30,78,151));l.setForeground(Color.WHITE);
                l.setHorizontalAlignment(SwingConstants.CENTER);l.setFont(new Font("Segoe UI",Font.BOLD,12));
                l.setBorder(BorderFactory.createEmptyBorder(0,5,0,5));return l;
            }
        });
        h.setPreferredSize(new Dimension(0,42));
        DefaultTableCellRenderer centro=new DefaultTableCellRenderer();centro.setHorizontalAlignment(SwingConstants.CENTER);
        for(int i=0;i<tabla.getColumnCount();i++)tabla.getColumnModel().getColumn(i).setCellRenderer(centro);
        tabla.setRowHeight(37);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(115);
    }
    private void pagar(){
        try{
            int v=tabla.getSelectedRow();
            if(v<0)throw new IllegalArgumentException("Seleccioná una cuota pendiente.");
            int r=tabla.convertRowIndexToModel(v);
            int id=(Integer)modelo.getValueAt(r,0);
            String texto=importe.getText().trim().replace("$", "").replace(" ", "");
            if(texto.contains(","))texto=texto.replace(".","").replace(",",".");
            double monto=Double.parseDouble(texto);
            if(!Double.isFinite(monto)||monto<=0)throw new IllegalArgumentException("Ingresá un importe mayor que cero.");
            double saldo=((Number)modelo.getValueAt(r,8)).doubleValue();
            if("PAGADA".equalsIgnoreCase(String.valueOf(modelo.getValueAt(r,9))))throw new IllegalArgumentException("Esta cuota ya está pagada.");
            String detalle="Cliente: "+modelo.getValueAt(r,1)+"\nPréstamo N°: "+modelo.getValueAt(r,3)+
                "  |  Cuota N°: "+modelo.getValueAt(r,4)+"\nVencimiento: "+modelo.getValueAt(r,5)+
                "\nSaldo de la cuota: "+moneda.format(saldo)+"\n\nIMPORTE A REGISTRAR: "+moneda.format(monto)+
                "\n\n¿Confirmás esta operación?";
            if(!DialogoModerno.confirmar(this,"Confirmar cobro",detalle))return;
            PagoCuotaService.ResultadoPago res=servicio.pagar(id,monto);
            DialogoModerno.info(this,"Cobro registrado", "El pago se guardó correctamente.\n\nCliente: "+modelo.getValueAt(r,1)+
                "\nImporte: "+moneda.format(monto)+"\nEstado: "+res.estado+
                "\nSaldo de cuota: "+moneda.format(res.saldoCuota)+"\nSaldo deudor: "+moneda.format(res.saldoDeudor));
            importe.setText("");cargar(buscar.getText().trim());
        }catch(NumberFormatException e){error("Ingresá un importe válido.");}
        catch(Exception e){error(e.getMessage()==null?"No se pudo registrar el cobro.":e.getMessage());}
    }
    private void error(String m){JOptionPane.showMessageDialog(this,m,"Prestamin",JOptionPane.ERROR_MESSAGE);}
}
