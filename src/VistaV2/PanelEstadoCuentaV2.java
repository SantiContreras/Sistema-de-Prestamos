
package VistaV2;

import ServicioV2.HistorialFinancieroServiceV2;
import ServicioV2.HistorialFinancieroServiceV2.Movimiento;
import ServicioV2.HistorialFinancieroServiceV2.ResumenPrestamo;

import ServicioV2.ConsultaCuotasV2;
import ServicioV2.ConsultaCuotasV2.CuotaDetalle;

import ServicioV2.BusquedaClienteServiceV2;
import ServicioV2.BusquedaClienteServiceV2.PrestamoResultado;

import ServicioV2.ReporteEstadoCuentaV2;

import java.awt.*;
import java.awt.event.*;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;

import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

public class PanelEstadoCuentaV2 extends JPanel {

    // =====================================================
    // COLORES DEL SISTEMA
    // =====================================================

    private static final Color AZUL = PremiumUIV2.AZUL;

    private static final Color AZUL_HOVER = PremiumUIV2.VIOLETA;

    private static final Color FONDO = PremiumUIV2.FONDO;

    private static final Color TEXTO = PremiumUIV2.TEXTO;

    private static final Color GRIS = PremiumUIV2.SUAVE;

    private static final Color VERDE = PremiumUIV2.VERDE;

    private static final Color ROJO =
            new Color(185, 53, 65);

    private static final Color NARANJA =
            new Color(173, 109, 26);

    // =====================================================
    // SERVICIOS
    // =====================================================

    private final HistorialFinancieroServiceV2 historialService =
            new HistorialFinancieroServiceV2();

    private final ConsultaCuotasV2 cuotasService =
            new ConsultaCuotasV2();

    private final BusquedaClienteServiceV2 busquedaService =
            new BusquedaClienteServiceV2();

    // =====================================================
    // FORMATO
    // =====================================================

    private final NumberFormat moneda =
            NumberFormat.getCurrencyInstance(
                    Locale.forLanguageTag("es-AR"));

    private final DateTimeFormatter fechaFormato =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DateTimeFormatter fechaHoraFormato =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // =====================================================
    // COMPONENTES
    // =====================================================

    private JTextField txtPrestamo;

    private JButton btnConsultar;
    private JButton btnActualizar;
    private JButton btnBuscarCliente;
    private JButton btnImprimir;
    private JButton btnVerDetalle;

    private JLabel lblCliente;
    private JLabel lblEstado;
    private JLabel lblBienFinanciado;

    private JLabel lblCapital;
    private JLabel lblPactado;
    private JLabel lblCobrado;
    private JLabel lblPendiente;

    private JLabel lblResumenCuotas;
    private JLabel lblResumenMora;
    private JLabel lblCantidadMovimientos;

    private JTable tablaCuotas;
    private JTable tablaMovimientos;

    private DefaultTableModel modeloCuotas;
    private DefaultTableModel modeloMovimientos;

    private int idPrestamoActual = -1;

    private boolean consultando = false;
    private boolean imprimiendo = false;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public PanelEstadoCuentaV2() {

        construirInterfaz();
        DisenoAdaptativoV2.contenidoDesplazable(this, 340);
    }

    // =====================================================
    // CONSTRUCCIÓN DE INTERFAZ
    // =====================================================

