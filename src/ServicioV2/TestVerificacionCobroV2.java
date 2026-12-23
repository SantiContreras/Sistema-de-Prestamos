
package ServicioV2;

import java.math.BigDecimal;

public class TestVerificacionCobroV2 {

    public static void main(String[] args) {

        try {
            VerificacionCobroServiceV2 servicio =
                    new VerificacionCobroServiceV2();

            String referencia =
                    "V2-RAPIDA-5aa8b84c-ec4b-4d99-b3b3-996eddd27633";

            VerificacionCobroServiceV2.ResultadoVerificacion resultado =
                    servicio.verificar(
                            referencia,
                            3,
                            new BigDecimal("140000.00")
                    );

            System.out.println("=== VERIFICACIÓN DE COBRO ===");
            System.out.println("Estado: " + resultado.getEstado());
            System.out.println("ID pago: " + resultado.getIdPago());
            System.out.println("ID cuota: " + resultado.getIdCuota());
            System.out.println("Importe: $" + resultado.getImporte());
            System.out.println("Detalle: " + resultado.getDetalle());

            if (resultado.getEstado()
                    == VerificacionCobroServiceV2.EstadoVerificacion.CONFIRMADO
                    && resultado.getIdPago() == 5) {

                System.out.println("PRUEBA EXITOSA");

            } else {
                System.out.println("REVISAR RESULTADO");
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
