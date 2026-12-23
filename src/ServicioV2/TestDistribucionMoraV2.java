package ServicioV2;

import ServicioV2.DistribuidorPagoMoraV2;
import ServicioV2.CalculadoraMoraV2;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public final class TestDistribucionMoraV2 {
 static BigDecimal b(String n){return new BigDecimal(n);}
 static void eq(String esperado,BigDecimal real){if(b(esperado).compareTo(real)!=0)throw new AssertionError("Esperado "+esperado+" obtenido "+real);}
 static void ok(boolean v){if(!v)throw new AssertionError("Condicion falsa");}
 public static void main(String[] args){
  var r=CalculadoraMoraV2.calcular(LocalDate.of(2026,10,1),LocalDate.of(2026,10,11),b("100000"),b("0.03"),3,b("20"),false,List.of());
  eq("210",r.moraCalculada);eq("100000",r.saldoCuota);
  var a=DistribuidorPagoMoraV2.distribuir(List.of(new DistribuidorPagoMoraV2.Cuota(1,b("100000"),b("210"),"CUOTA_PRIMERO")),b("100100"));
  eq("100000",a.get(0).cuota);eq("100",a.get(0).mora);
  a=DistribuidorPagoMoraV2.distribuir(List.of(new DistribuidorPagoMoraV2.Cuota(1,b("100000"),b("210"),"MORA_PRIMERO")),b("100"));
  eq("0",a.get(0).cuota);eq("100",a.get(0).mora);
  a=DistribuidorPagoMoraV2.distribuir(List.of(new DistribuidorPagoMoraV2.Cuota(1,b("100"),b("20"),"CUOTA_PRIMERO"),new DistribuidorPagoMoraV2.Cuota(2,b("200"),b("40"),"CUOTA_PRIMERO")),b("150"));
  eq("100",a.get(0).cuota);eq("20",a.get(0).mora);eq("30",a.get(1).cuota);
  boolean error=false;try{DistribuidorPagoMoraV2.distribuir(List.of(new DistribuidorPagoMoraV2.Cuota(1,b("10"),b("1"),"CUOTA_PRIMERO")),b("12"));}catch(IllegalArgumentException ex){error=true;}ok(error);
  System.out.println("OK: mora, prioridades, pago parcial, varias cuotas y exceso");
 }
}
