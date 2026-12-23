
package ServicioV2;

import DaoV2.TicketDaoV2;
import ModeloV2.TicketV2;

import java.time.LocalDate;
import java.util.List;

public class TestTicketDaoV2 {

    public static void main(String[] args) {

        try {

            TicketDaoV2 dao = new TicketDaoV2();

          LocalDate fecha =
        LocalDate.of(2026, 12, 2);
            System.out.println(
                    "================================");

            System.out.println(
                    "PRESTAMIN V2 - TEST TICKETS");

            System.out.println(
                    "================================");

            System.out.println(
                    "Semana desde: "
                    + dao.obtenerInicioSemana(fecha));

            System.out.println(
                    "Semana hasta: "
                    + dao.obtenerFinSemana(fecha));

            // CUOTAS DE LA SEMANA

            List<TicketV2> semana =
                    dao.listarCuotasSemana(fecha);

            System.out.println(
                    "\nCUOTAS DE LA SEMANA: "
                    + semana.size());

            for (TicketV2 t : semana) {

                System.out.println(
                        "Cuota: " + t.getIdCuota()
                        + " | Cliente: " + t.getCliente()
                        + " | Vence: " + t.getVencimiento()
                        + " | Saldo: $" + t.getSaldo());
            }

            // CUOTAS VENCIDAS

            List<TicketV2> vencidas =
                    dao.listarCuotasVencidas(fecha);

            System.out.println(
                    "\nCUOTAS VENCIDAS: "
                    + vencidas.size());

            for (TicketV2 t : vencidas) {

                System.out.println(
                        "Cuota: " + t.getIdCuota()
                        + " | Cliente: " + t.getCliente()
                        + " | Vence: " + t.getVencimiento()
                        + " | Saldo: $" + t.getSaldo());
            }

            System.out.println(
                    "\nPRUEBA FINALIZADA");

        } catch (Exception e) {

            System.err.println(
                    "ERROR AL CONSULTAR TICKETS:");

            e.printStackTrace();
        }
    }
}
