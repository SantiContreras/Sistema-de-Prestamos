package VistaV2;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Barra discreta y redondeada, sin botones de flecha. */
public final class ScrollbarModernaV2 {
    private ScrollbarModernaV2() {}

    public static void aplicar(JScrollPane pane, Color fondo) {
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setViewportBorder(null);
        configurar(pane.getVerticalScrollBar(), fondo);
        configurar(pane.getHorizontalScrollBar(), fondo);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        pane.getHorizontalScrollBar().setUnitIncrement(18);
    }

    private static void configurar(JScrollBar bar, Color fondo) {
        bar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = new Color(132, 158, 185);
                trackColor = fondo;
            }
            @Override protected JButton createDecreaseButton(int orientation) { return sinFlecha(); }
            @Override protected JButton createIncreaseButton(int orientation) { return sinFlecha(); }
            private JButton sinFlecha() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                b.setBorder(null);
                return b;
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                g.setColor(fondo);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !scrollbar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? new Color(77, 118, 162) : new Color(132, 158, 185));
                if (scrollbar.getOrientation() == Adjustable.VERTICAL)
                    g2.fillRoundRect(r.x + 3, r.y + 2, Math.max(3, r.width - 6),
                            Math.max(2, r.height - 4), 8, 8);
                else
                    g2.fillRoundRect(r.x + 2, r.y + 3, Math.max(2, r.width - 4),
                            Math.max(3, r.height - 6), 8, 8);
                g2.dispose();
            }
        });
        bar.setPreferredSize(bar.getOrientation() == Adjustable.VERTICAL
                ? new Dimension(10, 0) : new Dimension(0, 10));
        bar.setOpaque(true);
    }
}
