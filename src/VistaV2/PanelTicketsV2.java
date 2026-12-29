package VistaV2;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import Config.ConexionV2;
import DaoV2.TicketDaoV2;
import ModeloV2.TicketV2;
import ServicioV2.TicketServiceV2;
import ServicioV2.TicketReporteServiceV2;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import javax.swing.table.TableCellRenderer;
import javax.swing.border.LineBorder;
import java.awt.geom.RoundRectangle2D;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Panel de tickets semanales de Prestamin V2.
 * Requiere TicketDaoV2, TicketServiceV2 y TicketV2 ya implementados.
 * Permite generar tickets e imprimir la semana con JasperReports.
 * No registra cobros ni pagos.
 */
public class PanelTicketsV2 extends JPanel {

    private static final Color AZUL = PremiumUIV2.AZUL;
    private static final Color FONDO = PremiumUIV2.FONDO;
    private static final Color VERDE = PremiumUIV2.VERDE;
    private static final Color GRIS = PremiumUIV2.SUAVE;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));

    private final TicketDaoV2 dao = new TicketDaoV2();
    private final TicketServiceV2 servicio = new TicketServiceV2();
    private final JButton btnCalendario = boton("📅 Elegir semana", AZUL);
    private LocalDate fechaElegida = LocalDate.now();
    private final JLabel lblPeriodo = new JLabel();
    private final JLabel lblSemana = new JLabel("0");
    private final JLabel lblVencidas = new JLabel("0");
    private final JLabel lblTotal = new JLabel("$ 0,00");
    private final JLabel lblEstado = new JLabel("Listo.");
    private final JButton btnConsultar = boton("Consultar semana", AZUL);
    private final JButton btnGenerar = boton("Generar tickets seleccionados", VERDE);
    private final JButton btnImprimir = boton("Imprimir semana completa", AZUL);
    private final JButton btnGenerarSemana = boton("Generar e imprimir semana completa", VERDE);
    private final JButton btnReimprimir = boton("Reimprimir ticket", AZUL);
    private final JButton btnVencidas = boton("Imprimir vencida", GRIS);
    private final JButton btnHistorial = boton("Historial de tickets", GRIS);
    private final JButton btnSeleccionarSemana = boton("Seleccionar semana", AZUL);
    private final JButton btnLimpiarSemana = boton("Quitar selección", GRIS);
    private final JButton btnSeleccionarVencidas = boton("Seleccionar vencidas", AZUL);
    private final JButton btnLimpiarVencidas = boton("Quitar selección", GRIS);

    private final CuotasModel modeloSemana = new CuotasModel();
    private final CuotasModel modeloVencidas = new CuotasModel();
    private final JTable tablaSemana = crearTabla(modeloSemana);
    private final JTable tablaVencidas = crearTabla(modeloVencidas);
    private final TicketReporteServiceV2 reporteService = new TicketReporteServiceV2();
    private boolean ocupado;
    private LocalDate fechaConsultada;

    private final JLabel lblSeleccion = new JLabel("0 cuotas seleccionadas");
    private final JLabel lblTotalSeleccion = new JLabel("Total: $ 0,00");
    private final JButton btnImprimirSeleccionados = boton("Imprimir seleccionados", AZUL);
    private final JButton btnHistorialUnificado = boton("Historial y reimpresión", new Color(76, 99, 127));
    private final JButton btnAccionVencidas = boton("Imprimir vencidas seleccionadas", AZUL);

    public PanelTicketsV2() { this(true); }
    PanelTicketsV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0, 5));
        setBackground(FONDO);
        setBorder(new EmptyBorder(2, 7, 5, 7));

        JPanel superior = new JPanel(new BorderLayout(0, 5));
        superior.setOpaque(false);
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        filtros.setBackground(Color.WHITE);
        filtros.add(new JLabel("Fecha de referencia:"));
        filtros.add(btnCalendario);
        btnConsultar.setText("Consultar semana");
        filtros.add(btnConsultar);
        lblPeriodo.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPeriodo.setForeground(AZUL);
        filtros.add(lblPeriodo);
        superior.add(filtros, BorderLayout.CENTER);

        JPanel resumen = new JPanel(new GridLayout(1, 3, 12, 0));
        resumen.setOpaque(false);
        resumen.add(tarjetaIcono("CUOTAS DE LA SEMANA", lblSemana, "calendar", new Color(229, 240, 255), new Color(24, 93, 183)));
        resumen.add(tarjetaIcono("VENCIDAS ANTERIORES", lblVencidas, "clock", new Color(255, 245, 226), new Color(208, 129, 18)));
        resumen.add(tarjetaIcono("TOTAL A COBRAR", lblTotal, "coins", new Color(226, 246, 233), new Color(12, 129, 63)));
        superior.add(resumen, BorderLayout.SOUTH);
        add(superior, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 5));
        centro.setOpaque(false);
        JPanel semana = seccion("Cuotas de la semana", "Cuotas con saldo pendiente y vencimiento en el período seleccionado.",
                tablaSemana, btnSeleccionarSemana, btnLimpiarSemana);
        JPanel seleccion = new JPanel(new BorderLayout());
        seleccion.setOpaque(false);
        seleccion.setBorder(new EmptyBorder(6, 5, 2, 5));
        lblSeleccion.setForeground(AZUL);
        lblSeleccion.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTotalSeleccion.setForeground(new Color(8, 126, 64));
        lblTotalSeleccion.setFont(new Font("SansSerif", Font.BOLD, 15));
        seleccion.add(lblSeleccion, BorderLayout.WEST);
        seleccion.add(lblTotalSeleccion, BorderLayout.EAST);
        semana.add(seleccion, BorderLayout.SOUTH);
        // La tabla semanal no debe reservar una página completa si hay pocas cuotas.
        DisenoAdaptativoV2.alturaTablaAdaptativa(tablaSemana, 110, 260);
        centro.add(semana, BorderLayout.CENTER);

        JPanel inferior = new JPanel(new BorderLayout(0, 8));
        inferior.setOpaque(false);
        JPanel acciones = new JPanel(new GridLayout(1, 3, 10, 0));
        acciones.setOpaque(false);
        btnGenerarSemana.setText("Generar e imprimir semana");
        acciones.add(accionGrande(btnGenerarSemana, "printer", "Prepara tickets faltantes e imprime la semana.", VERDE));
        acciones.add(accionGrande(btnImprimirSeleccionados, "list", "Solo las cuotas marcadas.", AZUL));
        acciones.add(accionGrande(btnHistorialUnificado, "history", "Consultar y reimprimir tickets.", new Color(76, 99, 127)));
        acciones.addComponentListener(new ComponentAdapter() {
            private int anterior = -1;
            @Override public void componentResized(ComponentEvent e) {
                int columnas = acciones.getWidth() < 620 ? 1 : 3;
                if (columnas == anterior) return;
                anterior = columnas;
                acciones.setLayout(new GridLayout(0, columnas, 8, 8));
                acciones.revalidate();
            }
        });
        inferior.add(acciones, BorderLayout.NORTH);

        JPanel vencidas = seccion("Vencidas anteriores", "Se gestionan por separado; no se incluyen en la impresión semanal.",
                tablaVencidas, btnSeleccionarVencidas, btnLimpiarVencidas);
        JPanel barraVencidas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        barraVencidas.setOpaque(false);
        barraVencidas.add(btnAccionVencidas);
        vencidas.add(barraVencidas, BorderLayout.SOUTH);
        vencidas.setPreferredSize(new Dimension(100, 190));
        DisenoAdaptativoV2.alturaTablaAdaptativa(tablaVencidas, 85, 155);
        inferior.add(vencidas, BorderLayout.CENTER);
        centro.add(inferior, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(6, 6));
        pie.setOpaque(false);
        JPanel flujo = new JPanel(new GridLayout(1, 5, 5, 0));
        flujo.setOpaque(false);
        String[] pasos = {"1. Consultar semana", "2. Generar e imprimir", "3. Entregar al cobrador", "4. Recibir cobranza", "5. Conciliar pagos"};
        String[] iconos = {"calendar", "printer", "people", "coins", "check"};
        for (int i = 0; i < pasos.length; i++) {
            JLabel paso = new JLabel(pasos[i], icono(iconos[i], i == 1 ? VERDE : AZUL, 22), SwingConstants.CENTER);
            paso.setHorizontalTextPosition(SwingConstants.CENTER);
            paso.setVerticalTextPosition(SwingConstants.BOTTOM);
            paso.setIconTextGap(3);
            paso.setFont(new Font("SansSerif", Font.BOLD, 11));
            paso.setForeground(AZUL);
            paso.setOpaque(true);
            paso.setBackground(i == 1 ? new Color(225, 246, 233) : new Color(232, 239, 249));
            paso.setBorder(new EmptyBorder(6, 3, 6, 3));
            flujo.add(paso);
        }
        
        lblEstado.setForeground(GRIS);
        lblEstado.setFont(new Font("SansSerif", Font.PLAIN, 11));
        pie.add(lblEstado, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);

        btnCalendario.addActionListener(e -> abrirCalendario());
        btnConsultar.addActionListener(e -> consultar());
        btnSeleccionarSemana.addActionListener(e -> seleccionar(modeloSemana, true));
        btnLimpiarSemana.addActionListener(e -> seleccionar(modeloSemana, false));
        btnSeleccionarVencidas.addActionListener(e -> seleccionar(modeloVencidas, true));
        btnLimpiarVencidas.addActionListener(e -> seleccionar(modeloVencidas, false));
        btnGenerarSemana.addActionListener(e -> generarSemanaCompleta());
        btnImprimirSeleccionados.addActionListener(e -> imprimirSeleccionados());
        btnHistorialUnificado.addActionListener(e -> historialConReimpresion());
        btnAccionVencidas.addActionListener(e -> imprimirVencidas());
        modeloSemana.setCambio(this::actualizarResumen);
        modeloVencidas.setCambio(this::actualizarResumen);
        actualizarBotonCalendario();
        DisenoAdaptativoV2.columnas(resumen, 620, 3, 1, 3, 5);


        DisenoAdaptativoV2.contenidoDesplazable(this, 580);
        if(consultarDatos) SwingUtilities.invokeLater(this::consultar);
    }

    private static JButton boton(String texto, Color color) {
        JButton b = new JButton(texto) {
            private boolean hover;
            { addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = !isEnabled() ? new Color(155, 166, 179) : hover ? color.brighter() : color;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(9, 13, 9, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel tarjetaIcono(String titulo, JLabel valor, String tipo, Color fondo, Color acento) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(fondo);
        p.setBorder(new EmptyBorder(5, 8, 5, 8));
        JLabel dibujo = new JLabel(icono(tipo, acento, 28));
        p.add(dibujo, BorderLayout.WEST);
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 3));
        textos.setOpaque(false);
        JLabel t = new JLabel(titulo);
        t.setForeground(AZUL);
        t.setFont(new Font("SansSerif", Font.BOLD, 11));
        valor.setFont(new Font("SansSerif", Font.BOLD, 18));
        valor.setForeground(acento);
        textos.add(t);
        textos.add(valor);
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    private JPanel accionGrande(JButton boton, String tipo, String ayuda, Color color) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, 0, 0));
        boton.setIcon(icono(tipo, Color.WHITE, 18));
        boton.setHorizontalAlignment(SwingConstants.CENTER);
        boton.setVerticalTextPosition(SwingConstants.TOP);
        boton.setHorizontalTextPosition(SwingConstants.RIGHT);
        boton.setIconTextGap(12);
        boton.setFont(new Font("SansSerif", Font.BOLD, 12));
        boton.setToolTipText(ayuda);
        boton.setPreferredSize(new Dimension(200, 34));
        p.add(boton, BorderLayout.CENTER);
        return p;
    }

    private JPanel seccion(String titulo, String descripcion, JTable tabla, JButton marcar, JButton desmarcar) {
        JPanel p = new JPanel(new BorderLayout(0, 7));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(5, 7, 5, 7));
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        JPanel textos = new JPanel(new GridLayout(2, 1));
        textos.setOpaque(false);
        JLabel t = new JLabel(titulo);
        t.setForeground(AZUL);
        t.setFont(new Font("SansSerif", Font.BOLD, 16));
        textos.add(t);
        JLabel d = new JLabel(descripcion);
        d.setForeground(GRIS);
        d.setFont(new Font("SansSerif", Font.PLAIN, 11));
        textos.add(d);
        barra.add(textos, BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.setOpaque(false);
        marcar.setText("Seleccionar todas");
        desmarcar.setText("Quitar selección");
        acciones.add(marcar);
        acciones.add(desmarcar);
        barra.add(acciones, BorderLayout.EAST);
        p.add(barra, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 231, 245)));
        scroll.getViewport().setBackground(Color.WHITE);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private static JTable crearTabla(CuotasModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(26);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(new Color(222, 231, 243));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tabla.getTableHeader().setBackground(AZUL);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        tabla.getTableHeader().setPreferredSize(new Dimension(100, 28));
        tabla.setSelectionBackground(new Color(217, 235, 255));
        tabla.setSelectionForeground(AZUL);
        tabla.setAutoCreateRowSorter(true);
        int[] ancho = {55, 60, 290, 110, 115, 125, 125, 90, 120};
        for (int i = 0; i < ancho.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(ancho[i]);
        }
        tabla.getColumnModel().getColumn(0).setMaxWidth(65);
        tabla.getColumnModel().getColumn(1).setMaxWidth(75);
        tabla.getColumnModel().getColumn(7).setMaxWidth(100);
        tabla.setDefaultRenderer(String.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, selected, focus, row, col);
                setBorder(new EmptyBorder(0, 9, 0, 9));
                setBackground(selected ? t.getSelectionBackground() : row % 2 == 0 ? Color.WHITE : new Color(243, 248, 254));
                setForeground(AZUL);
                setFont(new Font("SansSerif", col == 2 ? Font.BOLD : Font.PLAIN, 12));
                if (col == 8) {
                    boolean generado = "GENERADO".equals(v);
                    setText(generado ? "  ✓ Generado  " : "  Pendiente  ");
                    setForeground(generado ? new Color(0, 125, 58) : new Color(160, 103, 16));
                    setFont(getFont().deriveFont(Font.BOLD));
                }
                if (col == 5 || col == 6) setHorizontalAlignment(SwingConstants.RIGHT);
                else setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
        tabla.getColumnModel().getColumn(0).setCellRenderer(new TableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                JCheckBox check = new JCheckBox();
                check.setHorizontalAlignment(SwingConstants.CENTER);
                check.setSelected(Boolean.TRUE.equals(value));
                check.setBackground(selected ? t.getSelectionBackground() : row % 2 == 0 ? Color.WHITE : new Color(243, 248, 254));
                return check;
            }
        });
        return tabla;
    }

    private static Icon icono(String tipo, Color color, int tam) {
        return new Icon() {
            @Override public int getIconWidth() { return tam; }
            @Override public int getIconHeight() { return tam; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D q = (Graphics2D) g.create();
                q.translate(x, y);
                q.scale(tam / 48.0, tam / 48.0);
                q.setColor(color);
                q.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (tipo) {
                    case "calendar":
                        q.drawRoundRect(7, 10, 34, 31, 4, 4); q.drawLine(7, 19, 41, 19);
                        q.drawLine(16, 6, 16, 14); q.drawLine(32, 6, 32, 14);
                        q.drawLine(16, 29, 22, 35); q.drawLine(22, 35, 33, 24); break;
                    case "clock":
                        q.drawOval(7, 7, 34, 34); q.drawLine(24, 14, 24, 25);
                        q.drawLine(24, 25, 32, 30); break;
                    case "coins":
                        q.drawOval(5, 10, 23, 10); q.drawArc(5, 15, 23, 10, 180, 180);
                        q.drawLine(5, 15, 5, 30); q.drawLine(28, 15, 28, 24);
                        q.drawOval(19, 26, 23, 10); q.drawLine(19, 31, 19, 39);
                        q.drawLine(42, 31, 42, 39); q.drawArc(19, 34, 23, 10, 180, 180); break;
                    case "printer":
                        q.drawRoundRect(8, 18, 32, 19, 3, 3);
                        q.drawRect(13, 7, 22, 11); q.setColor(color);
                        q.fillRect(14, 29, 20, 14); q.setColor(Color.WHITE);
                        q.drawLine(18, 34, 30, 34); q.drawLine(18, 39, 30, 39); break;
                    case "list":
                        q.drawRoundRect(8, 7, 32, 34, 3, 3);
                        for (int k = 0; k < 3; k++) { int yy = 16 + k * 9; q.drawLine(14, yy, 17, yy + 3); q.drawLine(17, yy + 3, 21, yy - 2); q.drawLine(25, yy, 35, yy); } break;
                    case "history":
                        q.drawArc(8, 8, 32, 32, -75, 300);
                        q.drawLine(8, 12, 8, 24); q.drawLine(8, 24, 18, 21);
                        q.drawLine(24, 14, 24, 25); q.drawLine(24, 25, 33, 30); break;
                    case "people":
                        q.drawOval(18, 6, 13, 13); q.drawArc(10, 21, 30, 24, 0, 180);
                        q.drawOval(3, 14, 11, 11); q.drawOval(35, 14, 11, 11); break;
                    case "check":
                        q.drawOval(6, 6, 36, 36); q.drawLine(14, 24, 22, 32); q.drawLine(22, 32, 35, 17); break;
                }
                q.dispose();
            }
        };
    }

    private LocalDate fechaSeleccionada() {
        return fechaElegida;
    }

    private void setOcupado(boolean valor) {
        ocupado = valor;
        btnImprimirSeleccionados.setEnabled(!valor);
        btnHistorialUnificado.setEnabled(!valor);
        btnAccionVencidas.setEnabled(!valor);
        btnConsultar.setEnabled(!valor);
        btnGenerar.setEnabled(!valor);
        btnGenerarSemana.setEnabled(!valor);
        btnImprimir.setEnabled(!valor);
        btnSeleccionarSemana.setEnabled(!valor);
        btnLimpiarSemana.setEnabled(!valor);
        btnSeleccionarVencidas.setEnabled(!valor);
        btnLimpiarVencidas.setEnabled(!valor);
        btnCalendario.setEnabled(!valor);
        btnReimprimir.setEnabled(!valor);
        btnVencidas.setEnabled(!valor);
        btnHistorial.setEnabled(!valor);
    }

    private void consultar() {
        if (ocupado) return;
        LocalDate fecha = fechaSeleccionada();
        fechaConsultada = null;
        setOcupado(true);
        lblEstado.setText("Consultando cuotas y tickets generados...");
        modeloSemana.reemplazar(List.of(), Set.of());
        modeloVencidas.reemplazar(List.of(), Set.of());

        new SwingWorker<Consulta, Void>() {
            @Override protected Consulta doInBackground() throws Exception {
                Consulta r = new Consulta();
                r.desde = dao.obtenerInicioSemana(fecha);
                r.hasta = dao.obtenerFinSemana(fecha);
                r.semana = dao.listarCuotasSemana(fecha);
                r.vencidas = dao.listarCuotasVencidas(fecha);
                r.generados = buscarTicketsGenerados(r.desde, r.hasta);
                r.generadosVencidos = buscarTicketsGeneradosAnteriores(r.desde);
                return r;
            }
            @Override protected void done() {
                try {
                    Consulta r = get();
                    fechaConsultada = fecha;
                    lblPeriodo.setText("Período: " + FECHA.format(r.desde) + " al " + FECHA.format(r.hasta));
                    modeloSemana.reemplazar(r.semana, r.generados);
                    tablaSemana.clearSelection();
                    modeloVencidas.reemplazar(r.vencidas, r.generadosVencidos);
                    tablaVencidas.clearSelection();
                    lblEstado.setText("Consulta correcta. Los tickets existentes aparecen como GENERADO.");
                } catch (Exception ex) {
                    lblEstado.setText("Error al consultar: " + mensaje(ex));
                    JOptionPane.showMessageDialog(PanelTicketsV2.this, mensaje(ex),
                            "Error de consulta", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setOcupado(false);
                    actualizarResumen();
                }
            }
        }.execute();
    }

    private Set<Integer> buscarTicketsGenerados(LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = """
            SELECT t.id_cuota FROM ticket_v2 t
            INNER JOIN ticket_lote_v2 l ON l.id_lote = t.id_lote
            WHERE l.fecha_desde = ? AND l.fecha_hasta = ?
              AND t.estado <> 'CANCELADO'
            """;
        Set<Integer> ids = new HashSet<>();
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    private void seleccionar(CuotasModel modelo, boolean marcado) {
        if (ocupado) return;
        modelo.seleccionarTodos(marcado);
        actualizarResumen();
    }

    private void actualizarResumen() {
        lblSemana.setText(Integer.toString(modeloSemana.getRowCount()));
        lblVencidas.setText(Integer.toString(modeloVencidas.getRowCount()));
        BigDecimal total = modeloSemana.sumaSeleccionada().add(modeloVencidas.sumaSeleccionada());
        lblTotal.setText(MONEDA.format(modeloSemana.sumaTotal()));
        BigDecimal elegido = modeloSemana.sumaMarcada();
        lblSeleccion.setText(modeloSemana.cantidadMarcada() + " cuotas seleccionadas");
        lblTotalSeleccion.setText("Total: " + MONEDA.format(elegido));
    }

    private void generar() {
        if (ocupado) return;
        if (fechaConsultada == null || !fechaConsultada.equals(fechaSeleccionada())) {
            JOptionPane.showMessageDialog(this,
                    "Primero presioná Consultar semana para actualizar los datos.",
                    "Consulta requerida", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<TicketV2> seleccionados = new ArrayList<>();
        seleccionados.addAll(modeloSemana.seleccionados());
        seleccionados.addAll(modeloVencidas.seleccionados());
        if (seleccionados.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Seleccioná al menos una cuota sin ticket generado.",
                    "Sin selección", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (TicketV2 t : seleccionados) total = total.add(t.getSaldo());
        int respuesta = JOptionPane.showConfirmDialog(this,
                "Se generarán " + seleccionados.size() + " ticket(s).\n"
                + "Saldo de referencia: " + MONEDA.format(total) + "\n\n"
                + "Esto NO registra cobros ni imprime comprobantes. ¿Continuar?",
                "Confirmar generación", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) return;
        setOcupado(true);
        lblEstado.setText("Generando tickets en MariaDB...");
        LocalDate fecha = fechaConsultada;
        new SwingWorker<Long, Void>() {
            @Override protected Long doInBackground() throws Exception {
                return servicio.generarTickets(fecha, seleccionados);
            }
            @Override protected void done() {
                setOcupado(false);
                try {
                    long idLote = get();
                    JOptionPane.showMessageDialog(PanelTicketsV2.this,
                            "Tickets registrados correctamente.\nLote N.º " + idLote
                            + "\nCantidad seleccionada: " + seleccionados.size(),
                            "Generación correcta", JOptionPane.INFORMATION_MESSAGE);
                    consultar();
                } catch (Exception ex) {
                    lblEstado.setText("Error al generar: " + mensaje(ex));
                    JOptionPane.showMessageDialog(PanelTicketsV2.this,
                            "No se completó la generación.\n" + mensaje(ex)
                            + "\n\nConsultá nuevamente antes de reintentar.",
                            "Error de generación", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Flujo comercial de un clic: genera solo las cuotas faltantes y prepara
     * el reporte completo, incluyendo tickets previamente registrados.
     * No registra pagos y no incorpora vencidas anteriores.
     */
    private void generarSemanaCompleta() {
        if (ocupado || !consultaVigente()) return;

        final List<TicketV2> faltantes = modeloSemana.pendientesSinTicket();
        final int existentes = modeloSemana.getRowCount() - faltantes.size();
        final int totalSemana = modeloSemana.getRowCount();
        if (totalSemana == 0) {
            JOptionPane.showMessageDialog(this,
                    "No hay cuotas pendientes para esta semana.",
                    "Semana sin tickets", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String financiera = JOptionPane.showInputDialog(this,
                "Nombre comercial que aparecerá en los tickets:",
                "Preparar tickets semanales", JOptionPane.QUESTION_MESSAGE);
        if (financiera == null) return;
        financiera = financiera.trim();
        if (financiera.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresá el nombre comercial.",
                    "Dato requerido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirmar = JOptionPane.showConfirmDialog(this,
                "Cuotas de la semana: " + totalSemana
                + "\nTickets por generar: " + faltantes.size()
                + "\nTickets ya existentes: " + existentes
                + "\n\nSe preparará la vista previa para imprimir toda la semana."
                + "\nNo se incluyen vencidas anteriores ni se registran pagos."
                + "\n\n¿Continuar?",
                "Generar e imprimir semana", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirmar != JOptionPane.YES_OPTION) return;

        final LocalDate fecha = fechaConsultada;
        final String nombre = financiera;
        setOcupado(true);
        lblEstado.setText("Preparando tickets de la semana...");

        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                // El servicio reutiliza el lote por periodo y evita duplicar
                // cada cuota gracias a la clave unica (id_lote, id_cuota).
                if (!faltantes.isEmpty()) servicio.generarTickets(fecha, faltantes);
                return reporteService.prepararSemana(fecha, nombre);
            }

            @Override protected void done() {
                setOcupado(false);
                try {
                    JasperPrint documento = get();
                    lblEstado.setText("Semana preparada: " + faltantes.size()
                            + " nuevos, " + existentes + " existentes. Vista previa abierta.");
                    // La impresión física se confirma desde JasperViewer.
                    VisorReportePremiumV2.mostrar(documento, false);
                    consultar();
                } catch (Exception ex) {
                    lblEstado.setText("No se pudo completar la operación: " + mensaje(ex));
                    JOptionPane.showMessageDialog(PanelTicketsV2.this,
                            "No se pudo preparar la impresión: " + mensaje(ex)
                            + "\n\nLos tickets pueden haberse guardado correctamente."
                            + "\nConsultá la semana antes de reintentar para evitar confusiones.",
                            "Revisar generación e impresión", JOptionPane.ERROR_MESSAGE);
                    consultar();
                }
            }
        }.execute();
    }

    /** Genera los faltantes marcados y abre una vista previa SOLO de los seleccionados. */
    private void imprimirSeleccionados() {
        if (ocupado || !consultaVigente()) return;
        List<TicketV2> elegidos = modeloSemana.todosMarcados();
        if (elegidos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Marcá una o más cuotas de la semana.",
                    "Sin selección", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<TicketV2> faltantes = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (TicketV2 t : elegidos) {
            ids.add(t.getIdCuota());
            if (!modeloSemana.generados.contains(t.getIdCuota())) faltantes.add(t);
        }
        String nombre = JOptionPane.showInputDialog(this, "Nombre comercial que aparecerá en los tickets:",
                "Preparar tickets seleccionados", JOptionPane.QUESTION_MESSAGE);
        if (nombre == null || nombre.isBlank()) return;
        if (JOptionPane.showConfirmDialog(this,
                "Cuotas seleccionadas: " + elegidos.size() + "\nTickets nuevos: " + faltantes.size()
                + "\nYa generados: " + (elegidos.size() - faltantes.size())
                + "\n\nSe abrirá la vista previa. No se registran pagos. ¿Continuar?",
                "Imprimir seleccionados", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        final LocalDate fecha = fechaConsultada;
        final String financiera = nombre.trim();
        setOcupado(true);
        lblEstado.setText("Preparando tickets seleccionados...");
        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                if (!faltantes.isEmpty()) servicio.generarTickets(fecha, faltantes);
                return reporteService.prepararCuotas(ids, financiera);
            }
            @Override protected void done() {
                setOcupado(false);
                try {
                    JasperPrint jp = get();
                    lblEstado.setText("Vista previa de " + ids.size() + " tickets preparada.");
                    VisorReportePremiumV2.mostrar(jp, false);
                    consultar();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PanelTicketsV2.this,
                            "No se pudo completar la impresión: " + mensaje(ex)
                            + "\nLos tickets podrían haberse guardado. Consultá la semana antes de reintentar.",
                            "Error", JOptionPane.ERROR_MESSAGE);
                    consultar();
                }
            }
        }.execute();
    }

    private void historialConReimpresion() {
        if (ocupado) return;
        String sql = "SELECT t.id_ticket, t.id_cuota, CONCAT(c.apellido, ', ', c.nombre), "
                + "q.fechapago, t.estado, t.fecha_generacion "
                + "FROM ticket_v2 t JOIN cuota q ON q.id_cuota=t.id_cuota "
                + "JOIN prestamo p ON p.id_prestamo=q.id_prestamo "
                + "JOIN cliente c ON c.id_cliente=p.id_cliente "
                + "ORDER BY t.fecha_generacion DESC LIMIT 300";
        java.util.Vector<java.util.Vector<Object>> filas = new java.util.Vector<>();
        java.util.Vector<String> columnas = new java.util.Vector<>(java.util.Arrays.asList(
                "Ticket", "ID cuota", "Cliente", "Vencimiento", "Estado", "Generado"));
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.util.Vector<Object> fila = new java.util.Vector<>();
                for (int i = 1; i <= 6; i++) fila.add(rs.getObject(i));
                filas.add(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, mensaje(ex), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JTable tabla = new JTable(new javax.swing.table.DefaultTableModel(filas, columnas) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        });
        tabla.setRowHeight(34);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sc = new JScrollPane(tabla);
        sc.setPreferredSize(new Dimension(820, 380));
        Object[] opciones = {"Reimprimir seleccionado", "Cerrar"};
        while (true) {
            int res = JOptionPane.showOptionDialog(this, sc, "Historial y reimpresión",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
            if (res != 0) return;
            int fila = tabla.getSelectedRow();
            if (fila < 0) {
                JOptionPane.showMessageDialog(this, "Seleccioná un ticket del historial.");
                continue;
            }
            if ("CANCELADO".equalsIgnoreCase(String.valueOf(tabla.getValueAt(fila, 4)))) {
                JOptionPane.showMessageDialog(this, "No se puede reimprimir un ticket cancelado.");
                continue;
            }
            int idCuota = ((Number) tabla.getValueAt(fila, 1)).intValue();
            String nombre = JOptionPane.showInputDialog(this, "Nombre comercial de la financiera:", "Prestamin");
            if (nombre == null || nombre.isBlank()) continue;
            try {
                VisorReportePremiumV2.mostrar(reporteService.prepararTicket(idCuota, nombre.trim()), false);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, mensaje(ex), "Error al reimprimir", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Muestra todos los tickets ya registrados en el lote de la semana. */
    private void imprimirSemana() {
        if (ocupado) return;
        if (!consultaVigente()) return;
        String financiera = JOptionPane.showInputDialog(this,
                "Nombre de la financiera o prestamista que aparecerá en los tickets:",
                "Nombre comercial", JOptionPane.QUESTION_MESSAGE);
        if (financiera == null) return;
        financiera = financiera.trim();
        if (financiera.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingresá el nombre de la financiera.",
                    "Dato requerido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        final String nombre = financiera;
        final LocalDate fecha = fechaConsultada;
        setOcupado(true);
        lblEstado.setText("Preparando vista previa A4 de la semana...");
        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                return reporteService.prepararSemana(fecha, nombre);
            }
            @Override protected void done() {
                setOcupado(false);
                try {
                    JasperPrint documento = get();
                    lblEstado.setText("Vista previa preparada. Podés imprimir desde JasperViewer.");
                    VisorReportePremiumV2.mostrar(documento, false);
                } catch (Exception ex) {
                    lblEstado.setText("Error al preparar tickets: " + mensaje(ex));
                    JOptionPane.showMessageDialog(PanelTicketsV2.this,
                            "No se pudo abrir el reporte: " + mensaje(ex)
                            + "\nSi faltan tickets, primero usá Generar semana completa.",
                            "Error de impresión", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private boolean consultaVigente() {
        if (fechaConsultada != null && fechaConsultada.equals(fechaSeleccionada())) return true;
        JOptionPane.showMessageDialog(this,
                "Primero presioná Consultar semana para actualizar los datos.",
                "Consulta requerida", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    /** Calendario mensual con semanas de domingo a sábado. */
    private void abrirCalendario() {
        final JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Seleccionar semana", Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new BorderLayout(8, 8));
        dlg.getContentPane().setBackground(Color.WHITE);
        final JPanel grilla = new JPanel(new GridLayout(0, 7, 3, 3));
        grilla.setBackground(Color.WHITE);
        final JLabel mes = new JLabel("", SwingConstants.CENTER);
        mes.setFont(new Font("SansSerif", Font.BOLD, 17));
        mes.setForeground(AZUL);
        final YearMonth[] visible = {YearMonth.from(fechaElegida)};
        final Runnable[] pintar = new Runnable[1];
        pintar[0] = () -> {
            mes.setText(visible[0].getMonth().getDisplayName(
                    java.time.format.TextStyle.FULL, new Locale("es", "AR")).toUpperCase()
                    + " " + visible[0].getYear());
            grilla.removeAll();
            for (String dia : new String[]{"DOM", "LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB"}) {
                JLabel l = new JLabel(dia, SwingConstants.CENTER);
                l.setForeground(AZUL);
                l.setFont(new Font("SansSerif", Font.BOLD, 11));
                grilla.add(l);
            }
            LocalDate primero = visible[0].atDay(1);
            int desplazamiento = primero.getDayOfWeek().getValue() % 7;
            LocalDate inicio = primero.minusDays(desplazamiento);
            LocalDate domingo = fechaElegida.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
            for (int i = 0; i < 42; i++) {
                LocalDate dia = inicio.plusDays(i);
                JButton b = new JButton(Integer.toString(dia.getDayOfMonth()));
                b.setFocusPainted(false);
                b.setOpaque(true);
                b.setBorder(BorderFactory.createEmptyBorder(8, 3, 8, 3));
                boolean semana = !dia.isBefore(domingo) && !dia.isAfter(domingo.plusDays(6));
                b.setBackground(semana ? new Color(206, 229, 250) : Color.WHITE);
                b.setForeground(dia.getMonth() == visible[0].getMonth() ? AZUL : GRIS);
                if (dia.equals(fechaElegida)) {
                    b.setBackground(AZUL);
                    b.setForeground(Color.WHITE);
                }
                b.addActionListener(e -> {
                    fechaElegida = dia;
                    actualizarBotonCalendario();
                    dlg.dispose();
                    consultar();
                });
                grilla.add(b);
            }
            grilla.revalidate();
            grilla.repaint();
        };
        JButton anterior = new JButton("◀");
        JButton siguiente = new JButton("▶");
        anterior.addActionListener(e -> { visible[0] = visible[0].minusMonths(1); pintar[0].run(); });
        siguiente.addActionListener(e -> { visible[0] = visible[0].plusMonths(1); pintar[0].run(); });
        JPanel navegacion = new JPanel(new BorderLayout(8, 0));
        navegacion.setBackground(Color.WHITE);
        navegacion.add(anterior, BorderLayout.WEST);
        navegacion.add(mes, BorderLayout.CENTER);
        navegacion.add(siguiente, BorderLayout.EAST);
        JLabel nota = new JLabel("Seleccioná cualquier día: se consulta domingo a sábado.", SwingConstants.CENTER);
        nota.setForeground(GRIS);
        dlg.add(navegacion, BorderLayout.NORTH);
        dlg.add(grilla, BorderLayout.CENTER);
        dlg.add(nota, BorderLayout.SOUTH);
        pintar[0].run();
        dlg.setSize(530, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void actualizarBotonCalendario() {
        LocalDate domingo = fechaElegida.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        btnCalendario.setText("Calendario: " + FECHA.format(domingo) + " — " + FECHA.format(domingo.plusDays(6)) + "  ▼");
    }

    private Set<Integer> buscarTicketsGeneradosAnteriores(LocalDate desde) throws SQLException {
        String sql = "SELECT DISTINCT t.id_cuota FROM ticket_v2 t "
                + "JOIN cuota q ON q.id_cuota=t.id_cuota "
                + "WHERE q.fechapago < ? AND t.estado <> 'CANCELADO'";
        Set<Integer> ids = new HashSet<>();
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    /** Imprime todas las vencidas marcadas que ya tengan ticket, sin generar duplicados. */
    private void imprimirVencidas() {
        if (ocupado || !consultaVigente()) return;
        List<Integer> cuotas = new ArrayList<>();
        for (TicketV2 t : modeloVencidas.datos) {
            if (modeloVencidas.generados.contains(t.getIdCuota())
                    && modeloVencidas.marcados.getOrDefault(t.getIdCuota(), false)) {
                cuotas.add(t.getIdCuota());
            }
        }
        // Un clic en una fila también permite imprimirla, sin usar el checkbox.
        if (cuotas.isEmpty() && tablaVencidas.getSelectedRow() >= 0) {
            int fila = tablaVencidas.convertRowIndexToModel(tablaVencidas.getSelectedRow());
            TicketV2 t = modeloVencidas.datos.get(fila);
            if (modeloVencidas.generados.contains(t.getIdCuota())) cuotas.add(t.getIdCuota());
        }
        if (cuotas.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Marcá las casillas de las vencidas con ticket GENERADO, o hacé clic en una fila.\n"
                    + "Las cuotas sin ticket deben generarse primero.",
                    "Seleccionar vencidas", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String financiera = JOptionPane.showInputDialog(this, "Nombre de la financiera:", "PretaNorte");
        if (financiera == null || financiera.isBlank()) return;
        final String nombre = financiera.trim();
        setOcupado(true);
        lblEstado.setText("Preparando " + cuotas.size() + " ticket(s) vencidos...");
        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                return reporteService.prepararCuotas(cuotas, nombre);
            }
            @Override protected void done() {
                setOcupado(false);
                try {
                    VisorReportePremiumV2.mostrar(get(), false);
                    lblEstado.setText("Vista previa de vencidas preparada. No se registraron cobros.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PanelTicketsV2.this, mensaje(ex),
                            "Error al imprimir vencidas", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** Seleccionar una FILA (no la casilla) para reimprimir un ticket existente. */
    private void imprimirFila(JTable tabla) {
        if (ocupado || !consultaVigente()) return;
        int vista = tabla.getSelectedRow();
        CuotasModel model = (CuotasModel) tabla.getModel();
        if (vista < 0) {
            for (int i = 0; i < model.datos.size(); i++) {
                TicketV2 candidato = model.datos.get(i);
                if (model.marcados.getOrDefault(candidato.getIdCuota(), false)
                        && model.generados.contains(candidato.getIdCuota())) {
                    vista = tabla.convertRowIndexToView(i);
                    break;
                }
            }
        }
        if (vista < 0) {
            JOptionPane.showMessageDialog(this,
                    "Hacé clic sobre una fila o marcá la casilla de un ticket GENERADO.");
            return;
        }
        int fila = tabla.convertRowIndexToModel(vista);
        TicketV2 ticket = model.datos.get(fila);
        if (!model.generados.contains(ticket.getIdCuota())) {
            JOptionPane.showMessageDialog(this, "Esta cuota todavía no tiene ticket. Generala primero.");
            return;
        }
        String financiera = JOptionPane.showInputDialog(this, "Nombre de la financiera:", "PretaNorte");
        if (financiera == null || financiera.isBlank()) return;
        final String nombreFinanciera = financiera;
        setOcupado(true);
        lblEstado.setText("Preparando ticket individual...");
        new SwingWorker<JasperPrint, Void>() {
            @Override protected JasperPrint doInBackground() throws Exception {
                return reporteService.prepararTicket(ticket.getIdCuota(), nombreFinanciera);
            }
            @Override protected void done() {
                setOcupado(false);
                try {
                    VisorReportePremiumV2.mostrar(get(), false);
                    lblEstado.setText("Vista previa individual preparada (no registra impresión física).");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PanelTicketsV2.this, mensaje(ex),
                            "Error de reimpresión", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** Consulta histórica: no presupone que una vista previa equivale a impresión. */
    private void historial() {
        if (ocupado) return;
        String sql = "SELECT t.id_ticket, q.numero_cuota, "
                + "CONCAT(c.apellido, ', ', c.nombre) cliente, q.fechapago, "
                + "t.estado, t.fecha_generacion "
                + "FROM ticket_v2 t JOIN cuota q ON q.id_cuota=t.id_cuota "
                + "JOIN prestamo p ON p.id_prestamo=q.id_prestamo "
                + "JOIN cliente c ON c.id_cliente=p.id_cliente "
                + "ORDER BY t.fecha_generacion DESC LIMIT 300";
        java.util.Vector<String> columnas = new java.util.Vector<>(
                java.util.Arrays.asList("Ticket", "Cuota", "Cliente", "Vencimiento", "Estado", "Generado"));
        java.util.Vector<java.util.Vector<Object>> filas = new java.util.Vector<>();
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.util.Vector<Object> f = new java.util.Vector<>();
                f.add(rs.getLong(1)); f.add(rs.getInt(2)); f.add(rs.getString(3));
                f.add(rs.getDate(4)); f.add(rs.getString(5)); f.add(rs.getTimestamp(6));
                filas.add(f);
            }
            JTable t = new JTable(new javax.swing.table.DefaultTableModel(filas, columnas) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            });
            t.setRowHeight(25);
            JScrollPane sc = new JScrollPane(t);
            sc.setPreferredSize(new Dimension(780, 390));
            JOptionPane.showMessageDialog(this, sc, "Historial de tickets generados (últimos 300)",
                    JOptionPane.PLAIN_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, mensaje(ex), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String mensaje(Throwable e) {
        Throwable causa = e;
        while (causa.getCause() != null) causa = causa.getCause();
        return causa.getMessage() == null ? causa.toString() : causa.getMessage();
    }

    private static class Consulta {
        LocalDate desde, hasta;
        List<TicketV2> semana, vencidas;
        Set<Integer> generados;
        Set<Integer> generadosVencidos;
    }

    private static class CuotasModel extends AbstractTableModel {
        private static final String[] COLUMNAS = {
            "Elegir", "Cuota", "Cliente", "DNI", "Vencimiento",
            "Importe", "Cuota + mora", "Préstamo", "Ticket"
        };
        private final List<TicketV2> datos = new ArrayList<>();
        private final Map<Integer, Boolean> marcados = new HashMap<>();
        private final Set<Integer> generados = new HashSet<>();
        private Runnable cambio;

        void setCambio(Runnable cambio) { this.cambio = cambio; }
        void reemplazar(List<TicketV2> lista, Set<Integer> existentes) {
            datos.clear();
            datos.addAll(lista);
            generados.clear();
            generados.addAll(existentes);
            marcados.clear();
            fireTableDataChanged();
            if (cambio != null) cambio.run();
        }
        @Override public int getRowCount() { return datos.size(); }
        @Override public int getColumnCount() { return COLUMNAS.length; }
        @Override public String getColumnName(int col) { return COLUMNAS[col]; }
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int row, int col) {
            return col == 0; // La marca también sirve para elegir tickets ya generados para imprimir.
        }
        @Override public Object getValueAt(int row, int col) {
            TicketV2 t = datos.get(row);
            return switch (col) {
                case 0 -> marcados.getOrDefault(t.getIdCuota(), false);
                case 1 -> Integer.toString(t.getNumeroCuota());
                case 2 -> t.getCliente();
                case 3 -> t.getDni();
                case 4 -> FECHA.format(t.getVencimiento());
                case 5 -> MONEDA.format(t.getImporteCuota());
                case 6 -> MONEDA.format(t.getSaldo());
                case 7 -> Integer.toString(t.getIdPrestamo());
                case 8 -> generados.contains(t.getIdCuota()) ? "GENERADO" : "PENDIENTE";
                default -> "";
            };
        }
        @Override public void setValueAt(Object value, int row, int col) {
            if (col != 0 || !isCellEditable(row, col)) return;
            marcados.put(datos.get(row).getIdCuota(), Boolean.TRUE.equals(value));
            fireTableCellUpdated(row, col);
            if (cambio != null) cambio.run();
        }
        void seleccionarTodos(boolean valor) {
            for (TicketV2 t : datos) {
                marcados.put(t.getIdCuota(), valor);
            }
            fireTableDataChanged();
            if (cambio != null) cambio.run();
        }
        List<TicketV2> seleccionados() {
            List<TicketV2> lista = new ArrayList<>();
            for (TicketV2 t : datos) {
                if (!generados.contains(t.getIdCuota())
                        && marcados.getOrDefault(t.getIdCuota(), false)) lista.add(t);
            }
            return lista;
        }
        List<TicketV2> pendientesSinTicket() {
            List<TicketV2> lista = new ArrayList<>();
            for (TicketV2 t : datos) {
                if (!generados.contains(t.getIdCuota())) lista.add(t);
            }
            return lista;
        }

        int cantidadMarcada() {
            int n = 0;
            for (TicketV2 t : datos) if (marcados.getOrDefault(t.getIdCuota(), false)) n++;
            return n;
        }
        List<TicketV2> todosMarcados() {
            List<TicketV2> lista = new ArrayList<>();
            for (TicketV2 t : datos) if (marcados.getOrDefault(t.getIdCuota(), false)) lista.add(t);
            return lista;
        }
        BigDecimal sumaMarcada() {
            BigDecimal total = BigDecimal.ZERO;
            for (TicketV2 t : todosMarcados()) total = total.add(t.getSaldo());
            return total;
        }
        BigDecimal sumaTotal() {
            BigDecimal total = BigDecimal.ZERO;
            for (TicketV2 t : datos) total = total.add(t.getSaldo());
            return total;
        }
        BigDecimal sumaSeleccionada() {
            BigDecimal total = BigDecimal.ZERO;
            for (TicketV2 t : seleccionados()) total = total.add(t.getSaldo());
            return total;
        }
    }
}
