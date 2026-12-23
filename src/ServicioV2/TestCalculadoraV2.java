
package ServicioV2;

import ModeloV2.SolicitudPrestamo;
import java.math.BigDecimal;
import java.time.LocalDate;

public class TestCalculadoraV2 {

    public static void main(String[] args) {

        SolicitudPrestamo solicitud = new SolicitudPrestamo(
                1,
                new BigDecimal("1000000.00"),
                new BigDecimal("40"),
                10,
                LocalDate.of(2026, 11, 1),
                "SEMANAL"
        );

        BigDecimal total =
                CalculadoraPrestamoV2.calcularTotal(solicitud);

        BigDecimal suma = BigDecimal.ZERO;

        System.out.println("TOTAL: $" + total);

        for (CalculadoraPrestamoV2.CuotaCalculada cuota
                : CalculadoraPrestamoV2.generarCuotas(solicitud)) {

            System.out.println(
                    "Cuota " + cuota.getNumero()
                    + " | " + cuota.getVencimiento()
                    + " | $" + cuota.getImporte()
            );

            suma = suma.add(cuota.getImporte());
        }

        if (suma.compareTo(total) != 0) {
            throw new IllegalStateException(
                    "Las cuotas no coinciden con el total"
            );
        }

        System.out.println("SUMA DE CUOTAS: $" + suma);
        System.out.println("PRUEBA EXITOSA");
    }
}
