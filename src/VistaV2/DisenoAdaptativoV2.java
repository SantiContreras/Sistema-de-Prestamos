package VistaV2;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/**
 * Ajusta grillas a la anchura disponible sin modificar la lógica financiera.
 */
public final class DisenoAdaptativoV2 {

    private DisenoAdaptativoV2() {
    }

    public static void columnas(JComponent panel, int limite, int columnasAmplias,
            int columnasReducidas, int filasReducidas, int gap) {
        panel.addComponentListener(new ComponentAdapter() {
            private int anteriores = -1;

            @Override
            public void componentResized(ComponentEvent e) {
                int cols = panel.getWidth() < limite ? columnasReducidas : columnasAmplias;
                if (cols == anteriores) {
                    return;
                }
                anteriores = cols;
                int filas = cols == columnasReducidas ? filasReducidas : 0;
                panel.setLayout(new GridLayout(filas, cols, gap, gap));
                panel.revalidate();
                panel.repaint();
            }
        });
    }

    /**
     * Hace que un panel largo pueda desplazarse verticalmente sin recortar
     * botones.
     */
    public static void contenidoDesplazable(JPanel destino, int alturaMinima) {
        LayoutManager layout = destino.getLayout();
        Component[] hijos = destino.getComponents();
        Object[] constraints = new Object[hijos.length];
        if (layout instanceof BorderLayout) {
            for (int i = 0; i < hijos.length; i++) {
                constraints[i] = ((BorderLayout) layout).getConstraints(hijos[i]);
            }
        }
        destino.removeAll();
        JPanel contenido = new JPanel(layout) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                if (getParent() instanceof JViewport) {
                    int ancho = ((JViewport) getParent()).getWidth();
                    d.width = Math.max(1, ancho);
                }
                d.height = Math.max(alturaMinima, d.height);
                return d;
            }
        };
        contenido.setBackground(destino.getBackground());
        contenido.setBorder(destino.getBorder());
        destino.setBorder(null);
        for (int i = 0; i < hijos.length; i++) {
            if (layout instanceof BorderLayout) {
                contenido.add(hijos[i], constraints[i]);
            } else {
                contenido.add(hijos[i]);
            }
        }
        JScrollPane scroll = new JScrollPane(contenido,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        destino.setLayout(new BorderLayout());
        destino.add(scroll, BorderLayout.CENTER);
    }

    /**
     * Cambia la barra de búsqueda de una fila a dos sin solapar botones.
     */
    public static void apilarAcciones(JPanel contenedor, JPanel filtros,
            JPanel botones, int limite) {
        contenedor.addComponentListener(new ComponentAdapter() {
            private boolean apilado;
            private boolean inicializado;

            @Override
            public void componentResized(ComponentEvent e) {
                boolean nuevo = contenedor.getWidth() < Math.max(limite, filtros.getPreferredSize().width + botones.getPreferredSize().width + 16);
                if (inicializado && nuevo == apilado) {
                    return;
                }
                inicializado = true;
                apilado = nuevo;
                contenedor.removeAll();
                if (nuevo) {
                    contenedor.setLayout(new BorderLayout(0, 4));
                    contenedor.add(filtros, BorderLayout.NORTH);
                    contenedor.add(botones, BorderLayout.CENTER);
                    ((FlowLayout) botones.getLayout()).setAlignment(FlowLayout.LEFT);
                } else {
                    contenedor.setLayout(new BorderLayout(12, 0));
                    contenedor.add(filtros, BorderLayout.WEST);
                    contenedor.add(botones, BorderLayout.EAST);
                    ((FlowLayout) botones.getLayout()).setAlignment(FlowLayout.RIGHT);
                }
                contenedor.revalidate();
                contenedor.repaint();
            }
        });
    }

    /**
     * Evita que un listado corto imponga un alto desproporcionado al módulo.
     */
    public static void alturaTablaAdaptativa(JTable tabla, int minimo, int maximo) {
        if (!(tabla.getParent() instanceof JViewport)) {
            return;
        }
        JViewport viewport = (JViewport) tabla.getParent();
        if (!(viewport.getParent() instanceof JScrollPane)) {
            return;
        }
        JScrollPane scroll = (JScrollPane) viewport.getParent();
        Runnable ajustar = () -> {
            int filas = Math.max(1, tabla.getRowCount());
            int cabecera = tabla.getTableHeader() == null ? 36 : tabla.getTableHeader().getPreferredSize().height;
            int alto = Math.min(maximo, Math.max(minimo, cabecera + filas * tabla.getRowHeight() + 4));
            Dimension anterior = scroll.getPreferredSize();
            scroll.setPreferredSize(new Dimension(Math.max(1, anterior.width), alto));
            scroll.revalidate();
        };
        tabla.getModel().addTableModelListener(e -> SwingUtilities.invokeLater(ajustar));
        SwingUtilities.invokeLater(ajustar);
    }
}
