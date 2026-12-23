
package ServicioV2;

import java.math.BigDecimal;

public class TestCobranzaDistribuidaV2 {

    public static void main(String[] args) {

        try {

            CobranzaDistribuidaV2 service =
                    new CobranzaDistribuidaV2();

           long idPago = service.cobrar(
        1,
        new BigDecimal("1100000.00"),
        "PRESTAMIN-V2-DISTRIBUIDO-002"
);

            System.out.println(
                    "COBRO DISTRIBUIDO EXITOSO");

            System.out.println(
                    "ID PAGO: " + idPago);

            System.out.println(
                    "IMPORTE: $200000.00");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
