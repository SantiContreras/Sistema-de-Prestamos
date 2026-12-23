package VistaV2;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class TestPanelTicketsV2 {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame ventana = new JFrame("Prestamin V2 - Prueba de tickets semanales");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            ventana.setContentPane(new PanelTicketsV2());
            ventana.setSize(1350, 850);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }
}
