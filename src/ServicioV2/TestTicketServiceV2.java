
package ServicioV2;

import DaoV2.TicketDaoV2;
import ModeloV2.TicketV2;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TestTicketServiceV2 {

    public static void main(String[] args) {

        try {

            System.out.println(
                    "====================================");
            System.out.println(
                    "PRESTAMIN V2 - TEST GENERAR TICKETS");
            System.out.println(
                    "====================================");

            LocalDate fecha =
                    LocalDate.of(2026, 12, 2);

            TicketDaoV2 dao = new TicketDaoV2();
            TicketServiceV2 service =
                    new TicketServiceV2();

            List<TicketV2> cuotas =
                    dao.listarCuotasSemana(fecha);

            System.out.println(
                    "Cuotas encontradas: "
                    + cuotas.size());

            List<TicketV2> seleccionados =
                    new ArrayList<>();

            for (TicketV2 cuota : cuotas) {

                if (cuota.getIdCuota() == 5) {

                    seleccionados.add(cuota);

                    System.out.println(
                            "Seleccionada cuota: "
                            + cuota.getIdCuota());

                    System.out.println(
                            "Cliente: "
                            + cuota.getCliente());

                    System.out.println(
                            "Saldo: $"
                            + cuota.getSaldo());
                }
            }

            if (seleccionados.isEmpty()) {

                System.out.println(
                        "No se encontró la cuota 5. "
                        + "No se generaron tickets.");

                return;
            }

            long idLote = service.generarTickets(
                    fecha,
                    seleccionados);

            System.out.println(
                    "LOTE GENERADO: " + idLote);

            System.out.println(
                    "PRIMERA GENERACIÓN CORRECTA");

            // Repetimos para verificar duplicados.

            long idLoteRepetido =
                    service.generarTickets(
                            fecha,
                            seleccionados);

            System.out.println(
                    "LOTE SEGUNDA GENERACIÓN: "
                    + idLoteRepetido);

            if (idLote == idLoteRepetido) {

                System.out.println(
                        "Se reutilizó el mismo lote.");
            }

            System.out.println(
                    "PRUEBA FINALIZADA");

        } catch (Exception e) {

            System.err.println(
                    "ERROR GENERANDO TICKETS:");

            e.printStackTrace();
        }
    }
}
