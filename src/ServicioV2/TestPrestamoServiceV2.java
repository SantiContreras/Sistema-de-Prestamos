
package ServicioV2;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TestPrestamoServiceV2 {

    public static void main(String[] args) {

        try {
            PrestamoServiceV2 service =
                    new PrestamoServiceV2();

            int idPrestamo = service.registrarPrestamo(
                    268,                         // Cliente
                    12,                          // Versión plan
                    new BigDecimal("1000000.00"),
                    LocalDate.of(2026, 10, 22),
                    LocalDate.of(2026, 11, 1)
            );

            System.out.println(
                    "PRÉSTAMO REGISTRADO CORRECTAMENTE");
            System.out.println(
                    "ID DEL PRÉSTAMO: " + idPrestamo);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