    private void construirInterfaz() {

        setLayout(new BorderLayout(0, 4));

        setBackground(FONDO);

        setBorder(
                new EmptyBorder(2, 10, 4, 10));

        // ---------------- ENCABEZADO ----------------

        JPanel encabezado = new JPanel(
                new BorderLayout(0, 3));

        encabezado.setOpaque(false);

        // ---------------- BUSCADOR ----------------

        JPanel busqueda = new JPanel(
                new BorderLayout());

        busqueda.setOpaque(false);

        JLabel etiqueta = new JLabel(
                "N.º de préstamo:");

        etiqueta.setForeground(TEXTO);

        txtPrestamo = new JTextField("1", 10);

        txtPrestamo.setFont(
                new Font("Segoe UI", Font.PLAIN, 14));

        txtPrestamo.setPreferredSize(
                new Dimension(80, 30));

        btnConsultar = crearBoton(
                "Consultar", AZUL);

        btnActualizar = crearBoton(
                "Actualizar",
                new Color(77, 91, 109));

        btnBuscarCliente = crearBoton(
                "Buscar cliente", AZUL);

        btnBuscarCliente.setPreferredSize(
                new Dimension(126, 30));

        btnImprimir = crearBoton(
                "Imprimir estado de cuenta", VERDE);

        btnImprimir.setPreferredSize(
                new Dimension(178, 30));

        btnImprimir.setEnabled(false);

        btnConsultar.addActionListener(
                e -> consultarPrestamo());

        btnActualizar.addActionListener(
                e -> consultarPrestamo());

        btnBuscarCliente.addActionListener(
                e -> abrirBuscadorClientes());

        btnImprimir.addActionListener(
                e -> imprimirEstadoCuenta());

        txtPrestamo.addActionListener(
                e -> consultarPrestamo());

        JPanel filaConsulta = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 1));
        filaConsulta.setOpaque(false);
        filaConsulta.add(etiqueta);
        filaConsulta.add(txtPrestamo);
        filaConsulta.add(btnConsultar);
        filaConsulta.add(btnBuscarCliente);
        JPanel filaAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 1));
        filaAcciones.setOpaque(false);
        filaAcciones.add(btnActualizar);
        filaAcciones.add(btnImprimir);
        busqueda.add(filaConsulta, BorderLayout.WEST);
        busqueda.add(filaAcciones, BorderLayout.EAST);
        DisenoAdaptativoV2.apilarAcciones(busqueda, filaConsulta, filaAcciones, 790);

        encabezado.add(
                busqueda, BorderLayout.SOUTH);

        add(encabezado, BorderLayout.NORTH);

        // ---------------- CENTRO ----------------

        JPanel centro = new JPanel(
                new BorderLayout(0, 3));

        centro.setOpaque(false);

        JPanel resumen = new JPanel(
                new BorderLayout(0, 3));

        resumen.setOpaque(false);

        JPanel cliente = new JPanel(
                new BorderLayout());

        cliente.setBackground(Color.WHITE);

        cliente.setBorder(
                new EmptyBorder(3, 8, 3, 8));

        lblCliente = new JLabel(
                "Cliente: sin consultar");

        lblCliente.setFont(
                new Font("Segoe UI", Font.BOLD, 16));

        lblCliente.setForeground(AZUL);

        lblEstado = new JLabel(
                "SIN CONSULTAR");

        lblEstado.setForeground(GRIS);

        cliente.add(
                lblCliente, BorderLayout.WEST);

        cliente.add(
                lblEstado, BorderLayout.EAST);

        JPanel encabezadoCliente = new JPanel(new BorderLayout(0, 5));
        encabezadoCliente.setOpaque(false);
        encabezadoCliente.add(cliente, BorderLayout.NORTH);
        lblBienFinanciado = new JLabel();
        lblBienFinanciado.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblBienFinanciado.setForeground(AZUL);
        lblBienFinanciado.setBorder(new EmptyBorder(4, 10, 4, 10));
        lblBienFinanciado.setOpaque(true);
        lblBienFinanciado.setBackground(new Color(232, 241, 251));
        lblBienFinanciado.setVisible(false);
        encabezadoCliente.add(lblBienFinanciado, BorderLayout.SOUTH);
        resumen.add(encabezadoCliente, BorderLayout.NORTH);

        // ---------------- TARJETAS ----------------

        JPanel tarjetas = new JPanel(
                new GridLayout(1, 4, 6, 0));

        tarjetas.setOpaque(false);
        DisenoAdaptativoV2.columnas(tarjetas, 650, 4, 2, 2, 6);

        lblCapital = crearValor();
        lblPactado = crearValor();
        lblCobrado = crearValor();
        lblPendiente = crearValor();

        tarjetas.add(
                crearTarjeta(
                        "CAPITAL PRESTADO",
                        lblCapital));

        tarjetas.add(
                crearTarjeta(
                        "TOTAL PACTADO",
                        lblPactado));

        tarjetas.add(
                crearTarjeta(
                        "TOTAL COBRADO",
                        lblCobrado));

        tarjetas.add(
                crearTarjeta(
                        "SALDO PENDIENTE",
                        lblPendiente));

        lblCobrado.setForeground(VERDE);
        lblPendiente.setForeground(AZUL);

        resumen.add(
                tarjetas, BorderLayout.CENTER);
        lblResumenMora = new JLabel("Mora: pendiente de consultar");
        lblResumenMora.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblResumenMora.setForeground(new Color(156, 83, 16));
        lblResumenMora.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 6, 2, 6));
        resumen.add(lblResumenMora, BorderLayout.SOUTH);

        centro.add(
                resumen, BorderLayout.NORTH);

        // ---------------- PESTAÑAS ----------------

        JTabbedPane pestanas =
                new JTabbedPane();

        pestanas.setFont(
                new Font("Segoe UI", Font.BOLD, 13));

        pestanas.setBackground(Color.WHITE);
        pestanas.setForeground(AZUL);

        pestanas.addTab(
                "Cuotas del préstamo",
                construirPanelCuotas());

        pestanas.addTab(
                "Historial financiero",
                construirPanelMovimientos());

        centro.add(
                pestanas, BorderLayout.CENTER);

        add(centro, BorderLayout.CENTER);


    }

    // =====================================================
    // PANEL DE CUOTAS
    // =====================================================

    private JPanel construirPanelCuotas() {

        // ID_CUOTA queda en el modelo,
        // pero no se muestra en la tabla.

        modeloCuotas = crearModelo(new String[]{
            "ID_CUOTA",
            "N.º cuota",
            "Vencimiento",
            "Importe",
            "Abonado",
            "Saldo",
            "Estado",
            "Mora registrada",
            "Mora a devengar",
            "Mora exigible", "Situación", "Estado mora"
        });

        tablaCuotas = crearTabla(modeloCuotas);

        // Ocultar la columna del ID real.
        tablaCuotas.removeColumn(
                tablaCuotas.getColumnModel()
                        .getColumn(0));

        // Los índices siguientes son VISIBLES.
        configurarColumnasNumericas(
                tablaCuotas, 2, 3, 4);

        tablaCuotas.getColumnModel()
                .getColumn(5)
                .setCellRenderer(
                        new EstadoRenderer());

        configurarColumnasNumericas(tablaCuotas, 6, 7, 8);
        tablaCuotas.putClientProperty("prestamin.agenda.columna",10);
        tablaCuotas.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int col = 0; col < tablaCuotas.getColumnCount(); col++) {
            tablaCuotas.getColumnModel().getColumn(col).setPreferredWidth(
                    new int[]{65, 95, 105, 105, 105, 90, 112, 112, 112, 130, 110}[col]);
        }
        tablaCuotas.setPreferredScrollableViewportSize(new Dimension(790, 160));
        tablaCuotas.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        // ---------------- BOTÓN DETALLE ----------------

        btnVerDetalle = crearBoton(
                "Ver detalle", AZUL);

        btnVerDetalle.setPreferredSize(
                new Dimension(115, 28));

        btnVerDetalle.setEnabled(false);

        btnVerDetalle.addActionListener(
                e -> abrirDetalleCuota());

        // ---------------- SELECCIÓN ----------------

        tablaCuotas.getSelectionModel()
                .addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {

                btnVerDetalle.setEnabled(
                        tablaCuotas.getSelectedRow() >= 0
                        && idPrestamoActual > 0
                        && !consultando);
            }
        });

        // ---------------- DOBLE CLIC ----------------

        tablaCuotas.addMouseListener(
                new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {

                if (e.getClickCount() == 2
                        && tablaCuotas.getSelectedRow() >= 0
                        && !consultando) {

                    abrirDetalleCuota();
                }
            }
        });

        JScrollPane scroll =
                new JScrollPane(tablaCuotas);

        scroll.setBorder(
                BorderFactory.createEmptyBorder());

        scroll.getViewport()
                .setBackground(Color.WHITE);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int ancho = scroll.getViewport().getWidth();
                int modo = ancho >= 901 ? JTable.AUTO_RESIZE_ALL_COLUMNS : JTable.AUTO_RESIZE_OFF;
                if (tablaCuotas.getAutoResizeMode() != modo) tablaCuotas.setAutoResizeMode(modo);
            }
        });

        JPanel panel = new JPanel(
                new BorderLayout(0, 5));

        panel.setBackground(Color.WHITE);

        panel.setBorder(
                new EmptyBorder(3, 5, 3, 5));

        lblResumenCuotas = new JLabel(
                "Pagadas: 0   |   Parciales: 0   |   Pendientes: 0");

        lblResumenCuotas.setForeground(AZUL);

        lblResumenCuotas.setFont(
                new Font("Segoe UI", Font.BOLD, 13));

        JPanel barraSuperior =
                new JPanel(new BorderLayout());

        barraSuperior.setOpaque(false);

        barraSuperior.add(
                lblResumenCuotas,
                BorderLayout.WEST);

        barraSuperior.add(
                btnVerDetalle,
                BorderLayout.EAST);

        panel.add(
                barraSuperior, BorderLayout.NORTH);

        panel.add(
                scroll, BorderLayout.CENTER);

        return panel;
    }

    // =====================================================
    // PANEL DE MOVIMIENTOS
    // =====================================================

    private JPanel construirPanelMovimientos() {

        modeloMovimientos = crearModelo(
                new String[]{
                    "ID",
                    "Fecha",
                    "Operación",
                    "N.º pago",
                    "Estado",
                    "Importe",
                    "Flujo de caja"
                });

        tablaMovimientos =
                crearTabla(modeloMovimientos);
        tablaMovimientos.setPreferredScrollableViewportSize(new Dimension(650, 160));

        configurarColumnasNumericas(
                tablaMovimientos, 5, 6);

        tablaMovimientos.getColumnModel()
                .getColumn(4)
                .setCellRenderer(
                        new EstadoRenderer());

        JScrollPane scroll =
                new JScrollPane(tablaMovimientos);

        scroll.setBorder(
                BorderFactory.createEmptyBorder());

        scroll.getViewport()
                .setBackground(Color.WHITE);

        JPanel panel = new JPanel(
                new BorderLayout(0, 5));

        panel.setBackground(Color.WHITE);

        panel.setBorder(
                new EmptyBorder(3, 5, 3, 5));

        lblCantidadMovimientos = new JLabel(
                "Movimientos registrados: 0");

        lblCantidadMovimientos.setForeground(AZUL);

        lblCantidadMovimientos.setFont(
                new Font("Segoe UI", Font.BOLD, 13));

        panel.add(
                lblCantidadMovimientos,
                BorderLayout.NORTH);

        panel.add(
                scroll, BorderLayout.CENTER);

        return panel;
    }

    // =====================================================
    // CONSULTAR PRÉSTAMO
    // =====================================================

    private void consultarPrestamo() {

        if (consultando) {
            return;
        }

        final int idPrestamo;

        try {

            idPrestamo = Integer.parseInt(
                    txtPrestamo.getText().trim());

            if (idPrestamo <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ingresá un número de préstamo válido.",
                    "Validación",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        consultando = true;

        // Evitar imprimir o abrir detalles
        // correspondientes a una consulta anterior.
        idPrestamoActual = -1;

        btnConsultar.setEnabled(false);
        btnActualizar.setEnabled(false);
        btnBuscarCliente.setEnabled(false);
        btnImprimir.setEnabled(false);
        btnVerDetalle.setEnabled(false);
        txtPrestamo.setEnabled(false);

        setCursor(Cursor.getPredefinedCursor(
                Cursor.WAIT_CURSOR));

        new SwingWorker<ResultadoConsulta, Void>() {

            @Override
            protected ResultadoConsulta doInBackground()
                    throws Exception {

                ResumenPrestamo resumen =
                        historialService.obtenerResumen(
                                idPrestamo);

                List<Movimiento> movimientos =
                        historialService.obtenerMovimientos(
                                idPrestamo);

                List<CuotaDetalle> cuotas =
                        cuotasService.obtenerCuotas(idPrestamo);
                java.util.Map<Integer, ServicioV2.MoraMixtaServiceV2.Estado> moras =
                        new java.util.HashMap<>();
                ServicioV2.MoraMixtaServiceV2 motor = new ServicioV2.MoraMixtaServiceV2();
                try (java.sql.Connection conexion = Config.ConexionV2.obtenerConexion()) {
                    for (CuotaDetalle cuota : cuotas) {
                        moras.put(cuota.idCuota, motor.consultar(conexion,
                                cuota.idCuota, java.time.LocalDate.now()));
                    }
                }

                return new ResultadoConsulta(
                        resumen, movimientos, cuotas, moras);
            }

            @Override
            protected void done() {

                try {

                    mostrarDatos(get());
                    cargarBienFinanciado(idPrestamo);

                } catch (Exception ex) {

                    limpiarDatos();

                    Throwable causa =
                            ex.getCause() != null
                            ? ex.getCause()
                            : ex;

                    JOptionPane.showMessageDialog(
                            PanelEstadoCuentaV2.this,
                            "Error al consultar:\n"
                            + causa.getMessage(),
                            "Prestamin V2",
                            JOptionPane.ERROR_MESSAGE);

                } finally {

                    consultando = false;

                    btnConsultar.setEnabled(true);
                    btnActualizar.setEnabled(true);
                    btnBuscarCliente.setEnabled(true);
                    txtPrestamo.setEnabled(true);

                    btnImprimir.setEnabled(
                            idPrestamoActual > 0
                            && !imprimiendo);

                    btnVerDetalle.setEnabled(
                            idPrestamoActual > 0
                            && tablaCuotas.getSelectedRow() >= 0);

                    setCursor(Cursor.getDefaultCursor());
                }
            }

        }.execute();
    }

    private void cargarBienFinanciado(int idPrestamo) {
        lblBienFinanciado.setVisible(false);
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                try (java.sql.Connection con = Config.ConexionV2.obtenerConexion();
                     java.sql.PreparedStatement ps = con.prepareStatement(
                         "SELECT descripcion_bien FROM prestamo_bien_v2 WHERE id_prestamo=?")) {
                    ps.setInt(1, idPrestamo);
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getString(1) : null;
                    }
                }
            }
            @Override protected void done() {
                if (idPrestamoActual != idPrestamo) return;
                try {
                    String descripcion = get();
                    if (descripcion != null && !descripcion.trim().isEmpty()) {
                        String seguro = descripcion.replace("&", "&amp;")
                            .replace("<", "&lt;").replace(">", "&gt;");
                        lblBienFinanciado.setText("<html><b>BIEN FINANCIADO:</b> " + seguro + "</html>");
                        lblBienFinanciado.setVisible(true);
                    } else lblBienFinanciado.setVisible(false);
                } catch (Exception ex) {
                    lblBienFinanciado.setVisible(false);
                }
            }
        }.execute();
    }

    // =====================================================
    // MOSTRAR DATOS
    // =====================================================

    private void mostrarDatos(
            ResultadoConsulta datos) {

        ResumenPrestamo r = datos.resumen;

        lblCliente.setText(
                "Cliente: " + r.cliente);

        lblEstado.setText(
                "PRÉSTAMO N.º " + r.idPrestamo);

        lblCapital.setText(
                moneda.format(r.capital));

        lblPactado.setText(
                moneda.format(r.totalPactado));

        lblCobrado.setText(
                moneda.format(r.totalCobrado));

        lblPendiente.setText(
                moneda.format(r.saldoPendiente));

        modeloCuotas.setRowCount(0);

        int pagadas = 0;
        int parciales = 0;
        int pendientes = 0;

        java.math.BigDecimal moraRegistrada = java.math.BigDecimal.ZERO;
        java.math.BigDecimal moraPorDevengar = java.math.BigDecimal.ZERO;
        for (CuotaDetalle c : datos.cuotas) {
            ServicioV2.MoraMixtaServiceV2.Estado me = datos.moras.get(c.idCuota);
            java.math.BigDecimal registrada = me == null ? java.math.BigDecimal.ZERO : me.moraPendiente;
            java.math.BigDecimal porDevengar = me == null ? java.math.BigDecimal.ZERO : me.moraPorDevengar;
            moraRegistrada = moraRegistrada.add(registrada);
            moraPorDevengar = moraPorDevengar.add(porDevengar);
            modeloCuotas.addRow(new Object[]{
                c.idCuota,
                c.numero,
                c.vencimiento == null
                    ? "-"
                    : c.vencimiento.format(fechaFormato),
                moneda.format(c.importe),
                moneda.format(c.abonado),
                moneda.format(c.saldo),
                c.saldo.signum()==0?"PAGADA":c.abonado.signum()>0?"PARCIAL":"PENDIENTE",
                moneda.format(registrada),
                moneda.format(porDevengar),
                moneda.format(registrada.add(porDevengar)),
                ServicioV2.AgendaCuotasV2.situacionVisual(c.vencimiento,java.time.LocalDate.now(),ServicioV2.AgendaCuotasV2.situacion(c.vencimiento,java.time.LocalDate.now(),c.saldo,me==null?null:registrada.add(porDevengar))),
                me==null?"REVISAR":!me.habilitada?"NO APLICA":registrada.add(porDevengar).signum()>0?"PENDIENTE":"AL DÍA"
            });

            if ("PAGADA".equalsIgnoreCase(c.estado)) {
                pagadas++;

            } else if ("PARCIAL".equalsIgnoreCase(c.estado)) {
                parciales++;

            } else if ("PENDIENTE".equalsIgnoreCase(c.estado)) {
                pendientes++;
            }
        }

        lblResumenMora.setText("<html>Saldo de cuotas: " + moneda.format(r.saldoPendiente)
                + "   |   Mora registrada pendiente: " + moneda.format(moraRegistrada)
                + "   |   Mora por devengar: " + moneda.format(moraPorDevengar)
                + "   |   DEUDA TOTAL ESTIMADA HOY: "
                + moneda.format(r.saldoPendiente.add(moraRegistrada).add(moraPorDevengar)) + "</html>");
        lblResumenCuotas.setText(
                "Pagadas: " + pagadas
                + "   |   Parciales: " + parciales
                + "   |   Pendientes: " + pendientes);

        modeloMovimientos.setRowCount(0);

        for (Movimiento m : datos.movimientos) {

            modeloMovimientos.addRow(new Object[]{
                m.idMovimiento,
                m.fecha == null
                    ? "-"
                    : m.fecha.format(fechaHoraFormato),
                m.tipo,
                m.idPago == null
                    ? "-"
                    : m.idPago,
                m.estadoPago == null
                    ? "-"
                    : m.estadoPago,
                moneda.format(m.importe),
                moneda.format(m.flujoCaja)
            });
        }

        lblCantidadMovimientos.setText(
                "Movimientos registrados: "
                + datos.movimientos.size());

        // Se marca como válido únicamente
        // después de cargar los datos.
        idPrestamoActual = r.idPrestamo;

        btnImprimir.setEnabled(!imprimiendo);
    }

    // =====================================================
    // LIMPIAR DATOS
    // =====================================================

    private void limpiarDatos() {

        idPrestamoActual = -1;

        lblCliente.setText(
                "Cliente: sin consultar");
        if (lblBienFinanciado != null) lblBienFinanciado.setVisible(false);

        lblEstado.setText("SIN CONSULTAR");

        lblCapital.setText("$ 0,00");
        lblPactado.setText("$ 0,00");
        lblCobrado.setText("$ 0,00");
        lblPendiente.setText("$ 0,00");

        lblResumenMora.setText("Mora: pendiente de consultar");
        lblResumenCuotas.setText(
                "Pagadas: 0   |   Parciales: 0   |   Pendientes: 0");

        lblCantidadMovimientos.setText(
                "Movimientos registrados: 0");

        modeloCuotas.setRowCount(0);
        modeloMovimientos.setRowCount(0);

        btnImprimir.setEnabled(false);
        btnVerDetalle.setEnabled(false);
    }

    // =====================================================
    // BUSCAR CLIENTE
    // =====================================================

    private void abrirBuscadorClientes() {

        if (consultando) {
            return;
        }

        // El buscador moderno expone mostrar(Component, List<Cliente>).
        // Se consulta la lista mediante el DAO V2; el dialogo no accede a BD.
        final DaoV2.PrestamoConsultaDaoV2.Cliente cliente;
        try {
            java.util.List<DaoV2.PrestamoConsultaDaoV2.Cliente> clientes =
                    new DaoV2.PrestamoConsultaDaoV2().clientes();
            cliente = DialogBuscarClienteV2.mostrar(this, clientes);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudieron cargar los clientes:\n" + ex.getMessage(),
                    "Error de búsqueda", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (cliente == null) {
            return;
        }

        btnBuscarCliente.setEnabled(false);

        setCursor(Cursor.getPredefinedCursor(
                Cursor.WAIT_CURSOR));

        new SwingWorker<List<PrestamoResultado>, Void>() {

            @Override
            protected List<PrestamoResultado>
                    doInBackground() throws Exception {

                return busquedaService.obtenerPrestamos(
                        cliente.id);
            }

            @Override
            protected void done() {

                btnBuscarCliente.setEnabled(true);

                setCursor(Cursor.getDefaultCursor());

                try {

                    List<PrestamoResultado> prestamos =
                            get();

                    if (prestamos.isEmpty()) {

                        JOptionPane.showMessageDialog(
                                PanelEstadoCuentaV2.this,
                                "El cliente "
                                + cliente.nombre
                                + " no tiene préstamos registrados.");

                        return;
                    }

                    String[] opciones =
                            new String[prestamos.size()];

                    for (int i = 0;
                            i < prestamos.size(); i++) {

                        PrestamoResultado p =
                                prestamos.get(i);

                        opciones[i] =
                                "Préstamo N.º "
                                + p.idPrestamo
                                + " | " + p.estado
                                + " | Total: "
                                + moneda.format(p.totalPactado);
                    }

                    String opcion = (String)
                            JOptionPane.showInputDialog(
                                    PanelEstadoCuentaV2.this,
                                    "Seleccioná el préstamo de "
                                    + cliente.nombre,
                                    "Préstamos del cliente",
                                    JOptionPane.QUESTION_MESSAGE,
                                    null,
                                    opciones,
                                    opciones[0]);

                    if (opcion == null) {
                        return;
                    }

                    for (int i = 0;
                            i < opciones.length; i++) {

                        if (opciones[i].equals(opcion)) {

                            txtPrestamo.setText(
                                    String.valueOf(
                                            prestamos.get(i).idPrestamo));

                            consultarPrestamo();
                            return;
                        }
                    }

                } catch (Exception ex) {

                    Throwable causa =
                            ex.getCause() != null
                            ? ex.getCause()
                            : ex;

                    JOptionPane.showMessageDialog(
                            PanelEstadoCuentaV2.this,
                            "No se pudieron consultar los préstamos:\n"
                            + causa.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }

        }.execute();
    }

    // =====================================================
    // VER DETALLE DE CUOTA
    // =====================================================

    private void abrirDetalleCuota() {

        if (consultando || idPrestamoActual <= 0) {
            return;
        }

        int filaVista =
                tablaCuotas.getSelectedRow();

        if (filaVista < 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccioná una cuota para ver su detalle.",
                    "Prestamin V2",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        // Convertir fila visible a fila del modelo,
        // porque la tabla permite ordenar columnas.
        int filaModelo =
                tablaCuotas.convertRowIndexToModel(
                        filaVista);

        // Columna 0 del MODELO: ID_CUOTA.
        int idCuota =
                ((Number) modeloCuotas.getValueAt(
                        filaModelo, 0)).intValue();

        Window ventana =
                SwingUtilities.getWindowAncestor(this);

        DialogDetalleCuotaV2 dialogo =
                new DialogDetalleCuotaV2(
                        ventana, idCuota);

        dialogo.setVisible(true);

        // Refrescar los saldos cuando se cierra
        // la ventana de detalle.
        if (idPrestamoActual > 0) {
            consultarPrestamo();
        }
    }

    // =====================================================
    // IMPRIMIR ESTADO DE CUENTA
    // =====================================================

    private void imprimirEstadoCuenta() {

        if (idPrestamoActual <= 0
                || consultando
                || imprimiendo) {

            JOptionPane.showMessageDialog(
                    this,
                    "Primero consultá un préstamo válido.",
                    "Prestamin V2",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        final int idPrestamo = idPrestamoActual;

        imprimiendo = true;

        btnImprimir.setEnabled(false);

        setCursor(Cursor.getPredefinedCursor(
                Cursor.WAIT_CURSOR));

        new SwingWorker<JasperPrint, Void>() {

            @Override
            protected JasperPrint doInBackground()
                    throws Exception {

                ReporteEstadoCuentaV2 reporte =
                        new ReporteEstadoCuentaV2();

                return reporte.generarReporte(
                        idPrestamo);
            }

            @Override
            protected void done() {

                imprimiendo = false;

                btnImprimir.setEnabled(
                        idPrestamoActual > 0
                        && !consultando);

                setCursor(Cursor.getDefaultCursor());

                try {

                    JasperPrint impresion = get();

                    VisorReportePremiumV2.mostrar(
                            impresion, false);

                } catch (Exception ex) {

                    Throwable causa =
                            ex.getCause() != null
                            ? ex.getCause()
                            : ex;

                    JOptionPane.showMessageDialog(
                            PanelEstadoCuentaV2.this,
                            "No se pudo generar el reporte:\n"
                            + causa.getMessage(),
                            "Error de impresión",
                            JOptionPane.ERROR_MESSAGE);
                }
            }

        }.execute();
    }

    // =====================================================
    // COMPONENTES AUXILIARES
    // =====================================================

    private DefaultTableModel crearModelo(
            String[] columnas) {

        return new DefaultTableModel(
                columnas, 0) {

            @Override
            public boolean isCellEditable(
                    int fila, int columna) {

                return false;
            }
        };
    }

    private JTable crearTabla(
            DefaultTableModel modelo) {

        JTable tabla = new JTable(modelo);

        tabla.setFont(
                new Font("Segoe UI", Font.PLAIN, 11));

        tabla.setRowHeight(23);

        tabla.setShowGrid(false);

        tabla.setIntercellSpacing(
                new Dimension(0, 0));

        tabla.setSelectionBackground(
                new Color(216, 231, 247));

        tabla.setSelectionForeground(TEXTO);

        tabla.setFillsViewportHeight(true);

        tabla.setAutoCreateRowSorter(true);

        tabla.setAutoResizeMode(
                JTable.AUTO_RESIZE_ALL_COLUMNS);

        JTableHeader header =
                tabla.getTableHeader();

        header.setPreferredSize(
                new Dimension(0, 27));

        header.setReorderingAllowed(false);

        header.setDefaultRenderer(
                new EncabezadoRenderer());

        tabla.setDefaultRenderer(
                Object.class,
                new FilasRenderer());

        return tabla;
    }

    private void configurarColumnasNumericas(
            JTable tabla, int... columnas) {

        for (int columna : columnas) {

            FilasRenderer renderer =
                    new FilasRenderer();

            renderer.setHorizontalAlignment(
                    SwingConstants.RIGHT);

            tabla.getColumnModel()
                    .getColumn(columna)
                    .setCellRenderer(renderer);
        }
    }

    private JLabel crearValor() {

        JLabel lbl = new JLabel("$ 0,00");

        lbl.setFont(
                new Font("Segoe UI", Font.BOLD, 17));

        lbl.setForeground(AZUL);

        return lbl;
    }

    private JPanel crearTarjeta(
            String titulo, JLabel valor) {

        JPanel panel = new JPanel(
                new BorderLayout(0, 3));

        panel.setBackground(Color.WHITE);

        panel.setBorder(
                new EmptyBorder(3, 7, 3, 7));

        JLabel etiqueta = new JLabel(titulo);

        etiqueta.setForeground(GRIS);

        etiqueta.setFont(
                new Font("Segoe UI", Font.BOLD, 11));

        panel.add(
                etiqueta, BorderLayout.NORTH);

        panel.add(
                valor, BorderLayout.CENTER);

        return panel;
    }

    private JButton crearBoton(
            String texto, Color color) {

        JButton boton = new BotonRedondeadoV2(texto, color);

        boton.setFont(
                new Font("Segoe UI", Font.BOLD, 12));

        boton.setBackground(color);
        boton.setForeground(Color.WHITE);

        boton.setFocusPainted(false);
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setBorderPainted(false);

        boton.setPreferredSize(
                new Dimension(100, 30));

        boton.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR));

        boton.addMouseListener(
                new MouseAdapter() {

            @Override
            public void mouseEntered(MouseEvent e) {

                if (boton.isEnabled()) {
                    boton.setBackground(
                            AZUL_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {

                boton.setBackground(color);
            }
        });

        return boton;
    }

    // =====================================================
    // RESULTADO DE CONSULTA
    // =====================================================

    private static class ResultadoConsulta {

        final ResumenPrestamo resumen;
        final List<Movimiento> movimientos;
        final List<CuotaDetalle> cuotas;
        final java.util.Map<Integer, ServicioV2.MoraMixtaServiceV2.Estado> moras;

        ResultadoConsulta(
                ResumenPrestamo resumen,
                List<Movimiento> movimientos,
                List<CuotaDetalle> cuotas,
                java.util.Map<Integer, ServicioV2.MoraMixtaServiceV2.Estado> moras) {

            this.resumen = resumen;
            this.movimientos = movimientos;
            this.cuotas = cuotas;
            this.moras = moras;
        }
    }

    // =====================================================
    // RENDER ENCABEZADOS AZULES
    // =====================================================

    private static class EncabezadoRenderer
            extends DefaultTableCellRenderer {

        EncabezadoRenderer() {

            setOpaque(true);
            setBackground(AZUL);
            setForeground(Color.WHITE);

            setFont(new Font(
                    "Segoe UI", Font.BOLD, 12));

            setHorizontalAlignment(
                    SwingConstants.CENTER);

            setBorder(
                    new EmptyBorder(0, 8, 0, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable tabla,
                Object valor,
                boolean seleccionado,
                boolean foco,
                int fila,
                int columna) {

            super.getTableCellRendererComponent(
                    tabla,
                    valor,
                    seleccionado,
                    foco,
                    fila,
                    columna);

            setBackground(AZUL);
            setForeground(Color.WHITE);

            setText(
                    valor == null
                    ? ""
                    : valor.toString());

            return this;
        }
    }

    // =====================================================
    // RENDER FILAS
    // =====================================================

    private static class FilasRenderer
            extends DefaultTableCellRenderer {

        FilasRenderer() {

            setOpaque(true);

            setBorder(
                    new EmptyBorder(0, 10, 0, 10));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable tabla,
                Object valor,
                boolean seleccionado,
                boolean foco,
                int fila,
                int columna) {

            super.getTableCellRendererComponent(
                    tabla,
                    valor,
                    seleccionado,
                    foco,
                    fila,
                    columna);

            setFont(
                    new Font(
                            "Segoe UI",
                            Font.PLAIN,
                            12));

            if (seleccionado) {

                setBackground(
                        new Color(216, 231, 247));

                setForeground(TEXTO);

            } else {

                setBackground(
                        fila % 2 == 0
                        ? Color.WHITE
                        : new Color(247, 249, 252));

                setForeground(TEXTO);
            }

            return this;
        }
    }

    // =====================================================
    // RENDER ESTADOS CON COLORES
    // =====================================================

    private static class EstadoRenderer
            extends FilasRenderer {

        EstadoRenderer() {

            setHorizontalAlignment(
                    SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable tabla,
                Object valor,
                boolean seleccionado,
                boolean foco,
                int fila,
                int columna) {

            super.getTableCellRendererComponent(
                    tabla,
                    valor,
                    seleccionado,
                    foco,
                    fila,
                    columna);

            String estado =
                    valor == null
                    ? ""
                    : valor.toString().toUpperCase();

            setFont(
                    new Font(
                            "Segoe UI",
                            Font.BOLD,
                            12));

            if (!seleccionado) {

                if (estado.equals("PAGADA")
                        || estado.equals("CONFIRMADO")) {

                    setForeground(VERDE);

                } else if (
                        estado.equals("ANULADO")) {

                    setForeground(ROJO);

                } else if (
                        estado.equals("PARCIAL")) {

                    setForeground(NARANJA);

                } else if (
                        estado.equals("PENDIENTE")) {

                    setForeground(AZUL);
                }
            }

            return this;
        }
    }
}
