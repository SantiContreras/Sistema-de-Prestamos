
package VistaV2;

import java.awt.BorderLayout;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class TestPanelCobranzaRapidaV2 {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame ventana = new JFrame(
                    "Prestamin V2 - Cobranza rápida");

            ventana.setDefaultCloseOperation(
                    JFrame.EXIT_ON_CLOSE);

            ventana.setLayout(new BorderLayout());

            ventana.add(
                    new PanelCobranzaRapidaV2(),
                    BorderLayout.CENTER);

            ventana.setSize(1350, 780);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }
}
