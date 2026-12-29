package VistaV2;

import Config.ConexionV2;
import ServicioV2.AnulacionPagoServiceV2;
import ServicioV2.ComprobantePagoServiceV2;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Historial por prestamo: una fila por pago, incluso pagos anulados. */
public class DialogHistorialPagosV2 extends JDialog {
    private static final Color AZUL = new Color(18, 62, 112);
    private static final Color FONDO = new Color(245, 247, 251);
    private final int idPrestamo;
    private final Runnable alModificar;
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final JButton btnImprimir = new JButton("Imprimir comprobante");
    private final JButton btnAnular = new JButton("Anular pago");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JLabel estado = new JLabel("Consultando pagos...");
    private boolean ocupado;

    public DialogHistorialPagosV2(Window propietario, int idPrestamo, Runnable alModificar) {
        super(propietario, "Historial de pagos - Prestamin V2", ModalityType.APPLICATION_MODAL);
        this.idPrestamo = idPrestamo;
        this.alModificar = alModificar;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        VentanasAdaptativasV2.ajustar(this, propietario, 1080, 600);

        JPanel contenido = new JPanel(new BorderLayout(0, 16));
        contenido.setBackground(FONDO);
        contenido.setBorder(new EmptyBorder(20, 20, 20, 20));
        setContentPane(contenido);

        JLabel titulo = new JLabel("Historial de pagos  |  Préstamo N.º " + idPrestamo);
        titulo.setForeground(AZUL);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 23));
        contenido.add(titulo, BorderLayout.NORTH);

        modelo = new DefaultTableModel(new Object[]{
            "ID pago", "Fecha", "Referencia", "Importe", "Estado", "Cuotas aplicadas", "Origen"
        }, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tabla = new JTable(modelo);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setRowHeight(34);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setSelectionBackground(new Color(215, 232, 249));
        tabla.getTableHeader().setBackground(AZUL);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabla.getColumnModel().getColumn(0).setPreferredWidth(55);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(270);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(220);
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel inferior = new JPanel(new BorderLayout(8, 8));
        inferior.setOpaque(false);
        estado.setForeground(new Color(85, 100, 120));
        inferior.add(estado, BorderLayout.NORTH);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        JButton cerrar = new JButton("Cerrar");
        for (JButton b : new JButton[]{btnActualizar, btnImprimir, btnAnular, cerrar}) {
            b.setFont(new Font("Segoe UI", Font.BOLD, 12));
            b.setPreferredSize(new Dimension(b == btnImprimir ? 185 : 135, 38));
            b.setFocusPainted(false);
            acciones.add(b);
        }
        btnImprimir.setBackground(AZUL);
        btnImprimir.setForeground(Color.WHITE);
        btnAnular.setBackground(new Color(185, 53, 65));
        btnAnular.setForeground(Color.WHITE);
        btnActualizar.setBackground(AZUL);
        btnActualizar.setForeground(Color.WHITE);
        cerrar.addActionListener(e -> dispose());
        btnActualizar.addActionListener(e -> cargar());
        btnAnular.addActionListener(e -> anularSeleccionado());
        btnImprimir.addActionListener(e -> imprimirSeleccionado());
        inferior.add(acciones, BorderLayout.SOUTH);
        contenido.add(inferior, BorderLayout.SOUTH);
        actualizarBotones();
        cargar();
    }

    private void actualizarBotones() {
        btnActualizar.setEnabled(!ocupado);
        int vista = tabla.getSelectedRow();
        boolean anulable = false;
        if (vista >= 0) {
            int fila = tabla.convertRowIndexToModel(vista);
            anulable = "CONFIRMADO".equals(modelo.getValueAt(fila, 4))
                    && ("V2".equals(modelo.getValueAt(fila, 6))||"HISTORICO".equals(modelo.getValueAt(fila, 6)));
        }
        btnAnular.setText(vista>=0&&"HISTORICO".equals(modelo.getValueAt(tabla.convertRowIndexToModel(vista),6))?"Rectificar histórico":"Anular pago");
        btnAnular.setEnabled(!ocupado && anulable && SeguridadV2.SesionV2.obtener()!=null && SeguridadV2.SesionV2.obtener().administrador());
        btnImprimir.setEnabled(!ocupado && anulable);
    }

    private void cargar() {
        if (ocupado) return;
        ocupado = true;
        actualizarBotones();
        estado.setText("Consultando historial...");
        new SwingWorker<List<PagoFila>, Void>() {
            @Override protected List<PagoFila> doInBackground() throws Exception {
                // Incluir pagos de cuota, pagos mixtos y pagos SOLO de mora.
                // Evitar JOIN directo entre aplicaciones y movimientos: multiplicaría filas.
                String sql = """
                    SELECT p.id_pago, p.fecha_pago, p.referencia_operacion,
                           p.importe, p.estado, p.origen,
                           GROUP_CONCAT(DISTINCT CONCAT('N.º ', c.numero_cuota,
                             CASE WHEN t.componente = 'MORA' THEN ' (mora $' ELSE ' (cuota $' END,
                             t.importe, ')') ORDER BY c.numero_cuota SEPARATOR ' | ') AS cuotas
                    FROM pago p
                    JOIN (
                        SELECT a.id_pago, a.id_cuota, a.importe, 'CUOTA' AS componente
                        FROM pago_aplicacion a
                        UNION ALL
                        SELECT m.id_pago, m.id_cuota, m.importe, 'MORA' AS componente
                        FROM mora_movimiento m WHERE m.tipo = 'COBRO' AND m.id_pago IS NOT NULL
                    ) t ON t.id_pago = p.id_pago
                    JOIN cuota c ON c.id_cuota = t.id_cuota
                    WHERE c.id_prestamo = ?
                    GROUP BY p.id_pago, p.fecha_pago, p.referencia_operacion,
                             p.importe, p.estado, p.origen
                    ORDER BY p.id_pago DESC
                    """;
                List<PagoFila> filas = new ArrayList<>();
                try (Connection con = ConexionV2.obtenerConexion();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, idPrestamo);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Timestamp fecha = rs.getTimestamp("fecha_pago");
                            filas.add(new PagoFila(rs.getLong("id_pago"),
                                fecha == null ? "" : fecha.toLocalDateTime().toString().replace('T', ' '),
                                rs.getString("referencia_operacion"),
                                rs.getBigDecimal("importe"), rs.getString("estado"),
                                rs.getString("cuotas"), rs.getString("origen")));
                        }
                    }
                }
                return filas;
            }
            @Override protected void done() {
                ocupado = false;
                try {
                    List<PagoFila> filas = get();
                    modelo.setRowCount(0);
                    for (PagoFila p : filas) {
                        modelo.addRow(new Object[]{p.id, p.fecha, p.referencia,
                            moneda.format(p.importe), p.estado, p.cuotas, p.origen});
                    }
                    estado.setText("Pagos registrados: " + filas.size()
                            + " | Los anulados se conservan para auditoría.");
                } catch (Exception ex) { mostrarError(ex); estado.setText("Error al consultar pagos."); }
                actualizarBotones();
            }
        }.execute();
    }

    private void imprimirSeleccionado() {
        if (ocupado || tabla.getSelectedRow()<0) return;
        int fila=tabla.convertRowIndexToModel(tabla.getSelectedRow());
        if (!"CONFIRMADO".equals(modelo.getValueAt(fila,4))
                || !("V2".equals(modelo.getValueAt(fila,6))||"HISTORICO".equals(modelo.getValueAt(fila,6)))) return;
        long id=((Number)modelo.getValueAt(fila,0)).longValue();
        ocupado=true;
        actualizarBotones();
        estado.setText("Preparando comprobante del pago N.º "+id+"...");
        new SwingWorker<net.sf.jasperreports.engine.JasperPrint,Void>() {
            @Override protected net.sf.jasperreports.engine.JasperPrint doInBackground() throws Exception {
                return new ComprobantePagoServiceV2().preparar(id);
            }
            @Override protected void done() {
                ocupado=false;
                actualizarBotones();
                try {
                    VisorReportePremiumV2.mostrar(get(),false);
                    estado.setText("Comprobante del pago N.º "+id+" disponible.");
                } catch(Exception ex) {mostrarError(ex);estado.setText("No se pudo abrir el comprobante.");}
            }
        }.execute();
    }

    private void anularSeleccionado() {
        if (ocupado || tabla.getSelectedRow() < 0) return;
        int fila = tabla.convertRowIndexToModel(tabla.getSelectedRow());
        if (!"CONFIRMADO".equals(modelo.getValueAt(fila, 4))
                || !("V2".equals(modelo.getValueAt(fila, 6))||"HISTORICO".equals(modelo.getValueAt(fila, 6)))) return;
        boolean historico="HISTORICO".equals(modelo.getValueAt(fila,6));
        long idPago = ((Number) modelo.getValueAt(fila, 0)).longValue();
        String importe = String.valueOf(modelo.getValueAt(fila, 3));
        String cuotas = String.valueOf(modelo.getValueAt(fila, 5));
        String motivo = JOptionPane.showInputDialog(this,
                "Motivo de anulación del pago N.º " + idPago + " (obligatorio):",
                "Anulación de pago", JOptionPane.QUESTION_MESSAGE);
        if (motivo == null) return;
        motivo = motivo.trim();
        if (motivo.isEmpty() || motivo.length() > 400) {
            JOptionPane.showMessageDialog(this, "Ingresá un motivo de 1 a 400 caracteres.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
                (historico?"¿RECTIFICAR abono histórico (sin reversión de caja) N.º ":"¿ANULAR el pago N.º ") + idPago + "?\n\nImporte: " + importe
                + "\nCuotas afectadas: " + cuotas
                + "\n\nSe revertirán TODAS las aplicaciones y quedará registro de auditoría.",
                "Confirmar anulación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        final String motivoFinal = motivo;
        ocupado = true;
        actualizarBotones();
        estado.setText("Anulando pago N.º " + idPago + "...");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                new AnulacionPagoServiceV2().anularPago(idPago, motivoFinal);
                return null;
            }
            @Override protected void done() {
                ocupado = false;
                try {
                    get();
                    JOptionPane.showMessageDialog(DialogHistorialPagosV2.this,
                            "Pago N.º " + idPago + " anulado correctamente.");
                    if (alModificar != null) alModificar.run();
                } catch (Exception ex) { mostrarError(ex); }
                cargar();
            }
        }.execute();
    }

    private void mostrarError(Exception ex) {
        Throwable t = ex;
        if (t instanceof ExecutionException && t.getCause() != null) t = t.getCause();
        JOptionPane.showMessageDialog(this,
                "No se pudo completar la operación:\n" + t.getMessage(),
                "Prestamin V2", JOptionPane.ERROR_MESSAGE);
    }

    private static final class PagoFila {
        final long id;
        final String fecha, referencia, estado, cuotas, origen;
        final BigDecimal importe;
        PagoFila(long id, String fecha, String referencia, BigDecimal importe,
                 String estado, String cuotas, String origen) {
            this.id = id; this.fecha = fecha; this.referencia = referencia;
            this.importe = importe; this.estado = estado; this.cuotas = cuotas; this.origen = origen;
        }
    }
}
