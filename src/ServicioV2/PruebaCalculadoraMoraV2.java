package ServicioV2;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

public class PruebaCalculadoraMoraV2 {
    private static void verificar(String nombre, String esperado, BigDecimal real) {
        if (new BigDecimal(esperado).compareTo(real) != 0)
            throw new AssertionError(nombre+": esperado "+esperado+", obtenido "+real);
        System.out.println("OK " + nombre + ": $" + real);
    }
    public static void main(String[] args) {
        LocalDate vence = LocalDate.of(2026, 11, 1);
        BigDecimal cuota = new BigDecimal("100000");
        BigDecimal tasa = new BigDecimal("0.03");
        BigDecimal tope = new BigDecimal("20");
        verificar("gracia", "0.00", CalculadoraMoraV2.calcular(vence, vence.plusDays(3), cuota,tasa,3,tope,false,Collections.emptyList()).moraCalculada);
        verificar("10 dias atraso", "210.00", CalculadoraMoraV2.calcular(vence, vence.plusDays(10), cuota,tasa,3,tope,false,Collections.emptyList()).moraCalculada);
        verificar("abono parcial dia 5", "165.00", CalculadoraMoraV2.calcular(vence, vence.plusDays(10), cuota,tasa,3,tope,false,
            Arrays.asList(new CalculadoraMoraV2.Abono(vence.plusDays(5),new BigDecimal("30000")))).moraCalculada);
        verificar("tope", "20000.00", CalculadoraMoraV2.calcular(vence, vence.plusDays(1000), cuota,new BigDecimal("1"),0,tope,false,Collections.emptyList()).moraCalculada);
    }
}
