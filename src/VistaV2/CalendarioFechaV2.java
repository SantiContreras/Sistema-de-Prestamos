package VistaV2;

import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Selector visual de fechas, sin bibliotecas externas. */
public final class CalendarioFechaV2 {
    private static final Color AZUL = new Color(32, 89, 173);
    private static final Color OSCURO = new Color(19, 49, 83);
    private static final Locale ES = new Locale("es", "AR");
    private final JDialog dialogo;
    private final JPanel dias = new JPanel(new GridLayout(0, 7, 5, 5));
    private final JLabel mesTitulo = new JLabel("", SwingConstants.CENTER);
    private YearMonth mes;
    private LocalDate seleccion;

    private CalendarioFechaV2(Window owner, LocalDate inicial) {
        dialogo = new JDialog(owner, "Seleccionar vencimiento", Dialog.ModalityType.APPLICATION_MODAL);
        mes = YearMonth.from(inicial);
        seleccion = null;
        JPanel raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBackground(Color.WHITE);
        raiz.setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel encabezado = new JPanel(new BorderLayout(12, 0));
        encabezado.setOpaque(false);
        JButton anterior = botonFlecha("‹");
        JButton siguiente = botonFlecha("›");
        mesTitulo.setFont(new Font("Segoe UI", Font.BOLD, 17));
        mesTitulo.setForeground(OSCURO);
        anterior.addActionListener(e -> { mes = mes.minusMonths(1); dibujar(inicial); });
        siguiente.addActionListener(e -> { mes = mes.plusMonths(1); dibujar(inicial); });
        encabezado.add(anterior, BorderLayout.WEST);
        encabezado.add(mesTitulo, BorderLayout.CENTER);
        encabezado.add(siguiente, BorderLayout.EAST);
        raiz.add(encabezado, BorderLayout.NORTH);
        JPanel calendario = new JPanel(new BorderLayout(0, 10));
        calendario.setOpaque(false);
        JPanel semana = new JPanel(new GridLayout(1, 7, 5, 0));
        semana.setOpaque(false);
        for (String nombre : new String[]{"L", "M", "X", "J", "V", "S", "D"}) {
            JLabel l = new JLabel(nombre, SwingConstants.CENTER);
            l.setForeground(new Color(95, 112, 137));
            l.setFont(new Font("Segoe UI", Font.BOLD, 12));
            semana.add(l);
        }
        calendario.add(semana, BorderLayout.NORTH);
        dias.setOpaque(false);
        calendario.add(dias, BorderLayout.CENTER);
        raiz.add(calendario, BorderLayout.CENTER);
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pie.setOpaque(false);
        JButton hoy = new JButton("Hoy");
        JButton cancelar = new JButton("Cancelar");
        hoy.addActionListener(e -> { seleccion = LocalDate.now(); dialogo.dispose(); });
        cancelar.addActionListener(e -> dialogo.dispose());
        pie.add(hoy);
        pie.add(cancelar);
        raiz.add(pie, BorderLayout.SOUTH);
        dialogo.setContentPane(raiz);
        dialogo.setSize(375, 380);
        dialogo.setResizable(false);
        dialogo.setLocationRelativeTo(owner);
        dibujar(inicial);
    }

    private JButton botonFlecha(String texto) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Segoe UI", Font.BOLD, 24));
        b.setForeground(AZUL);
        b.setBackground(new Color(237, 244, 255));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(2, 12, 2, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void dibujar(LocalDate inicial) {
        mesTitulo.setText(mes.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", ES)).toUpperCase(ES));
        dias.removeAll();
        int blancos = mes.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < blancos; i++) dias.add(new JLabel());
        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            LocalDate fecha = mes.atDay(dia);
            JButton b = new JButton(String.valueOf(dia));
            b.setFont(new Font("Segoe UI", fecha.equals(inicial) ? Font.BOLD : Font.PLAIN, 12));
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
            b.setOpaque(true);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            boolean activo = fecha.equals(inicial);
            b.setBackground(activo ? AZUL : fecha.equals(LocalDate.now()) ? new Color(227, 239, 255) : Color.WHITE);
            b.setForeground(activo ? Color.WHITE : OSCURO);
            b.addActionListener(e -> { seleccion = fecha; dialogo.dispose(); });
            dias.add(b);
        }
        dias.revalidate();
        dias.repaint();
    }

    public static LocalDate seleccionar(Component padre, LocalDate inicial) {
        Window owner = SwingUtilities.getWindowAncestor(padre);
        CalendarioFechaV2 calendario = new CalendarioFechaV2(owner, inicial);
        calendario.dialogo.setVisible(true);
        return calendario.seleccion;
    }
}
