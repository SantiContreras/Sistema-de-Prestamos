package Vistas;

import ModeloDao.GananciaDashboardDao;
import ModeloDao.CarteraClientesDao;
import Vistas.componentes.ExportadorGananciasExcel;
import java.nio.file.Path;
import javax.swing.table.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import Vistas.componentes.EstadoCellRenderer;
import Vistas.componentes.FormatoMoneda;
import Vistas.componentes.TemaPrestamin;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ResumenGanancia extends JInternalFrame {

    private final GananciaDashboardDao dao = new GananciaDashboardDao();
    private final JComboBox<String> cbMes = new JComboBox<>();
    private final JComboBox<Integer> cbAnio = new JComboBox<>();
    private final JTable tabla = new JTable();
    private final JLabel vPrestado = valor(), vActivos = valor(), vEsperado = valor(), vCobrado = valor(), vPendiente = valor(), vGanancia = valor();
    private final JLabel lblPeriodo = new JLabel();
    private final JTable tablaClientes = new JTable();
    private final JTextField buscarClientes = new JTextField(23);
    private final JComboBox<String> tipoClientes = new JComboBox<>(new String[]{"Todos", "Normales", "Diferenciados"});
    private TableRowSorter<DefaultTableModel> filtroClientes;

    public ResumenGanancia() {
        initUI();
        cargar();
    }

    private void initUI() {
        setTitle("Estado de ganancias");
        setClosable(true);
        setIconifiable(true);
        setResizable(true);
        setSize(1240, 720);
        setPreferredSize(new Dimension(1240, 720));
        setBorder(BorderFactory.createEmptyBorder());
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(TemaPrestamin.FONDO);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));
        setContentPane(root);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel htxt = new JPanel();
        htxt.setOpaque(false);
        htxt.setLayout(new BoxLayout(htxt, BoxLayout.Y_AXIS));
        htxt.add(TemaPrestamin.titulo("Dashboard de ganancias"));
        htxt.add(TemaPrestamin.subtitulo("Cartera activa, cobros esperados y rentabilidad de tus préstamos."));
        head.add(htxt, BorderLayout.WEST);
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filtros.setOpaque(false);
        filtros.add(TemaPrestamin.etiqueta("Período"));
        for (int i = 1; i <= 12; i++) {
            cbMes.addItem(LocalDate.of(2026, i, 1).getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "AR")));
        }
        int y = LocalDate.now().getYear();
        for (int i = y - 4; i <= y + 2; i++) {
            cbAnio.addItem(i);
        }
        cbMes.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        cbAnio.setSelectedItem(y);
        TemaPrestamin.aplicarCombo(cbMes);
        TemaPrestamin.aplicarCombo(cbAnio);
        JButton actualizar = new JButton("Actualizar");
        TemaPrestamin.aplicarBoton(actualizar, true);
        actualizar.addActionListener(e -> cargar());
        filtros.add(cbMes);
        filtros.add(cbAnio);
        filtros.add(actualizar);
        JButton exportar = new JButton("Exportar a Excel");
        TemaPrestamin.aplicarBoton(exportar, true);
        exportar.addActionListener(e -> exportarExcel());
        filtros.add(exportar);
        head.add(filtros, BorderLayout.EAST);
        root.add(head, BorderLayout.NORTH);
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        JPanel cards = new JPanel(new GridLayout(1, 6, 10, 0));
        cards.setOpaque(false);
        cards.add(card("PRESTADO EN EL MES", vPrestado));
        cards.add(card("CLIENTES ACTIVOS", vActivos));
        cards.add(card("A COBRAR EN EL MES", vEsperado));
        cards.add(card("COBRADO DEL MES", vCobrado));
        cards.add(card("PENDIENTE DEL MES", vPendiente));
        cards.add(card("GANANCIA ESTIMADA", vGanancia));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));
        center.add(cards);
        center.add(Box.createVerticalStrut(14));
        JPanel panelTabla = cardPanel("Cartera activa");
        lblPeriodo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblPeriodo.setForeground(TemaPrestamin.TEXTO_SUAVE);
        panelTabla.add(lblPeriodo, BorderLayout.NORTH);
        tabla.setModel(new DefaultTableModel(new Object[][]{}, new String[]{"PRÉSTAMO", "CLIENTE", "CAPITAL", "TOTAL A DEVOLVER", "A COBRAR MES", "COBRADO MES", "PENDIENTE MES", "INTERÉS EST.", "PRÓXIMA CUOTA", "ESTADO PRÉSTAMO", "ESTADO MES"}) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        TemaPrestamin.aplicarTabla(tabla);
        estiloAzul(tabla);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(9).setCellRenderer(new EstadoCellRenderer());
        tabla.getColumnModel().getColumn(10).setCellRenderer(new EstadoCellRenderer());
        for (int c : new int[]{2, 3, 4, 5, 6, 7}) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(FormatoMoneda.renderer());
        }
        panelTabla.add(new JScrollPane(tabla), BorderLayout.CENTER);
        center.add(panelTabla);
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabs.addTab("Resumen de ganancias", center);
        tabs.addTab("Cartera de clientes", crearCartera());
        root.add(tabs, BorderLayout.CENTER);
        JPanel note = new JPanel(new BorderLayout());
        note.setOpaque(false);
        JLabel n = TemaPrestamin.subtitulo("A cobrar en el mes = cuotas con vencimiento en el período seleccionado de préstamos vigentes. Ganancia estimada = total financiado - capital de la cartera activa.");
        note.add(n, BorderLayout.WEST);
        root.add(note, BorderLayout.SOUTH);
    }

    private void exportarExcel() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar reporte de ganancias");
        chooser.setSelectedFile(new java.io.File(String.format("Prestamin_Ganancias_%04d_%02d.xlsx", (Integer) cbAnio.getSelectedItem(), cbMes.getSelectedIndex() + 1)));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Libro de Excel (*.xlsx)", "xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = chooser.getSelectedFile().toPath();
        if (!destino.toString().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx")) {
            destino = java.nio.file.Paths.get(destino.toString() + ".xlsx");
        }
        if (java.nio.file.Files.exists(destino) && JOptionPane.showConfirmDialog(this, "El archivo ya existe. ¿Querés reemplazarlo?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            int mes = cbMes.getSelectedIndex() + 1, anio = (Integer) cbAnio.getSelectedItem();
            GananciaDashboardDao.Resumen resumen = dao.obtenerResumen(mes, anio);
            java.util.List<GananciaDashboardDao.Fila> detalle = dao.obtenerDetalle(mes, anio);
            ExportadorGananciasExcel.exportar(destino, cbMes.getSelectedItem() + " " + anio, resumen, detalle);
            JOptionPane.showMessageDialog(this, "Reporte generado correctamente:\n" + destino, "Exportación a Excel", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo exportar el reporte: " + ex.getMessage(), "Exportación", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargar() {
        try {
            int mes = cbMes.getSelectedIndex() + 1, anio = (Integer) cbAnio.getSelectedItem();
            GananciaDashboardDao.Resumen r = dao.obtenerResumen(mes, anio);
            vPrestado.setText(FormatoMoneda.pesos(r.prestadoMes));
            vActivos.setText(String.valueOf(r.clientesActivos));
            vEsperado.setText(FormatoMoneda.pesos(r.esperadoMes));
            vCobrado.setText(FormatoMoneda.pesos(r.cobradoMes));
            vPendiente.setText(FormatoMoneda.pesos(r.pendienteMes));
            vGanancia.setText(FormatoMoneda.pesos(r.gananciaEstimada));
            lblPeriodo.setText("   Detalle de préstamos vigentes · " + cbMes.getSelectedItem() + " " + anio);
            DefaultTableModel m = (DefaultTableModel) tabla.getModel();
            m.setRowCount(0);
            for (GananciaDashboardDao.Fila f : dao.obtenerDetalle(mes, anio)) {
                m.addRow(new Object[]{f.prestamo, f.cliente, f.capital, f.totalDevolver, f.esperadoMes, f.cobradoMes, f.pendienteMes, f.interesEstimado, f.proximaCuota, f.estado, f.estadoMes});
            }
            cargarClientes();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "No se pudo cargar el dashboard: " + ex.getMessage(), "Ganancias", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel crearCartera() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Buscar cliente o préstamo:"));
        TemaPrestamin.aplicarCampo(buscarClientes);
        filtros.add(buscarClientes);
        filtros.add(new JLabel("Tipo:"));
        TemaPrestamin.aplicarCombo(tipoClientes);
        filtros.add(tipoClientes);
        JButton recargar = new JButton("Actualizar listado");
        TemaPrestamin.aplicarBoton(recargar, true);
        recargar.addActionListener(e -> cargarClientes());
        filtros.add(recargar);
        panel.add(filtros, BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(new Object[]{"PRÉSTAMO", "CLIENTE", "TIPO", "FRECUENCIA", "CAPITAL", "TOTAL", "ABONADO", "SALDO", "ESTADO PRÉSTAMO", "ESTADO CUOTAS"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        tablaClientes.setModel(model);
        TemaPrestamin.aplicarTabla(tablaClientes);
        estiloAzul(tablaClientes);
        for (int c : new int[]{4, 5, 6, 7}) {
            tablaClientes.getColumnModel().getColumn(c).setCellRenderer(FormatoMoneda.renderer());
        }
        for (int c : new int[]{8, 9}) {
            tablaClientes.getColumnModel().getColumn(c).setCellRenderer(new EstadoCellRenderer());
        }
        filtroClientes = new TableRowSorter<>(model);
        tablaClientes.setRowSorter(filtroClientes);
        panel.add(new JScrollPane(tablaClientes), BorderLayout.CENTER);
        Runnable filtrar = () -> {
            String t = buscarClientes.getText().trim();
            String tipo = (String) tipoClientes.getSelectedItem();
            java.util.List<RowFilter<Object, Object>> filtrosLista = new java.util.ArrayList<>();
            if (!t.isEmpty()) {
                filtrosLista.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t), 0, 1, 2, 3));
            }
            if ("Normales".equals(tipo)) {
                filtrosLista.add(RowFilter.regexFilter("(?i)^NORMAL$", 2));
            }
            if ("Diferenciados".equals(tipo)) {
                filtrosLista.add(RowFilter.regexFilter("(?i)^DIFERENCIADO$", 2));
            }
            filtroClientes.setRowFilter(filtrosLista.isEmpty() ? null : RowFilter.andFilter(filtrosLista));
        };
        buscarClientes.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filtrar.run();
            }

            public void removeUpdate(DocumentEvent e) {
                filtrar.run();
            }

            public void changedUpdate(DocumentEvent e) {
                filtrar.run();
            }
        });
        tipoClientes.addActionListener(e -> filtrar.run());
        return panel;
    }

    private void cargarClientes() {
        try {
            DefaultTableModel m = (DefaultTableModel) tablaClientes.getModel();
            m.setRowCount(0);
            for (CarteraClientesDao.Fila f : new CarteraClientesDao().listar()) {
                m.addRow(new Object[]{f.prestamo, f.cliente, f.tipo, f.frecuencia, f.capital, f.total, f.abonado, f.pendiente, f.estado, f.estadoCuotas});
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar cartera: " + ex.getMessage(), "Cartera", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void estiloAzul(JTable t) {
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, col);
                l.setBackground(new Color(29, 78, 146));
                l.setForeground(Color.WHITE);
                l.setOpaque(true);
                l.setFont(new Font("Segoe UI", Font.BOLD, 11));
                l.setHorizontalAlignment(SwingConstants.CENTER);
                l.setBorder(BorderFactory.createEmptyBorder(5, 3, 5, 3));
                return l;
            }
        });
        DefaultTableCellRenderer centrado = new DefaultTableCellRenderer();
        centrado.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setCellRenderer(centrado);
        }
    }

    private static JLabel valor() {
        JLabel l = new JLabel("—");
        l.setFont(new Font("Segoe UI", Font.BOLD, 20));
        l.setForeground(TemaPrestamin.TEXTO);
        return l;
    }

    private JPanel card(String titulo, JLabel valor) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        TemaPrestamin.aplicarPanel(p);
        JLabel t = TemaPrestamin.etiqueta(titulo);
        p.add(t);
        p.add(Box.createVerticalStrut(10));
        p.add(valor);
        return p;
    }

    private JPanel cardPanel(String titulo) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        TemaPrestamin.aplicarPanel(p);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TemaPrestamin.BORDE), BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8), titulo)));
        return p;
    }
}
