package VistaV2;

import ServicioV2.InformeFinancieroV2;
import ServicioV2.InformeFinancieroV2.*;
import java.awt.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.*;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.event.*;
import org.apache.poi.hssf.usermodel.*;
import org.apache.poi.ss.usermodel.*;

/** Informe auditable: snapshot único para pantalla y exportación. */
public class PanelGananciasV2 extends JPanel {
    private final JTextField desde=new JTextField(10),hasta=new JTextField(10),buscar=new JTextField(16);
    private final JComboBox<String> tipo=new JComboBox<>(new String[]{"TODOS","NORMAL","DIFERENCIADO","BIEN"});
    private final JComboBox<String> estado=new JComboBox<>(new String[]{"TODOS","VIGENTE","FINALIZADO","CANCELADO","ATRASADO","AL DIA","REVISAR"});
    private final JButton consultar=PremiumUIV2.boton("Consultar",PremiumUIV2.AZUL,"buscar"),excel=PremiumUIV2.boton("Exportar Excel",PremiumUIV2.VERDE,"excel");
    private final JLabel info=new JLabel("Consultá un período para ver los datos."), nota=new JLabel(" ");
    private final JLabel[] valores=new JLabel[8];
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private static final String[] TITULOS={"Cobros confirmados · cuota + mora","Capital recuperado estimado","Interés financiero estimado*","Mora cobrada","Comisiones pagadas","Desembolso real","Saldo contractual actual","Mora actual conocida"};
    private final DefaultTableModel cartera=modelo("Préstamo","Cliente / DNI","Tipo","Origen","Estado","Capital","Pactado","Saldo cuota","Mora actual","Cuotas vencidas","Capital recup.*","Interés*","Mora cobrada","Cobrado total","Comisiones","Revisar");
    private final DefaultTableModel caja=modelo("Mes","Cobros registrados","Anulaciones","Desembolsos","Comisiones pagadas","Flujo registrado","Cuota confirmada","Mora confirmada","Histórico (no caja)","Capital recup.*","Interés*","Margen conocido*");
    private final DefaultTableModel puntual=modelo("Préstamo","Cuota","Vencimiento","Importe","Abonado","Último pago","Puntualidad");
    private Foto foto;private boolean ocupado;
    private final JPanel grafico=new JPanel(new GridLayout(0,1,6,8));
    public PanelGananciasV2(){this(true);}
    PanelGananciasV2(boolean consultarDatos){
        setLayout(new BorderLayout(0,7));setBackground(PremiumUIV2.FONDO);
        setBorder(BorderFactory.createEmptyBorder(3,7,6,7));
        LocalDate hoy=LocalDate.now();desde.setText(hoy.withDayOfMonth(1).toString());hasta.setText(hoy.toString());
        JPanel top=new JPanel();top.setOpaque(false);top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        JPanel filtros=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.LEFT,8,4));filtros.setBackground(java.awt.Color.WHITE);
        filtros.add(new JLabel("Desde"));filtros.add(desde);filtros.add(new JLabel("Hasta"));filtros.add(hasta);filtros.add(new JLabel("Cliente / DNI / Nº"));filtros.add(buscar);
        filtros.add(new JLabel("Tipo"));filtros.add(tipo);filtros.add(new JLabel("Estado"));filtros.add(estado);filtros.add(consultar);filtros.add(excel);top.add(filtros);
        JPanel cards=new JPanel(new GridLayout(2,4,6,6));cards.setOpaque(false);
        for(int i=0;i<TITULOS.length;i++){
            JPanel card=new JPanel(new BorderLayout(0,3));card.setBackground(java.awt.Color.WHITE);card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PremiumUIV2.LINEA),BorderFactory.createEmptyBorder(8,10,8,10)));
            JLabel titulo=new JLabel("<html>"+TITULOS[i]+"</html>");titulo.setFont(PremiumUIV2.fuente(java.awt.Font.PLAIN,12));
            valores[i]=new JLabel("—");valores[i].setFont(PremiumUIV2.fuente(java.awt.Font.BOLD,19));valores[i].setForeground(i==0||i==3?PremiumUIV2.VERDE:PremiumUIV2.AZUL);
            card.add(titulo,BorderLayout.NORTH);card.add(valores[i],BorderLayout.CENTER);cards.add(card);
        }
        DisenoAdaptativoV2.columnas(cards,850,4,2,4,5);top.add(Box.createVerticalStrut(5));top.add(cards);add(top,BorderLayout.NORTH);
        JTabbedPane tabs=new JTabbedPane();
        tabs.addTab("Cartera y rentabilidad",tabla(cartera));tabs.addTab("Caja y evolución mensual",tabla(caja));JPanel vistaPuntual=new JPanel(new BorderLayout(0,6));vistaPuntual.add(tabla(puntual),BorderLayout.CENTER);vistaPuntual.add(grafico,BorderLayout.NORTH);tabs.addTab("Puntualidad de cuotas",vistaPuntual);add(tabs,BorderLayout.CENTER);
        JPanel pie=new JPanel(new GridLayout(0,1));pie.setOpaque(false);pie.add(info);pie.add(nota);
        pie.add(new JLabel("<html>*Interés proporcional, margen sobre comisiones pagadas. No representa utilidad neta: no incluye costos de bienes, gastos ni impuestos. Caja según movimientos; histórico excluido.</html>"));
        add(pie,BorderLayout.SOUTH);
        DocumentListener d=new DocumentListener(){public void insertUpdate(DocumentEvent e){invalidar();}public void removeUpdate(DocumentEvent e){invalidar();}public void changedUpdate(DocumentEvent e){invalidar();}};
        for(JTextField t:new JTextField[]{desde,hasta,buscar})t.getDocument().addDocumentListener(d);
        tipo.addActionListener(e->invalidar());estado.addActionListener(e->invalidar());consultar.addActionListener(e->cargar());buscar.addActionListener(e->cargar());excel.addActionListener(e->exportar());excel.setEnabled(false);
        DisenoAdaptativoV2.contenidoDesplazable(this,540);
        if(consultarDatos)cargar();
    }
    private static DefaultTableModel modelo(String... columnas){return new DefaultTableModel(columnas,0){
        public boolean isCellEditable(int r,int c){return false;}
        public Class<?> getColumnClass(int c){for(int i=0;i<getRowCount();i++){Object x=getValueAt(i,c);if(x!=null)return x.getClass();}return Object.class;}
    };}
    private JScrollPane tabla(DefaultTableModel m){
        JTable t=new JTable(m);t.setRowHeight(32);t.setAutoCreateRowSorter(true);t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for(int i=0;i<t.getColumnCount();i++)t.getColumnModel().getColumn(i).setPreferredWidth(i==1&&m==cartera?220:138);
        t.setDefaultRenderer(BigDecimal.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(t,v,s,f,r,c);setHorizontalAlignment(RIGHT);setText(v==null?"—":moneda.format(v));return this;}});
        return new JScrollPane(t);
    }
    private Filtro filtro(){return new Filtro(LocalDate.parse(desde.getText().trim()),LocalDate.parse(hasta.getText().trim()),String.valueOf(tipo.getSelectedItem()),String.valueOf(estado.getSelectedItem()),buscar.getText().trim());}
    private void invalidar(){excel.setEnabled(false);if(!ocupado)info.setText("Filtros modificados · consultá nuevamente antes de exportar.");}
    private void cargar(){
        if(ocupado)return;final Filtro f;
        try{f=filtro();}catch(Exception e){JOptionPane.showMessageDialog(this,"Fechas AAAA-MM-DD válidas y hasta hoy.");return;}
        ocupado=true;consultar.setEnabled(false);excel.setEnabled(false);info.setText("Calculando fotografía financiera...");
        for(JComponent c:new JComponent[]{desde,hasta,buscar,tipo,estado})c.setEnabled(false);
        new SwingWorker<Foto,Void>(){
            protected Foto doInBackground()throws Exception{return new InformeFinancieroV2().consultar(f);}
            protected void done(){
                ocupado=false;consultar.setEnabled(true);for(JComponent c:new JComponent[]{desde,hasta,buscar,tipo,estado})c.setEnabled(true);
                try{foto=get();mostrar(foto);excel.setEnabled(true);}catch(Exception e){foto=null;cartera.setRowCount(0);caja.setRowCount(0);puntual.setRowCount(0);for(JLabel l:valores)l.setText("—");info.setText("No se pudo consultar: "+(e.getCause()==null?e.getMessage():e.getCause().getMessage()));}
            }
        }.execute();
    }
    private Object[] fila(Prestamo x){Totales t=x.periodo;return new Object[]{x.id,x.cliente,x.tipo,x.origen,x.estado,x.capital,x.total,x.saldo,x.revisar?null:x.moraPendiente,x.vencidas,t.capitalRecuperado(),t.interes,t.mora,t.cobrado(),t.comision,x.revisar?"REVISAR":"—"};}
    private Object[] mes(java.time.YearMonth m,Totales t){return new Object[]{m.toString(),t.entrada,t.anulacion,t.desembolso,t.comision,t.flujoRegistrado(),t.cuota,t.mora,t.historico,t.capitalRecuperado(),t.interes,t.margenConocido()};}
    private Object[] cuota(Puntualidad q){return new Object[]{q.prestamo(),q.numero(),q.vencimiento().toString(),q.importe(),q.abonado(),q.ultimoPago()==null?"—":q.ultimoPago().toString(),q.estado()};}
    private BigDecimal[] metricas(Foto f){Totales t=f.totales();return new BigDecimal[]{t.cobrado(),t.capitalRecuperado(),t.interes,t.mora,t.comision,t.desembolso,f.saldo(),f.mora()};}
    private void mostrar(Foto f){
        BigDecimal[] nums=metricas(f);for(int i=0;i<nums.length;i++)valores[i].setText(moneda.format(nums[i]));
        cartera.setRowCount(0);caja.setRowCount(0);puntual.setRowCount(0);
        f.prestamos().forEach(x->cartera.addRow(fila(x)));f.meses().forEach((m,t)->caja.addRow(mes(m,t)));f.cuotas().forEach(q->puntual.addRow(cuota(q)));
        grafico.removeAll();Map<String,Long> conteos=conteos(f);
        for(var x:conteos.entrySet()){JProgressBar bar=new JProgressBar(0,Math.max(1,f.cuotas().size()));bar.setValue(x.getValue().intValue());bar.setStringPainted(true);bar.setString(x.getKey()+" · "+x.getValue());bar.setForeground(switch(x.getKey()){case "A TIEMPO"->PremiumUIV2.VERDE;case "VENCIDA"->new java.awt.Color(185,53,65);case "PAGADA TARDE"->new java.awt.Color(173,109,26);default->PremiumUIV2.AZUL;});grafico.add(bar);}
        grafico.revalidate();grafico.repaint();
        info.setText(f.prestamos().size()+" préstamos · Período "+f.filtro().desde()+" a "+f.filtro().hasta()+" · Cartera al "+f.corte());
        nota.setText("Por revisar: "+f.revisar()+" préstamos · Diferencia absoluta pago/aplicaciones global: "+moneda.format(f.diferenciaGlobal())+" · Mora conocida, no total si existen errores.");
    }
    private static Map<String,Long> conteos(Foto f){Map<String,Long> m=new LinkedHashMap<>();for(String s:java.util.List.of("A TIEMPO","PAGADA TARDE","VENCIDA","POR VENCER","REVISAR"))m.put(s,0L);for(var q:f.cuotas())m.merge(q.estado(),1L,Long::sum);return m;}
    private void exportar(){
        if(foto==null||!excel.isEnabled())return;final Foto f=foto;
        JFileChooser ch=new JFileChooser();ch.setSelectedFile(new File("Prestamin_Finanzas_"+f.filtro().desde()+"_"+f.filtro().hasta()+".xls"));
        if(ch.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File archivo=ch.getSelectedFile();if(!archivo.getName().toLowerCase(Locale.ROOT).endsWith(".xls"))archivo=new File(archivo.getPath()+".xls");
        if(archivo.exists()&&JOptionPane.showConfirmDialog(this,"¿Reemplazar archivo existente?","Exportar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        final File out=archivo;excel.setEnabled(false);new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws Exception{
                File tmp=File.createTempFile("prestamin-finanzas-",".xls",out.getAbsoluteFile().getParentFile());
                try(HSSFWorkbook wb=new HSSFWorkbook();OutputStream os=new FileOutputStream(tmp)){
                    CellStyle cab=wb.createCellStyle();org.apache.poi.ss.usermodel.Font ft=wb.createFont();ft.setBold(true);ft.setColor(IndexedColors.WHITE.getIndex());cab.setFont(ft);cab.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());cab.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                    CellStyle dinero=wb.createCellStyle();dinero.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
                    java.util.List<Object[]> resumen=new ArrayList<>();resumen.add(new Object[]{"Período",f.filtro().desde()+" / "+f.filtro().hasta()});resumen.add(new Object[]{"Filtros",f.filtro().tipo()+" / "+f.filtro().estado()+" / "+f.filtro().busqueda()});resumen.add(new Object[]{"Cartera al",f.corte().toString()});
                    BigDecimal[] nums=metricas(f);for(int i=0;i<nums.length;i++)resumen.add(new Object[]{TITULOS[i],nums[i]});
                    resumen.add(new Object[]{"Margen conocido (no utilidad neta)",f.totales().margenConocido()});resumen.add(new Object[]{"Flujo registrado",f.totales().flujoRegistrado()});resumen.add(new Object[]{"Histórico (no caja)",f.totales().historico});resumen.add(new Object[]{"Préstamos a revisar",f.revisar()});resumen.add(new Object[]{"Diferencia pago/aplicaciones global",f.diferenciaGlobal()});
                    resumen.add(new Object[]{"Nota","No incluye costos de bienes, gastos ni impuestos. Cobros confirmados excluyen anulados e históricos; caja conserva reversión en fecha real."});
                    hoja(wb,"Resumen ejecutivo",new String[]{"Indicador","Valor"},resumen,cab,dinero);
                    hoja(wb,"Cartera",columnas(cartera),f.prestamos().stream().map(x->fila(x)).toList(),cab,dinero);
                    hoja(wb,"Evolución mensual",columnas(caja),f.meses().entrySet().stream().map(x->mes(x.getKey(),x.getValue())).toList(),cab,dinero);
                    hoja(wb,"Puntualidad",columnas(puntual),f.cuotas().stream().map(q->cuota(q)).toList(),cab,dinero);
                    hoja(wb,"Resumen puntualidad",new String[]{"Situación","Cantidad"},conteos(f).entrySet().stream().map(x->new Object[]{x.getKey(),x.getValue()}).toList(),cab,dinero);
                    wb.write(os);
                }catch(Exception e){tmp.delete();throw e;}
                java.nio.file.Files.move(tmp.toPath(),out.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);return null;
            }
            protected void done(){try{excel.setEnabled(foto==f&&f.filtro().equals(filtro()));}catch(Exception ignored){excel.setEnabled(false);}try{get();JOptionPane.showMessageDialog(PanelGananciasV2.this,"Informe exportado: "+out.getName());}catch(Exception e){JOptionPane.showMessageDialog(PanelGananciasV2.this,"No se exportó: "+e.getMessage());}}
        }.execute();
    }
    private static String[] columnas(DefaultTableModel m){String[] a=new String[m.getColumnCount()];for(int i=0;i<a.length;i++)a[i]=m.getColumnName(i);return a;}
    static void hoja(HSSFWorkbook wb,String nombre,String[] cols,java.util.List<Object[]> filas,CellStyle cab,CellStyle moneda){
        if(filas.size()>65535)throw new IllegalArgumentException("El formato XLS admite hasta 65.535 filas de datos por hoja.");
        Sheet s=wb.createSheet(nombre);Row h=s.createRow(0);for(int i=0;i<cols.length;i++){Cell c=h.createCell(i);c.setCellValue(cols[i]);c.setCellStyle(cab);s.setColumnWidth(i,(nombre.equals("Resumen ejecutivo")?46:22)*256);}
        int i=1;for(Object[] v:filas){Row r=s.createRow(i++);for(int j=0;j<v.length;j++){Cell c=r.createCell(j);if(v[j] instanceof Number n){c.setCellValue(n.doubleValue());if(n instanceof BigDecimal)c.setCellStyle(moneda);}else c.setCellValue(v[j]==null?"REVISAR":v[j].toString());}}
        s.createFreezePane(0,1);if(!filas.isEmpty())s.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0,filas.size(),0,cols.length-1));
    }
}
