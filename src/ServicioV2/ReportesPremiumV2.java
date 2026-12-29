package ServicioV2;

import java.awt.Color;
import java.util.Map;
import net.sf.jasperreports.engine.*;

/** Paleta de impresión V2. No altera datos, dimensiones, paginación ni expresiones Jasper. */
public final class ReportesPremiumV2 {
    private ReportesPremiumV2(){}
    private static final Map<Integer,Integer> PALETA=Map.ofEntries(
        Map.entry(0x153F70,0x0A1832),Map.entry(0x1A3554,0x0C1A3E),Map.entry(0x65758A,0x505B77),Map.entry(0x61738B,0x505B77),Map.entry(0xEEF4FB,0xEFF1FB),Map.entry(0x29425E,0x0C1A3E),Map.entry(0xE7EDF5,0xCFD6EB),Map.entry(0xD9E2ED,0xCFD6EB),Map.entry(0x7A8798,0x505B77),Map.entry(0x102D50,0x0A1832),Map.entry(0x102E51,0x0A1832),
        Map.entry(0x14365E,0x16377E),Map.entry(0x16385E,0x0C1A3E),
        Map.entry(0x164578,0x16377E),Map.entry(0x173F70,0x16377E),
        Map.entry(0x1C4777,0x16377E),Map.entry(0x2082D0,0x502DC2),
        Map.entry(0x25364A,0x0C1A3E),Map.entry(0x55799F,0x505B77),
        Map.entry(0x5A718E,0x505B77),Map.entry(0x64748B,0x505B77),
        Map.entry(0xAABCD2,0xCFD6EB),Map.entry(0xB7CEE8,0xCFD6EB),
        Map.entry(0xBBD0E7,0xCFD6EB),Map.entry(0xC9D5E4,0xCFD6EB),
        Map.entry(0xCFDFF2,0xCFD6EB),Map.entry(0xD6E3F2,0xCFD6EB),
        Map.entry(0xD7E7FA,0xE8E0FB),Map.entry(0xE9F0FA,0xEFF1FB),
        Map.entry(0xE9F2FB,0xEFF1FB),Map.entry(0xE9F2FC,0xEFF1FB),
        Map.entry(0xF2F6FC,0xFAFAFE),Map.entry(0xF4F8FD,0xFAFAFE));
    private static Color color(Color c){
        if(c==null)return null;Integer n=PALETA.get(c.getRGB()&0xFFFFFF);
        return n==null?c:new Color(n);
    }
    public static JasperPrint aplicar(JasperPrint p){
        if(p==null)return null;
        for(JRPrintPage pagina:p.getPages())for(JRPrintElement e:pagina.getElements())elemento(e);
        return p;
    }
    private static void elemento(JRPrintElement e){
        // El valor explícito evita que las plantillas compiladas dependan de un estilo anterior.
        Color f=e.getForecolor(), b=e.getBackcolor();
        if(f!=null && !f.equals(color(f)))e.setForecolor(color(f));
        if(b!=null && !b.equals(color(b)))e.setBackcolor(color(b));
        if(e instanceof JRPrintFrame fr)for(JRPrintElement hijo:fr.getElements())elemento(hijo);
    }
}
