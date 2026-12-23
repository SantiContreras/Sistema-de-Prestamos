package ServicioV2;

import ServicioV2.TicketReporteServiceV2;
import java.time.LocalDate;
import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;

public class TestTicketReporteV2 {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new TicketReporteServiceV2().mostrarVistaPreviaSemana(
                        LocalDate.of(2026, 12, 9), "FINANCIERA DE PRUEBA");
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, e.getMessage(),
                        "Error en vista previa", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
