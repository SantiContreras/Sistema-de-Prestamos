
package ServicioV2;

import ServicioV2.DetalleCuotaServiceV2.DetalleCuota;
import ServicioV2.DetalleCuotaServiceV2.PagoAplicado;

public class TestDetalleCuotaV2 {

    public static void main(String[] args) {

        DetalleCuotaServiceV2 servicio =
                new DetalleCuotaServiceV2();

        try {

            // Cuota 1: pagada con dos pagos.
            // Cuota 2: cobro distribuido posteriormente anulado.
            probarCuota(servicio, 1);
            probarCuota(servicio, 2);

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static void probarCuota(
            DetalleCuotaServiceV2 servicio,
            int idCuota) throws Exception {

        DetalleCuota d = servicio.obtenerDetalle(idCuota);

        System.out.println("\n==========================");
        System.out.println("CUOTA N.º " + d.numero);
        System.out.println("==========================");

        System.out.println("Préstamo: " + d.idPrestamo);
        System.out.println("Vencimiento: " + d.vencimiento);
        System.out.println("Importe: $" + d.importe);
        System.out.println("Abonado: $" + d.abonado);
        System.out.println("Saldo: $" + d.saldo);
        System.out.println("Estado: " + d.estado);

        System.out.println("\nPAGOS HISTÓRICOS:");

        for (PagoAplicado p : d.pagos) {

            System.out.println(
                    "Pago: " + p.idPago
                    + " | Fecha: " + p.fecha
                    + " | Estado: " + p.estado
                    + " | Aplicado: $" + p.importeAplicado
                    + " | Referencia: " + p.referencia);
        }

        System.out.println(
                "TOTAL CONFIRMADO: $"
                + d.totalPagosConfirmados());

        if (d.totalPagosConfirmados()
                .compareTo(d.abonado) != 0) {

            throw new IllegalStateException(
                    "No coinciden los pagos confirmados "
                    + "con el abonado de la cuota.");
        }

        System.out.println("CONCILIACIÓN CORRECTA");
    }
}
