package VistaV2;

import Config.ConexionV2;
import java.awt.*;
import java.awt.geom.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.*;
import java.time.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

/**
 * Dashboard V2, solo lectura. Compatible con Java 17/21 y Swing puro.
 */
public class PanelDashboardPremiumV2 extends JPanel {

    private static final Color NAVY = PremiumUIV2.NAVY, BLUE = PremiumUIV2.AZUL, GREEN = PremiumUIV2.VERDE, ORANGE = new Color(247, 140, 18), PURPLE = PremiumUIV2.VIOLETA, BG = PremiumUIV2.FONDO, MUTED = PremiumUIV2.SUAVE;
    private static final Locale AR = new Locale("es", "AR");
    private final JLabel[] metrics = new JLabel[4];
    private final JLabel[] footers = new JLabel[4];
    private final Donut donut = new Donut();
    private final LineChart line = new LineChart();
    private final DefaultTableModel indicators = new DefaultTableModel(new Object[]{"Indicador", "Actual"}, 0) {
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel activity = new DefaultTableModel(new Object[]{"Movimiento", "Importe", "Fecha"}, 0) {
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JPanel collectors = new JPanel();
    private final JComboBox<String> period = new JComboBox<>(new String[]{"Últimos 30 días", "Últimos 7 días", "Este mes"});
    private final JLabel status = new JLabel("Consultando datos...");
    private final JLabel prioridadHoy = new JLabel("Por cobrar hoy: consultando…");
    private int days = 30;
    private JPanel cardsResponsive, chartsResponsive, bottomResponsive;
    private int lastLayoutMode = -1;

    private void actualizarDistribucion(int ancho) {
        int mode = ancho < 1080 ? 0 : ancho < 1480 ? 1 : 2;
        if (mode == lastLayoutMode) return;
        lastLayoutMode = mode;
        cardsResponsive.setLayout(new GridLayout(mode == 0 ? 2 : 1, mode == 0 ? 2 : 4, 12, 12));
        cardsResponsive.setMaximumSize(new Dimension(Integer.MAX_VALUE, mode == 0 ? 220 : 112));
        cardsResponsive.setPreferredSize(new Dimension(100, mode == 0 ? 220 : 112));
        chartsResponsive.setLayout(new GridLayout(mode == 0 ? 2 : 1, mode == 0 ? 1 : 2, 12, 12));
        chartsResponsive.setMaximumSize(new Dimension(Integer.MAX_VALUE, mode == 0 ? 540 : 300));
        chartsResponsive.setPreferredSize(new Dimension(100, mode == 0 ? 540 : 300));
        bottomResponsive.setLayout(new GridLayout(mode == 2 ? 1 : 3, mode == 2 ? 3 : 1, 12, 12));
        bottomResponsive.setMaximumSize(new Dimension(Integer.MAX_VALUE, mode == 2 ? 280 : 690));
        bottomResponsive.setPreferredSize(new Dimension(100, mode == 2 ? 280 : 690));
        cardsResponsive.revalidate(); chartsResponsive.revalidate(); bottomResponsive.revalidate();
    }

    public PanelDashboardPremiumV2() { this(true); }
    PanelDashboardPremiumV2(boolean consultarDatos) {
        setLayout(new BorderLayout());
        setBackground(BG);
        JPanel body = new JPanel() {
            @Override public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                if (getParent() instanceof JViewport) d.width = ((JViewport)getParent()).getWidth();
                return d;
            }
        };
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(8, 18, 18, 18));
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        prioridadHoy.setForeground(NAVY);
        prioridadHoy.setFont(new Font("SansSerif", Font.BOLD, 14));
        JPanel hoyInfo=PremiumUIV2.limpio(new BorderLayout(0,2));
        hoyInfo.add(prioridadHoy,BorderLayout.NORTH);
        JLabel detalleHoy=new JLabel("Incluye atrasadas · cuota y mora");detalleHoy.setForeground(MUTED);detalleHoy.setFont(PremiumUIV2.fuente(Font.PLAIN,11));hoyInfo.add(detalleHoy,BorderLayout.SOUTH);
        toolbar.add(hoyInfo, BorderLayout.CENTER);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        filters.setOpaque(false);
        JButton agenda=PremiumUIV2.boton("Ir a agenda",PremiumUIV2.AZUL,"calendario");agenda.addActionListener(e->{if(SwingUtilities.getWindowAncestor(this) instanceof PrincipalV2 principal)principal.abrirAgenda();});filters.add(agenda);filters.add(period);
        JButton refresh = new JButton("Actualizar ↻");
        refresh.setBackground(new Color(33, 94, 160));
        refresh.setForeground(Color.WHITE);
        refresh.setFocusPainted(false);
        filters.add(refresh);
        toolbar.add(filters, BorderLayout.EAST);
        DisenoAdaptativoV2.apilarAcciones(toolbar,hoyInfo,filters,800);
        body.add(toolbar);
        body.add(Box.createVerticalStrut(12));
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        String[] labels = {"CAPITAL CONTRACTUAL", "SALDO CUOTAS", "COBRADO EN EL PERÍODO", "CUOTAS VENCIDAS"};
        Color[] accent = {BLUE, GREEN, ORANGE, PURPLE};
        Color[] pale = {new Color(226, 240, 255), new Color(226, 248, 236), new Color(255, 241, 225), new Color(241, 233, 255)};
        String[] symbols = {"dinero", "saldo", "cobro", "calendario"};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            JPanel c = rounded(pale[i]);
            c.setLayout(new BorderLayout(8, 4));
            c.setBorder(new EmptyBorder(14, 16, 14, 14));
            JLabel h = new JLabel(labels[i],PremiumUIV2.icono(symbols[i],18,accent[i]),SwingConstants.LEFT);
            h.setForeground(NAVY);
            h.setFont(new Font("SansSerif", Font.BOLD, 12));
            c.add(h, BorderLayout.NORTH);
            metrics[k] = new JLabel("—");
            metrics[k].setFont(new Font("SansSerif", Font.BOLD, 22));
            metrics[k].setForeground(i == 2 ? GREEN : NAVY);
            c.add(metrics[k], BorderLayout.CENTER);
            footers[k] = new JLabel("Datos reales de Prestamin V2");
            footers[k].setForeground(accent[i]);
            footers[k].setFont(new Font("SansSerif", Font.PLAIN, 11));
            c.add(footers[k], BorderLayout.SOUTH);
            cards.add(c);
        }
        cardsResponsive = cards;
        body.add(cards);
        body.add(Box.createVerticalStrut(12));
        JPanel charts = new JPanel(new GridLayout(1, 2, 12, 0));
        charts.setOpaque(false);
        JPanel left = card("Cartera de préstamos");
        left.add(donut, BorderLayout.CENTER);
        charts.add(left);
        JPanel right = card("Evolución de cobranzas");
        right.add(line, BorderLayout.CENTER);
        charts.add(right);
        chartsResponsive = charts;
        body.add(charts);
        body.add(Box.createVerticalStrut(12));
        JPanel bottom = new JPanel(new GridLayout(1, 3, 12, 0));
        bottom.setOpaque(false);
        JPanel a = card("Indicadores del período");
        a.add(table(indicators), BorderLayout.CENTER);
        bottom.add(a);

  
        JPanel b = card("Cobranza por cobrador");
        collectors.setLayout(new BoxLayout(collectors, BoxLayout.Y_AXIS));
        collectors.setOpaque(false);
        // El encabezado de card() ya ocupa NORTH. Colocamos las barras
        // dentro de CENTER, alineadas arriba, sin reemplazar el título.
        JPanel collectorsContent = new JPanel(new BorderLayout());
        collectorsContent.setOpaque(false);
        collectorsContent.add(collectors, BorderLayout.NORTH);
        b.add(collectorsContent, BorderLayout.CENTER);
        bottom.add(b);
        JPanel c = card("Actividad reciente · pagos");
        c.add(table(activity), BorderLayout.CENTER);
        bottom.add(c);
        bottomResponsive = bottom;
        body.add(bottom);
        body.add(Box.createVerticalStrut(8));
        status.setForeground(MUTED);
        status.setFont(new Font("SansSerif", Font.PLAIN, 11));
        body.add(status);
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(BG);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        ScrollbarModernaV2.aplicar(scroll, BG);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                actualizarDistribucion(Math.max(1, scroll.getViewport().getWidth()));
                body.revalidate();
            }
        });
        SwingUtilities.invokeLater(() -> actualizarDistribucion(Math.max(1, scroll.getViewport().getWidth())));
        add(scroll, BorderLayout.CENTER);
        period.addActionListener(e -> {
            int x = period.getSelectedIndex();
            days = x == 1 ? 7 : x == 2 ? 0 : 30;
            reload();
        });
        refresh.addActionListener(e -> reload());
        if(consultarDatos) reload();
    }

    private JPanel rounded(Color bg) {
        return new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D x = (Graphics2D) g.create();
                x.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                x.setColor(bg);
                x.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                x.setColor(new Color(219, 229, 241));
                x.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                x.dispose();
            }
        };
    }

    private JPanel card(String heading) {
        JPanel p = rounded(Color.WHITE);
        p.setOpaque(false);
        p.setLayout(new BorderLayout(0, 8));
        p.setBorder(new EmptyBorder(14, 15, 14, 15));
        JLabel l = new JLabel(heading);
        l.setFont(new Font("SansSerif", Font.BOLD, 17));
        l.setForeground(NAVY);
        p.add(l, BorderLayout.NORTH);
        return p;
    }

    private JScrollPane table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(31);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        t.setShowVerticalLines(false);
        t.setGridColor(new Color(231, 237, 245));
        t.setSelectionBackground(new Color(214, 231, 250));
        t.getTableHeader().setBackground(NAVY);
        t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        JScrollPane s = new JScrollPane(t);
        s.setBorder(null);
        return s;
    }

    private static String money(double x) {
        return NumberFormat.getCurrencyInstance(AR).format(x);
    }

    private static String number(long x) {
        return NumberFormat.getIntegerInstance(AR).format(x);
    }

    private static double query(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                p.setObject(i + 1, args[i]);
            }
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getDouble(1) : 0;
            }
        }
    }

    private static class Snapshot {

        double capital, saldo, cobrado, vencidoAmount;
        long vencidas, loans, clients, paidInstallments,revisar;
        ServicioV2.AgendaOperativaV2.Resumen prioridad;
        double[] series = new double[10];
        String[] labels = new String[10];
        java.util.List<String[]> movements = new ArrayList<>();
        java.util.List<String[]> agents = new ArrayList<>();
    }

    private void reload() {
        final int periodoDias=days;
        status.setText("Actualizando indicadores...");
        prioridadHoy.setText("Por cobrar hoy: consultando…");
        new SwingWorker<Snapshot, Void>() {
            protected Snapshot doInBackground() throws Exception {
                Snapshot d = new Snapshot();
                try (Connection c = ConexionV2.obtenerConexion()) {
                    d.capital = query(c, "SELECT COALESCE(SUM(monto),0) FROM prestamo");
                    d.saldo = query(c, "SELECT COALESCE(SUM(saldocuota),0) FROM cuota");
                    d.vencidas = (long) query(c, "SELECT COUNT(*) FROM cuota WHERE fechapago<CURRENT_DATE() AND saldocuota>0");
                    d.vencidoAmount = query(c, "SELECT COALESCE(SUM(saldocuota),0) FROM cuota WHERE fechapago<CURRENT_DATE() AND saldocuota>0");
                    d.loans = (long) query(c, "SELECT COUNT(*) FROM prestamo");
                    d.clients = (long) query(c, "SELECT COUNT(*) FROM cliente");
                    LocalDate start = periodoDias == 0 ? LocalDate.now().withDayOfMonth(1) : LocalDate.now().minusDays(periodoDias - 1);
                    LocalDate end = LocalDate.now().plusDays(1);
                    Timestamp from = Timestamp.valueOf(start.atStartOfDay()), to = Timestamp.valueOf(end.atStartOfDay());
                    d.cobrado = query(c, "SELECT COALESCE(SUM(importe),0) FROM pago WHERE estado='CONFIRMADO' AND origen<>'HISTORICO' AND fecha_pago>=? AND fecha_pago<?", from, to);
                    LocalDate hoy=LocalDate.now();
                    var cartera=new ServicioV2.AgendaCuotasV2().consultar(c,hoy);
                    d.prioridad=ServicioV2.AgendaOperativaV2.resumir(ServicioV2.AgendaOperativaV2.agrupar(cartera,ServicioV2.AgendaOperativaV2.Periodo.PARA_COBRAR,hoy));
                    d.revisar=ServicioV2.AgendaOperativaV2.resumir(ServicioV2.AgendaOperativaV2.agrupar(cartera,ServicioV2.AgendaOperativaV2.Periodo.REVISAR,hoy)).cuotas();
                    d.paidInstallments = (long) query(c, "SELECT COUNT(*) FROM cuota WHERE saldocuota<=0");
                    int range = (int) java.time.temporal.ChronoUnit.DAYS.between(start, end);
                    int buckets = d.series.length;
                    for (int i = 0; i < buckets; i++) {
                        LocalDate day = start.plusDays((long) i * range / buckets);
                        d.labels[i] = day.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));
                    }
                    try (PreparedStatement p = c.prepareStatement("SELECT DATE(fecha_pago), SUM(importe) FROM pago WHERE estado='CONFIRMADO' AND origen<>'HISTORICO' AND fecha_pago>=? AND fecha_pago<? GROUP BY DATE(fecha_pago) ORDER BY DATE(fecha_pago)")) {
                        p.setTimestamp(1, from);
                        p.setTimestamp(2, to);
                        try (ResultSet r = p.executeQuery()) {
                            while (r.next()) {
                                LocalDate day = r.getDate(1).toLocalDate();
                                int ix = (int) (java.time.temporal.ChronoUnit.DAYS.between(start, day) * buckets / range);
                                ix = Math.max(0, Math.min(buckets - 1, ix));
                                d.series[ix] += r.getDouble(2);
                            }
                        }
                    }
                    try (PreparedStatement p = c.prepareStatement("SELECT referencia_operacion, importe, fecha_pago FROM pago WHERE estado='CONFIRMADO' AND origen<>'HISTORICO' ORDER BY fecha_pago DESC LIMIT 7"); ResultSet r = p.executeQuery()) {
                        while (r.next()) {
                            d.movements.add(new String[]{r.getString(1), money(r.getDouble(2)), r.getTimestamp(3).toString().substring(0, 16)});
                        }
                    }
                    // Estadística de cobradores: solo pagos efectivamente conciliados, nunca rendiciones declaradas.
                    String sql = "SELECT CONCAT(COALESCE(cv.apellido,''), ', ',COALESCE(cv.nombre,'')),COALESCE(SUM(p.importe),0) FROM cobrador_v2 cv LEFT JOIN cobrador_entrega_v2 ce ON ce.id_cobrador=cv.id_cobrador LEFT JOIN cobrador_recepcion_v2 cr ON cr.id_entrega=ce.id_entrega LEFT JOIN cobrador_recepcion_detalle_v2 rd ON rd.id_recepcion=cr.id_recepcion LEFT JOIN pago p ON p.id_pago=rd.id_pago AND p.estado='CONFIRMADO' GROUP BY cv.id_cobrador,cv.apellido,cv.nombre ORDER BY 2 DESC LIMIT 6";
                    try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
                        while (r.next()) {
                            d.agents.add(new String[]{r.getString(1), money(r.getDouble(2)), String.valueOf(r.getDouble(2))});
                        }
                    }
                }
                return d;
            }

            protected void done() {
                try {
                    Snapshot d = get();if(periodoDias!=days)return;
                    prioridadHoy.setText("Por cobrar hoy: "+d.prioridad.cuotas()+" cuotas · "+NumberFormat.getCurrencyInstance(AR).format(d.prioridad.conocido())+(d.prioridad.revisar()>0?" + revisar":""));
                    prioridadHoy.setToolTipText(d.prioridad.prestamos()+" préstamos · incluye vencidas y del día · total conocido; "+d.prioridad.revisar()+" a revisar");
                    metrics[0].setText(money(d.capital));
                    metrics[1].setText(money(d.saldo));
                    metrics[2].setText(money(d.cobrado));
                    metrics[3].setText(number(d.vencidas));
                    footers[0].setText(number(d.loans) + " préstamos registrados");
                    footers[1].setText("Saldo de cuotas por cobrar");
                    footers[2].setText(days == 0 ? "Cobros del mes sin históricos" : "Cobros confirmados sin históricos");
                    footers[3].setText(money(d.vencidoAmount) + " vencido");
                    donut.setData(d.saldo - d.vencidoAmount, d.vencidoAmount, d.saldo);
                    line.setData(d.series, d.labels);
                    indicators.setRowCount(0);
                    indicators.addRow(new Object[]{"Préstamos otorgados", number(d.loans)});
                    indicators.addRow(new Object[]{"Capital prestado", money(d.capital)});
                    indicators.addRow(new Object[]{"Cuotas canceladas", number(d.paidInstallments)});
                    indicators.addRow(new Object[]{"Importe cobrado", money(d.cobrado)});
                    indicators.addRow(new Object[]{"Clientes registrados", number(d.clients)});
                    indicators.addRow(new Object[]{"Cuotas vencidas (saldo contractual)", number(d.vencidas)});
                    indicators.addRow(new Object[]{"Cuotas a revisar",number(d.revisar)});
                    activity.setRowCount(0);
                    for (String[] row : d.movements) {
                        activity.addRow(row);
                    }
                    collectors.removeAll();
                    double max = 0;
                    for (String[] r : d.agents) {
                        max = Math.max(max, Double.parseDouble(r[2]));
                    }
                    int agentIndex = 0;
                    for (String[] r : d.agents) {
                        final int index = agentIndex++;
                        JPanel item = new JPanel(new BorderLayout(0, 6));
                        item.setOpaque(false);
                        item.setBorder(new EmptyBorder(7, 5, 8, 5));
                        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
                        JPanel heading = new JPanel(new BorderLayout(8, 0));
                        heading.setOpaque(false);
                        JLabel name = new JLabel(r[0]);
                        name.setFont(new Font("SansSerif", Font.PLAIN, 12));
                        name.setForeground(NAVY);
                        JLabel amount = new JLabel(r[1]);
                        amount.setFont(new Font("SansSerif", Font.BOLD, 12));
                        amount.setForeground(new Color(46, 79, 116));
                        heading.add(name, BorderLayout.CENTER);
                        heading.add(amount, BorderLayout.EAST);
                        item.add(heading, BorderLayout.NORTH);
                        final int percentage = max <= 0 ? 0 : (int) Math.round(100 * Double.parseDouble(r[2]) / max);
                        final Color fill = index % 3 == 0 ? new Color(65, 181, 126) : index % 3 == 1 ? new Color(89, 169, 229) : new Color(154, 133, 224);
                        JComponent slimBar = new JComponent() {
                            protected void paintComponent(Graphics g) {
                                Graphics2D gg = (Graphics2D) g.create();
                                gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                                int w = getWidth(), h = 7, y = (getHeight() - h) / 2;
                                gg.setColor(new Color(233, 239, 247));
                                gg.fillRoundRect(0, y, w, h, 7, 7);
                                int progress = (int) Math.round(w * percentage / 100.0);
                                if (progress > 0) {
                                    gg.setColor(fill);
                                    gg.fillRoundRect(0, y, progress, h, 7, 7);
                                }
                                gg.dispose();
                            }

                            public Dimension getPreferredSize() {
                                return new Dimension(100, 10);
                            }

                            public Dimension getMinimumSize() {
                                return new Dimension(30, 10);
                            }

                            public Dimension getMaximumSize() {
                                return new Dimension(Integer.MAX_VALUE, 10);
                            }
                        };
                        item.add(slimBar, BorderLayout.SOUTH);
                        collectors.add(item);
                    }
                    if (d.agents.isEmpty()) {
                        JLabel empty = new JLabel("Sin cobranzas conciliadas registradas");
                        empty.setForeground(MUTED);
                        empty.setBorder(new EmptyBorder(14, 6, 0, 0));
                        collectors.add(empty);
                    }
                    collectors.revalidate();
                    collectors.repaint();
                    status.setText("Datos actualizados · " + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + " · Solo lectura");
                } catch (Exception ex) {
                    prioridadHoy.setText("Por cobrar hoy: sin datos confirmados");
                    status.setText("No se pudieron cargar los indicadores: " + ex.getCause());
                }
            }
        }.execute();
    }

    private static class Donut extends JPanel {

        double current, late, total;

        Donut() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 245));
        }

        void setData(double a, double b, double t) {
            current = Math.max(0, a);
            late = Math.max(0, b);
            total = Math.max(0, t);
            repaint();
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D x = (Graphics2D) g.create();
            x.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getHeight() - 22, 205), cx = 15, cy = (getHeight() - size) / 2;
            x.setStroke(new BasicStroke(29, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            x.setColor(new Color(225, 234, 246));
            x.drawArc(cx + 16, cy + 16, size - 32, size - 32, 0, 360);
            if (total > 0) {
                int green = (int) Math.round(360 * current / total);
                x.setColor(GREEN);
                x.drawArc(cx + 16, cy + 16, size - 32, size - 32, 90, -green);
                x.setColor(ORANGE);
                x.drawArc(cx + 16, cy + 16, size - 32, size - 32, 90 - green, -(360 - green));
            }
            x.setFont(new Font("SansSerif", Font.BOLD, 14));
            x.setColor(NAVY);
            String text = money(total);
            FontMetrics fm = x.getFontMetrics();
            x.drawString(text, cx + size / 2 - fm.stringWidth(text) / 2, cy + size / 2);
            x.setFont(new Font("SansSerif", Font.PLAIN, 11));
            x.drawString("Saldo de cartera", cx + size / 2 - 43, cy + size / 2 + 20);
            int tx = size + 35;
            x.setFont(new Font("SansSerif", Font.BOLD, 12));
            x.setColor(GREEN);
            x.drawString("● Al día", tx, cy + size / 2 - 25);
            x.setColor(NAVY);
            x.drawString(money(current), tx, cy + size / 2 - 7);
            x.setColor(ORANGE);
            x.drawString("● Vencido", tx, cy + size / 2 + 26);
            x.setColor(NAVY);
            x.drawString(money(late), tx, cy + size / 2 + 44);
            x.dispose();
        }
    }

    private static class LineChart extends JPanel {

        double[] vals = new double[10];
        String[] labels = new String[10];

        LineChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 245));
        }

        void setData(double[] a, String[] b) {
            vals = a;
            labels = b;
            repaint();
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D x = (Graphics2D) g.create();
            x.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int l = 65, r = getWidth() - 15, t = 20, b = getHeight() - 34;
            if (r <= l || b <= t) {
                return;
            }
            double max = 1;
            for (double v : vals) {
                max = Math.max(max, v);
            }
            x.setFont(new Font("SansSerif", Font.PLAIN, 10));
            for (int i = 0; i <= 4; i++) {
                int y = b - (b - t) * i / 4;
                x.setColor(new Color(228, 236, 246));
                x.drawLine(l, y, r, y);
                x.setColor(MUTED);
                x.drawString(NumberFormat.getIntegerInstance(AR).format(Math.round(max * i / 4)), 3, y + 4);
            }
            Path2D area = new Path2D.Double(), path = new Path2D.Double();
            for (int i = 0; i < vals.length; i++) {
                double px = l + (r - l) * i / (vals.length - 1.0), py = b - (b - t) * vals[i] / max;
                if (i == 0) {
                    path.moveTo(px, py);
                    area.moveTo(px, b);
                    area.lineTo(px, py);
                } else {
                    path.lineTo(px, py);
                    area.lineTo(px, py);
                }
            }
            area.lineTo(r, b);
            area.closePath();
            x.setColor(new Color(200, 229, 251, 150));
            x.fill(area);
            x.setColor(BLUE);
            x.setStroke(new BasicStroke(2.5f));
            x.draw(path);
            for (int i = 0; i < vals.length; i++) {
                int px = (int) (l + (r - l) * i / (vals.length - 1.0)), py = (int) (b - (b - t) * vals[i] / max);
                x.fillOval(px - 4, py - 4, 8, 8);
                x.setColor(NAVY);
                if (i % 2 == 0 && labels[i] != null) {
                    x.drawString(labels[i], px - 12, b + 17);
                }
                x.setColor(BLUE);
            }
            x.dispose();
        }
    }
}
