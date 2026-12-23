package Vistas.componentes;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.util.Locale;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

/** Formato monetario argentino consistente para toda la interfaz. */
public final class FormatoMoneda {
    private static final DecimalFormat ENTERO;
    private static final DecimalFormat DECIMAL;
    static {
        DecimalFormatSymbols s = new DecimalFormatSymbols(new Locale("es", "AR"));
        s.setGroupingSeparator('.'); s.setDecimalSeparator(',');
        ENTERO = new DecimalFormat("$ #,##0", s);
        DECIMAL = new DecimalFormat("$ #,##0.##", s);
    }
    private FormatoMoneda() {}
    public static String pesos(Number n){ if(n==null) return "$ 0"; double v=n.doubleValue(); return Math.abs(v-Math.rint(v))<0.000001 ? ENTERO.format(v) : DECIMAL.format(v); }
    public static String pesos(double n){ return pesos(Double.valueOf(n)); }
    public static double numero(String texto) throws ParseException {
        if(texto==null || texto.trim().isEmpty()) return 0;
        String limpio=texto.replace("$","").replace(" ","").replace(".","").replace(',', '.');
        return Double.parseDouble(limpio);
    }
    public static DefaultTableCellRenderer renderer(){
        return new DefaultTableCellRenderer(){
            { setHorizontalAlignment(SwingConstants.RIGHT); }
            @Override protected void setValue(Object value){
                if(value instanceof Number) setText(pesos((Number)value));
                else { try { setText(pesos(Double.parseDouble(String.valueOf(value)))); } catch(Exception e){ setText(value==null?"":String.valueOf(value)); } }
            }
        };
    }
}
