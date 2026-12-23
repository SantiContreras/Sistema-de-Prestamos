package VistaV2;

import Config.ConexionV2;
import java.awt.*;
import java.sql.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Buscador de clientes/planes y descripción de mora por versión. Solo lectura. */
public final class SelectorPrestaminV2 {
    private SelectorPrestaminV2() {}
    public static String mora(int version) {
        if (version <= 0) return "Mora: sin información";
        String sql="SELECT mora_habilitada,mora_tasa_diaria,mora_dias_gracia,mora_tope_porcentaje FROM plan_financiacion_version WHERE id_version=?";
        try(Connection c=ConexionV2.obtenerConexion()) {
            if(!"prestamin_v2".equalsIgnoreCase(c.getCatalog())) return "Mora: base no validada";
            try(PreparedStatement ps=c.prepareStatement(sql)) {
                ps.setInt(1,version);
                try(ResultSet r=ps.executeQuery()) {
                    if(!r.next()) return "Mora: versión no encontrada";
                    if(!r.getBoolean(1)) return "SIN MORA";
                    return "CON MORA  |  "+r.getBigDecimal(2).stripTrailingZeros().toPlainString()+"% diario  |  "+r.getInt(3)+" días de gracia  |  tope "+r.getBigDecimal(4).stripTrailingZeros().toPlainString()+"%";
                }
            }
        } catch(SQLException ex) { return "Mora: no disponible ("+ex.getMessage()+")"; }
    }
    public static <T> T buscar(Component parent,String titulo,java.util.List<T> opciones,java.util.function.Function<T,String> detalle) {
        Window owner=SwingUtilities.getWindowAncestor(parent);
        JDialog d=new JDialog(owner,titulo,Dialog.ModalityType.APPLICATION_MODAL);
        d.setLayout(new BorderLayout(8,8));d.getContentPane().setBackground(new Color(245,249,255));
        JPanel cab=new JPanel(new BorderLayout(0,8));cab.setBackground(Color.WHITE);cab.setBorder(new EmptyBorder(18,20,12,20));
        JLabel encabezado=new JLabel(titulo);encabezado.setFont(new Font("Segoe UI",Font.BOLD,19));encabezado.setForeground(new Color(19,62,110));cab.add(encabezado,BorderLayout.NORTH);
        JTextField filtro=new JTextField();filtro.setFont(new Font("Segoe UI",Font.PLAIN,15));filtro.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(202,218,236)),new EmptyBorder(9,12,9,12)));
        filtro.putClientProperty("JTextField.placeholderText","Buscar por nombre o documento");cab.add(filtro,BorderLayout.SOUTH);d.add(cab,BorderLayout.NORTH);
        DefaultListModel<T> m=new DefaultListModel<>();JList<T> lista=new JList<>(m);lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);lista.setFixedCellHeight(64);
        lista.setCellRenderer((l,v,i,sel,focus)->{
            JPanel panel=new JPanel(new GridLayout(2,1,0,3));panel.setBorder(new EmptyBorder(9,14,8,14));panel.setBackground(sel?new Color(215,234,255):i%2==0?Color.WHITE:new Color(246,249,254));
            JLabel nombre=new JLabel(String.valueOf(v));nombre.setFont(new Font("Segoe UI",Font.BOLD,13));nombre.setForeground(new Color(19,62,110));
            JLabel info=new JLabel(detalle.apply(v));info.setFont(new Font("Segoe UI",Font.PLAIN,11));info.setForeground(new Color(78,103,132));panel.add(nombre);panel.add(info);return panel;
        });
        Runnable actualizar=()->{String q=filtro.getText().trim().toLowerCase(java.util.Locale.ROOT);m.clear();for(T x:opciones){String s=(String.valueOf(x)+" "+detalle.apply(x)).toLowerCase(java.util.Locale.ROOT);if(s.contains(q))m.addElement(x);}if(!m.isEmpty())lista.setSelectedIndex(0);};
        filtro.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){actualizar.run();}public void removeUpdate(DocumentEvent e){actualizar.run();}public void changedUpdate(DocumentEvent e){actualizar.run();}});actualizar.run();
        d.add(new JScrollPane(lista),BorderLayout.CENTER);final Object[] elegido={null};
        JPanel pie=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10));pie.setBackground(Color.WHITE);
        JButton cancelar=new JButton("Cancelar"),aceptar=new JButton("Seleccionar");aceptar.setBackground(new Color(21,119,89));aceptar.setForeground(Color.WHITE);aceptar.setFocusPainted(false);
        cancelar.addActionListener(e->d.dispose());aceptar.addActionListener(e->{elegido[0]=lista.getSelectedValue();d.dispose();});
        lista.addMouseListener(new java.awt.event.MouseAdapter(){public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2)aceptar.doClick();}});
        filtro.addActionListener(e->aceptar.doClick());pie.add(cancelar);pie.add(aceptar);d.add(pie,BorderLayout.SOUTH);
        d.setSize(690,540);d.setLocationRelativeTo(parent);SwingUtilities.invokeLater(filtro::requestFocusInWindow);d.setVisible(true);
        @SuppressWarnings("unchecked") T result=(T)elegido[0];return result;
    }
}
