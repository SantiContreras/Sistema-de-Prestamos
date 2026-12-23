package Vistas.componentes;

import java.awt.*;
import javax.swing.*;

/**
 * JPanel moderno con: - esquinas redondeadas - fondo personalizado - borde
 * suave
 *
 * Se utiliza como base para las tarjetas de PrestamoDiferenciado.
 */
public class PanelRedondeado extends JPanel {

    private Color colorFondo = Color.WHITE;

    private Color colorBorde
            = new Color(218, 228, 240);

    private int radio = 18;

    private boolean mostrarBorde = true;

    // =========================================================
    // CONSTRUCTORES
    // =========================================================
    public PanelRedondeado() {

        configurarPanel();
    }

    public PanelRedondeado(LayoutManager layout) {

        super(layout);

        configurarPanel();
    }

    public PanelRedondeado(
            LayoutManager layout,
            int radio) {

        super(layout);

        this.radio = radio;

        configurarPanel();
    }

    public PanelRedondeado(
            LayoutManager layout,
            Color colorFondo,
            int radio) {

        super(layout);

        this.colorFondo = colorFondo;
        this.radio = radio;

        configurarPanel();
    }

    // =========================================================
    // CONFIGURACIÓN
    // =========================================================
    private void configurarPanel() {

        setOpaque(false);
    }

    // =========================================================
    // DIBUJO
    // =========================================================
    @Override
    protected void paintComponent(Graphics g) {

        Graphics2D g2
                = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        // Fondo
        g2.setColor(colorFondo);

        g2.fillRoundRect(
                0,
                0,
                getWidth() - 1,
                getHeight() - 1,
                radio,
                radio
        );

        // Borde
        if (mostrarBorde) {

            g2.setColor(colorBorde);

            g2.drawRoundRect(
                    0,
                    0,
                    getWidth() - 1,
                    getHeight() - 1,
                    radio,
                    radio
            );
        }

        g2.dispose();

        super.paintComponent(g);
    }

    // =========================================================
    // SETTERS
    // =========================================================
    public void setColorFondo(Color colorFondo) {

        this.colorFondo = colorFondo;

        repaint();
    }

    public void setColorBorde(Color colorBorde) {

        this.colorBorde = colorBorde;

        repaint();
    }

    public void setRadio(int radio) {

        this.radio = radio;

        repaint();
    }

    public void setMostrarBorde(boolean mostrarBorde) {

        this.mostrarBorde = mostrarBorde;

        repaint();
    }

    // =========================================================
    // GETTERS
    // =========================================================
    public Color getColorFondo() {

        return colorFondo;
    }

    public Color getColorBorde() {

        return colorBorde;
    }

    public int getRadio() {

        return radio;
    }

    public boolean isMostrarBorde() {

        return mostrarBorde;
    }
}
