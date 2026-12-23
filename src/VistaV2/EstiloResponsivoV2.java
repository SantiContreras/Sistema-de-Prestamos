package VistaV2;

import java.awt.*;
import javax.swing.*;

/** Utilidades visuales compartidas: no modifica datos ni lógica de negocio. */
public final class EstiloResponsivoV2 {
    private EstiloResponsivoV2() {}

    public static void aplicarScrolls(Component componente) {
        if (componente instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) componente;
            Color fondo = scroll.getViewport().getBackground();
            ScrollbarModernaV2.aplicar(scroll, fondo == null ? Color.WHITE : fondo);
        }
        if (componente instanceof Container) {
            for (Component hijo : ((Container) componente).getComponents()) aplicarScrolls(hijo);
        }
    }
}
