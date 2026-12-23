
package VistaV2;

import java.awt.BorderLayout;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class TestPanelEstadoCuentaV2 {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {
                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            JFrame ventana = new JFrame(
                    "Prestamin V2 - Estado de cuenta");

            ventana.setDefaultCloseOperation(
                    JFrame.DISPOSE_ON_CLOSE);

            ventana.setLayout(new BorderLayout());

            ventana.add(
                    new PanelEstadoCuentaV2(),
                    BorderLayout.CENTER);

            ventana.setSize(1250, 750);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }
}
