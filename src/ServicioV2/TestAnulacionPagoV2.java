
package ServicioV2;

public class TestAnulacionPagoV2 {

    public static void main(String[] args) {

        try {
            AnulacionPagoServiceV2 service =
                    new AnulacionPagoServiceV2();

            service.anularPago(
                    3,
                    "Prueba de anulación de cobro distribuido"
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
