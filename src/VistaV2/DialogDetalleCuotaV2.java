
package VistaV2;

import ServicioV2.DetalleCuotaServiceV2;
import ServicioV2.MoraMixtaServiceV2;
import ServicioV2.ComprobantePagoServiceV2;
import java.time.LocalDate;
import ServicioV2.DetalleCuotaServiceV2.DetalleCuota;
import ServicioV2.DetalleCuotaServiceV2.PagoAplicado;

import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class DialogDetalleCuotaV2 extends JDialog {

    private static final Color AZUL =
            new Color(21, 63, 112);

    private static final Color FONDO =
            new Color(245, 247, 251);

    private static final Color VERDE =
            new Color(18, 135, 82);

    private static final Color ROJO =
            new Color(190, 55, 55);

    private static final Color NARANJA =
            new Color(184, 113, 25);

    private final int idCuota;

    private JLabel lblTitulo;
    private JLabel lblPrestamo;
    private JLabel lblVencimiento;
    private JLabel lblEstado;

    private JLabel lblImporte;
    private JLabel lblAbonado;
    private JLabel lblSaldo;

    private JLabel lblResultados;

    private JTable tabla;
    private DefaultTableModel modelo;

    private JButton btnActualizar;
    private JButton btnImprimir;

    private final NumberFormat moneda =
            NumberFormat.getCurrencyInstance(
                    new Locale("es", "AR"));

    public DialogDetalleCuotaV2(
            Window padre, int idCuota) {

        super(
                padre,
                "Detalle de cuota - Prestamin V2",
                ModalityType.APPLICATION_MODAL);

        this.idCuota = idCuota;

        construirInterfaz();

        VentanasAdaptativasV2.ajustar(this, padre, 1000, 650);

        cargarDetalle();
    }

    private void construirInterfaz() {

        JPanel principal = new JPanel(
                new BorderLayout(0, 18));

        principal.setBackground(FONDO);
        principal.setBorder(
                new EmptyBorder(22, 25, 22, 25));

        JPanel encabezado = new JPanel(
                new BorderLayout(0, 8));

        encabezado.setOpaque(false);

        lblTitulo = crearLabel(
                "Detalle de cuota", 24, AZUL, true);

        lblPrestamo = crearLabel(
                "Consultando préstamo...", 13,
                new Color(100, 110, 125), false);

        lblVencimiento = crearLabel(
                "Vencimiento: -", 13,
                new Color(100, 110, 125), false);

        lblEstado = crearLabel(
                "SIN CONSULTAR", 13, AZUL, true);

        JPanel datos = new JPanel(
                new GridLayout(3, 1, 0, 5));

        datos.setOpaque(false);
        datos.add(lblPrestamo);
        datos.add(lblVencimiento);
        datos.add(lblEstado);

        encabezado.add(lblTitulo, BorderLayout.NORTH);
        encabezado.add(datos, BorderLayout.CENTER);

        JPanel tarjetas = new JPanel(
                new GridLayout(1, 3, 12, 0));

        tarjetas.setOpaque(false);

        lblImporte = crearLabel(
                "$ 0,00", 21, AZUL, true);

        lblAbonado = crearLabel(
                "$ 0,00", 21, VERDE, true);

        lblSaldo = crearLabel(
                "$ 0,00", 21, AZUL, true);

        tarjetas.add(crearTarjeta(
                "IMPORTE DE CUOTA", lblImporte));

        tarjetas.add(crearTarjeta(
                "TOTAL ABONADO", lblAbonado));

        tarjetas.add(crearTarjeta(
                "SALDO PENDIENTE", lblSaldo));

        JPanel superior = new JPanel(
                new BorderLayout(0, 18));

        superior.setOpaque(false);
        superior.add(encabezado, BorderLayout.NORTH);
        superior.add(tarjetas, BorderLayout.SOUTH);

        principal.add(superior, BorderLayout.NORTH);

        modelo = new DefaultTableModel(
                new String[]{
                    "N.º pago",
                    "Fecha",
                    "Referencia",
                    "Importe del pago",
                    "Aplicado a cuota",
                    "Estado"
                }, 0) {

            @Override
            public boolean isCellEditable(int f, int c) {
                return false;
            }
        };

        tabla = new JTable(modelo);
        tabla.setRowHeight(38);
        tabla.setFont(new Font(
                "Segoe UI", Font.PLAIN, 12));

        tabla.setShowVerticalLines(false);
        tabla.setSelectionBackground(
                new Color(215, 231, 248));

        tabla.setSelectionForeground(
                new Color(35, 47, 62));

        tabla.setAutoCreateRowSorter(true);

        tabla.getTableHeader().setPreferredSize(
                new Dimension(0, 42));

        tabla.getTableHeader().setDefaultRenderer(
                new DefaultTableCellRenderer() {

                    {
                        setOpaque(true);
                        setBackground(AZUL);
                        setForeground(Color.WHITE);
                        setFont(new Font(
                                "Segoe UI", Font.BOLD, 12));
                        setHorizontalAlignment(CENTER);
                        setBorder(new EmptyBorder(0, 6, 0, 6));
                    }

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object valor,
                            boolean seleccionado,
                            boolean foco,
                            int fila, int columna) {

                        super.getTableCellRendererComponent(
                                t, valor, seleccionado,
                                foco, fila, columna);

                        setBackground(AZUL);
                        setForeground(Color.WHITE);

                        return this;
                    }
                });

        tabla.getColumnModel()
                .getColumn(5)
                .setCellRenderer(
                        new DefaultTableCellRenderer() {

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object valor,
                            boolean seleccionado,
                            boolean foco,
                            int fila, int columna) {

                        super.getTableCellRendererComponent(
                                t, valor, seleccionado,
                                foco, fila, columna);

                        String estado = String.valueOf(valor);

                        setHorizontalAlignment(CENTER);
                        setFont(getFont().deriveFont(Font.BOLD));

                        if (!seleccionado) {

                            if ("CONFIRMADO".equals(estado)) {
                                setForeground(VERDE);

                            } else if ("ANULADO".equals(estado)) {
                                setForeground(ROJO);

                            } else {
                                setForeground(NARANJA);
                            }
                        }

                        return this;
                    }
                });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel centro = new JPanel(
                new BorderLayout(0, 10));

        centro.setOpaque(false);

        JLabel tituloTabla = crearLabel(
                "Historial de pagos aplicados",
                16, AZUL, true);

        centro.add(tituloTabla, BorderLayout.NORTH);
        centro.add(scroll, BorderLayout.CENTER);

        principal.add(centro, BorderLayout.CENTER);

        JPanel inferior = new JPanel(
                new BorderLayout());

        inferior.setOpaque(false);

        lblResultados = crearLabel(
                "Consultando pagos...", 12,
                new Color(105, 115, 128), false);

        JPanel botones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));

        botones.setOpaque(false);

        btnActualizar = crearBoton(
                "Actualizar", AZUL);

        btnImprimir = crearBoton("Imprimir pago", AZUL);
        btnImprimir.setPreferredSize(new Dimension(150,39));
        btnImprimir.setEnabled(false);
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarImpresion());
        btnImprimir.addActionListener(e -> imprimirPagoSeleccionado());
        JButton btnCerrar = crearBoton(
                "Cerrar", new Color(90, 100, 115));

        btnActualizar.addActionListener(
                e -> cargarDetalle());

        btnCerrar.addActionListener(
                e -> dispose());

        botones.add(btnActualizar);
        botones.add(btnImprimir);
        botones.add(btnCerrar);

        inferior.add(lblResultados, BorderLayout.WEST);
        inferior.add(botones, BorderLayout.EAST);

        principal.add(inferior, BorderLayout.SOUTH);

        setContentPane(principal);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private JPanel crearTarjeta(
            String titulo, JLabel valor) {

        JPanel tarjeta = new JPanel(
                new BorderLayout(0, 10));

        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(
                new EmptyBorder(16, 17, 16, 17));

        tarjeta.add(
                crearLabel(titulo, 11, AZUL, true),
                BorderLayout.NORTH);

        tarjeta.add(valor, BorderLayout.CENTER);

        return tarjeta;
    }

    private JLabel crearLabel(
            String texto, int tamaño,
            Color color, boolean negrita) {

        JLabel label = new JLabel(texto);

        label.setFont(new Font(
                "Segoe UI",
                negrita ? Font.BOLD : Font.PLAIN,
                tamaño));

        label.setForeground(color);

        return label;
    }

    private JButton crearBoton(
            String texto, Color color) {

        JButton boton = new JButton(texto);

        boton.setFont(new Font(
                "Segoe UI", Font.BOLD, 12));

        boton.setBackground(color);
        boton.setForeground(Color.WHITE);

        boton.setFocusPainted(false);
        boton.setBorderPainted(false);
        boton.setOpaque(true);

        boton.setPreferredSize(
                new Dimension(125, 39));

        boton.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR));

        return boton;
    }

    private void actualizarImpresion() {
        if(btnImprimir==null) return;
        int fila=tabla.getSelectedRow();
        if(fila<0) {btnImprimir.setEnabled(false);return;}
        int modeloFila=tabla.convertRowIndexToModel(fila);
        btnImprimir.setEnabled("CONFIRMADO".equals(String.valueOf(modelo.getValueAt(modeloFila,5))));
    }

    private void imprimirPagoSeleccionado() {
        int fila=tabla.getSelectedRow();
        if(fila<0) return;
        int indice=tabla.convertRowIndexToModel(fila);
        if(!"CONFIRMADO".equals(String.valueOf(modelo.getValueAt(indice,5)))) return;
        long id=((Number)modelo.getValueAt(indice,0)).longValue();
        btnImprimir.setEnabled(false);
        new SwingWorker<net.sf.jasperreports.engine.JasperPrint,Void>() {
            @Override protected net.sf.jasperreports.engine.JasperPrint doInBackground() throws Exception {
                return new ComprobantePagoServiceV2().preparar(id);
            }
            @Override protected void done() {
                actualizarImpresion();
                try {
                    net.sf.jasperreports.engine.JasperPrint reporte = get();
                    if (!DialogDetalleCuotaV2.this.isShowing()) return;
                    JDialog visor = new JDialog(DialogDetalleCuotaV2.this,
                            "Comprobante de cobro - Prestamin V2",
                            ModalityType.DOCUMENT_MODAL);
                    visor.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                    visor.setContentPane(new net.sf.jasperreports.view.JRViewer(reporte));
                    VentanasAdaptativasV2.ajustar(visor, DialogDetalleCuotaV2.this, 1000, 760);
                    visor.setVisible(true);
                }
                catch(Exception ex) {
                    Throwable causa=ex.getCause()==null?ex:ex.getCause();
                    JOptionPane.showMessageDialog(DialogDetalleCuotaV2.this,causa.getMessage(),
                        "Error de comprobante",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void cargarDetalle() {

        btnActualizar.setEnabled(false);
        lblResultados.setText("Consultando pagos...");

        new SwingWorker<DetalleCuota, Void>() {

            @Override
            protected DetalleCuota doInBackground()
                    throws Exception {

                return new DetalleCuotaServiceV2()
                        .obtenerDetalle(idCuota);
            }

            @Override
            protected void done() {

                btnActualizar.setEnabled(true);

                try {

                    mostrarDetalle(get());

                } catch (Exception ex) {

                    Throwable causa = ex.getCause() == null
                            ? ex : ex.getCause();

                    lblResultados.setText(
                            "No se pudo cargar el detalle.");

                    JOptionPane.showMessageDialog(
                            DialogDetalleCuotaV2.this,
                            causa.getMessage(),
                            "Error de consulta",
                            JOptionPane.ERROR_MESSAGE);
                }
            }

        }.execute();
    }

    private void mostrarDetalle(DetalleCuota d) {

        lblTitulo.setText(
                "Detalle de cuota N.º " + d.numero);

        lblPrestamo.setText(
                "Préstamo N.º " + d.idPrestamo);

        lblVencimiento.setText(
                "Vencimiento: "
                + (d.vencimiento == null
                    ? "-"
                    : d.vencimiento.format(
                            DateTimeFormatter.ofPattern(
                                    "dd/MM/yyyy"))));

        lblEstado.setText("ESTADO: " + d.estado);

        if ("PAGADA".equalsIgnoreCase(d.estado)) {
            lblEstado.setForeground(VERDE);

        } else if ("PARCIAL".equalsIgnoreCase(d.estado)) {
            lblEstado.setForeground(NARANJA);

        } else {
            lblEstado.setForeground(ROJO);
        }

        lblImporte.setText(moneda.format(d.importe));
        lblAbonado.setText(moneda.format(d.abonado));
        lblSaldo.setText(moneda.format(d.saldo));
        try {
            var mora = new MoraMixtaServiceV2().consultar(idCuota, LocalDate.now());
            BigDecimal pendiente = mora.moraPendiente.add(mora.moraPorDevengar);
            String estado = d.saldo.signum() == 0
                    ? (pendiente.signum() == 0 ? "PAGADA" : "MORA PENDIENTE")
                    : (d.vencimiento != null && d.vencimiento.isBefore(LocalDate.now()) ? "VENCIDA" : d.estado);
            lblEstado.setText("ESTADO: " + estado
                    + " | Mora devengada: " + moneda.format(mora.moraGenerada)
                    + " | Mora cobrada: " + moneda.format(mora.moraCobrada)
                    + " | Mora pendiente: " + moneda.format(pendiente));
            lblEstado.setForeground(pendiente.signum() == 0 && d.saldo.signum() == 0 ? VERDE : NARANJA);
        } catch (Exception ex) {
            lblEstado.setText("ESTADO: " + d.estado + " | No se pudo consultar mora: " + ex.getMessage());
        }

        modelo.setRowCount(0);

        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy HH:mm");

        for (PagoAplicado pago : d.pagos) {

            modelo.addRow(new Object[]{
                pago.idPago,
                pago.fecha == null
                    ? "-"
                    : pago.fecha.format(formatoFecha),
                pago.referencia,
                moneda.format(pago.importePago),
                moneda.format(pago.importeAplicado) + ("MORA".equalsIgnoreCase(pago.componente) ? " (mora)" : ""),
                pago.estado
            });
        }

        lblResultados.setText(
                "Movimientos registrados: "
                + d.pagos.size()
                + " | Total confirmado: "
                + moneda.format(
                        d.totalPagosConfirmados()));
    }
}
