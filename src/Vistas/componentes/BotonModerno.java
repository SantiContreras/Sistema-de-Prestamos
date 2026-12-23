package Vistas.componentes;

import static com.sun.java.accessibility.util.AWTEventMonitor.addMouseListener;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/*
package Vistas.componentes;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * JButton moderno:
 *
 * - bordes redondeados
 * - colores personalizados
 * - efecto hover
 * - cursor de mano
 *
 * No requiere librerías externas.
 */
public class BotonModerno extends JButton {

    private Color colorNormal
            = new Color(25, 105, 210);

    private Color colorHover
            = new Color(18, 88, 185);

    private Color colorPresionado
            = new Color(15, 75, 160);

    private Color colorActual
            = colorNormal;

    private int radio = 12;

    // =========================================================
    // CONSTRUCTOR
    // =========================================================
    public BotonModerno(String texto) {

        super(texto);

        configurarBoton();
    }

    // =========================================================
    // CONFIGURACIÓN
    // =========================================================
    private void configurarBoton() {

        setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        13
                )
        );

        setForeground(
                Color.WHITE
        );

        setCursor(
                new Cursor(
                        Cursor.HAND_CURSOR
                )
        );

        setFocusPainted(false);

        setBorderPainted(false);

        setContentAreaFilled(false);

        setOpaque(false);

        setBorder(
                new EmptyBorder(
                        8,
                        18,
                        8,
                        18
                )
        );

        setPreferredSize(
                new Dimension(
                        160,
                        38
                )
        );

        // =====================================================
        // EFECTOS DEL MOUSE
        // =====================================================
        addMouseListener(
                new MouseAdapter() {

            @Override
            public void mouseEntered(
                    MouseEvent e) {

                if (isEnabled()) {

                    colorActual
                            = colorHover;

                    repaint();
                }
            }

            @Override
            public void mouseExited(
                    MouseEvent e) {

                if (isEnabled()) {

                    colorActual
                            = colorNormal;

                    repaint();
                }
            }

            @Override
            public void mousePressed(
                    MouseEvent e) {

                if (isEnabled()) {

                    colorActual
                            = colorPresionado;

                    repaint();
                }
            }

            @Override
            public void mouseReleased(
                    MouseEvent e) {

                if (isEnabled()) {

                    if (contains(
                            e.getPoint()
                    )) {

                        colorActual
                                = colorHover;

                    } else {

                        colorActual
                                = colorNormal;
                    }

                    repaint();
                }
            }
        }
        );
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

        // Si está deshabilitado
        if (!isEnabled()) {

            g2.setColor(
                    new Color(
                            180,
                            190,
                            205
                    )
            );

        } else {

            g2.setColor(
                    colorActual
            );
        }

        g2.fillRoundRect(
                0,
                0,
                getWidth(),
                getHeight(),
                radio,
                radio
        );

        g2.dispose();

        super.paintComponent(g);

       
    }

    // =========================================================
    // COLOR AZUL
    // =========================================================
    public void estiloAzul() {

        setColores(
                new Color(
                        25,
                        105,
                        210
                ),
                new Color(
                        18,
                        88,
                        185
                ),
                new Color(
                        15,
                        75,
                        160
                )
        );
    }

    // =========================================================
    // COLOR VERDE
    // =========================================================
    public void estiloVerde() {

        setColores(
                new Color(
                        16,
                        169,
                        105
                ),
                new Color(
                        10,
                        145,
                        88
                ),
                new Color(
                        8,
                        125,
                        75
                )
        );
    }

    // =========================================================
    // COLOR ROJO
    // =========================================================
    public void estiloRojo() {

        setColores(
                new Color(
                        239,
                        68,
                        68
                ),
                new Color(
                        220,
                        38,
                        38
                ),
                new Color(
                        185,
                        28,
                        28
                )
        );
    }

    // =========================================================
    // COLOR GRIS / SECUNDARIO
    // =========================================================
    public void estiloSecundario() {

        setColores(
                new Color(
                        241,
                        245,
                        249
                ),
                new Color(
                        226,
                        232,
                        240
                ),
                new Color(
                        203,
                        213,
                        225
                )
        );

        setForeground(
                new Color(
                        45,
                        70,
                        105
                )
        );
    }

    // =========================================================
    // CONFIGURAR COLORES
    // =========================================================
    public void setColores(
            Color normal,
            Color hover,
            Color presionado) {

        this.colorNormal
                = normal;

        this.colorHover
                = hover;

        this.colorPresionado
                = presionado;

        this.colorActual
                = normal;

        repaint();
    }

    // =========================================================
    // RADIO
    // =========================================================
    public void setRadio(
            int radio) {

        this.radio
                = radio;

        repaint();
    }

    public int getRadio() {

        return radio;
    }
}
