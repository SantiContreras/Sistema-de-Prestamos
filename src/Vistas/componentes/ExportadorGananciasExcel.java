package Vistas.componentes;

import ModeloDao.GananciaDashboardDao;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Exporta un XLSX real sin bibliotecas externas. */
public final class ExportadorGananciasExcel {
    private ExportadorGananciasExcel() {}
    public static void exportar(Path destino, String periodo, GananciaDashboardDao.Resumen resumen,
                                List<GananciaDashboardDao.Fila> filas) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(destino))) {
            add(zip,"[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>");
            add(zip,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            add(zip,"xl/workbook.xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Resumen\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Cartera activa\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>");
            add(zip,"xl/_rels/workbook.xml.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/><Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
            add(zip,"xl/styles.xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><color rgb=\"FFFFFFFF\"/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts><fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF1D4E92\"/><bgColor indexed=\"64\"/></patternFill></fill></fills><borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"3\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFill=\"1\" applyFont=\"1\"/><xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/></cellXfs></styleSheet>");
            StringBuilder s1 = start(); row(s1,1,true,"INDICADOR","VALOR"); row(s1,2,false,"Período",periodo); metric(s1,3,"Prestado en el mes",resumen.prestadoMes); metric(s1,4,"Clientes activos",resumen.clientesActivos); metric(s1,5,"A cobrar en el mes",resumen.esperadoMes); metric(s1,6,"Cobrado del mes",resumen.cobradoMes); metric(s1,7,"Pendiente del mes",resumen.pendienteMes); metric(s1,8,"Ganancia estimada",resumen.gananciaEstimada); finish(s1); add(zip,"xl/worksheets/sheet1.xml",s1.toString());
            StringBuilder s2=start(); row(s2,1,true,"PRÉSTAMO","CLIENTE","CAPITAL","TOTAL A DEVOLVER","A COBRAR MES","COBRADO MES","PENDIENTE MES","INTERÉS EST.","PRÓXIMA CUOTA","ESTADO PRÉSTAMO","ESTADO MES"); int r=2;
            for(GananciaDashboardDao.Fila f:filas){s2.append("<row r=\"").append(r++).append("\">");num(s2,0,f.prestamo);str(s2,f.cliente);num(s2,2,f.capital);num(s2,2,f.totalDevolver);num(s2,2,f.esperadoMes);num(s2,2,f.cobradoMes);num(s2,2,f.pendienteMes);num(s2,2,f.interesEstimado);str(s2,f.proximaCuota);str(s2,f.estado);str(s2,f.estadoMes);s2.append("</row>");}
            finish(s2);add(zip,"xl/worksheets/sheet2.xml",s2.toString());
        }
    }
    private static StringBuilder start(){return new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetViews><sheetView workbookViewId=\"0\"/></sheetViews><sheetData>");}
    private static void finish(StringBuilder b){b.append("</sheetData></worksheet>");}
    private static void row(StringBuilder b,int r,boolean header,String... values){b.append("<row r=\"").append(r).append("\">");for(String v:values){if(header)b.append("<c s=\"1\" t=\"inlineStr\"><is><t>").append(esc(v)).append("</t></is></c>");else str(b,v);}b.append("</row>");}
    private static void metric(StringBuilder b,int r,String label,double n){b.append("<row r=\"").append(r).append("\">");str(b,label);num(b,2,n);b.append("</row>");}
    private static void str(StringBuilder b,String s){b.append("<c t=\"inlineStr\"><is><t>").append(esc(s==null?"":s)).append("</t></is></c>");}
    private static void num(StringBuilder b,int style,double n){b.append("<c s=\"").append(style).append("\"><v>").append(Double.isFinite(n)?Double.toString(n):"0").append("</v></c>");}
    private static String esc(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    private static void add(ZipOutputStream zip,String name,String content)throws IOException{zip.putNextEntry(new ZipEntry(name));zip.write(content.getBytes(StandardCharsets.UTF_8));zip.closeEntry();}
}
