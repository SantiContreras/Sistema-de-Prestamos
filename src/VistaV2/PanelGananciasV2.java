package VistaV2;

import ServicioV2.InformeFinancieroV2;
import ServicioV2.InformeFinancieroV2.*;
import java.awt.*;
import java.awt.Color;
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
    private final JLabel[] valores=new JLabel[11];
    private final JLabel[] rentValores=new JLabel[4];
    private final JLabel corteCartera=new JLabel("Cartera al día de consulta"),periodoActual=new JLabel("Período consultado");
    private final JComboBox<String> preset=new JComboBox<>(new String[]{"Hoy","Esta semana","Este mes","Este año","Personalizado"});
    private JButton calendarioDesde,calendarioHasta;
    private boolean ajustandoFechas;
    private final JTabbedPane tabs=new JTabbedPane();
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private static final String[] TITULOS={"Cobros confirmados · cuota + mora","Capital recuperado estimado","Interés financiero estimado*","Mora cobrada","Comisiones pagadas","Desembolso real","Saldo contractual actual","Mora actual conocida","Flujo de caja registrado","Cuotas vencidas","Préstamos a revisar"};
    private final DefaultTableModel cartera=modelo("Préstamo","Cliente / DNI","Estado","Saldo contractual","Mora actual","Cuotas vencidas","Revisión","Tipo","Origen","Capital","Pactado");
    private final DefaultTableModel rentabilidad=modelo("Préstamo","Cliente / DNI","Capital recuperado*","Interés estimado*","Mora cobrada","Comisiones pagadas","Margen conocido*","Cobrado total","Revisión");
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
        JPanel fechas=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.LEFT,6,3));fechas.setBackground(Color.WHITE);
        fechas.add(new JLabel("Período de movimientos"));preset.setSelectedItem("Este mes");fechas.add(preset);
        fechas.add(new JLabel("Desde"));fechas.add(desde);calendarioDesde=botonFecha(desde);fechas.add(calendarioDesde);
        fechas.add(new JLabel("Hasta"));fechas.add(hasta);calendarioHasta=botonFecha(hasta);fechas.add(calendarioHasta);
        fechas.add(new JLabel("Solo resumen y rentabilidad"));
        JPanel filtros=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.LEFT,8,3));filtros.setBackground(Color.WHITE);
        filtros.add(new JLabel("Cliente / DNI / Nº"));filtros.add(buscar);filtros.add(new JLabel("Tipo"));filtros.add(tipo);filtros.add(new JLabel("Estado actual"));filtros.add(estado);filtros.add(consultar);filtros.add(excel);
        top.add(fechas);top.add(Box.createVerticalStrut(4));top.add(filtros);add(top,BorderLayout.NORTH);
        for(int i=0;i<valores.length;i++)valores[i]=valor(i==0||i==3?PremiumUIV2.VERDE:PremiumUIV2.AZUL);
        for(int i=0;i<rentValores.length;i++)rentValores[i]=valor(i==3?PremiumUIV2.VERDE:PremiumUIV2.AZUL);
        JPanel resumen=seccion(periodoActual,tarjetas(new int[]{0,8,3,5,4,1},3),tabla(caja));
        JPanel carteraActual=seccion(corteCartera,tarjetas(new int[]{6,7,9,10},4),tabla(cartera));
        JPanel rentaCards=new JPanel(new GridLayout(1,4,7,7));rentaCards.setOpaque(false);
        String[] rt={"Interés financiero estimado","Mora cobrada","Comisiones pagadas","Margen conocido · no utilidad neta"};
        for(int i=0;i<rt.length;i++)rentaCards.add(card(rt[i],rentValores[i]));
        DisenoAdaptativoV2.columnas(rentaCards,800,4,2,2,7);
        JPanel renta=seccion(new JLabel("Rentabilidad del período · estimación proporcional, no utilidad neta"),rentaCards,tabla(rentabilidad));
        JPanel vistaPuntual=new JPanel(new BorderLayout(0,6));vistaPuntual.add(tabla(puntual),BorderLayout.CENTER);vistaPuntual.add(grafico,BorderLayout.NORTH);
        tabs.addTab("Resumen del período",resumen);tabs.addTab("Cartera actual",carteraActual);tabs.addTab("Rentabilidad estimada",renta);tabs.addTab("Puntualidad",vistaPuntual);add(tabs,BorderLayout.CENTER);
        JPanel pie=new JPanel(new GridLayout(0,1));pie.setOpaque(false);pie.add(info);pie.add(nota);
        pie.add(new JLabel("<html>*Estimaciones proporcionales; no incluyen costos de bienes, gastos ni impuestos. Caja registrada excluye históricos.</html>"));
        add(pie,BorderLayout.SOUTH);
        DocumentListener d=new DocumentListener(){public void insertUpdate(DocumentEvent e){cambioFecha();}public void removeUpdate(DocumentEvent e){cambioFecha();}public void changedUpdate(DocumentEvent e){cambioFecha();}};
        for(JTextField t:new JTextField[]{desde,hasta})t.getDocument().addDocumentListener(d);
        buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){invalidar();}public void removeUpdate(DocumentEvent e){invalidar();}public void changedUpdate(DocumentEvent e){invalidar();}});
        preset.addActionListener(e->{if(!ajustandoFechas)aplicarPeriodo();});tabs.addChangeListener(e->habilitarFechas());
        tipo.addActionListener(e->invalidar());estado.addActionListener(e->invalidar());consultar.addActionListener(e->cargar());buscar.addActionListener(e->cargar());excel.addActionListener(e->exportar());excel.setEnabled(false);
        DisenoAdaptativoV2.contenidoDesplazable(this,510);
        habilitarFechas();if(consultarDatos)cargar();
    }
    private JLabel valor(Color c){JLabel l=new JLabel("—");l.setFont(PremiumUIV2.fuente(java.awt.Font.BOLD,20));l.setForeground(c);return l;}
    private JPanel card(String titulo,JLabel valor){
        JPanel card=new JPanel(new BorderLayout(0,4));card.setBackground(Color.WHITE);card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PremiumUIV2.LINEA,1,true),BorderFactory.createEmptyBorder(8,10,8,10)));
        JLabel t=new JLabel("<html>"+titulo+"</html>");t.setFont(PremiumUIV2.fuente(java.awt.Font.PLAIN,12));card.add(t,BorderLayout.NORTH);card.add(valor,BorderLayout.CENTER);return card;
    }
    private JPanel tarjetas(int[] ids,int cols){
        JPanel p=new JPanel(new GridLayout(0,cols,7,7));p.setOpaque(false);for(int i:ids)p.add(card(TITULOS[i],valores[i]));
        DisenoAdaptativoV2.columnas(p,800,cols,2,(ids.length+1)/2,7);return p;
    }
    private JPanel seccion(JLabel l,JPanel cards,JScrollPane tabla){
        JPanel p=new JPanel(new BorderLayout(0,7));p.setOpaque(false);p.setBorder(BorderFactory.createEmptyBorder(9,5,5,5));JPanel h=new JPanel(new BorderLayout(0,6));h.setOpaque(false);l.setFont(PremiumUIV2.fuente(java.awt.Font.BOLD,13));h.add(l,BorderLayout.NORTH);h.add(cards,BorderLayout.CENTER);p.add(h,BorderLayout.NORTH);p.add(tabla,BorderLayout.CENTER);return p;
    }
    private JButton botonFecha(JTextField t){
        JButton b=PremiumUIV2.boton("Fecha",PremiumUIV2.AZUL,"calendario");b.addActionListener(e->{LocalDate base;try{base=LocalDate.parse(t.getText());}catch(Exception ex){base=LocalDate.now();}LocalDate f=CalendarioFechaV2.seleccionar(this,base);if(f!=null)t.setText(f.toString());});return b;
    }
    static LocalDate inicioPeriodo(String periodo,LocalDate hoy){return switch(periodo){case "Hoy"->hoy;case "Esta semana"->ServicioV2.AgendaCuotasV2.inicioSemana(hoy);case "Este mes"->hoy.withDayOfMonth(1);case "Este año"->hoy.withDayOfYear(1);default->hoy;};}
    private void aplicarPeriodo(){String s=String.valueOf(preset.getSelectedItem());if("Personalizado".equals(s))return;ajustandoFechas=true;try{LocalDate hoy=LocalDate.now();desde.setText(inicioPeriodo(s,hoy).toString());hasta.setText(hoy.toString());}finally{ajustandoFechas=false;}invalidar();cargar();}
    private void cambioFecha(){if(!ajustandoFechas){ajustandoFechas=true;try{preset.setSelectedItem("Personalizado");}finally{ajustandoFechas=false;}}invalidar();}
    private void habilitarFechas(){boolean aplica=tabs.getSelectedIndex()==0||tabs.getSelectedIndex()==2;for(JComponent c:new JComponent[]{preset,desde,hasta,calendarioDesde,calendarioHasta})c.setEnabled(!ocupado&&aplica);}
    private static DefaultTableModel modelo(String... columnas){return new DefaultTableModel(columnas,0){
        public boolean isCellEditable(int r,int c){return false;}
        public Class<?> getColumnClass(int c){for(int i=0;i<getRowCount();i++){Object x=getValueAt(i,c);if(x!=null)return x.getClass();}return Object.class;}
    };}
    private JScrollPane tabla(DefaultTableModel m){
        JTable t=new JTable(m);t.setRowHeight(32);t.setAutoCreateRowSorter(true);t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for(int i=0;i<t.getColumnCount();i++)t.getColumnModel().getColumn(i).setPreferredWidth(i==1&&(m==cartera||m==rentabilidad)?190:i==0?85:m==cartera&&i==6?235:133);
        DefaultTableCellRenderer texto=new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(t,v,s,f,r,c);setBorder(BorderFactory.createEmptyBorder(0,8,0,8));setHorizontalAlignment(v instanceof Number?RIGHT:LEFT);if(v==null)setText("REVISAR");return this;}};
        t.setDefaultRenderer(Object.class,texto);t.setDefaultRenderer(Integer.class,texto);
        t.setDefaultRenderer(BigDecimal.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(t,v,s,f,r,c);setHorizontalAlignment(RIGHT);setBorder(BorderFactory.createEmptyBorder(0,8,0,8));setText(v==null?"REVISAR":moneda.format(v));return this;}});
        JScrollPane sp=new JScrollPane(t);sp.setPreferredSize(new Dimension(0,165));return sp;
    }
    private Filtro filtro(){return new Filtro(LocalDate.parse(desde.getText().trim()),LocalDate.parse(hasta.getText().trim()),String.valueOf(tipo.getSelectedItem()),String.valueOf(estado.getSelectedItem()),buscar.getText().trim());}
    private void invalidar(){excel.setEnabled(false);if(!ocupado)info.setText("Filtros modificados · datos de la última consulta. Volvé a consultar antes de exportar.");}
    private void cargar(){
        if(ocupado)return;final Filtro f;
        try{f=filtro();}catch(Exception e){JOptionPane.showMessageDialog(this,"Fechas AAAA-MM-DD válidas y hasta hoy.");return;}
        ocupado=true;consultar.setEnabled(false);excel.setEnabled(false);info.setText("Calculando fotografía financiera...");
        for(JComponent c:new JComponent[]{desde,hasta,buscar,tipo,estado,preset,calendarioDesde,calendarioHasta})c.setEnabled(false);
        new SwingWorker<Foto,Void>(){
            protected Foto doInBackground()throws Exception{return new InformeFinancieroV2().consultar(f);}
            protected void done(){
                ocupado=false;consultar.setEnabled(true);for(JComponent c:new JComponent[]{buscar,tipo,estado})c.setEnabled(true);habilitarFechas();
                try{foto=get();mostrar(foto);excel.setEnabled(true);}catch(Exception e){foto=null;cartera.setRowCount(0);rentabilidad.setRowCount(0);caja.setRowCount(0);puntual.setRowCount(0);for(JLabel l:valores)l.setText("—");for(JLabel l:rentValores)l.setText("—");info.setText("No se pudo consultar: "+(e.getCause()==null?e.getMessage():e.getCause().getMessage()));}
            }
        }.execute();
    }
    private Object[] fila(Prestamo x){return new Object[]{x.id,x.cliente,x.estado,x.saldo,x.moraIncompleta?null:x.moraPendiente,x.vencidas,x.revisar?(x.alerta.isBlank()?"REVISAR":x.alerta):"—",x.tipo,x.origen,x.capital,x.total};}
    private Object[] filaRenta(Prestamo x){Totales t=x.periodo;return new Object[]{x.id,x.cliente,t.capitalRecuperado(),t.interes,t.mora,t.comision,t.margenConocido(),t.cobrado(),x.revisar?"REVISAR":"—"};}
    private Object[] mes(java.time.YearMonth m,Totales t){return new Object[]{m.toString(),t.entrada,t.anulacion,t.desembolso,t.comision,t.flujoRegistrado(),t.cuota,t.mora,t.historico,t.capitalRecuperado(),t.interes,t.margenConocido()};}
    private Object[] cuota(Puntualidad q){return new Object[]{q.prestamo(),q.numero(),q.vencimiento().toString(),q.importe(),q.abonado(),q.ultimoPago()==null?"—":q.ultimoPago().toString(),q.estado()};}
    private BigDecimal[] metricas(Foto f){Totales t=f.totales();return new BigDecimal[]{t.cobrado(),t.capitalRecuperado(),t.interes,t.mora,t.comision,t.desembolso,f.saldo(),f.mora(),t.flujoRegistrado()};}
    private void mostrar(Foto f){
        BigDecimal[] nums=metricas(f);for(int i=0;i<nums.length;i++)valores[i].setText(moneda.format(nums[i]));
        valores[9].setText(String.valueOf(f.prestamos().stream().mapToInt(x->x.vencidas).sum()));valores[10].setText(String.valueOf(f.revisar()));
        BigDecimal[] rr={f.totales().interes,f.totales().mora,f.totales().comision,f.totales().margenConocido()};for(int i=0;i<rr.length;i++)rentValores[i].setText(moneda.format(rr[i]));
        corteCartera.setText("Cartera al "+f.corte()+" · independiente del período de movimientos");
        periodoActual.setText("Movimientos del "+f.filtro().desde()+" al "+f.filtro().hasta());

        cartera.setRowCount(0);rentabilidad.setRowCount(0);caja.setRowCount(0);puntual.setRowCount(0);
        f.prestamos().forEach(x->{cartera.addRow(fila(x));rentabilidad.addRow(filaRenta(x));});f.meses().forEach((m,t)->caja.addRow(mes(m,t)));f.cuotas().forEach(q->puntual.addRow(cuota(q)));
        grafico.removeAll();Map<String,Long> conteos=conteos(f);
        for(var x:conteos.entrySet()){JProgressBar bar=new JProgressBar(0,Math.max(1,f.cuotas().size()));bar.setValue(x.getValue().intValue());bar.setStringPainted(true);bar.setString(x.getKey()+" · "+x.getValue());bar.setForeground(switch(x.getKey()){case "A TIEMPO"->PremiumUIV2.VERDE;case "VENCIDA"->new java.awt.Color(185,53,65);case "PAGADA TARDE"->new java.awt.Color(173,109,26);default->PremiumUIV2.AZUL;});grafico.add(bar);}
        grafico.revalidate();grafico.repaint();
        info.setText(f.prestamos().size()+" préstamos · Período "+f.filtro().desde()+" a "+f.filtro().hasta()+" · Cartera al "+f.corte());
        nota.setText("Por revisar: "+f.revisar()+" préstamos · Diferencia global de pagos del período: "+moneda.format(f.diferenciaGlobal())+" · Mora conocida (parcial si hay errores).");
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
                    resumen.add(new Object[]{"Margen conocido (no utilidad neta)",f.totales().margenConocido()});resumen.add(new Object[]{"Histórico (no caja)",f.totales().historico});resumen.add(new Object[]{"Cuotas vencidas",f.prestamos().stream().mapToInt(x->x.vencidas).sum()});resumen.add(new Object[]{"Préstamos a revisar",f.revisar()});resumen.add(new Object[]{"Diferencia pago/aplicaciones global",f.diferenciaGlobal()});
                    resumen.add(new Object[]{"Nota","No incluye costos de bienes, gastos ni impuestos. Cobros confirmados excluyen anulados e históricos; caja conserva reversión en fecha real."});
                    hoja(wb,"Resumen ejecutivo",new String[]{"Indicador","Valor"},resumen,cab,dinero);
                    hoja(wb,"Cartera actual",columnas(cartera),f.prestamos().stream().map(x->fila(x)).toList(),cab,dinero);
                    hoja(wb,"Rentabilidad estimada",columnas(rentabilidad),f.prestamos().stream().map(x->filaRenta(x)).toList(),cab,dinero);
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
