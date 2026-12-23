package ServicioV2;

import DaoV2.PrestamoConsultaDaoV2.Plan;
import ModeloV2.SolicitudPrestamo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Simula sin escribir en la base. */
public class SimuladorPrestamoServiceV2 {
    public static final class Resultado {
        public final BigDecimal capital,total,interes; public final List<CalculadoraPrestamoV2.CuotaCalculada> cuotas;
        Resultado(BigDecimal c,BigDecimal t,List<CalculadoraPrestamoV2.CuotaCalculada> q){capital=c;total=t;interes=t.subtract(c);cuotas=q;}
    }
    public Resultado simular(int idCliente,Plan plan,BigDecimal capital,LocalDate primeraCuota){
        if(plan==null)throw new IllegalArgumentException("Selecciona un plan");
        boolean compatible=("TOTAL_PLAZO".equals(plan.periodo)&&"INTERES_SIMPLE_FIJO".equals(plan.metodo))||
            ("TOTAL".equals(plan.periodo)&&"INTERES_FIJO".equals(plan.metodo));
        if(!compatible)throw new IllegalArgumentException("Metodo financiero no soportado: "+plan.metodo+" / "+plan.periodo);
        SolicitudPrestamo s=new SolicitudPrestamo(idCliente,capital,plan.tasa,plan.cuotas,primeraCuota,plan.frecuencia);
        BigDecimal total=CalculadoraPrestamoV2.calcularTotal(s);
        return new Resultado(capital,total,CalculadoraPrestamoV2.generarCuotas(s));
    }
}
