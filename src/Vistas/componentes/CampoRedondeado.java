package Vistas.componentes;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * JTextField moderno con: - esquinas redondeadas - borde suave - padding
 * interno - soporte para placeholder - colores configurables
 */
public class CampoRedondeado extends JTextField {

    private Color colorFondo
            = Color.WHITE;

    private Color colorBorde
            = new Color(190, 211, 235);

    private Color colorBordeFocus
            = new Color(37, 99, 235);

    private Color colorPlaceholder
            = new Color(130, 145, 165);

    private int radio = 12;

    private String placeholder = "";

    private boolean tieneFocus = false;

    // =========================================================
    // CONSTRUCTORES
    // =========================================================
    public CampoRedondeado() {

        configurarCampo();
    }

    public CampoRedondeado(int columnas) {

        super(columnas);

        configurarCampo();
    }

    public CampoRedondeado(String placeholder) {

        this.placeholder = placeholder;

        configurarCampo();
    }

    // =========================================================
    // CONFIGURACIÓN
    // =========================================================
    private void configurarCampo() {

        setOpaque(false);

        setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        13
                )
        );

        setForeground(
                new Color(30, 55, 90)
        );


        /*
         * Sacamos el borde clásico de Swing.
         */
        setBorder(
                new EmptyBorder(
                        7,
                        12,
                        7,
                        12
                )
        );

        setPreferredSize(
                new Dimension(
                        220,
                        38
                )
        );

        // Detectamos focus
        addFocusListener(
                new java.awt.event.FocusAdapter() {

            @Override
            public void focusGained(
                    java.awt.event.FocusEvent evt) {

                tieneFocus = true;

                repaint();
            }

            @Override
            public void focusLost(
                    java.awt.event.FocusEvent evt) {

                tieneFocus = false;

                repaint();
            }
        }
        );
    }

    // =========================================================
    // DIBUJO DEL CAMPO
    // =========================================================
    @Override
    protected void paintComponent(Graphics g) {

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        // =====================================================
        // FONDO
        // =====================================================
        g2.setColor(colorFondo);

        g2.fillRoundRect(
                0,
                0,
                getWidth() - 1,
                getHeight() - 1,
                radio,
                radio
        );

        // =====================================================
        // BORDE
        // =====================================================
        if (tieneFocus && isEditable()) {

            g2.setColor(colorBordeFocus);
            g2.setStroke(new BasicStroke(1.5f));

        } else {

            g2.setColor(colorBorde);
            g2.setStroke(new BasicStroke(1f));
        }

        g2.drawRoundRect(
                0,
                0,
                getWidth() - 1,
                getHeight() - 1,
                radio,
                radio
        );

        g2.dispose();

        // =====================================================
        // TEXTO DEL JTextFIELD
        // =====================================================
        super.paintComponent(g);

        // =====================================================
        // PLACEHOLDER
        // =====================================================
        if (getText().isEmpty()
                && !placeholder.isEmpty()
                && !hasFocus()) {

            Graphics2D gPlaceholder
                    = (Graphics2D) g.create();

            gPlaceholder.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            gPlaceholder.setFont(getFont());

            gPlaceholder.setColor(
                    colorPlaceholder
            );

            FontMetrics fm
                    = gPlaceholder.getFontMetrics();

            int y
                    = (getHeight() - fm.getHeight()) / 2
                    + fm.getAscent();

            gPlaceholder.drawString(
                    placeholder,
                    12,
                    y
            );

            gPlaceholder.dispose();
        }
    }


   

    // =========================================================
    // CAMPO SOLO LECTURA
    // =========================================================
    public void configurarSoloLectura() {

        setEditable(false);

        setColorFondo(
                new Color(
                        247,
                        250,
                        253
                )
        );

        setForeground(
                new Color(
                        65,
                        85,
                        110
                )
        );

        setColorBorde(
                new Color(
                        214,
                        225,
                        237
                )
        );
    }

    // =========================================================
    // SETTERS
    // =========================================================
    public void setPlaceholder(
            String placeholder) {

        this.placeholder
                = placeholder == null
                        ? ""
                        : placeholder;

        repaint();
    }

    public void setColorFondo(
            Color colorFondo) {

        this.colorFondo
                = colorFondo;

        repaint();
    }

    public void setColorBorde(
            Color colorBorde) {

        this.colorBorde
                = colorBorde;

        repaint();
    }

    public void setColorBordeFocus(
            Color colorBordeFocus) {

        this.colorBordeFocus
                = colorBordeFocus;

        repaint();
    }

    public void setColorPlaceholder(
            Color colorPlaceholder) {

        this.colorPlaceholder
                = colorPlaceholder;

        repaint();
    }

    public void setRadio(
            int radio) {

        this.radio
                = radio;

        repaint();
    }

    // =========================================================
    // GETTERS
    // =========================================================
    public String getPlaceholder() {

        return placeholder;
    }

    public int getRadio() {

        return radio;
    }
}
