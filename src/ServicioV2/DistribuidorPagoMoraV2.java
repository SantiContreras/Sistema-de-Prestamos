package ServicioV2;
import java.math.BigDecimal;
import java.util.*;
/** Distribucion pura; no toca BD. */
public final class DistribuidorPagoMoraV2 {
 private DistribuidorPagoMoraV2() {}
 public static final class Cuota {
  public final int id; public final BigDecimal saldo, mora; public final String prioridad;
  public Cuota(int id,BigDecimal saldo,BigDecimal mora,String prioridad){
   if(id<=0||saldo==null||mora==null||saldo.signum()<0||mora.signum()<0)throw new IllegalArgumentException("Cuota invalida");
   if(!"CUOTA_PRIMERO".equals(prioridad)&&!"MORA_PRIMERO".equals(prioridad))throw new IllegalArgumentException("Prioridad desconocida: "+prioridad);
   this.id=id;this.saldo=saldo;this.mora=mora;this.prioridad=prioridad;
  }
 }
 public static final class Aplicacion {
  public final int idCuota; public final BigDecimal cuota,mora;
  Aplicacion(int id,BigDecimal cuota,BigDecimal mora){this.idCuota=id;this.cuota=cuota;this.mora=mora;}
 }
 public static List<Aplicacion> distribuir(List<Cuota> cuotas,BigDecimal importe){
  if(cuotas==null||importe==null||importe.signum()<=0||importe.scale()>2)throw new IllegalArgumentException("Importe invalido");
  BigDecimal resto=importe;List<Aplicacion> out=new ArrayList<>();Set<Integer> ids=new HashSet<>();
  for(Cuota c:cuotas){
   if(!ids.add(c.id))throw new IllegalArgumentException("Cuota repetida");
   if(resto.signum()==0)break;
   BigDecimal a,b;
   if("MORA_PRIMERO".equals(c.prioridad)){
    b=resto.min(c.mora);resto=resto.subtract(b);a=resto.min(c.saldo);resto=resto.subtract(a);
   }else{
    a=resto.min(c.saldo);resto=resto.subtract(a);b=resto.min(c.mora);resto=resto.subtract(b);
   }
   if(a.signum()>0||b.signum()>0)out.add(new Aplicacion(c.id,a,b));
  }
  if(resto.signum()!=0)throw new IllegalArgumentException("El cobro excede la deuda total");
  return out;
 }
}
