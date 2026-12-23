
package VistaV2;

import java.awt.BorderLayout;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class TestPanelCobranzaV2 {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame ventana = new JFrame(
                    "Prestamin V2 - Cobranzas");

            ventana.setDefaultCloseOperation(
                    JFrame.EXIT_ON_CLOSE);

            ventana.setLayout(new BorderLayout());

            ventana.add(
                    new PanelCobranza(),
                    BorderLayout.CENTER);

            ventana.setSize(1250, 760);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }
}
