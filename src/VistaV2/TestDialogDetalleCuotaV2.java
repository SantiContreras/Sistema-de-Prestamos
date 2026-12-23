
package VistaV2;

import javax.swing.SwingUtilities;

public class TestDialogDetalleCuotaV2 {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            DialogDetalleCuotaV2 dialogo =
                    new DialogDetalleCuotaV2(null, 1);

            dialogo.setVisible(true);
        });
    }
}
