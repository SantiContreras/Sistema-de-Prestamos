package ServicioV2;

import java.io.*;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;

/** Lectura local de XLS/XLSX. No ejecuta fórmulas ni resuelve enlaces externos.
 * Plantilla: fechas ISO como texto; en XLS se admiten celdas de fecha nativas.
 */
public final class LectorCarteraExcelV2 {
    public record Fila(int numero,Map<String,String> valores){
        public String get(String clave){return valores.getOrDefault(clave,"").trim();}
        public String exigir(String clave){String v=get(clave);if(v.isEmpty())throw new IllegalArgumentException("Falta "+clave+" en fila "+numero);return v;}
    }
    private static final int MAX_FILAS=100_000, MAX_XML=32*1024*1024;
    public Map<String,List<Fila>> leer(File archivo)throws Exception{
        if(archivo.length()>30L*1024*1024)throw new IOException("Archivo supera 30 MB. Dividí la cartera en lotes.");
        String n=archivo.getName().toLowerCase(Locale.ROOT);
        if(n.endsWith(".xls"))return leerXls(archivo);
        if(n.endsWith(".xlsx"))return leerXlsx(archivo);
        throw new IOException("Elegí un archivo XLS o XLSX.");
    }
    private static List<Fila> filas(TreeMap<Integer,Map<Integer,String>> datos){
        if(datos.isEmpty())return List.of();
        var cab=datos.firstEntry();
        if(cab.getKey()!=1)throw new IllegalArgumentException("Los encabezados deben estar en la fila 1.");
        Map<Integer,String> headers=new HashMap<>();Set<String> conocidos=new HashSet<>();
        cab.getValue().forEach((i,v)->{String h=v.trim().toLowerCase(Locale.ROOT);if(!h.isEmpty()){if(!conocidos.add(h))throw new IllegalArgumentException("Encabezado duplicado: "+h);headers.put(i,h);}});
        List<Fila> out=new ArrayList<>();
        for(var e:datos.tailMap(2).entrySet()){
            Map<String,String> v=new LinkedHashMap<>();
            for(var cell:e.getValue().entrySet())if(headers.containsKey(cell.getKey()))v.put(headers.get(cell.getKey()),cell.getValue());
            if(v.values().stream().anyMatch(x->!x.isBlank()))out.add(new Fila(e.getKey(),Map.copyOf(v)));
        }
        return out;
    }
    private Map<String,List<Fila>> leerXls(File archivo)throws Exception{
        Map<String,List<Fila>> out=new LinkedHashMap<>();int total=0;
        try(InputStream in=new FileInputStream(archivo);HSSFWorkbook wb=new HSSFWorkbook(in)){
            for(int si=0;si<wb.getNumberOfSheets();si++){
                Sheet sh=wb.getSheetAt(si);String nombre=sh.getSheetName().toLowerCase(Locale.ROOT);if(!Set.of("prestamos","cuotas","abonos").contains(nombre))continue;
                TreeMap<Integer,Map<Integer,String>> datos=new TreeMap<>();
                for(Row r:sh){if(++total>MAX_FILAS)throw new IOException("Demasiadas filas para un lote");Map<Integer,String> celdas=new HashMap<>();
                    for(Cell c:r){
                        String v=switch(c.getCellType()){
                            case STRING->c.getStringCellValue();
                            case NUMERIC->DateUtil.isCellDateFormatted(c)?c.getLocalDateTimeCellValue().toLocalDate().toString():BigDecimal.valueOf(c.getNumericCellValue()).stripTrailingZeros().toPlainString();
                            case BOOLEAN->c.getBooleanCellValue()?"SI":"NO";
                            case BLANK->_blank();
                            case FORMULA->throw new IllegalArgumentException("Fórmula en "+nombre+" fila "+(r.getRowNum()+1)+". Pegá valores.");
                            default->throw new IllegalArgumentException("Celda inválida en "+nombre+" fila "+(r.getRowNum()+1));
                        };if(!v.isBlank())celdas.put(c.getColumnIndex(),v);
                    }
                    if(!celdas.isEmpty())datos.put(r.getRowNum()+1,celdas);
                }
                out.put(nombre,filas(datos));
            }
        }return out;
    }
    private static String _blank(){return "";}
    private static Document xml(ZipFile zip,String path)throws Exception{
        ZipEntry e=zip.getEntry(path);if(e==null)throw new IOException("Falta "+path);
        if(e.getSize()>MAX_XML)throw new IOException("Hoja demasiado grande");
        byte[] data;try(InputStream in=zip.getInputStream(e)){data=in.readNBytes(MAX_XML+1);}if(data.length>MAX_XML)throw new IOException("Hoja demasiado grande");
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        f.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");f.setXIncludeAware(false);f.setExpandEntityReferences(false);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(data));
    }
    private static NodeList nodos(Element e,String tag){return e.getElementsByTagNameNS("*",tag);}
    private static String texto(Element e,String tag){NodeList n=nodos(e,tag);return n.getLength()==0?"":n.item(0).getTextContent();}
    private static String textos(Element e){StringBuilder s=new StringBuilder();NodeList n=nodos(e,"t");for(int i=0;i<n.getLength();i++)s.append(n.item(i).getTextContent());return s.toString();}
    private static int col(String ref){int n=0;for(char c:ref.toCharArray()){if(c<'A'||c>'Z')break;n=n*26+c-'A'+1;if(n>16384)throw new IllegalArgumentException("Columna fuera de rango");}return n-1;}
    private Map<String,List<Fila>> leerXlsx(File archivo)throws Exception{
        try(ZipFile zip=new ZipFile(archivo)){
            var wb=xml(zip,"xl/workbook.xml");
            NodeList propiedades=wb.getElementsByTagNameNS("*","workbookPr");boolean fecha1904=propiedades.getLength()>0&&Set.of("1","true").contains(((Element)propiedades.item(0)).getAttribute("date1904"));
            Set<Integer> estilosFecha=new HashSet<>();
            if(zip.getEntry("xl/styles.xml")!=null){
                Document estilos=xml(zip,"xl/styles.xml");Map<Integer,String> formatos=new HashMap<>();
                NodeList nums=estilos.getElementsByTagNameNS("*","numFmt");
                for(int j=0;j<nums.getLength();j++){Element e=(Element)nums.item(j);formatos.put(Integer.parseInt(e.getAttribute("numFmtId")),e.getAttribute("formatCode"));}
                NodeList xfs=estilos.getElementsByTagNameNS("*","cellXfs");
                if(xfs.getLength()>0){NodeList xf=((Element)xfs.item(0)).getElementsByTagNameNS("*","xf");
                    for(int j=0;j<xf.getLength();j++){Element e=(Element)xf.item(j);int id=Integer.parseInt(e.getAttribute("numFmtId"));if(DateUtil.isADateFormat(id,formatos.get(id)))estilosFecha.add(j);}
                }
            }
            Map<String,String> relaciones=new HashMap<>();var rel=xml(zip,"xl/_rels/workbook.xml.rels").getElementsByTagNameNS("*","Relationship");
            for(int i=0;i<rel.getLength();i++){Element e=(Element)rel.item(i);if("External".equals(e.getAttribute("TargetMode")))continue;
                String dest=e.getAttribute("Target");String p=dest.startsWith("/")?dest.substring(1):Path.of("xl").resolve(dest).normalize().toString().replace('\\','/');
                if(p.startsWith("xl/worksheets/")&&!p.contains(".."))relaciones.put(e.getAttribute("Id"),p);
            }
            List<String> shared=new ArrayList<>();
            if(zip.getEntry("xl/sharedStrings.xml")!=null){NodeList si=xml(zip,"xl/sharedStrings.xml").getElementsByTagNameNS("*","si");for(int i=0;i<si.getLength();i++)shared.add(textos((Element)si.item(i)));}
            Map<String,List<Fila>> out=new LinkedHashMap<>();NodeList hojas=wb.getElementsByTagNameNS("*","sheet");int total=0;
            for(int i=0;i<hojas.getLength();i++){
                Element sh=(Element)hojas.item(i);String nombre=sh.getAttribute("name").toLowerCase(Locale.ROOT);if(!Set.of("prestamos","cuotas","abonos").contains(nombre))continue;
                String path=relaciones.get(sh.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships","id"));
                if(path==null)throw new IOException("No se localizó hoja "+nombre);
                TreeMap<Integer,Map<Integer,String>> datos=new TreeMap<>();NodeList rows=xml(zip,path).getElementsByTagNameNS("*","row");
                for(int j=0;j<rows.getLength();j++){
                    if(++total>MAX_FILAS)throw new IOException("Demasiadas filas");Element r=(Element)rows.item(j);int numero=Integer.parseInt(r.getAttribute("r"));
                    Map<Integer,String> celdas=new HashMap<>();NodeList cs=nodos(r,"c");
                    for(int k=0;k<cs.getLength();k++){
                        Element c=(Element)cs.item(k);String t=c.getAttribute("t");String v=texto(c,"v");
                        if(nodos(c,"f").getLength()>0)throw new IOException("Fórmula en "+nombre+" fila "+numero+". Pegá valores.");
                        if("s".equals(t))v=shared.get(Integer.parseInt(v));else if("inlineStr".equals(t))v=textos(c);else if("b".equals(t))v="1".equals(v)?"SI":"NO";else if("e".equals(t))throw new IOException("Celda con error en "+nombre+" fila "+numero);
                        if(!v.isBlank()&&("n".equals(t)||t.isEmpty())&&!c.getAttribute("s").isEmpty()&&estilosFecha.contains(Integer.parseInt(c.getAttribute("s")))){
                            double serial=Double.parseDouble(v);if(!DateUtil.isValidExcelDate(serial))throw new IOException("Fecha Excel inválida");v=DateUtil.getLocalDateTime(serial,fecha1904).toLocalDate().toString();
                        }else if("d".equals(t)&&v.length()>=10)v=v.substring(0,10);
                        if(!v.isBlank())celdas.put(col(c.getAttribute("r")),v);
                    }
                    if(!celdas.isEmpty())datos.put(numero,celdas);
                }
                out.put(nombre,filas(datos));
            }
            return out;
        }
    }
    public static LocalDate fecha(String texto){
        String s=texto.trim();
        try{return LocalDate.parse(s);}catch(Exception e){throw new IllegalArgumentException("Fecha inválida: "+s+". Usá texto AAAA-MM-DD (para XLSX no usar fecha serial).");}
    }
    public static BigDecimal monto(String texto){try{
        BigDecimal n=new BigDecimal(texto.trim().replace(',','.')).stripTrailingZeros();
        if(n.scale()>2||n.signum()<0||n.precision()>18||n.compareTo(new BigDecimal("9999999999999999.99"))>0)throw new IllegalArgumentException();
        return n.setScale(2);
    }catch(Exception ex){throw new IllegalArgumentException("Importe inválido (sin separadores de miles): "+texto);}}
}
