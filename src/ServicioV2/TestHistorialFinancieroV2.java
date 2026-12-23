
package ServicioV2;

import java.math.BigDecimal;
import java.util.List;

public class TestHistorialFinancieroV2 {

    public static void main(String[] args) {

        try {
            HistorialFinancieroServiceV2 service =
                    new HistorialFinancieroServiceV2();

            int idPrestamo = 1;

            HistorialFinancieroServiceV2.ResumenPrestamo r =
                    service.obtenerResumen(idPrestamo);

            System.out.println("=== ESTADO DE CUENTA ===");
            System.out.println("Cliente: " + r.cliente);
            System.out.println("Capital: $" + r.capital);
            System.out.println("Total pactado: $" + r.totalPactado);
            System.out.println("Total cobrado: $" + r.totalCobrado);
            System.out.println("Saldo: $" + r.saldoPendiente);
            System.out.println("Cuotas pagadas: " + r.cuotasPagadas);
            System.out.println("Cuotas parciales: " + r.cuotasParciales);

            System.out.println("\n=== HISTORIAL FINANCIERO ===");

            List<HistorialFinancieroServiceV2.Movimiento> lista =
                    service.obtenerMovimientos(idPrestamo);

            BigDecimal flujoNeto = BigDecimal.ZERO;

            for (HistorialFinancieroServiceV2.Movimiento m : lista) {

                System.out.println(
                        "Movimiento: " + m.idMovimiento
                        + " | Fecha: " + m.fecha
                        + " | Tipo: " + m.tipo
                        + " | Pago: " + m.idPago
                        + " | Estado: " + m.estadoPago
                        + " | Importe: $" + m.importe
                        + " | Flujo: $" + m.flujoCaja);

                flujoNeto = flujoNeto.add(m.flujoCaja);
            }

            System.out.println("\nMovimientos: " + lista.size());
            System.out.println("Flujo neto: $" + flujoNeto);
            System.out.println("PRUEBA FINALIZADA");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
