package ServicioV2;
import java.math.BigDecimal;
import java.time.LocalDate;
/** Importe histórico aplicado a una cuota; NO es ingreso de caja actual. */
public final class AbonoHistoricoV2 {
 public final int numeroCuota;
 public final LocalDate fecha;
 public final BigDecimal importe;
 public AbonoHistoricoV2(int numeroCuota,LocalDate fecha,BigDecimal importe){
  if(numeroCuota<=0||fecha==null||importe==null||importe.signum()<=0||importe.scale()>2)throw new IllegalArgumentException("Abono histórico inválido");
  this.numeroCuota=numeroCuota;this.fecha=fecha;this.importe=importe;
 }
}
