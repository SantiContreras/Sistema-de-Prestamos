package VistaV2;

import DaoV2.PrestamoConsultaDaoV2;
import DaoV2.PrestamoConsultaDaoV2.PrestamoFila;
import ServicioV2.ReporteOtorgamientoV2;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Listado de lectura de prestamos existentes. */
public class PanelListaPrestamosV2 extends JPanel {
    private final PrestamoConsultaDaoV2 dao=new PrestamoConsultaDaoV2();
    private final JTextField buscar=new JTextField();
    private final JComboBox<String> filtroEstado=new JComboBox<>(new String[]{"Todos", "Vigentes", "Finalizados"});
    private final JButton constancia=PrestaminEstiloV2.boton("Imprimir cancelación",PrestaminEstiloV2.AZUL);
    private final JLabel estado=new JLabel("Cargando...");
    private final DefaultTableModel modelo=new DefaultTableModel(new Object[]{"ID","Cliente","Tipo","Bien / concepto","Estado","Frecuencia","Cuotas","Capital","Total","Saldo"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable tabla=new JTable(modelo);
    private final JButton imprimir=PrestaminEstiloV2.boton("Imprimir comprobante", PrestaminEstiloV2.AZUL);
    private boolean imprimiendo=false;
    public PanelListaPrestamosV2() { this(true); }
    PanelListaPrestamosV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0,12));setBackground(PrestaminEstiloV2.FONDO);
        setBorder(new EmptyBorder(12,18,16,18));
        JPanel filtros=PrestaminEstiloV2.tarjeta(new BorderLayout(12,0));
        JLabel titulo=PrestaminEstiloV2.titulo("Buscar préstamo");filtros.add(titulo,BorderLayout.WEST);
        PrestaminEstiloV2.campo(buscar);buscar.setToolTipText("Número, cliente, tipo de préstamo o bien financiado");
        filtros.add(buscar,BorderLayout.CENTER);
        JButton boton=PrestaminEstiloV2.boton("⌕  Buscar / actualizar",PrestaminEstiloV2.AZUL);
        boton.addActionListener(e->cargar());filtros.add(boton,BorderLayout.EAST);
        buscar.addActionListener(e->cargar());
        JPanel arriba=new JPanel(new BorderLayout(0,6));arriba.setOpaque(false);arriba.add(filtros,BorderLayout.NORTH);
        JPanel estadoFiltro=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));estadoFiltro.setOpaque(false);
        estadoFiltro.add(new JLabel("Mostrar:"));estadoFiltro.add(filtroEstado);filtroEstado.addActionListener(e->cargar());
        arriba.add(estadoFiltro,BorderLayout.SOUTH);add(arriba,BorderLayout.NORTH);
        JPanel contenido=PrestaminEstiloV2.tarjeta(new BorderLayout(0,10));
        JPanel encabezado=new JPanel(new BorderLayout(10,0));
        encabezado.setOpaque(false);
        encabezado.add(PrestaminEstiloV2.titulo("Cartera de préstamos"),BorderLayout.WEST);
        imprimir.setEnabled(false);
        imprimir.setToolTipText("Seleccioná un préstamo para visualizar o reimprimir su comprobante");
        imprimir.addActionListener(e->imprimirSeleccionado());
        JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));acciones.setOpaque(false);
        acciones.add(constancia);acciones.add(imprimir);encabezado.add(acciones,BorderLayout.EAST);
        constancia.setEnabled(false);constancia.addActionListener(e->imprimirCancelacion());
        contenido.add(encabezado,BorderLayout.NORTH);
        PrestaminEstiloV2.tabla(tabla);tabla.setAutoCreateRowSorter(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        int[] anchos = {48, 150, 100, 195, 90, 95, 65, 130, 130, 130};
        for (int i = 0; i < anchos.length && i < tabla.getColumnCount(); i++)
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(30);
        tabla.getSelectionModel().addListSelectionListener(e->{
            if(!e.getValueIsAdjusting()) actualizarBotonImprimir();
        });
        tabla.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){
                if(e.getClickCount()==2 && SwingUtilities.isLeftMouseButton(e)) imprimirSeleccionado();
            }
        });
        JScrollPane scroll=new JScrollPane(tabla);scroll.setBorder(BorderFactory.createLineBorder(PrestaminEstiloV2.BORDE));
        contenido.add(scroll,BorderLayout.CENTER);add(contenido,BorderLayout.CENTER);
        estado.setForeground(PrestaminEstiloV2.OSCURO);estado.setFont(new Font("Segoe UI",Font.BOLD,12));
        add(estado,BorderLayout.SOUTH);if(consultarDatos)cargar();
    }
    private void actualizarBotonImprimir(){
        imprimir.setEnabled(!imprimiendo && tabla.getSelectedRow()>=0);
        int v=tabla.getSelectedRow();constancia.setEnabled(!imprimiendo && v>=0 && "FINALIZADO".equalsIgnoreCase(String.valueOf(modelo.getValueAt(tabla.convertRowIndexToModel(v),4))));
    }

    private void imprimirCancelacion(){
        int v=tabla.getSelectedRow();if(v<0)return;
        int m=tabla.convertRowIndexToModel(v);int id=((Number)modelo.getValueAt(m,0)).intValue();
        try {
            if(!new ServicioV2.CierreCreditoServiceV2().estaFinalizado(id))throw new java.sql.SQLException("El préstamo ya no figura finalizado. Actualizá el listado.");
            JasperPrint jp=new ServicioV2.ReporteCancelacionCreditoV2().generar(id);
            VisorReportePremiumV2.mostrar(jp,false);
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Constancia de cancelación",JOptionPane.ERROR_MESSAGE);}
    }

    private void imprimirSeleccionado(){
        if(imprimiendo) return;
        int filaVista=tabla.getSelectedRow();
        if(filaVista<0){
            JOptionPane.showMessageDialog(this,"Seleccioná un préstamo de la lista.","Imprimir comprobante",JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int filaModelo=tabla.convertRowIndexToModel(filaVista);
        final int idPrestamo;
        try{
            idPrestamo=((Number)modelo.getValueAt(filaModelo,0)).intValue();
            if(idPrestamo<=0) throw new IllegalArgumentException("ID de préstamo inválido");
        }catch(Exception ex){
            JOptionPane.showMessageDialog(this,"No se pudo identificar el préstamo: "+ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);
            return;
        }
        imprimiendo=true;
        actualizarBotonImprimir();
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        estado.setText("Generando comprobante del préstamo N.º "+idPrestamo+"...");
        new SwingWorker<JasperPrint,Void>(){
            @Override protected JasperPrint doInBackground() throws Exception{
                return new ReporteOtorgamientoV2().generarReporte(idPrestamo);
            }
            @Override protected void done(){
                imprimiendo=false;
                setCursor(Cursor.getDefaultCursor());
                actualizarBotonImprimir();
                try{
                    JasperPrint reporte=get();
                    estado.setText("Comprobante del préstamo N.º "+idPrestamo+" generado correctamente.");
                    VisorReportePremiumV2.mostrar(reporte,false);
                }catch(Exception ex){
                    Throwable causa=ex.getCause()!=null?ex.getCause():ex;
                    estado.setText("Error al generar el comprobante del préstamo N.º "+idPrestamo);
                    JOptionPane.showMessageDialog(PanelListaPrestamosV2.this,
                        "No se pudo generar el comprobante del préstamo N.º "+idPrestamo+":\n"+causa.getMessage(),
                        "Prestamin V2",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void cargar(){
        if(imprimiendo) return;
        try{modelo.setRowCount(0);actualizarBotonImprimir();int n=0;for(PrestamoFila p:dao.listar(buscar.getText())){
            if("Vigentes".equals(filtroEstado.getSelectedItem()) && !"VIGENTE".equalsIgnoreCase(p.estado))continue;
            if("Finalizados".equals(filtroEstado.getSelectedItem()) && !"FINALIZADO".equalsIgnoreCase(p.estado))continue;
            modelo.addRow(new Object[]{p.id,p.cliente,p.tipo,p.bien == null ? "—" : p.bien,p.estado,p.frecuencia,p.cuotas,money(p.capital),money(p.total),money(p.saldo)});n++;}
            actualizarBotonImprimir();
            estado.setText(n+" prestamos encontrados (maximo 500). Saldo conciliado con pagos confirmados.");
        }catch(Exception e){estado.setText("Error: "+e.getMessage());JOptionPane.showMessageDialog(this,e.getMessage(),"Listado V2",JOptionPane.ERROR_MESSAGE);}
    }
    private static String money(BigDecimal n){return NumberFormat.getCurrencyInstance(new Locale("es","AR")).format(n==null?BigDecimal.ZERO:n);}
}
