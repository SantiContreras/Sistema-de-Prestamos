package ServicioV2;

import java.math.BigDecimal;

public class TestCobranzaV2 {

    public static void main(String[] args) {

        try {

            CobranzaServiceV2 service
                    = new CobranzaServiceV2();

            // Completar el saldo de la cuota N.º 1
            int idCuota = 1;

            BigDecimal importe
                    = new BigDecimal("90000.00");

            // Nueva referencia para un nuevo cobro
            String referencia
                    = "PRESTAMIN-V2-PRUEBA-PAGO-002";
            long idPago = service.cobrarCuota(
                    1,
                    new BigDecimal("10000.00"),
                    "PRESTAMIN-V2-PRUEBA-PAGO-003"
            );

            System.out.println(
                    "SEGUNDO PAGO REGISTRADO CORRECTAMENTE");

            System.out.println(
                    "ID DEL PAGO: " + idPago);

            System.out.println(
                    "CUOTA: " + idCuota);

            System.out.println(
                    "IMPORTE: $" + importe);

            System.out.println(
                    "REFERENCIA: " + referencia);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
