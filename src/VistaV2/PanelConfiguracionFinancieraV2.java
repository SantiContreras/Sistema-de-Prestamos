package VistaV2;

import Config.ConexionV2;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.*;

/** Prestamin: panel financiero modernizado, compatible con MariaDB 10.6. */
public class PanelConfiguracionFinancieraV2 extends JInternalFrame {
    private static final Color AZUL = PremiumUIV2.AZUL;
    private static final Color AZUL_OSCURO = PremiumUIV2.NAVY;
    private static final Color FONDO = PremiumUIV2.FONDO;
    private static final Color TEXTO = PremiumUIV2.TEXTO;
    private static final Color SUAVE = PremiumUIV2.SUAVE;
    private static final Color BORDE = PremiumUIV2.LINEA;
    private final DefaultTableModel modelo = new DefaultTableModel(
        new Object[]{"ID", "Plan", "Tipo", "Estado", "Versión", "Tasa %", "Período", "Método", "Frecuencia", "Cuotas", "Desde", "Mora", "Diaria %", "Gracia", "Tope %"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtDescripcion = new JTextField();
    private final JComboBox<String> cbTipo = new JComboBox<>(new String[]{"NORMAL", "DIFERENCIADO", "BIEN"});
    private final JComboBox<String> cbFrecuencia = new JComboBox<>(new String[]{"SEMANAL", "MENSUAL"});
    private final JComboBox<String> cbMetodo = new JComboBox<>(new String[]{"INTERES_SIMPLE_FIJO"});
    private final JTextField txtTasa = new JTextField("30.00");
    private final JSpinner spCuotas = new JSpinner(new SpinnerNumberModel(4, 1, 600, 1));
    private final JCheckBox chkMora = new JCheckBox("Aplicar interés por mora");
    private final JTextField txtMoraDiaria = new JTextField("0.10");
    private final JSpinner spGracia = new JSpinner(new SpinnerNumberModel(3, 0, 365, 1));
    private final JTextField txtTopeMora = new JTextField("20.00");
    private final JComboBox<String> cbInicioMora = new JComboBox<>(new String[]{"DESPUES_GRACIA", "RETROACTIVA"});
    private final JComboBox<String> cbOrdenMora = new JComboBox<>(new String[]{"CUOTA_PRIMERO", "MORA_PRIMERO"});
    private final JLabel estado = new JLabel("Listo para administrar planes");
    private final JLabel contador = new JLabel("0 planes registrados");
    private final JLabel seleccion = new JLabel("Ningún plan seleccionado");

    public PanelConfiguracionFinancieraV2() { this(true); }
    PanelConfiguracionFinancieraV2(boolean consultarDatos) {
        super("Configuración financiera | Prestamin", true, true, true, true);
        setSize(1260, 770);
        setMinimumSize(new Dimension(0, 0));
        if (getUI() instanceof javax.swing.plaf.basic.BasicInternalFrameUI)
            ((javax.swing.plaf.basic.BasicInternalFrameUI)getUI()).setNorthPane(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(FONDO);
        setFrameIcon(new VectorIcon("settings", AZUL, 17));

        add(contenido(), BorderLayout.CENTER);
        add(pie(), BorderLayout.SOUTH);
        if(consultarDatos) cargarPlanes();
    }

    private JPanel encabezado() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, BORDE),
            new EmptyBorder(20, 26, 18, 26)));
        JPanel titulos = new JPanel(new GridLayout(2, 1, 0, 5));
        titulos.setOpaque(false);
        JLabel titulo = new JLabel("Configuración financiera", new VectorIcon("settings", AZUL, 27), SwingConstants.LEFT);
        titulo.setIconTextGap(12);
        titulo.setForeground(AZUL_OSCURO);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 25));
        JLabel subtitulo = new JLabel("Administrá planes, tasas y versiones de financiación desde un solo lugar");
        subtitulo.setForeground(SUAVE);
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        titulos.add(titulo);
        titulos.add(subtitulo);
        panel.add(titulos, BorderLayout.CENTER);
        JLabel chip = new JLabel("  BASE PRESTAMIN V2  ");
        chip.setOpaque(true);
        chip.setBackground(new Color(229, 240, 255));
        chip.setForeground(AZUL);
        chip.setFont(new Font("Segoe UI", Font.BOLD, 11));
        chip.setBorder(new EmptyBorder(9, 12, 9, 12));
        panel.add(chip, BorderLayout.EAST);
        return panel;
    }

    private JPanel contenido() {
        JPanel principal = new JPanel(new BorderLayout(0, 5));
        principal.setOpaque(false);
        principal.setBorder(new EmptyBorder(2, 7, 5, 7));

        RoundedPanel tablaCard = new RoundedPanel(Color.WHITE, 16);
        tablaCard.setLayout(new BorderLayout(0, 12));
        tablaCard.setBorder(new EmptyBorder(5, 8, 5, 8));
        JPanel tablaTitulo = new JPanel(new BorderLayout());
        tablaTitulo.setOpaque(false);
        JLabel etiqueta = new JLabel("Planes financieros", new VectorIcon("list", AZUL, 18), SwingConstants.LEFT);
        etiqueta.setIconTextGap(9);
        etiqueta.setFont(new Font("Segoe UI", Font.BOLD, 16));
        etiqueta.setForeground(TEXTO);
        contador.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        contador.setForeground(SUAVE);
        tablaTitulo.add(etiqueta, BorderLayout.WEST);
        tablaTitulo.add(contador, BorderLayout.EAST);
        tablaCard.add(tablaTitulo, BorderLayout.NORTH);
        configurarTabla();
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(new LineBorder(BORDE, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        tablaCard.add(scroll, BorderLayout.CENTER);
        principal.add(tablaCard, BorderLayout.CENTER);

        RoundedPanel formularioCard = new RoundedPanel(Color.WHITE, 16);
        formularioCard.setLayout(new BorderLayout(0, 4));
        formularioCard.setBorder(new EmptyBorder(5, 8, 5, 8));
        JPanel tituloForm = new JPanel(new BorderLayout());
        tituloForm.setOpaque(false);
        JLabel encabezado = new JLabel("Datos del plan", new VectorIcon("edit", AZUL, 18), SwingConstants.LEFT);
        encabezado.setIconTextGap(9);
        encabezado.setFont(new Font("Segoe UI", Font.BOLD, 16));
        encabezado.setForeground(TEXTO);
        seleccion.setForeground(SUAVE);
        seleccion.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tituloForm.add(encabezado, BorderLayout.WEST);
        tituloForm.add(seleccion, BorderLayout.EAST);
        formularioCard.add(tituloForm, BorderLayout.NORTH);

        JPanel campos = new JPanel(new GridBagLayout());
        campos.setOpaque(false);
        configurarEntrada(txtNombre); configurarEntrada(txtDescripcion);
        configurarEntrada(txtTasa);
        configurarCombo(cbTipo); configurarCombo(cbFrecuencia); configurarCombo(cbMetodo);
        configurarSpinner(spCuotas);
        agregarCampo(campos, "NOMBRE DEL PLAN", txtNombre, 0, 0, 2);
        agregarCampo(campos, "DESCRIPCIÓN", txtDescripcion, 0, 2, 2);
        agregarCampo(campos, "TIPO DE PRODUCTO", cbTipo, 0, 4, 1);
        agregarCampo(campos, "FRECUENCIA DE COBRO", cbFrecuencia, 0, 5, 1);
        agregarCampo(campos, "INTERÉS TOTAL (%)", txtTasa, 0, 6, 1);
        agregarCampo(campos, "CANTIDAD DE CUOTAS", spCuotas, 0, 7, 1);
        agregarCampo(campos, "MÉTODO DE CÁLCULO", cbMetodo, 0, 8, 2);
        JPanel bloqueCampos = new JPanel(new BorderLayout(0, 8));
        bloqueCampos.setOpaque(false);
        bloqueCampos.add(campos, BorderLayout.NORTH);
        JPanel mora = new JPanel(new GridBagLayout());
        mora.setOpaque(false);
        mora.setBorder(BorderFactory.createTitledBorder(
            new LineBorder(BORDE), "Política de mora (por versión del plan)"));
        chkMora.setOpaque(false);
        chkMora.setForeground(TEXTO);
        GridBagConstraints mg = new GridBagConstraints();
        mg.gridx=0; mg.gridy=0; mg.gridwidth=6; mg.anchor=GridBagConstraints.WEST;
        mg.insets=new Insets(3, 8, 6, 8);
        mora.add(chkMora,mg);
        configurarEntrada(txtMoraDiaria); configurarEntrada(txtTopeMora);
        configurarSpinner(spGracia); configurarCombo(cbInicioMora); configurarCombo(cbOrdenMora);
        agregarCampo(mora,"MORA DIARIA (%)",txtMoraDiaria,1,0,1);
        agregarCampo(mora,"DÍAS DE GRACIA",spGracia,1,1,1);
        agregarCampo(mora,"TOPE MORA (%)",txtTopeMora,1,2,1);
        agregarCampo(mora,"INICIO DEL CÁLCULO",cbInicioMora,1,3,1);
        agregarCampo(mora,"ORDEN DE COBRO",cbOrdenMora,1,4,2);
        chkMora.addActionListener(e -> activarCamposMora());
        activarCamposMora();
        bloqueCampos.add(mora,BorderLayout.CENTER);
        formularioCard.add(bloqueCampos, BorderLayout.CENTER);

        JPanel pieFormulario = new JPanel(new BorderLayout(0, 8));
        pieFormulario.setOpaque(false);
        JLabel nota = new JLabel("La tasa corresponde al plazo completo, no a una tasa semanal ni mensual.");
        nota.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        nota.setForeground(SUAVE);
        pieFormulario.add(nota, BorderLayout.NORTH);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        acciones.setOpaque(false);
        acciones.add(boton("Crear plan", "plus", AZUL, Color.WHITE, this::crearPlan));
        acciones.add(boton("Nueva versión", "layers", new Color(35, 133, 110), Color.WHITE, this::nuevaVersion));
        acciones.add(boton("Activar / desactivar", "power", new Color(239, 245, 253), AZUL_OSCURO, this::cambiarEstado));
        acciones.add(boton("Actualizar lista", "refresh", new Color(239, 245, 253), AZUL_OSCURO, this::cargarPlanes));
        pieFormulario.add(acciones, BorderLayout.SOUTH);
        formularioCard.add(pieFormulario, BorderLayout.SOUTH);
        JScrollPane formScroll = new JScrollPane(formularioCard);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        formScroll.setMinimumSize(new Dimension(0,90));
        tablaCard.setMinimumSize(new Dimension(0,100));
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tablaCard, formScroll);
        division.setBorder(null);
        division.setResizeWeight(0.36);
        division.setContinuousLayout(true);
        division.setOneTouchExpandable(true);
        principal.add(division, BorderLayout.CENTER);
        SwingUtilities.invokeLater(() -> division.setDividerLocation(division.getHeight()<650?0.34:0.45));
        return principal;
    }

    private JPanel pie() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AZUL_OSCURO);
        p.setBorder(new EmptyBorder(4, 8, 4, 8));
        estado.setForeground(Color.WHITE);
        estado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        p.add(estado, BorderLayout.WEST);
        JLabel firma = new JLabel("PRESTAMIN  |  Configuración financiera");
        firma.setForeground(new Color(203, 224, 251));
        firma.setFont(new Font("Segoe UI", Font.BOLD, 11));
        p.add(firma, BorderLayout.EAST);
        return p;
    }

    private void configurarTabla() {
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setRowHeight(26);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(new Color(219, 234, 255));
        tabla.setSelectionForeground(AZUL_OSCURO);
        tabla.setAutoCreateRowSorter(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.setFillsViewportHeight(true);
        JTableHeader cabecera = tabla.getTableHeader();
        cabecera.setReorderingAllowed(false);
        cabecera.setPreferredSize(new Dimension(0, 28));
        cabecera.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                l.setOpaque(true); l.setBackground(AZUL); l.setForeground(Color.WHITE);
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setBorder(new EmptyBorder(0, 10, 0, 4));
                return l;
            }
        });
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                l.setBorder(new EmptyBorder(0, 10, 0, 4));
                if (!sel) {
                    l.setBackground(r % 2 == 0 ? Color.WHITE : new Color(245, 249, 255));
                    l.setForeground(c == 3 ? ("ACTIVO".equals(v) ? new Color(23, 125, 91) : new Color(166, 86, 55)) : TEXTO);
                } else { l.setBackground(new Color(219, 234, 255)); l.setForeground(AZUL_OSCURO); }
                return l;
            }
        });
        int[] anchos = {50, 190, 120, 90, 75, 85, 125, 170, 110, 75, 120, 105, 90, 70, 85};
        for (int i = 0; i < anchos.length; i++) tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                int row = tabla.convertRowIndexToModel(tabla.getSelectedRow());
                txtNombre.setText(String.valueOf(modelo.getValueAt(row, 1)));
                cbTipo.setSelectedItem(modelo.getValueAt(row, 2));
                if (modelo.getValueAt(row, 5) != null) txtTasa.setText(String.valueOf(modelo.getValueAt(row, 5)));
                if (modelo.getValueAt(row, 8) != null) cbFrecuencia.setSelectedItem(modelo.getValueAt(row, 8));
                if (modelo.getValueAt(row, 9) != null) spCuotas.setValue(Integer.parseInt(String.valueOf(modelo.getValueAt(row, 9))));
                if (modelo.getValueAt(row, 7) != null) cbMetodo.setSelectedItem(modelo.getValueAt(row, 7));
                seleccion.setText("Plan seleccionado: #" + modelo.getValueAt(row, 0));
                cargarMoraVersion(Integer.parseInt(String.valueOf(modelo.getValueAt(row,0))));
            }
        });
    }

    private void agregarCampo(JPanel p, String titulo, JComponent control, int fila, int col, int span) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = col; g.gridy = fila * 2; g.gridwidth = span;
        g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        g.insets = new Insets(1, 3, 2, 3);
        JLabel label = new JLabel(titulo);
        label.setForeground(new Color(79, 104, 143));
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        p.add(label, g);
        g.gridy++; g.insets = new Insets(0, 3, 3, 3);
        control.setPreferredSize(new Dimension(100, 27));
        p.add(control, g);
    }

    private void configurarEntrada(JTextField t) {
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setForeground(TEXTO); t.setBackground(new Color(251, 253, 255));
        t.setCaretColor(AZUL);
        t.setBorder(new CompoundBorder(new LineBorder(BORDE, 1, true), new EmptyBorder(5, 11, 5, 11)));
    }
    private void configurarCombo(JComboBox<String> cb) {
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cb.setForeground(TEXTO);
        cb.setBackground(new Color(251, 253, 255));
        cb.setFocusable(false);
        cb.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(new VectorIcon("down", AZUL, 12));
                b.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 8));
                b.setContentAreaFilled(false); b.setFocusPainted(false);
                return b;
            }
        });
        cb.setBorder(new LineBorder(BORDE, 1, true));
        cb.setToolTipText(java.util.Objects.toString(cb.getSelectedItem(), ""));
        cb.addActionListener(e->cb.setToolTipText(java.util.Objects.toString(cb.getSelectedItem(), "")));
    }
    private void configurarSpinner(JSpinner s) {
        s.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        s.setBorder(new LineBorder(BORDE, 1, true));
        if (s.getEditor() instanceof JSpinner.DefaultEditor) {
            ((JSpinner.DefaultEditor)s.getEditor()).getTextField().setBorder(new EmptyBorder(4, 10, 4, 4));
        }
    }
    private JButton boton(String texto, String icono, Color fondo, Color letra, Runnable accion) {
        JButton b = new JButton(texto, new VectorIcon(icono, letra, 15)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isPressed() ? fondo.darker() : getModel().isRollover() ?
                    new Color(Math.max(0, fondo.getRed()-9), Math.max(0, fondo.getGreen()-9), Math.max(0, fondo.getBlue()-9)) : fondo;
                g2.setColor(bg); g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose(); super.paintComponent(g);
            }
        };
        b.setForeground(letra); b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setIconTextGap(8); b.setFocusPainted(false); b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(5, 9, 5, 9));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> accion.run());
        return b;
    }
    private static class RoundedPanel extends JPanel {
        private final Color fondo; private final int radio;
        RoundedPanel(Color fondo, int radio) { this.fondo=fondo; this.radio=radio; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fondo); g2.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radio,radio);
            g2.setColor(BORDE); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,radio,radio);
            g2.dispose(); super.paintComponent(g);
        }
    }
    private static class VectorIcon implements Icon {
        private final String tipo; private final Color color; private final int size;
        VectorIcon(String tipo, Color color, int size) {this.tipo=tipo;this.color=color;this.size=size;}
        @Override public int getIconWidth(){return size;}
        @Override public int getIconHeight(){return size;}
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D z=(Graphics2D)g.create(); z.translate(x,y); z.scale(size/20.0,size/20.0);
            z.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            z.setColor(color);z.setStroke(new BasicStroke(2.1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            switch(tipo) {
                case "plus": z.drawLine(10,3,10,17);z.drawLine(3,10,17,10);break;
                case "refresh": z.drawArc(3,3,14,14,35,280);z.drawLine(16,2,17,8);z.drawLine(17,8,11,7);break;
                case "power": z.drawArc(3,3,14,14,140,260);z.drawLine(10,1,10,11);break;
                case "layers": z.drawRoundRect(3,2,14,12,2,2);z.drawLine(5,16,15,16);z.drawLine(7,19,13,19);break;
                case "list": for(int i=4;i<18;i+=6){z.fillOval(2,i,2,2);z.drawLine(7,i+1,18,i+1);}break;
                case "edit": z.drawRect(3,4,12,13);z.drawLine(8,12,17,3);z.drawLine(7,15,10,14);break;
                case "down": z.drawLine(4,7,10,13);z.drawLine(10,13,16,7);break;
                default: z.drawOval(3,3,14,14);z.drawOval(8,8,4,4);z.drawLine(10,0,10,3);z.drawLine(10,17,10,20);z.drawLine(0,10,3,10);z.drawLine(17,10,20,10);
            }
            z.dispose();
        }
    }

    /** Única conexión permitida: Config.ConexionV2, validada para prestamin_v2. */
    private Connection conectarV2() throws SQLException {
        Connection c = ConexionV2.obtenerConexion();
        if (!"prestamin_v2".equalsIgnoreCase(c.getCatalog())) {
            c.close();
            throw new SQLException("Operación bloqueada: la base no es prestamin_v2.");
        }
        return c;
    }
    private void cargarPlanes() {
        String sql = "SELECT p.id_plan,p.nombre,p.tipo_producto,p.activo,v.numero_version,v.tasa_porcentaje,"+
            "v.periodo_tasa,v.metodo_calculo,v.frecuencia_pago,v.cantidad_cuotas,v.vigencia_desde,v.mora_habilitada,v.mora_tasa_diaria,v.mora_dias_gracia,v.mora_tope_porcentaje " +
            "FROM plan_financiacion p LEFT JOIN plan_financiacion_version v ON v.id_version=("+
            "SELECT v2.id_version FROM plan_financiacion_version v2 WHERE v2.id_plan=p.id_plan " +
            "ORDER BY v2.numero_version DESC LIMIT 1) ORDER BY p.id_plan";
        try (Connection c = conectarV2(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            modelo.setRowCount(0);
            seleccion.setText("Ningún plan seleccionado");
            while (rs.next()) modelo.addRow(new Object[]{rs.getInt(1),rs.getString(2),rs.getString(3),
                rs.getBoolean(4) ? "ACTIVO" : "INACTIVO",rs.getObject(5),rs.getObject(6),
                rs.getString(7),rs.getString(8),rs.getString(9),rs.getObject(10),rs.getDate(11),
                rs.getBoolean(12)?"CON MORA":"SIN MORA",rs.getObject(13),rs.getObject(14),rs.getObject(15)});
            estado.setText("Planes encontrados: " + modelo.getRowCount() + "  |  Base: prestamin_v2");
            contador.setText(modelo.getRowCount() + " planes registrados");
        } catch (SQLException e) { modelo.setRowCount(0); error(e); }
    }
    private void activarCamposMora() {
        boolean activo=chkMora.isSelected();
        txtMoraDiaria.setEnabled(activo);
        spGracia.setEnabled(activo);
        txtTopeMora.setEnabled(activo);
        cbInicioMora.setEnabled(activo);
        cbOrdenMora.setEnabled(activo);
    }
    private BigDecimal porcentajeMora(JTextField campo, String nombre) {
        BigDecimal valor = new BigDecimal(campo.getText().trim().replace(',', '.'));
        if (valor.signum()<0 || valor.compareTo(new BigDecimal("100"))>0)
            throw new IllegalArgumentException(nombre+" debe estar entre 0 y 100 %.");
        return valor;
    }
    private void cargarMoraVersion(int idPlan) {
        String sql="SELECT mora_habilitada,mora_tasa_diaria,mora_dias_gracia,mora_tope_porcentaje,"+
                   "mora_inicio,mora_orden_cobro FROM plan_financiacion_version "+
                   "WHERE id_plan=? ORDER BY numero_version DESC LIMIT 1";
        try(Connection c=conectarV2();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,idPlan);
            try(ResultSet rs=ps.executeQuery()){
                if(rs.next()){
                    chkMora.setSelected(rs.getBoolean(1));
                    txtMoraDiaria.setText(rs.getBigDecimal(2).toPlainString());
                    spGracia.setValue(rs.getInt(3));
                    txtTopeMora.setText(rs.getBigDecimal(4).toPlainString());
                    cbInicioMora.setSelectedItem(rs.getString(5));
                    cbOrdenMora.setSelectedItem(rs.getString(6));
                    activarCamposMora();
                }
            }
        }catch(SQLException e){error(e);}
    }
    private BigDecimal tasaValida() {
        BigDecimal tasa = new BigDecimal(txtTasa.getText().trim().replace(',', '.'));
        if (tasa.signum() < 0 || tasa.compareTo(new BigDecimal("10000")) > 0)
            throw new IllegalArgumentException("La tasa debe estar entre 0 y 10000 %.");
        return tasa;
    }
    private int seleccionado() {
        int r = tabla.getSelectedRow();
        if (r < 0) throw new IllegalArgumentException("Seleccioná un plan de la tabla.");
        return Integer.parseInt(String.valueOf(modelo.getValueAt(tabla.convertRowIndexToModel(r), 0)));
    }
    private void crearPlan() {
        try {
            ServicioV2.AuditoriaOperadorV2.admin();
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) throw new IllegalArgumentException("Ingresá el nombre del plan.");
            BigDecimal tasa = tasaValida();
            if (tabla.getSelectedRow() >= 0) {
                throw new IllegalArgumentException("Hay un plan seleccionado. Para cambiar su tasa usá 'Nueva versión'. Para crear otro plan, quitá primero la selección de la tabla.");
            }
            try (Connection c = conectarV2()) {
                c.setAutoCommit(false);
                try {
                    int id;
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO plan_financiacion(nombre,descripcion,tipo_producto,activo) VALUES(?,?,?,1)", Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1,nombre); ps.setString(2,txtDescripcion.getText().trim());
                        ps.setString(3,String.valueOf(cbTipo.getSelectedItem())); ps.executeUpdate();
                        try (ResultSet rs = ps.getGeneratedKeys()) {
                            if (!rs.next()) throw new SQLException("No se obtuvo ID del plan.");
                            id = rs.getInt(1);
                        }
                    }
                    insertarVersion(c,id,1,tasa);
                    ServicioV2.AuditoriaOperadorV2.registrar(c,"CREAR_PLAN","plan_financiacion",id,"Versión 1");
                    c.commit();
                } catch (Exception e) { c.rollback(); throw e; }
            }
            cargarPlanes(); JOptionPane.showMessageDialog(this,"Plan creado correctamente.");
        } catch (Exception e) { error(e); }
    }
    private void insertarVersion(Connection c,int id,int numero,BigDecimal tasa) throws SQLException {
        BigDecimal tasaMora=porcentajeMora(txtMoraDiaria,"La tasa diaria de mora");
        BigDecimal tope=porcentajeMora(txtTopeMora,"El tope de mora");
        if(chkMora.isSelected() && tasaMora.signum()==0)
            throw new IllegalArgumentException("La tasa diaria de mora debe ser mayor a cero.");
        String sql = "INSERT INTO plan_financiacion_version("+
            "id_plan,numero_version,tasa_porcentaje,periodo_tasa,metodo_calculo,"+
            "frecuencia_pago,cantidad_cuotas,vigencia_desde,mora_habilitada,"+
            "mora_tasa_diaria,mora_dias_gracia,mora_tope_porcentaje,mora_inicio,mora_orden_cobro) "+
            "VALUES(?, ?, ?, 'TOTAL_PLAZO', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1,id); ps.setInt(2,numero); ps.setBigDecimal(3,tasa);
            ps.setString(4,String.valueOf(cbMetodo.getSelectedItem()));
            ps.setString(5,String.valueOf(cbFrecuencia.getSelectedItem()));
            ps.setInt(6,(Integer)spCuotas.getValue()); ps.setDate(7,Date.valueOf(LocalDate.now()));
            ps.setBoolean(8,chkMora.isSelected());
            ps.setBigDecimal(9,tasaMora);
            ps.setInt(10,(Integer)spGracia.getValue());
            ps.setBigDecimal(11,tope);
            ps.setString(12,String.valueOf(cbInicioMora.getSelectedItem()));
            ps.setString(13,String.valueOf(cbOrdenMora.getSelectedItem()));
            ps.executeUpdate();
        }
    }
    private void nuevaVersion() {
        try {
            ServicioV2.AuditoriaOperadorV2.admin();
            int id = seleccionado(); BigDecimal tasa = tasaValida();
            int ok = JOptionPane.showConfirmDialog(this,"¿Crear una nueva versión para el plan #"+id+"?\nLas versiones anteriores se conservarán.","Confirmar",JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
            try (Connection c = conectarV2()) {
                c.setAutoCommit(false);
                try {
                    // Serializar versiones del mismo plan bloqueando su fila principal.
                    try (PreparedStatement lock = c.prepareStatement(
                            "SELECT id_plan FROM plan_financiacion WHERE id_plan=? FOR UPDATE")) {
                        lock.setInt(1, id);
                        try (ResultSet locked = lock.executeQuery()) {
                            if (!locked.next()) throw new SQLException("El plan ya no existe.");
                        }
                    }
                    int siguiente;
                    try (PreparedStatement ps = c.prepareStatement("SELECT COALESCE(MAX(numero_version),0)+1 FROM plan_financiacion_version WHERE id_plan=?")) {
                        ps.setInt(1,id);
                        try (ResultSet rs = ps.executeQuery()) { rs.next(); siguiente=rs.getInt(1); }
                    }
                    try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM plan_financiacion_version WHERE id_plan=? AND vigencia_desde>=?")){
                        ps.setInt(1,id);ps.setDate(2,Date.valueOf(LocalDate.now()));try(ResultSet r=ps.executeQuery()){
                            r.next();if(r.getInt(1)>0)throw new SQLException("Ya existe una versión con vigencia de hoy o posterior. Para conservar fechas contractuales, creá otro plan o esperá al próximo día.");
                        }
                    }
                    try(PreparedStatement ps=c.prepareStatement("UPDATE plan_financiacion_version SET vigencia_hasta=? WHERE id_plan=? AND (vigencia_hasta IS NULL OR vigencia_hasta>=?)")){
                        ps.setDate(1,Date.valueOf(LocalDate.now().minusDays(1)));ps.setInt(2,id);ps.setDate(3,Date.valueOf(LocalDate.now()));ps.executeUpdate();
                    }
                    insertarVersion(c,id,siguiente,tasa);
                    ServicioV2.AuditoriaOperadorV2.registrar(c,"NUEVA_VERSION_PLAN","plan_financiacion",id,"Versión "+siguiente);
                    c.commit();
                } catch (Exception e) { c.rollback(); throw e; }
            }
            cargarPlanes(); JOptionPane.showMessageDialog(this,"Nueva versión registrada.");
        } catch (Exception e) { error(e); }
    }
    private void cambiarEstado() {
        try {
            ServicioV2.AuditoriaOperadorV2.admin();
            int id = seleccionado();
            try(Connection c=conectarV2()){
                c.setAutoCommit(false);try(PreparedStatement ps=c.prepareStatement("UPDATE plan_financiacion SET activo=NOT activo WHERE id_plan=? AND COALESCE(descripcion,'')<>'Reconstrucción contractual histórica; no disponible para préstamos nuevos'")){
                    ps.setInt(1,id);if(ps.executeUpdate()!=1)throw new SQLException("No se puede activar un plan exclusivo histórico");
                    ServicioV2.AuditoriaOperadorV2.registrar(c,"CAMBIAR_ESTADO_PLAN","plan_financiacion",id,"Cambio de estado");c.commit();
                }catch(Exception ex){c.rollback();throw ex;}
            }
            cargarPlanes();
        } catch (Exception e) { error(e); }
    }
    private void error(Exception e) {
        estado.setText("Error: " + e.getMessage());
        JOptionPane.showMessageDialog(this,e.getMessage(),"Configuración financiera",JOptionPane.ERROR_MESSAGE);
    }
}
