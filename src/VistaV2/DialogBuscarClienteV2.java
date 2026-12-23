package VistaV2;

import DaoV2.PrestamoConsultaDaoV2.Cliente;
import java.awt.*;
import java.awt.event.*;
import java.text.Normalizer;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

/** Selector visual: solo selecciona, no modifica datos ni abre conexiones. */
public final class DialogBuscarClienteV2 extends JDialog {
    private static final Color AZUL = new Color(31, 82, 161);
    private static final Color OSCURO = new Color(17, 43, 76);
    private static final Color FONDO = new Color(245, 248, 253);
    private final JTextField buscar = new JTextField();
    private final JLabel contador = new JLabel();
    private final DefaultTableModel modelo = new DefaultTableModel(new Object[]{"ID", "NOMBRE Y APELLIDO"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 ? Integer.class : String.class; }
    };
    private final JTable tabla = new JTable(modelo);
    private final List<Cliente> origen;
    private Cliente elegido;

    private DialogBuscarClienteV2(Window parent, List<Cliente> clientes) {
        super(parent, "Seleccionar cliente", ModalityType.APPLICATION_MODAL);
        origen = new ArrayList<>(clientes);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        VentanasAdaptativasV2.ajustar(this, parent, 780, 550);
        JPanel raiz = new JPanel(new BorderLayout(0, 16));
        raiz.setBackground(FONDO);
        raiz.setBorder(new EmptyBorder(22, 24, 20, 24));
        setContentPane(raiz);

        JPanel cabecera = new JPanel(new BorderLayout(0, 5));
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel("Buscar cliente");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 23));
        titulo.setForeground(OSCURO);
        JLabel ayuda = new JLabel("Seleccioná un cliente para continuar con el préstamo");
        ayuda.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        ayuda.setForeground(new Color(104, 121, 143));
        cabecera.add(titulo, BorderLayout.NORTH);
        cabecera.add(ayuda, BorderLayout.SOUTH);

        JPanel superior = new JPanel(new BorderLayout(0, 13));
        superior.setOpaque(false);
        superior.add(cabecera, BorderLayout.NORTH);
        JPanel cajaBusqueda = new JPanel(new BorderLayout(11, 0));
        cajaBusqueda.setBackground(Color.WHITE);
        cajaBusqueda.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(208, 222, 239)), new EmptyBorder(11, 14, 11, 14)));
        JLabel lupa = new JLabel("⌕");
        lupa.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 24));
        lupa.setForeground(AZUL);
        cajaBusqueda.add(lupa, BorderLayout.WEST);
        buscar.setBorder(null);
        buscar.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        buscar.setToolTipText("Buscar por nombre, apellido o número de cliente");
        cajaBusqueda.add(buscar, BorderLayout.CENTER);
        superior.add(cajaBusqueda, BorderLayout.SOUTH);
        raiz.add(superior, BorderLayout.NORTH);

        tabla.setRowHeight(39);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setForeground(OSCURO);
        tabla.setBackground(Color.WHITE);
        tabla.setSelectionBackground(new Color(214, 232, 255));
        tabla.setSelectionForeground(OSCURO);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(234, 239, 246));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        JTableHeader encabezado = tabla.getTableHeader();
        encabezado.setBackground(AZUL);
        encabezado.setForeground(Color.WHITE);
        encabezado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        encabezado.setPreferredSize(new Dimension(0, 42));
        encabezado.setReorderingAllowed(false);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(0).setMaxWidth(120);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean selected, boolean focus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, selected, focus, r, c);
                if (!selected) comp.setBackground(r % 2 == 0 ? Color.WHITE : new Color(245, 249, 255));
                setBorder(new EmptyBorder(0, 12, 0, 8));
                return comp;
            }
        });
        tabla.setDefaultRenderer(Integer.class, tabla.getDefaultRenderer(Object.class));
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(208, 222, 239)));
        scroll.getViewport().setBackground(Color.WHITE);
        raiz.add(scroll, BorderLayout.CENTER);

        JPanel inferior = new JPanel(new BorderLayout());
        inferior.setOpaque(false);
        contador.setForeground(new Color(102, 121, 144));
        contador.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        inferior.add(contador, BorderLayout.WEST);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        acciones.setOpaque(false);
        JButton cancelar = boton("Cancelar", Color.WHITE, OSCURO);
        cancelar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(205, 216, 231)), new EmptyBorder(10, 17, 10, 17)));
        JButton seleccionar = boton("Seleccionar cliente", AZUL, Color.WHITE);
        seleccionar.setIcon(new IconoBotonV2(IconoBotonV2.Tipo.CONFIRMAR, Color.WHITE));
        seleccionar.setEnabled(false);
        cancelar.addActionListener(e -> dispose());
        seleccionar.addActionListener(e -> seleccionar());
        tabla.getSelectionModel().addListSelectionListener(e -> seleccionar.setEnabled(tabla.getSelectedRow() >= 0));
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) seleccionar(); }
        });
        acciones.add(cancelar);
        acciones.add(seleccionar);
        inferior.add(acciones, BorderLayout.EAST);
        raiz.add(inferior, BorderLayout.SOUTH);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        filtrar();
        SwingUtilities.invokeLater(buscar::requestFocusInWindow);
    }

    private JButton boton(String texto, Color fondo, Color textoColor) {
        JButton b = new JButton(texto);
        b.setBackground(fondo);
        b.setForeground(textoColor);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(11, 18, 11, 18));
        return b;
    }
    private static String normalizar(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }
    private void filtrar() {
        String texto = normalizar(buscar.getText());
        modelo.setRowCount(0);
        for (Cliente c : origen) {
            if (texto.isEmpty() || normalizar(c.nombre).contains(texto) || String.valueOf(c.id).contains(texto)) {
                modelo.addRow(new Object[]{c.id, c.nombre});
            }
        }
        contador.setText(modelo.getRowCount() + " cliente(s) encontrado(s)");
    }
    private void seleccionar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        int id = (Integer) modelo.getValueAt(tabla.convertRowIndexToModel(fila), 0);
        for (Cliente c : origen) if (c.id == id) { elegido = c; break; }
        dispose();
    }
    public static Cliente mostrar(Component parent, List<Cliente> clientes) {
        Window ventana = SwingUtilities.getWindowAncestor(parent);
        DialogBuscarClienteV2 dialogo = new DialogBuscarClienteV2(ventana, clientes);
        dialogo.setVisible(true);
        return dialogo.elegido;
    }
}
