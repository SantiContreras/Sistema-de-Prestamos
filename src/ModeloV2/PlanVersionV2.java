package Modelo.v2;
import java.math.BigDecimal;
import java.time.LocalDate;
public class PlanVersionV2 {
 public final int idVersion,idPlan,numeroVersion,cantidadCuotas;
 public final BigDecimal tasa;
 public final String periodo,metodo,frecuencia;
 public final LocalDate desde,hasta;
 public PlanVersionV2(int idVersion,int idPlan,int numeroVersion,BigDecimal tasa,String periodo,String metodo,String frecuencia,int cantidadCuotas,LocalDate desde,LocalDate hasta){
 this.idVersion=idVersion;this.idPlan=idPlan;this.numeroVersion=numeroVersion;this.tasa=tasa;this.periodo=periodo;this.metodo=metodo;this.frecuencia=frecuencia;this.cantidadCuotas=cantidadCuotas;this.desde=desde;this.hasta=hasta;
 }
}
