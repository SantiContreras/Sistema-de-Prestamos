package Vistas.componentes;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public final class TemaPrestamin {
    public static final Color FONDO = new Color(244, 247, 251);
    public static final Color TEXTO = new Color(30, 41, 59);
    public static final Color TEXTO_SUAVE = new Color(100, 116, 139);
    public static final Color PRIMARIO = new Color(37, 99, 235);
    public static final Color EXITO = new Color(16, 185, 129);
    public static final Color PELIGRO = new Color(239, 68, 68);
    public static final Color BORDE = new Color(226, 232, 240);
    public static final Color TARJETA = Color.WHITE;
    public static final Color PRIMARIO_OSCURO = new Color(30, 64, 175);

    private TemaPrestamin() {}

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.BOLD, 24));
        l.setForeground(TEXTO);
        return l;
    }

    public static JLabel subtitulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(TEXTO_SUAVE);
        return l;
    }

    public static JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(71, 85, 105));
        return l;
    }

    public static void aplicarTabla(JTable tabla) {
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setForeground(TEXTO);
        tabla.setBackground(Color.WHITE);
        tabla.setRowHeight(36);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(241, 245, 249));
        tabla.setSelectionBackground(new Color(219, 234, 254));
        tabla.setSelectionForeground(new Color(30, 64, 175));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setFillsViewportHeight(true);
        JTableHeader h = tabla.getTableHeader();
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 38));
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setForeground(new Color(51, 65, 85));
        h.setBackground(new Color(248, 250, 252));
        h.setReorderingAllowed(false);
        ((DefaultTableCellRenderer) h.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.LEFT);
    }

    public static void aplicarCampo(JTextField campo) {
        campo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        campo.setForeground(TEXTO);
        campo.setBackground(Color.WHITE);
        campo.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(BORDE, 12), BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        campo.setPreferredSize(new Dimension(Math.max(150,campo.getPreferredSize().width), 38));
    }


    public static void aplicarCombo(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        combo.setForeground(TEXTO); combo.setBackground(Color.WHITE);
        combo.setBorder(new RoundedBorder(BORDE,12));
        combo.setPreferredSize(new Dimension(Math.max(145,combo.getPreferredSize().width),38));
        combo.setFocusable(false);
    }

    public static void aplicarBoton(JButton boton, boolean primario) {
        boton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        boton.setBackground(primario ? PRIMARIO : new Color(241,245,249));
        boton.setForeground(primario ? Color.WHITE : TEXTO);
    }

    public static void aplicarPanel(JPanel panel) {
        panel.setBackground(TARJETA);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE), BorderFactory.createEmptyBorder(8,8,8,8)));
    }

    public static void aplicarEstado(JLabel label, String estado) {
        String s=estado==null?"":estado.toUpperCase();
        boolean ok=s.contains("PAG")||s.contains("VIGENTE")||s.contains("ACTIV")||s.contains("HABILIT")||s.contains("CANCELADO");
        label.setForeground(ok ? new Color(5,120,87) : PELIGRO);
        label.setFont(new Font("Segoe UI",Font.BOLD,13));
    }

    public static JScrollPane scrollTabla(JTable tabla) {
        JScrollPane sp = new JScrollPane(tabla);
        sp.setBorder(BorderFactory.createLineBorder(BORDE));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }
}
