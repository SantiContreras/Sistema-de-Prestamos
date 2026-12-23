package ServicioV2;
import java.math.BigDecimal;
/** Datos inmutables del bien y su anticipo. */
public final class BienFinanciadoV2 {
    public final String descripcion;
    public final BigDecimal precio, anticipo;
    public BienFinanciadoV2(String descripcion,BigDecimal precio,BigDecimal anticipo){
        this.descripcion=descripcion==null?"":descripcion.trim();this.precio=precio;this.anticipo=anticipo;
    }
    public BigDecimal capitalFinanciado(){return precio.subtract(anticipo).setScale(2);}
    public void validar(){
        if(descripcion.length()<3||descripcion.length()>250)throw new IllegalArgumentException("Describí el bien (3 a 250 caracteres).");
        if(precio==null||anticipo==null||precio.scale()>2||anticipo.scale()>2||precio.signum()<=0||anticipo.signum()<0||anticipo.compareTo(precio)>=0)
            throw new IllegalArgumentException("El precio debe ser positivo y el anticipo debe estar entre cero y menos del precio.");
    }
}
