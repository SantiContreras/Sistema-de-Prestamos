package Reportes;

import Modelo.Cuota;
import java.awt.Component;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

public final class EstadoCuentaPrestamoReport {
    private EstadoCuentaPrestamoReport() {}
    public static void mostrar(Component parent,String nombre,String apellido,String telefono,String nro,String fecha,String capital,String cuota,String total,String cantidad,String forma,String estado,String pagado,String pendiente,String atraso,List<Cuota> cuotas) throws Exception {
        InputStream in=EstadoCuentaPrestamoReport.class.getResourceAsStream("/Reportes/EstadoCuentaPrestamoCompleto.jrxml");
        if(in==null) throw new IllegalStateException("No se encontró /Reportes/EstadoCuentaPrestamoCompleto.jrxml");
        JasperReport report=JasperCompileManager.compileReport(in);
        Map<String,Object> p=new HashMap<>();
        p.put("cliente",nombre+" "+apellido); p.put("telefono",telefono); p.put("nroprestamo",nro); p.put("fecha",fecha);
        p.put("capital",capital); p.put("cuota",cuota); p.put("total",total); p.put("cantidad",cantidad); p.put("forma",forma); p.put("estado",estado);
        p.put("pagado",pagado); p.put("pendiente",pendiente); p.put("atraso",atraso);
        JasperPrint print=JasperFillManager.fillReport(report,p,new JRBeanCollectionDataSource(cuotas));
        JasperViewer.viewReport(print,false);
    }
}
