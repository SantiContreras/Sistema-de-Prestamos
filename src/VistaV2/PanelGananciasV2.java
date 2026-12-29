package VistaV2;

import Config.ConexionV2;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.sql.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import org.apache.poi.hssf.usermodel.*;
import org.apache.poi.ss.usermodel.FillPatternType;

/**
 * Tablero financiero de solo lectura. Las fechas filtran desembolsos y cobros
 * de manera independiente.
 */
public class PanelGananciasV2 extends JPanel {

    private static final Color NAVY = PremiumUIV2.NAVY, BLUE = PremiumUIV2.AZUL, GREEN = PremiumUIV2.VERDE, RED = new Color(191, 64, 72), BG = PremiumUIV2.FONDO;
    private final JTextField desde = new JTextField(), hasta = new JTextField(), buscar = new JTextField();
    private final JComboBox<String> tipo = new JComboBox<>(new String[]{"TODOS", "NORMAL", "DIFERENCIADO"});
    private final JComboBox<String> estado = new JComboBox<>(new String[]{"TODOS", "VIGENTE", "FINALIZADO", "CANCELADO", "ATRASADO", "AL DIA"});
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"N°", "CLIENTE / DNI", "FECHA", "TIPO", "ESTADO", "CAPITAL", "TOTAL PACTADO", "INTERÉS PACTADO", "COBRADO HIST.", "COBRADO PERÍODO", "INTERÉS COBRADO", "INTERÉS PERÍODO", "SALDO ACTUAL", "CUOTAS", "ATRASADAS"}, 0) {
        public boolean isCellEditable(int r, int c) {
            return false;
        }

        public Class<?> getColumnClass(int c) {
            return c == 0 || c == 13 || c == 14 ? Integer.class : c >= 5 && c <= 12 ? BigDecimal.class : String.class;
        }
    };
    private final JTable tabla = new JTable(model);
    private final JLabel[] valores = new JLabel[8];
    private final GraficoPuntualidad grafico = new GraficoPuntualidad();
    private final JLabel resumenPuntualidad = new JLabel("Puntualidad: sin datos");
    private final java.util.List<CuotaPuntualidad> cuotasDetalle = new ArrayList<>();
    private static final int[] ANCHOS = {55, 200, 100, 120, 115, 140, 145, 145, 145, 145, 155, 150, 145, 75, 90};
    private final JLabel info = new JLabel("Listo para consultar");
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
    private final java.util.List<Fila> datos = new ArrayList<>();
    private final JButton consultar = button("↻  Consultar", BLUE), excel = button("▣  Exportar Excel", GREEN);

    private static class Fila {

        int id, cuotas, atrasadas;
        String cliente, fecha, tipo, estado;
        BigDecimal capital, total, interes, cobrado, cobradoPeriodo, saldo, interesCobrado, interesPeriodo;
    }

    private static class CuotaPuntualidad {
        int prestamo, numero;
        String cliente, estado;
        LocalDate vencimiento, fechaCancelacion;
        BigDecimal importe, pagado;
        int diasRetraso;
    }

    private static BigDecimal interesProporcional(BigDecimal cobrado, BigDecimal interes, BigDecimal total) {
        if (total.signum() == 0) return BigDecimal.ZERO;
        return cobrado.multiply(interes).divide(total, 2, RoundingMode.HALF_UP);
    }

    public PanelGananciasV2() { this(true); }
    PanelGananciasV2(boolean consultarDatos) {
        super(new BorderLayout(0, 5));
        setBackground(BG);
        setBorder(new EmptyBorder(2, 7, 5, 7));
        LocalDate hoy = LocalDate.now();
        desde.setText(hoy.withDayOfYear(1).toString());
        hasta.setText(hoy.toString());
        JPanel arriba = new JPanel(new BorderLayout(0, 5));
        arriba.setOpaque(false);
        // Filtros en dos filas: los botones nunca se recortan en 1366 x 768.
        JPanel filtros = new JPanel(new GridLayout(2, 1, 0, 2));
        filtros.setBackground(Color.WHITE);
        filtros.setBorder(new CompoundBorder(new LineBorder(new Color(220, 231, 243)), new EmptyBorder(4, 8, 4, 8)));
        JPanel filtrosDatos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filtrosDatos.setOpaque(false);
        campo(filtrosDatos, "Desde", desde, 92);
        campo(filtrosDatos, "Hasta", hasta, 92);
        campo(filtrosDatos, "Cliente / DNI / préstamo", buscar, 160);
        JPanel filtrosAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filtrosAcciones.setOpaque(false);
        filtrosAcciones.add(new JLabel("Tipo"));
        estiloCombo(tipo);
        filtrosAcciones.add(tipo);
        filtrosAcciones.add(new JLabel("Estado"));
        estiloCombo(estado);
        filtrosAcciones.add(estado);
        consultar.setPreferredSize(new Dimension(125, 34));
        excel.setPreferredSize(new Dimension(155, 34));
        filtrosAcciones.add(consultar);
        filtrosAcciones.add(excel);
        filtros.add(filtrosDatos);
        filtros.add(filtrosAcciones);
        arriba.add(filtros, BorderLayout.CENTER);
        JPanel cards = new JPanel(new GridLayout(2, 4, 5, 5));
        cards.setOpaque(false);
        String[] nombres = {"CAPITAL OTORGADO EN PERÍODO", "COBRADO EN PERÍODO", "SALDO ACTUAL DE CARTERA", "INTERÉS CONTRACTUAL DE CARTERA", "TOTAL PACTADO DE CARTERA", "PRÉSTAMOS EN RESULTADO", "INTERÉS COBRADO ACUMULADO*", "INTERÉS COBRADO EN PERÍODO*"};
        Color[] tintes = {new Color(230, 240, 253), new Color(225, 246, 235), new Color(255, 241, 229), new Color(236, 234, 252), new Color(230, 244, 250), new Color(239, 244, 250), new Color(226, 248, 241), new Color(236, 243, 255)};
        String[] icons = {"◆", "✓", "◷", "↗", "▤", "♧", "★", "↗"};
        for (int i = 0; i < 8; i++) {
            JPanel card = new JPanel(new BorderLayout(0, 2));
            card.setBackground(tintes[i]);
            card.setBorder(new CompoundBorder(new LineBorder(new Color(216, 226, 239)), new EmptyBorder(4, 6, 4, 6)));
            JLabel lab = new JLabel("<html>" + nombres[i] + "</html>");
            lab.setToolTipText(nombres[i]);
            lab.setForeground(NAVY);
            lab.setFont(new Font("SansSerif", Font.BOLD, 11));
            valores[i] = new JLabel(i == 5 ? "0" : "$ 0,00");
            valores[i].setFont(new Font("SansSerif", Font.BOLD, 17));
            valores[i].setForeground((i == 1 || i == 6 || i == 7) ? GREEN : NAVY);
            card.add(lab, BorderLayout.NORTH);
            card.add(valores[i], BorderLayout.CENTER);
            cards.add(card);
        }
        arriba.add(cards, BorderLayout.SOUTH);
        add(arriba, BorderLayout.NORTH);
        tabla.setRowHeight(26);
        tabla.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tabla.setForeground(NAVY);
        tabla.setSelectionBackground(new Color(214, 234, 251));
        tabla.setSelectionForeground(NAVY);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(new Color(230, 235, 243));
        JTableHeader header = tabla.getTableHeader();
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.setPreferredSize(new Dimension(10, 30));
        header.setReorderingAllowed(false);
        tabla.setAutoCreateRowSorter(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < ANCHOS.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(ANCHOS[i]);
        }
        tabla.setDefaultRenderer(Object.class, new Render());
        tabla.setDefaultRenderer(Integer.class, new Render());
        tabla.setDefaultRenderer(BigDecimal.class, new Render());
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(new LineBorder(new Color(210, 224, 240)));
        JPanel centro = new JPanel(new BorderLayout(0, 9));
        centro.setOpaque(false);
        // Tabla compacta con desplazamiento interno y columnas financieras sin recortes.
        scroll.setPreferredSize(new Dimension(300, 230));
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        centro.add(scroll, BorderLayout.CENTER);
        JPanel estadistica = new JPanel(new BorderLayout(12, 4));
        estadistica.setBackground(Color.WHITE);
        estadistica.setBorder(new CompoundBorder(new LineBorder(new Color(210, 224, 240)), new EmptyBorder(7, 14, 7, 14)));
        JLabel tituloGrafico = new JLabel("PUNTUALIDAD DE CUOTAS  |  Canceladas a tiempo · tarde · vencidas · futuras");
        tituloGrafico.setFont(new Font("SansSerif", Font.BOLD, 12));
        tituloGrafico.setForeground(NAVY);
        estadistica.add(tituloGrafico, BorderLayout.NORTH);
        grafico.setPreferredSize(new Dimension(300, 75));
        estadistica.add(grafico, BorderLayout.CENTER);
        resumenPuntualidad.setForeground(NAVY);
        estadistica.add(resumenPuntualidad, BorderLayout.SOUTH);
        centro.add(estadistica, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout());
        pie.setOpaque(false);
        info.setForeground(NAVY);
        info.setFont(new Font("SansSerif", Font.BOLD, 12));
        pie.add(info, BorderLayout.WEST);
        JLabel aviso = new JLabel("Solo pagos CONFIRMADOS. *Interés cobrado proporcional estimado; no es utilidad neta.");
        aviso.setForeground(new Color(107, 121, 142));
        pie.add(aviso, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
        consultar.addActionListener(e -> cargar());
        excel.addActionListener(e -> exportar());
        buscar.addActionListener(e -> cargar());
        DisenoAdaptativoV2.columnas(cards, 850, 4, 2, 4, 5);
        DisenoAdaptativoV2.contenidoDesplazable(this, 550);
        if(consultarDatos) cargar();
    }

    private static JButton button(String t, Color c) {
        JButton b = new JButton(t);
        b.setBackground(c);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        return b;
    }

    private static void campo(JPanel p, String t, JTextField f, int w) {
        p.add(new JLabel(t));
        f.setPreferredSize(new Dimension(w, 28));
        f.setBorder(new CompoundBorder(new LineBorder(new Color(191, 211, 233)), new EmptyBorder(5, 9, 5, 9)));
        p.add(f);
    }

    private static void estiloCombo(JComboBox<String> c) {
        c.setBackground(Color.WHITE);
        c.setForeground(NAVY);
        c.setPreferredSize(new Dimension(118, 28));
    }

    private static BigDecimal dec(ResultSet r, String c) throws SQLException {
        BigDecimal b = r.getBigDecimal(c);
        return b == null ? BigDecimal.ZERO : b;
    }

    private static BigDecimal plus(BigDecimal a, BigDecimal b) {
        return a.add(b);
    }

    private String fmt(BigDecimal v) {
        return moneda.format(v);
    }

    private void cargar() {
        final LocalDate ini, fin;
        try {
            ini = LocalDate.parse(desde.getText().trim());
            fin = LocalDate.parse(hasta.getText().trim());
            if (fin.isBefore(ini)) {
                throw new Exception();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ingresá fechas válidas en formato AAAA-MM-DD, con Desde anterior o igual a Hasta.");
            return;
        }
        final String term = buscar.getText().trim(), t = (String) tipo.getSelectedItem(), e = (String) estado.getSelectedItem();
        consultar.setEnabled(false);
        excel.setEnabled(false);
        info.setText("Consultando base prestamin_v2...");
        new SwingWorker<java.util.List<Fila>, Void>() {
            protected java.util.List<Fila> doInBackground() throws Exception {
                java.util.List<Fila> out = new ArrayList<>();
                String sql = "SELECT p.id_prestamo, CONCAT(COALESCE(cl.nombre,''),' ',COALESCE(cl.apellido,''),' · ',COALESCE(cl.dni,'')) cliente, p.fechaInicio, p.tipo_prestamo, p.estado_prestamo, p.monto, p.totalpagar, p.cantidad_cuotas, "
                        + "COALESCE(cu.saldo,0) saldo,COALESCE(cu.atrasadas,0) atrasadas,COALESCE(pa.cobrado,0) cobrado,COALESCE(pa.periodo,0) cobrado_periodo "
                        + "FROM prestamo p JOIN cliente cl ON cl.id_cliente=p.id_cliente "
                        + "LEFT JOIN (SELECT id_prestamo,SUM(saldocuota) saldo,SUM(CASE WHEN saldocuota>0 AND fechapago<CURRENT_DATE THEN 1 ELSE 0 END) atrasadas FROM cuota GROUP BY id_prestamo) cu ON cu.id_prestamo=p.id_prestamo "
                        + "LEFT JOIN (SELECT c.id_prestamo,SUM(CASE WHEN pg.estado='CONFIRMADO' AND a.componente='CUOTA' THEN a.importe ELSE 0 END) cobrado, "
                        + "SUM(CASE WHEN pg.estado='CONFIRMADO' AND a.componente='CUOTA' AND pg.fecha_pago>=? AND pg.fecha_pago<? THEN a.importe ELSE 0 END) periodo "
                        + "FROM pago_aplicacion a JOIN pago pg ON pg.id_pago=a.id_pago JOIN cuota c ON c.id_cuota=a.id_cuota GROUP BY c.id_prestamo) pa ON pa.id_prestamo=p.id_prestamo "
                        + "WHERE (?='TODOS' OR p.tipo_prestamo=?) AND (CAST(p.id_prestamo AS CHAR) LIKE ? OR CONCAT(COALESCE(cl.nombre,''),' ',COALESCE(cl.apellido,'')) LIKE ? OR COALESCE(cl.dni,'') LIKE ?) ORDER BY p.id_prestamo DESC";
                try (Connection c = ConexionV2.obtenerConexion(); PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setDate(1, java.sql.Date.valueOf(ini));
                    ps.setDate(2, java.sql.Date.valueOf(fin.plusDays(1)));
                    ps.setString(3, t);
                    ps.setString(4, t);
                    String like = "%" + term + "%";
                    ps.setString(5, like);
                    ps.setString(6, like);
                    ps.setString(7, like);
                    try (ResultSet r = ps.executeQuery()) {
                        while (r.next()) {
                            Fila f = new Fila();
                            f.id = r.getInt("id_prestamo");
                            f.cliente = r.getString("cliente");
                            f.fecha = r.getDate("fechaInicio").toString();
                            f.tipo = r.getString("tipo_prestamo");
                            f.estado = r.getString("estado_prestamo");
                            f.capital = dec(r, "monto");
                            f.total = dec(r, "totalpagar");
                            f.interes = f.total.subtract(f.capital);
                            f.cuotas = r.getInt("cantidad_cuotas");
                            f.saldo = dec(r, "saldo");
                            f.atrasadas = r.getInt("atrasadas");
                            f.cobrado = dec(r, "cobrado");
                            f.cobradoPeriodo = dec(r, "cobrado_periodo");
                            boolean match = e.equals("TODOS") || e.equalsIgnoreCase(f.estado) || (e.equals("ATRASADO") && f.atrasadas > 0) || (e.equals("AL DIA") && f.atrasadas == 0);
                            if (match) {
                                out.add(f);
                            }
                        }
                    }
                }
                return out;
            }

            protected void done() {
                consultar.setEnabled(true);
                excel.setEnabled(true);
                try {
                    java.util.List<Fila> res = get();
                    datos.clear();
                    datos.addAll(res);
                    model.setRowCount(0);
                    BigDecimal otorgado = BigDecimal.ZERO, cobrado = BigDecimal.ZERO, saldo = BigDecimal.ZERO, interes = BigDecimal.ZERO, pactado = BigDecimal.ZERO, ganado = BigDecimal.ZERO, ganadoPeriodo = BigDecimal.ZERO;
                    for (Fila f : datos) {
                        f.interesCobrado = interesProporcional(f.cobrado, f.interes, f.total);
                        f.interesPeriodo = interesProporcional(f.cobradoPeriodo, f.interes, f.total);
                        model.addRow(new Object[]{f.id, f.cliente, f.fecha, f.tipo, f.atrasadas > 0 ? "ATRASADO" : f.estado, f.capital, f.total, f.interes, f.cobrado, f.cobradoPeriodo, f.interesCobrado, f.interesPeriodo, f.saldo, f.cuotas, f.atrasadas});
                        if (!LocalDate.parse(f.fecha).isBefore(ini) && !LocalDate.parse(f.fecha).isAfter(fin)) {
                            otorgado = plus(otorgado, f.capital);
                        }
                        cobrado = plus(cobrado, f.cobradoPeriodo);
                        saldo = plus(saldo, f.saldo);
                        interes = plus(interes, f.interes);
                        pactado = plus(pactado, f.total);
                        ganado = plus(ganado, f.interesCobrado);
                        ganadoPeriodo = plus(ganadoPeriodo, f.interesPeriodo);
                    }
                    valores[0].setText(fmt(otorgado));
                    valores[1].setText(fmt(cobrado));
                    valores[2].setText(fmt(saldo));
                    valores[3].setText(fmt(interes));
                    valores[4].setText(fmt(pactado));
                    valores[5].setText(String.valueOf(datos.size()));
                    valores[6].setText(fmt(ganado));
                    valores[7].setText(fmt(ganadoPeriodo));
                    cargarPuntualidad();
                    info.setText("Préstamos: " + datos.size() + "  |  Período: " + ini + " a " + fin + "  |  Ordená haciendo clic en las columnas");
                } catch (Exception ex) {
                    info.setText("Error al consultar");
                    JOptionPane.showMessageDialog(PanelGananciasV2.this, "Error consultando ganancias: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

  
private void cargarPuntualidad() {
        // Las cuotas se evalúan a fecha actual; no se confunden cuotas futuras con atrasos.
        java.util.Set<Integer> ids = new HashSet<>();
        for (Fila f : datos) ids.add(f.id);
        cuotasDetalle.clear();
        if (ids.isEmpty()) { grafico.setValores(new int[4]); resumenPuntualidad.setText("Sin cuotas para los filtros elegidos"); return; }
        String sql = "SELECT c.id_prestamo, c.numero_cuota, c.fechapago, c.montocuota, "
                + "COALESCE(SUM(CASE WHEN p.estado='CONFIRMADO' AND a.componente='CUOTA' THEN a.importe ELSE 0 END),0) pagado, "
                + "MAX(CASE WHEN p.estado='CONFIRMADO' AND a.componente='CUOTA' THEN DATE(p.fecha_pago) ELSE NULL END) ultima_fecha "
                + "FROM cuota c LEFT JOIN pago_aplicacion a ON a.id_cuota=c.id_cuota "
                + "LEFT JOIN pago p ON p.id_pago=a.id_pago GROUP BY c.id_cuota,c.id_prestamo,c.numero_cuota,c.fechapago,c.montocuota";
        int[] conteos = new int[4];
        LocalDate hoy = LocalDate.now();
        try (Connection conn = ConexionV2.obtenerConexion(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id_prestamo");
                if (!ids.contains(id)) continue;
                CuotaPuntualidad q = new CuotaPuntualidad();
                q.prestamo = id;
                q.numero = rs.getInt("numero_cuota");
                q.vencimiento = rs.getDate("fechapago").toLocalDate();
                q.importe = rs.getBigDecimal("montocuota");
                q.pagado = rs.getBigDecimal("pagado");
                java.sql.Date ultima = rs.getDate("ultima_fecha");
                q.fechaCancelacion = ultima == null ? null : ultima.toLocalDate();
                if (q.pagado.compareTo(q.importe.subtract(new BigDecimal("0.01"))) >= 0) {
                    q.diasRetraso = (int) Math.max(0, ChronoUnit.DAYS.between(q.vencimiento, q.fechaCancelacion));
                    q.estado = q.diasRetraso == 0 ? "A TIEMPO" : "PAGADA TARDE";
                    conteos[q.diasRetraso == 0 ? 0 : 1]++;
                } else if (q.vencimiento.isBefore(hoy)) {
                    q.diasRetraso = (int) ChronoUnit.DAYS.between(q.vencimiento, hoy);
                    q.estado = "VENCIDA";
                    conteos[2]++;
                } else {
                    q.estado = "POR VENCER";
                    conteos[3]++;
                }
                for (Fila f : datos) if (f.id == id) { q.cliente = f.cliente; break; }
                cuotasDetalle.add(q);
            }
        } catch (SQLException ex) {
            resumenPuntualidad.setText("No se pudo calcular puntualidad: " + ex.getMessage());
            grafico.setValores(new int[4]);
            return;
        }
        grafico.setValores(conteos);
        int pagadas = conteos[0] + conteos[1];
        String tasa = pagadas == 0 ? "Sin cuotas canceladas" : String.format(java.util.Locale.forLanguageTag("es-AR"), "%.1f%% pagadas a tiempo", 100.0 * conteos[0] / pagadas);
        resumenPuntualidad.setText(tasa + "  |  " + pagadas + " canceladas  |  " + conteos[2] + " vencidas  |  " + conteos[3] + " por vencer");
    }

    private static class GraficoPuntualidad extends JPanel {
        private int[] valores = new int[4];
        GraficoPuntualidad() { setOpaque(false); }
        void setValores(int[] v) { valores = v.clone(); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D d = (Graphics2D) g.create();
            d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            String[] nombres = {"A tiempo", "Pagadas tarde", "Vencidas", "Por vencer"};
            Color[] colores = {new Color(16,139,98), new Color(229,156,54), new Color(191,64,72), new Color(35,92,154)};
            int max = Math.max(1, Math.max(Math.max(valores[0],valores[1]),Math.max(valores[2],valores[3])));
            int w = Math.max(10, getWidth()-175), y = 9;
            for (int i=0; i<4; i++) {
                d.setColor(NAVY); d.setFont(new Font("SansSerif", Font.PLAIN, 11));
                d.drawString(nombres[i], 4, y+15);
                d.setColor(new Color(233,239,247)); d.fillRoundRect(108,y,w,16,8,8);
                d.setColor(colores[i]); d.fillRoundRect(108,y, (int)(w*(valores[i]/(double)max)),16,8,8);
                d.setColor(NAVY); d.drawString(String.valueOf(valores[i]),108+w+9,y+14);
                y+=25;
            }
            d.dispose();
        }
    }

    // Paleta corporativa suave, registrada en la paleta limitada de Excel .xls.
    private static final short XL_NAVY = 40, XL_BLUE = 41, XL_PALE = 42,
            XL_WHITE = 43, XL_GREEN = 44, XL_RED = 45, XL_AMBER = 46, XL_GRAY = 47;

    private void prepararPaleta(HSSFWorkbook wb) {
        HSSFPalette pal = wb.getCustomPalette();
        pal.setColorAtIndex(XL_NAVY, (byte) 10, (byte) 24, (byte) 50);
        pal.setColorAtIndex(XL_BLUE, (byte) 80, (byte) 45, (byte) 194);
        pal.setColorAtIndex(XL_PALE, (byte) 239, (byte) 241, (byte) 251);
        pal.setColorAtIndex(XL_WHITE, (byte) 255, (byte) 255, (byte) 255);
        pal.setColorAtIndex(XL_GREEN, (byte) 35, (byte) 125, (byte) 93);
        pal.setColorAtIndex(XL_RED, (byte) 176, (byte) 65, (byte) 73);
        pal.setColorAtIndex(XL_AMBER, (byte) 174, (byte) 115, (byte) 37);
        pal.setColorAtIndex(XL_GRAY, (byte) 207, (byte) 214, (byte) 235);
    }

    private HSSFCellStyle xlStyle(HSSFWorkbook wb, short bg, short fg,
                                   int size, boolean bold, boolean money) {
        HSSFCellStyle st = wb.createCellStyle();
        if (bg != 0) {
            st.setFillForegroundColor(bg);
            st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        HSSFFont ft = wb.createFont();
        ft.setFontName("Calibri");
        ft.setFontHeightInPoints((short) size);
        ft.setBold(bold);
        ft.setColor(fg);
        st.setFont(ft);
        st.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);
        if (money) {
            st.setDataFormat(wb.createDataFormat().getFormat("\"$\" #,##0.00;[Red](\"$\" #,##0.00)"));
            st.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.RIGHT);
        }
        return st;
    }

    private void xlBanner(HSSFSheet sh, String titulo, int ultimaCol, HSSFCellStyle estilo) {
        HSSFRow r = sh.createRow(0);
        r.setHeightInPoints(42);
        sh.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, ultimaCol));
        HSSFCell c = r.createCell(0);
        c.setCellValue("PRESTAMIN V2  |  " + titulo);
        c.setCellStyle(estilo);
        sh.setDisplayGridlines(false);
        sh.setPrintGridlines(false);
        sh.setFitToPage(true);
        sh.getPrintSetup().setLandscape(true);
        sh.getPrintSetup().setFitWidth((short) 1);
        sh.getPrintSetup().setFitHeight((short) 0);
        sh.setMargin(HSSFSheet.LeftMargin, 0.25);
        sh.setMargin(HSSFSheet.RightMargin, 0.25);
    }

    private static void xlText(HSSFRow r, int col, String v, HSSFCellStyle st) {
        HSSFCell c = r.createCell(col);
        c.setCellValue(v == null ? "" : v);
        c.setCellStyle(st);
    }

    private static void xlNumber(HSSFRow r, int col, double v, HSSFCellStyle st) {
        HSSFCell c = r.createCell(col);
        c.setCellValue(v);
        c.setCellStyle(st);
    }

    private java.util.SortedMap<java.time.YearMonth, BigDecimal[]> obtenerEvolucion(
            LocalDate ini, LocalDate fin) throws SQLException {
        java.util.SortedMap<java.time.YearMonth, BigDecimal[]> meses = new java.util.TreeMap<>();
        java.time.YearMonth mes = java.time.YearMonth.from(ini);
        while (!mes.isAfter(java.time.YearMonth.from(fin))) {
            meses.put(mes, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            mes = mes.plusMonths(1);
            if (meses.size() > 240) throw new SQLException("El reporte admite hasta 240 meses.");
        }
        if (datos.isEmpty()) return meses;
        java.util.Map<Integer, Fila> porId = new HashMap<>();
        for (Fila f : datos) {
            porId.put(f.id, f);
            LocalDate fecha = LocalDate.parse(f.fecha);
            if (!fecha.isBefore(ini) && !fecha.isAfter(fin)) {
                meses.get(java.time.YearMonth.from(fecha))[0] =
                        meses.get(java.time.YearMonth.from(fecha))[0].add(f.capital);
            }
        }
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < datos.size(); i++) placeholders.append(i == 0 ? "?" : ",?");
        String sql = "SELECT c.id_prestamo, pg.fecha_pago, SUM(a.importe) importe "
                + "FROM pago_aplicacion a JOIN pago pg ON pg.id_pago=a.id_pago "
                + "JOIN cuota c ON c.id_cuota=a.id_cuota "
                + "WHERE pg.estado='CONFIRMADO' AND a.componente='CUOTA' "
                + "AND pg.fecha_pago>=? AND pg.fecha_pago<? AND c.id_prestamo IN ("
                + placeholders + ") GROUP BY c.id_prestamo, pg.fecha_pago";
        try (Connection conn = ConexionV2.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(ini));
            ps.setDate(2, java.sql.Date.valueOf(fin.plusDays(1)));
            int pos = 3;
            for (Fila f : datos) ps.setInt(pos++, f.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Fila f = porId.get(rs.getInt("id_prestamo"));
                    java.time.YearMonth ym = java.time.YearMonth.from(
                            rs.getTimestamp("fecha_pago").toLocalDateTime().toLocalDate());
                    BigDecimal[] arr = meses.get(ym);
                    if (f != null && arr != null) {
                        BigDecimal importe = dec(rs, "importe");
                        arr[1] = arr[1].add(importe);
                        arr[2] = arr[2].add(interesProporcional(importe, f.interes, f.total));
                    }
                }
            }
        }
        return meses;
    }

    private void exportar() {
        if (datos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay préstamos para exportar.");
            return;
        }
        final LocalDate ini, fin;
        try {
            ini = LocalDate.parse(desde.getText().trim());
            fin = LocalDate.parse(hasta.getText().trim());
            if (fin.isBefore(ini)) throw new IllegalArgumentException("Rango invertido");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Fechas inválidas. Consultá nuevamente.");
            return;
        }
        // El .xls tiene un límite físico de 65.536 filas por hoja.
        if (tabla.getRowCount() > 65000 || cuotasDetalle.size() > 65000) {
            JOptionPane.showMessageDialog(this, "Demasiadas filas para .xls. Acotá los filtros.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Exportar informe financiero - Prestamin V2");
        fc.setSelectedFile(new File("Prestamin_Ganancias_" + LocalDate.now() + ".xls"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xls"))
            f = new File(f.getParentFile(), f.getName() + ".xls");
        if (f.exists() && JOptionPane.showConfirmDialog(this, "¿Reemplazar el archivo existente?",
                "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        excel.setEnabled(false);
        try {
            java.util.SortedMap<java.time.YearMonth, BigDecimal[]> evolucion = obtenerEvolucion(ini, fin);
            try (HSSFWorkbook wb = new HSSFWorkbook()) {
                prepararPaleta(wb);
                HSSFCellStyle banner = xlStyle(wb, XL_NAVY, XL_WHITE, 17, true, false);
                HSSFCellStyle head = xlStyle(wb, XL_NAVY, XL_WHITE, 12, true, false);
                HSSFCellStyle body = xlStyle(wb, XL_WHITE, XL_NAVY, 12, false, false);
                HSSFCellStyle alt = xlStyle(wb, XL_PALE, XL_NAVY, 12, false, false);
                HSSFCellStyle money = xlStyle(wb, XL_WHITE, XL_NAVY, 12, false, true);
                HSSFCellStyle moneyAlt = xlStyle(wb, XL_PALE, XL_NAVY, 12, false, true);
                HSSFCellStyle label = xlStyle(wb, XL_PALE, XL_NAVY, 12, true, false);
                HSSFCellStyle value = xlStyle(wb, XL_WHITE, XL_BLUE, 14, true, true);
                HSSFCellStyle good = xlStyle(wb, XL_PALE, XL_GREEN, 12, true, false);
                HSSFCellStyle bad = xlStyle(wb, XL_PALE, XL_RED, 12, true, false);
                HSSFCellStyle neutral = xlStyle(wb, XL_PALE, XL_BLUE, 12, true, false);
                HSSFCellStyle warning = xlStyle(wb, XL_PALE, XL_AMBER, 12, true, false);
                HSSFCellStyle[] barras = {
                    xlStyle(wb, XL_GREEN, XL_WHITE, 12, true, false),
                    xlStyle(wb, XL_AMBER, XL_WHITE, 12, true, false),
                    xlStyle(wb, XL_RED, XL_WHITE, 12, true, false),
                    xlStyle(wb, XL_BLUE, XL_WHITE, 12, true, false)
                };
                // HOJA 1 - RESUMEN
                HSSFSheet resumen = wb.createSheet("Resumen ejecutivo");
                xlBanner(resumen, "INFORME EJECUTIVO DE GANANCIAS", 5, banner);
                xlText(resumen.createRow(2), 0, "Período: " + ini + " al " + fin, body);
                xlText(resumen.createRow(3), 0, "Tipo: " + tipo.getSelectedItem()
                        + "   |   Estado: " + estado.getSelectedItem()
                        + "   |   Filtro: " + buscar.getText(), body);
                String[] etiquetas = {"Capital otorgado en período", "Cobrado en período",
                    "Saldo actual de cartera", "Intereses pactados de cartera", "Total pactado de cartera",
                    "Préstamos en resultado", "Interés cobrado acumulado (estimado)",
                    "Interés cobrado en período (estimado)"};
                BigDecimal[] totales = new BigDecimal[8];
                Arrays.fill(totales, BigDecimal.ZERO);
                for (Fila x : datos) {
                    LocalDate fecha = LocalDate.parse(x.fecha);
                    if (!fecha.isBefore(ini) && !fecha.isAfter(fin)) totales[0] = totales[0].add(x.capital);
                    totales[1] = totales[1].add(x.cobradoPeriodo);
                    totales[2] = totales[2].add(x.saldo);
                    totales[3] = totales[3].add(x.interes);
                    totales[4] = totales[4].add(x.total);
                    totales[6] = totales[6].add(x.interesCobrado);
                    totales[7] = totales[7].add(x.interesPeriodo);
                }
                for (int i = 0; i < etiquetas.length; i++) {
                    HSSFRow row = resumen.createRow(i + 5);
                    row.setHeightInPoints(30);
                    xlText(row, 0, etiquetas[i], label);
                    xlNumber(row, 1, i == 5 ? datos.size() : totales[i].doubleValue(),
                            i == 5 ? body : value);
                }
                xlText(resumen.createRow(15), 0, "INTERPRETACIÓN DEL REPORTE", head);
                xlText(resumen.createRow(16), 0, "Cobrado = capital recuperado + interés cobrado estimado.", body);
                xlText(resumen.createRow(17), 0, "Interés cobrado = asignación proporcional; NO es utilidad neta.", body);
                xlText(resumen.createRow(18), 0, "Saldo e intereses pactados: cartera filtrada a fecha de consulta.", body);
                xlText(resumen.createRow(19), 0, "Los cobros del período pueden corresponder a préstamos de meses anteriores.", body);
                resumen.setColumnWidth(0, 16500);
                resumen.setColumnWidth(1, 7200);
                resumen.setColumnWidth(2, 4300);
                resumen.createFreezePane(0, 5);

                // HOJA 2 - DETALLE DE PRÉSTAMOS
                HSSFSheet detalle = wb.createSheet("Detalle por préstamo");
                xlBanner(detalle, "DETALLE FINANCIERO POR PRÉSTAMO", model.getColumnCount()-1, banner);
                xlText(detalle.createRow(1), 0, "Período de cobros: " + ini + " al " + fin, body);
                HSSFRow headRow = detalle.createRow(3);
                headRow.setHeightInPoints(32);
                for (int j = 0; j < model.getColumnCount(); j++) {
                    xlText(headRow, j, model.getColumnName(j), head);
                    detalle.setColumnWidth(j, j == 1 ? 11500 : (j == 0 ? 2500 :
                            (j == 3 || j == 4 ? 5400 : 6900)));
                }
                for (int i = 0; i < tabla.getRowCount(); i++) {
                    int idx = tabla.convertRowIndexToModel(i);
                    HSSFRow row = detalle.createRow(i + 4);
                    row.setHeightInPoints(26);
                    for (int j = 0; j < model.getColumnCount(); j++) {
                        Object v = model.getValueAt(idx, j);
                        HSSFCellStyle st = i % 2 == 0 ? body : alt;
                        if (j == 4) {
                            String state = String.valueOf(v).toUpperCase(java.util.Locale.ROOT);
                            st = state.contains("ATRAS") || state.contains("CANCEL") ? bad :
                                    state.contains("FINAL") || state.contains("PAGAD") ? good : neutral;
                        }
                        if (v instanceof Number) {
                            xlNumber(row, j, ((Number) v).doubleValue(),
                                    j >= 5 && j <= 12 ? (i % 2 == 0 ? money : moneyAlt) : st);
                        } else xlText(row, j, v == null ? "" : v.toString(), st);
                    }
                }
                detalle.createFreezePane(2, 4);
                detalle.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                        3, Math.max(4, tabla.getRowCount()+3), 0, model.getColumnCount()-1));

                // HOJA 3 - CUOTAS Y PUNTUALIDAD
                HSSFSheet puntualidad = wb.createSheet("Puntualidad de cuotas");
                xlBanner(puntualidad, "PUNTUALIDAD DE PAGOS", 7, banner);
                String[] cols = {"PRÉSTAMO", "CLIENTE / DNI", "CUOTA", "VENCIMIENTO",
                    "IMPORTE", "PAGADO", "ESTADO", "DÍAS DE ATRASO"};
                HSSFRow ch = puntualidad.createRow(2);
                ch.setHeightInPoints(32);
                for (int j = 0; j < cols.length; j++) {
                    xlText(ch, j, cols[j], head);
                    puntualidad.setColumnWidth(j, j == 1 ? 12000 : (j == 6 ? 6400 : 5600));
                }
                for (int i = 0; i < cuotasDetalle.size(); i++) {
                    CuotaPuntualidad q = cuotasDetalle.get(i);
                    HSSFRow row = puntualidad.createRow(i + 3);
                    row.setHeightInPoints(25);
                    HSSFCellStyle st = i % 2 == 0 ? body : alt;
                    xlNumber(row, 0, q.prestamo, st);
                    xlText(row, 1, q.cliente, st);
                    xlNumber(row, 2, q.numero, st);
                    xlText(row, 3, q.vencimiento.toString(), st);
                    xlNumber(row, 4, q.importe.doubleValue(), i % 2 == 0 ? money : moneyAlt);
                    xlNumber(row, 5, q.pagado.doubleValue(), i % 2 == 0 ? money : moneyAlt);
                    HSSFCellStyle es = "A TIEMPO".equals(q.estado) ? good :
                            "PAGADA TARDE".equals(q.estado) ? warning :
                            "VENCIDA".equals(q.estado) ? bad : neutral;
                    xlText(row, 6, q.estado, es);
                    xlNumber(row, 7, q.diasRetraso, st);
                }
                puntualidad.createFreezePane(2, 3);
                if (!cuotasDetalle.isEmpty()) puntualidad.setAutoFilter(
                        new org.apache.poi.ss.util.CellRangeAddress(2, cuotasDetalle.size()+2, 0, 7));

                // HOJA 4 - GRAFICO DE BARRAS CON CELDAS (SIN OBJETOS OSCUROS)
                HSSFSheet graf = wb.createSheet("Gráfico puntualidad");
                xlBanner(graf, "INDICADORES DE PUNTUALIDAD", 13, banner);
                String[] categorias = {"A tiempo", "Pagadas tarde", "Vencidas", "Por vencer"};
                int[] conteos = new int[4];
                for (CuotaPuntualidad q : cuotasDetalle) {
                    if ("A TIEMPO".equals(q.estado)) conteos[0]++;
                    else if ("PAGADA TARDE".equals(q.estado)) conteos[1]++;
                    else if ("VENCIDA".equals(q.estado)) conteos[2]++;
                    else conteos[3]++;
                }
                xlText(graf.createRow(2), 0, "Categoría", head);
                xlText(graf.getRow(2), 1, "Cuotas", head);
                xlText(graf.getRow(2), 2, "% del total", head);
                int max = Math.max(1, Math.max(Math.max(conteos[0], conteos[1]),
                        Math.max(conteos[2], conteos[3])));
                int total = conteos[0] + conteos[1] + conteos[2] + conteos[3];
                for (int i = 0; i < 4; i++) {
                    HSSFRow row = graf.createRow(4 + i*3);
                    row.setHeightInPoints(28);
                    xlText(row, 0, categorias[i], label);
                    xlNumber(row, 1, conteos[i], body);
                    xlText(row, 2, total == 0 ? "0%" :
                            String.format(java.util.Locale.forLanguageTag("es-AR"), "%.1f%%", 100.0*conteos[i]/total), body);
                    int ancho = conteos[i] == 0 ? 0 : Math.max(1, (int) Math.round(10.0*conteos[i]/max));
                    for (int col = 4; col < 14; col++) {
                        xlText(row, col, "", col < 4+ancho ? barras[i] : alt);
                    }
                }
                int pagadas = conteos[0] + conteos[1];
                xlText(graf.createRow(17), 0, pagadas == 0 ?
                        "Sin cuotas canceladas para medir puntualidad" :
                        String.format(java.util.Locale.forLanguageTag("es-AR"),
                                "Puntualidad entre cuotas canceladas: %.1f%% (%d de %d)",
                                100.0*conteos[0]/pagadas, conteos[0], pagadas), good);
                xlText(graf.createRow(19), 0, "Las cuotas por vencer no se incluyen en el % de puntualidad.", body);
                xlText(graf.createRow(20), 0, "Fecha de referencia de morosidad: " + LocalDate.now(), body);
                graf.setColumnWidth(0, 7600);
                graf.setColumnWidth(1, 3200);
                graf.setColumnWidth(2, 3800);
                for (int j = 4; j < 14; j++) graf.setColumnWidth(j, 1700);

                // HOJA 5 - EVOLUCIÓN MENSUAL (COBROS POR FECHA REAL DE PAGO)
                HSSFSheet mensual = wb.createSheet("Evolución mensual");
                xlBanner(mensual, "EVOLUCIÓN MENSUAL", 4, banner);
                xlText(mensual.createRow(1), 0, "Desembolsos y cobros del período sobre la cartera filtrada", body);
                String[] colMes = {"MES", "CAPITAL OTORGADO", "COBRADO", "INTERÉS COBRADO EST.", "CAPITAL RECUPERADO EST."};
                HSSFRow mh = mensual.createRow(3);
                mh.setHeightInPoints(32);
                for (int j = 0; j < colMes.length; j++) {
                    xlText(mh, j, colMes[j], head);
                    mensual.setColumnWidth(j, j == 0 ? 5800 : 8500);
                }
                int rr = 4;
                BigDecimal[] sum = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
                for (java.util.Map.Entry<java.time.YearMonth, BigDecimal[]> entry : evolucion.entrySet()) {
                    BigDecimal[] a = entry.getValue();
                    HSSFRow row = mensual.createRow(rr++);
                    row.setHeightInPoints(27);
                    xlText(row, 0, entry.getKey().toString(), rr % 2 == 0 ? body : alt);
                    for (int j = 0; j < 3; j++) {
                        xlNumber(row, j+1, a[j].doubleValue(), rr % 2 == 0 ? money : moneyAlt);
                        sum[j] = sum[j].add(a[j]);
                    }
                    xlNumber(row, 4, a[1].subtract(a[2]).doubleValue(), rr % 2 == 0 ? money : moneyAlt);
                }
                HSSFRow tot = mensual.createRow(rr+1);
                tot.setHeightInPoints(30);
                xlText(tot, 0, "TOTAL DEL PERÍODO", head);
                for (int j = 0; j < 3; j++) xlNumber(tot, j+1, sum[j].doubleValue(), value);
                xlNumber(tot, 4, sum[1].subtract(sum[2]).doubleValue(), value);
                xlText(mensual.createRow(rr+3), 0, "Interés y capital recuperado: estimación proporcional, no resultado contable neto.", body);
                mensual.createFreezePane(1, 4);
                mensual.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(3, Math.max(4, rr-1), 0, 4));

                try (FileOutputStream out = new FileOutputStream(f)) {
                    wb.write(out);
                }
            }
            JOptionPane.showMessageDialog(this, "Informe Excel exportado correctamente:\n"
                    + f.getAbsolutePath() + "\n\nIncluye 5 hojas de análisis financiero.",
                    "Prestamin V2", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "No se pudo exportar:\n" + ex.getMessage(),
                    "Exportación Excel", JOptionPane.ERROR_MESSAGE);
        } finally {
            excel.setEnabled(true);
        }
    }

    private class Render extends DefaultTableCellRenderer {

        Render() {
            setOpaque(true);
            setBorder(new EmptyBorder(0, 8, 0, 8));
        }

        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, col);
            setFont(new Font("SansSerif", col == 4 ? Font.BOLD : Font.PLAIN, 12));
            setHorizontalAlignment(value instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (value instanceof BigDecimal) {
                setText(fmt((BigDecimal) value));
            } else {
                setText(value == null ? "" : value.toString());
            }
            setBackground(selected ? new Color(211, 233, 250) : (row % 2 == 0 ? Color.WHITE : new Color(244, 248, 253)));
            setForeground(NAVY);
            if (col == 4) {
                String s = String.valueOf(value).toUpperCase();
                setForeground(s.contains("ATRAS") || s.contains("CANCEL") ? RED : s.contains("FINAL") || s.contains("PAGAD") ? GREEN : BLUE);
            }
            if (col == 12 && value instanceof BigDecimal && ((BigDecimal) value).signum() > 0) {
                setForeground(RED);
            }
            return this;
        }
    }
}
