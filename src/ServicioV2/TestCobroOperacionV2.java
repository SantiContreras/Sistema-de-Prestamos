
package ServicioV2;

import java.math.BigDecimal;
import java.util.List;

public class TestCobroOperacionV2 {

    public static void main(String[] args) {

        try {
            CobroOperacionServiceV2 servicio =
                    new CobroOperacionServiceV2();

            String referencia =
                    "V2-TEST-PERSISTENCIA-001";

            // La cuota 4 existe en el préstamo de prueba.
            // Este método NO realiza un cobro.
            CobroOperacionServiceV2.Operacion existente =
                    servicio.buscarPorReferencia(referencia);

            if (existente == null) {

                long idOperacion =
                        servicio.registrarPendiente(
                                4,
                                new BigDecimal("140000.00"),
                                referencia);

                System.out.println(
                        "OPERACION CREADA: " + idOperacion);

            } else {

                System.out.println(
                        "OPERACION YA EXISTENTE: "
                        + existente.getIdOperacion());
            }

            System.out.println();
            System.out.println("=== OPERACION GUARDADA ===");

            CobroOperacionServiceV2.Operacion operacion =
                    servicio.buscarPorReferencia(referencia);

            System.out.println(
                    "Referencia: " + operacion.getReferencia());

            System.out.println(
                    "Cuota: " + operacion.getIdCuota());

            System.out.println(
                    "Importe: $" + operacion.getImporte());

            System.out.println(
                    "Estado: " + operacion.getEstado());

            System.out.println();
            System.out.println("=== OPERACIONES SIN RESOLVER ===");

            List<CobroOperacionServiceV2.Operacion> pendientes =
                    servicio.listarSinResolver();

            for (CobroOperacionServiceV2.Operacion op : pendientes) {

                System.out.println(
                        "ID: " + op.getIdOperacion()
                        + " | Cuota: " + op.getIdCuota()
                        + " | Estado: " + op.getEstado()
                        + " | Referencia: " + op.getReferencia());
            }

            System.out.println();
            System.out.println("PRUEBA FINALIZADA");

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
