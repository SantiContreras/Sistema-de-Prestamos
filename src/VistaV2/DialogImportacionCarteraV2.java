package VistaV2;

import ServicioV2.ImportadorCarteraExcelV2;
import ServicioV2.ImportadorCarteraExcelV2.*;
import DaoV2.PrestamoConsultaDaoV2;
import java.awt.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;

/** Asistente: plantilla, revisión de archivo, confirmación explícita y resultado por crédito. */
public final class DialogImportacionCarteraV2 extends JDialog {
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Referencia","Cliente","Capital","Pactado","Saldo cuotas","Mora hoy","Estado / ID"},0){public boolean isCellEditable(int r,int c){return false;}};
    private final JTextArea errores=new JTextArea(5,60);
    private final JLabel aviso=new JLabel("1. Prepará el archivo con el contrato original y los abonos reales.");
    private final JButton plantilla=new JButton("Descargar plantilla XLS"),elegir=new JButton("Elegir Excel y revisar"),importar=new JButton("Importar créditos validados"),cerrar=new JButton("Cerrar");
    private Revision revision;private boolean ocupado;
    public DialogImportacionCarteraV2(Window owner){
        super(owner,"Migración de cartera desde Excel",ModalityType.APPLICATION_MODAL);
        ServicioV2.AuditoriaOperadorV2.admin();
        JPanel p=new JPanel(new BorderLayout(8,8));p.setBackground(PremiumUIV2.FONDO);p.setBorder(BorderFactory.createEmptyBorder(10,12,12,12));
        JPanel top=new JPanel(new BorderLayout());top.setOpaque(false);
        top.add(aviso,BorderLayout.NORTH);
        JPanel acciones=new JPanel(new FlowLayout(FlowLayout.LEFT));acciones.setOpaque(false);acciones.add(plantilla);acciones.add(elegir);top.add(acciones,BorderLayout.CENTER);
        top.add(new JLabel("<html>Importa por referencia única. No genera caja histórica. Usá la plantilla y pegá valores: no inferimos fechas, origen ni pagos que no consten.</html>"),BorderLayout.SOUTH);
        p.add(top,BorderLayout.NORTH);JTable tabla=new JTable(modelo);tabla.setRowHeight(30);tabla.setAutoCreateRowSorter(true);p.add(new JScrollPane(tabla),BorderLayout.CENTER);
        errores.setEditable(false);errores.setLineWrap(true);errores.setWrapStyleWord(true);
        JPanel abajo=new JPanel(new BorderLayout());abajo.add(new JScrollPane(errores),BorderLayout.CENTER);
        JPanel bot=new JPanel(new FlowLayout(FlowLayout.RIGHT));bot.add(cerrar);bot.add(importar);abajo.add(bot,BorderLayout.SOUTH);p.add(abajo,BorderLayout.SOUTH);
        elegir.addActionListener(e->revisar());plantilla.addActionListener(e->plantilla());importar.addActionListener(e->importar());cerrar.addActionListener(e->{if(!ocupado)dispose();});
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);addWindowListener(new java.awt.event.WindowAdapter(){public void windowClosing(java.awt.event.WindowEvent e){if(!ocupado)dispose();}});
        setContentPane(p);TemaPremiumV2.aplicar(p);importar.setEnabled(false);VentanasAdaptativasV2.ajustar(this,owner,1000,640);
    }
    private void ocupado(boolean valor){ocupado=valor;elegir.setEnabled(!valor);plantilla.setEnabled(!valor);cerrar.setEnabled(!valor);importar.setEnabled(!valor&&revision!=null&&revision.errores().isEmpty()&&!revision.creditos().isEmpty());}
    private void revisar(){
        JFileChooser fc=new JFileChooser();fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Excel (.xls, .xlsx)","xls","xlsx"));
        if(fc.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        revision=null;modelo.setRowCount(0);errores.setText("");ocupado(true);aviso.setText("2. Validando sin escribir en MariaDB...");
        new SwingWorker<Revision,Void>(){
            protected Revision doInBackground()throws Exception{return new ImportadorCarteraExcelV2().revisar(fc.getSelectedFile());}
            protected void done(){try{
                revision=get();for(Credito c:revision.creditos())modelo.addRow(new Object[]{c.referencia(),c.nombre(),c.capital(),c.pactado(),c.saldo(),c.mora(),"VALIDADO"});
                errores.setText(String.join("\n",revision.errores()));BigDecimal saldo=revision.creditos().stream().map(Credito::saldo).reduce(BigDecimal.ZERO,BigDecimal::add),mora=revision.creditos().stream().map(Credito::mora).reduce(BigDecimal.ZERO,BigDecimal::add);
                aviso.setText("2. "+revision.creditos().size()+" válidos · "+revision.errores().size()+" errores · saldo $"+saldo+" · mora $"+mora);
            }catch(Exception e){errores.setText(e.getCause()==null?e.getMessage():e.getCause().getMessage());aviso.setText("No se pudo revisar el archivo.");}finally{ocupado(false);}}
        }.execute();
    }
    private void importar(){
        if(revision==null||!revision.errores().isEmpty()||ocupado)return;
        if(JOptionPane.showConfirmDialog(this,"Se registrarán "+revision.creditos().size()+" contratos. Cada crédito tiene su propia transacción.\nHacé una copia de seguridad antes. ¿Confirmás los datos y el origen histórico?","Confirmar migración",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
        Revision r=revision;ocupado(true);aviso.setText("3. Registrando créditos...");
        new SwingWorker<java.util.List<Resultado>,Void>(){
            protected java.util.List<Resultado> doInBackground(){return new ImportadorCarteraExcelV2().importar(r);}
            protected void done(){try{
                var lista=get();StringBuilder s=new StringBuilder();int ok=0;
                for(int i=0;i<lista.size();i++){Resultado x=lista.get(i);if(x.id()!=null)ok++;modelo.setValueAt(x.id()==null?"NO CONFIRMADO":"#"+x.id(),i,6);s.append(x.referencia()).append(" · ").append(x.id()==null?x.mensaje():"#"+x.id()).append('\n');}
                errores.setText(s.toString());aviso.setText("3. "+ok+" registrados de "+lista.size()+". Guardá los resultados.");
            }catch(Exception e){errores.setText("Resultado incierto: "+e.getMessage()+"\nRevisá las referencias antes de repetir.");}
            finally{revision=null;ocupado(false);}}
        }.execute();
    }
    private void plantilla(){
        JFileChooser fc=new JFileChooser();fc.setSelectedFile(new File("Plantilla_Cartera_Prestamin.xls"));
        if(fc.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File f=fc.getSelectedFile();if(!f.getName().toLowerCase().endsWith(".xls"))f=new File(f.getPath()+".xls");
        if(f.exists()&&JOptionPane.showConfirmDialog(this,"¿Reemplazar archivo existente?","Plantilla",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        final File destino=f;ocupado(true);
        new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws Exception{
                try(HSSFWorkbook wb=new HSSFWorkbook()){
                    Sheet guia=hoja(wb,"Instrucciones","Campo","Cómo completar");
                    String[][] notas={{"Modo","Contrato completo: capital, versión, cronograma y pagos reales. No admite saldo inicial indocumentado."},{"Fechas","Texto AAAA-MM-DD; en XLSX no usar seriales ni fórmulas."},{"Origen + referencia","Identidad única permanente del crédito en sistema anterior."},{"id_cliente o dni","Debe existir; DNI debe ser único. IDs se encuentran en el listado local."},{"id_version","Versión contractual existente; no nombre de plan. Ver hoja Planes."},{"reconstruir","SI solo si el plan reproduce contrato pero no estaba vigente."},{"Cuotas","Opcional. Si se usa, todas las cuotas del crédito, numeradas desde 1; total exacto."},{"Abonos","Una fila por movimiento; CUOTA, MORA o CONDONACION; fechas reales; varios por cuota."},{"Conciliación","saldo_cuotas_esperado y mora_esperada_hoy deben coincidir con el cálculo al día de revisión."},{"Bien","Para BIEN: descripción, precio y anticipo; capital=precio-anticipo."},{"Importación","Revisión sin escrituras; luego cada crédito se confirma por separado."}};
                    for(int i=0;i<notas.length;i++){Row r=guia.createRow(i+1);r.createCell(0).setCellValue(notas[i][0]);r.createCell(1).setCellValue(notas[i][1]);}
                    guia.setColumnWidth(1,110*256);
                    hoja(wb,"Prestamos","origen","referencia","id_cliente","dni","id_version","capital","total_pactado","otorgamiento","primer_vencimiento","reconstruir","motivo","saldo_cuotas_esperado","mora_esperada_hoy","descripcion_bien","precio_bien","anticipo");
                    hoja(wb,"Cuotas","origen","referencia","numero","vencimiento","importe");
                    hoja(wb,"Abonos","origen","referencia","numero","fecha","importe","componente");
                    Sheet planes=hoja(wb,"Planes","id_version","Plan","Tipo","Cuotas","Tasa total","Frecuencia","Mora habilitada","Tasa diaria","Gracia","Tope");int i=1;
                    for(var p:new PrestamoConsultaDaoV2().planesParaMigracion(LocalDate.now())){Row row=planes.createRow(i++);Object[] a={p.idVersion,p.nombre,p.tipo,p.cuotas,p.tasa,p.frecuencia,p.mora?"SI":"NO",p.tasaMora,p.gracia,p.topeMora};for(int j=0;j<a.length;j++)row.createCell(j).setCellValue(String.valueOf(a[j]));}
                    try(OutputStream out=new FileOutputStream(destino)){wb.write(out);}
                }return null;
            }
            protected void done(){ocupado(false);try{get();JOptionPane.showMessageDialog(DialogImportacionCarteraV2.this,"Plantilla creada. Completá las tres hojas según las instrucciones.");}catch(Exception e){JOptionPane.showMessageDialog(DialogImportacionCarteraV2.this,"Error: "+e.getMessage());}}
        }.execute();
    }
    private static Sheet hoja(HSSFWorkbook wb,String nombre,String... campos){
        Sheet s=wb.createSheet(nombre);CellStyle st=wb.createCellStyle();org.apache.poi.ss.usermodel.Font font=wb.createFont();font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());st.setFont(font);st.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Row r=s.createRow(0);for(int i=0;i<campos.length;i++){Cell c=r.createCell(i);c.setCellValue(campos[i]);c.setCellStyle(st);s.setColumnWidth(i,Math.min(36,Math.max(20,campos[i].length()+3))*256);}
        s.createFreezePane(0,1);return s;
    }
}
