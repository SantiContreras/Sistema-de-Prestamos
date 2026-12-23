package VistaV2;

import java.awt.*;
import javax.swing.*;

/** Botón compacto con esquinas redondeadas, compatible con los ActionListener existentes. */
public class BotonRedondeadoV2 extends JButton {
    private final Color base;
    public BotonRedondeadoV2(String texto, Color color) {
        super(texto);
        base = color;
        setForeground(Color.WHITE);
        setBackground(color);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fondo = isEnabled() ? (getModel().isPressed() ? base.darker() :
            getModel().isRollover() ? base.brighter() : base) : new Color(145,155,169);
        g.setColor(fondo);
        g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 14, 14);
        g.dispose();
        super.paintComponent(graphics);
    }
}
