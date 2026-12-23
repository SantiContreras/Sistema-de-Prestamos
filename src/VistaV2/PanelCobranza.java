
package VistaV2;

import Config.ConexionV2;
import ServicioV2.CobranzaServiceV2;
import ServicioV2.CobranzaMixtaV2;
import java.time.LocalDate;
import ServicioV2.ConsultaCuotasV2;
import ServicioV2.ConsultaCuotasV2.CuotaDetalle;
import ServicioV2.HistorialFinancieroServiceV2;
import ServicioV2.HistorialFinancieroServiceV2.ResumenPrestamo;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public class PanelCobranza extends JPanel {

    private static final Color AZUL = new Color(18, 62, 112);
    private static final Color AZUL_HOVER = new Color(30, 85, 145);
    private static final Color FONDO = new Color(245, 247, 251);
    private static final Color VERDE = new Color(20, 125, 82);
    private static final Color ROJO = new Color(185, 53, 65);
    private static final Color NARANJA = new Color(180, 110, 25);
    private static final Color GRIS = new Color(85, 100, 120);

    private final NumberFormat moneda =
            NumberFormat.getCurrencyInstance(
                    Locale.forLanguageTag("es-AR"));

    private final DateTimeFormatter fechaFormato =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final HistorialFinancieroServiceV2 historialService =
            new HistorialFinancieroServiceV2();

    private final ConsultaCuotasV2 cuotasService =
            new ConsultaCuotasV2();

    private JTextField txtPrestamo;
    private JTextField txtImporte;

    private JButton btnBuscarCliente;
    private JButton btnConsultar;
    private JButton btnActualizar;
    private JButton btnDetalle;
    private JButton btnCobrarCuota;
    private JButton btnCobroDistribuido;
    private JButton btnHistorialPagos;

    private JLabel lblCliente;
    private JLabel lblEstado;
    private JLabel lblPactado;
    private JLabel lblCobrado;
    private JLabel lblSaldo;
    private JLabel lblCuotaSeleccionada;
    private JLabel lblTotalExigible;
    private JLabel lblInfo;

    private JTable tabla;
    private DefaultTableModel modelo;

    private int idPrestamoActual = -1;
    private List<CuotaDetalle> cuotasActuales = List.of();

    private boolean ocupado = false;

    public PanelCobranza() {
        construirInterfaz();
        DisenoAdaptativoV2.contenidoDesplazable(this, 690);
    }

    private void construirInterfaz() {

        setLayout(new BorderLayout(0, 8));
        setBackground(FONDO);
        setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel superior = new JPanel(new BorderLayout(0, 8));
        superior.setOpaque(false);

        JLabel titulo = new JLabel(
                "PRESTAMIN V2  |  Cobranzas");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titulo.setForeground(AZUL);

        JLabel subtitulo = new JLabel(
                "Registro de pagos y administración de cuotas");
        subtitulo.setFont(
                new Font("Segoe UI", Font.PLAIN, 13));
        subtitulo.setForeground(GRIS);

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 4));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(subtitulo);

        superior.add(textos, BorderLayout.NORTH);

        JPanel buscador = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));
        buscador.setOpaque(false);

        JLabel lblBuscar = new JLabel("N.º de préstamo:");
        lblBuscar.setForeground(AZUL);

        txtPrestamo = new JTextField("1", 10);
        txtPrestamo.setPreferredSize(new Dimension(110, 32));
        txtPrestamo.setFont(
                new Font("Segoe UI", Font.PLAIN, 14));

        btnConsultar = crearBoton("Consultar", AZUL, 120);
        btnActualizar = crearBoton(
                "Actualizar", new Color(77, 91, 109), 120);

        btnConsultar.addActionListener(e -> consultar());
        btnActualizar.addActionListener(e -> consultar());
        txtPrestamo.addActionListener(e -> consultar());

        buscador.add(lblBuscar);
        buscador.add(txtPrestamo);
        buscador.add(btnConsultar);
        buscador.add(btnActualizar);
        btnBuscarCliente = crearBoton("Buscar cliente", AZUL, 145);
        btnBuscarCliente.addActionListener(e -> buscarPrestamoDeCliente());
        buscador.add(btnBuscarCliente);

        superior.add(buscador, BorderLayout.SOUTH);
        add(superior, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);

        JPanel resumen = new JPanel(new BorderLayout(0, 6));
        resumen.setOpaque(false);

        JPanel cliente = new JPanel(new BorderLayout());
        cliente.setBackground(Color.WHITE);
        cliente.setBorder(
                new EmptyBorder(7, 12, 7, 12));

        lblCliente = crearLabel(
                "Cliente: sin consultar", 16, AZUL, true);
        lblEstado = crearLabel(
                "SIN CONSULTAR", 12, GRIS, true);

        cliente.add(lblCliente, BorderLayout.WEST);
        cliente.add(lblEstado, BorderLayout.EAST);
        resumen.add(cliente, BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(
                new GridLayout(1, 3, 12, 0));
        tarjetas.setOpaque(false);

        lblPactado = crearLabel("$ 0,00", 19, AZUL, true);
        lblCobrado = crearLabel("$ 0,00", 19, VERDE, true);
        lblSaldo = crearLabel("$ 0,00", 19, AZUL, true);

        tarjetas.add(crearTarjeta(
                "TOTAL PACTADO", lblPactado));
        tarjetas.add(crearTarjeta(
                "TOTAL COBRADO", lblCobrado));
        tarjetas.add(crearTarjeta(
                "SALDO PENDIENTE", lblSaldo));

        resumen.add(tarjetas, BorderLayout.CENTER);
        centro.add(resumen, BorderLayout.NORTH);

        modelo = new DefaultTableModel(
                new String[]{
                    "ID_CUOTA",
                    "N.º cuota",
                    "Vencimiento",
                    "Importe",
                    "Abonado",
                    "Saldo",
                    "Estado",
                    "Mora pendiente",
                    "Estado mora"
                }, 0) {
            @Override
            public boolean isCellEditable(int f, int c) {
                return false;
            }
        };

        tabla = new JTable(modelo);
        tabla.setRowHeight(23);
        tabla.setFont(
                new Font("Segoe UI", Font.PLAIN, 11));
        tabla.setAutoCreateRowSorter(true);
        tabla.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(
                new Color(215, 232, 249));
        tabla.setSelectionForeground(AZUL);
        tabla.setShowGrid(false);
        tabla.setFillsViewportHeight(true);

        // El ID real se conserva en el modelo.
        tabla.removeColumn(
                tabla.getColumnModel().getColumn(0));

        JTableHeader header = tabla.getTableHeader();
        header.setPreferredSize(new Dimension(0, 27));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new EncabezadoRenderer());

        tabla.setDefaultRenderer(
                Object.class, new FilaRenderer());

        tabla.getColumnModel().getColumn(5)
                .setCellRenderer(new EstadoRenderer());
        tabla.getColumnModel().getColumn(7).setCellRenderer(new EstadoMoraRenderer());

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarSeleccion();
            }
        });

        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2
                        && tabla.getSelectedRow() >= 0) {
                    abrirDetalle();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel panelTabla = new JPanel(new BorderLayout(0, 5));
        panelTabla.setBackground(Color.WHITE);
        panelTabla.setBorder(
                new EmptyBorder(8, 10, 8, 10));

        JLabel tituloTabla = crearLabel(
                "Cuotas del préstamo", 15, AZUL, true);

        panelTabla.add(tituloTabla, BorderLayout.NORTH);
        panelTabla.add(scroll, BorderLayout.CENTER);

        centro.add(panelTabla, BorderLayout.CENTER);

        JPanel operaciones = new JPanel(
                new BorderLayout(12, 10));
        operaciones.setBackground(Color.WHITE);
        operaciones.setBorder(
                new EmptyBorder(7, 12, 7, 12));

        JPanel entrada = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));
        entrada.setOpaque(false);

        lblCuotaSeleccionada = crearLabel(
                "Cuota: ninguna seleccionada",
                13, AZUL, true);

        JLabel lblImporte = crearLabel(
                "Importe recibido:", 12, GRIS, false);

        lblTotalExigible = crearLabel("Total exigible: —", 13, VERDE, true);

        txtImporte = new JTextField(12);
        txtImporte.setPreferredSize(
                new Dimension(135, 32));
        txtImporte.setFont(
                new Font("Segoe UI", Font.PLAIN, 14));

        entrada.add(lblCuotaSeleccionada);
        entrada.add(lblTotalExigible);
        entrada.add(Box.createHorizontalStrut(16));
        entrada.add(lblImporte);
        entrada.add(txtImporte);

        JPanel botones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);

        btnDetalle = crearBoton(
                "Ver detalle", AZUL, 125);
        btnCobrarCuota = crearBoton(
                "Cobrar cuota", VERDE, 135);
        btnCobroDistribuido = crearBoton(
                "Cobro distribuido", AZUL, 165);

        btnHistorialPagos = crearBoton("Historial de pagos", AZUL, 165);

        btnHistorialPagos.addActionListener(e -> abrirHistorialPagos());
        btnDetalle.addActionListener(e -> abrirDetalle());
        btnCobrarCuota.addActionListener(
                e -> cobrarCuota());
        btnCobroDistribuido.addActionListener(
                e -> cobrarDistribuido());

        botones.add(btnHistorialPagos);
        botones.add(btnDetalle);
        botones.add(btnCobrarCuota);
        botones.add(btnCobroDistribuido);

        lblInfo = crearLabel(
                "Consultá un préstamo para registrar cobranzas.",
                11, GRIS, false);

        operaciones.add(entrada, BorderLayout.NORTH);
        operaciones.add(botones, BorderLayout.CENTER);
        operaciones.add(lblInfo, BorderLayout.SOUTH);

        centro.add(operaciones, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);

        actualizarBotones();
    }

    private void buscarPrestamoDeCliente() {
        String filtro = JOptionPane.showInputDialog(this,
                "Escribí nombre, apellido, número de préstamo o bien financiado:",
                "Buscar cliente / préstamo", JOptionPane.QUESTION_MESSAGE);
        if (filtro == null || filtro.trim().isEmpty()) return;
        try {
            java.util.List<DaoV2.PrestamoConsultaDaoV2.PrestamoFila> resultados =
                    new DaoV2.PrestamoConsultaDaoV2().listar(filtro.trim());
            if (resultados.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No se encontraron préstamos.");
                return;
            }
            java.util.Map<String, Integer> opciones = new java.util.LinkedHashMap<>();
            for (DaoV2.PrestamoConsultaDaoV2.PrestamoFila p : resultados) {
                String descripcion = p.bien == null || p.bien.isBlank() ? p.tipo : p.bien;
                opciones.put("#" + p.id + "  |  " + p.cliente + "  |  " + descripcion, p.id);
            }
            Object elegido = JOptionPane.showInputDialog(this, "Seleccioná el préstamo a cobrar:",
                    "Resultados de búsqueda", JOptionPane.PLAIN_MESSAGE, null,
                    opciones.keySet().toArray(), opciones.keySet().iterator().next());
            if (elegido != null) {
                txtPrestamo.setText(String.valueOf(opciones.get(elegido.toString())));
                consultar();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo buscar: " + ex.getMessage(),
                    "Prestamin V2", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void consultar() {

        if (ocupado) {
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
            mostrarAviso(
                    "Ingresá un número de préstamo válido.");
            return;
        }

        ocupado = true;
        idPrestamoActual = -1;
        cuotasActuales = List.of();
        modelo.setRowCount(0);
        actualizarBotones();
        lblInfo.setText("Consultando préstamo...");

        new SwingWorker<DatosConsulta, Void>() {

            @Override
            protected DatosConsulta doInBackground()
                    throws Exception {

                ResumenPrestamo resumen =
                        historialService.obtenerResumen(idPrestamo);

                List<CuotaDetalle> cuotas =
                        cuotasService.obtenerCuotas(idPrestamo);

                String estado = obtenerEstadoPrestamo(idPrestamo);

                return new DatosConsulta(
                        resumen, cuotas, estado);
            }

            @Override
            protected void done() {

                ocupado = false;

                try {
                    mostrarConsulta(get());
                } catch (Exception ex) {
                    limpiarConsulta();
                    mostrarError(ex);
                }

                actualizarBotones();
            }

        }.execute();
    }

    private String obtenerEstadoPrestamo(int idPrestamo)
            throws SQLException {

        String sql = """
            SELECT estado_prestamo
            FROM prestamo
            WHERE id_prestamo = ?
            """;

        try (Connection con = ConexionV2.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "No existe el préstamo N.º "
                            + idPrestamo);
                }
                return rs.getString("estado_prestamo");
            }
        }
    }

    private void mostrarConsulta(DatosConsulta datos) {

        ResumenPrestamo r = datos.resumen;

        lblCliente.setText("Cliente: " + r.cliente);
        lblEstado.setText(
                "PRÉSTAMO N.º " + r.idPrestamo
                + " | " + datos.estado);
        String bien = ReferenciaBienV2.obtener(r.idPrestamo);
        lblCliente.setText("Cliente: " + r.cliente + (bien.isEmpty() ? "" : "  |  Bien: " + bien));
        lblCliente.setToolTipText(bien.isEmpty() ? null : "Bien financiado: " + bien);

        lblPactado.setText(
                moneda.format(r.totalPactado));
        lblCobrado.setText(
                moneda.format(r.totalCobrado));
        lblSaldo.setText(
                moneda.format(r.saldoPendiente));

        cuotasActuales = datos.cuotas;
        modelo.setRowCount(0);

        for (CuotaDetalle c : cuotasActuales) {
            modelo.addRow(new Object[]{
                c.idCuota,
                c.numero,
                c.vencimiento == null
                    ? "-"
                    : c.vencimiento.format(fechaFormato),
                moneda.format(c.importe),
                moneda.format(c.abonado),
                moneda.format(c.saldo),
                MoraVistaCobranzaV2.estadoOperativo(c.estado, c.vencimiento, c.saldo, c.idCuota),
                MoraVistaCobranzaV2.etiquetaPendiente(c.idCuota),
                MoraVistaCobranzaV2.estadoMora(c.idCuota)
            });
        }

        idPrestamoActual = r.idPrestamo;

        lblInfo.setText(
                "Cuotas registradas: "
                + cuotasActuales.size()
                + " | Estado del préstamo: "
                + datos.estado);
    }

    private void limpiarConsulta() {

        idPrestamoActual = -1;
        cuotasActuales = List.of();
        modelo.setRowCount(0);

        lblCliente.setText("Cliente: sin consultar");
        lblEstado.setText("SIN CONSULTAR");

        lblPactado.setText("$ 0,00");
        lblCobrado.setText("$ 0,00");
        lblSaldo.setText("$ 0,00");

        lblCuotaSeleccionada.setText(
                "Cuota: ninguna seleccionada");
        lblInfo.setText("Sin datos.");
    }

    private void actualizarSeleccion() {

        CuotaDetalle cuota = obtenerCuotaSeleccionada();

        if (cuota == null) {
            lblCuotaSeleccionada.setText(
                    "Cuota: ninguna seleccionada");
        } else {
            lblCuotaSeleccionada.setText(
                    "Cuota N.º " + cuota.numero
                    + " | Saldo: "
                    + moneda.format(cuota.saldo)
                    + " | Mora teórica: " + MoraVistaCobranzaV2.etiqueta(cuota.idCuota));
        }

        if (lblTotalExigible != null) {
            if (cuota == null) lblTotalExigible.setText("Total exigible: —");
            else try {
                var deuda = new CobranzaMixtaV2().simularCuota(cuota.idCuota, LocalDate.now());
                lblTotalExigible.setText("Total exigible: " + moneda.format(deuda.total)
                        + " (cuota " + moneda.format(deuda.cuota)
                        + " + mora " + moneda.format(deuda.mora) + ")");
                lblTotalExigible.setToolTipText("El importe recibido se distribuye automáticamente según el plan.");
            } catch (Exception ex) {
                lblTotalExigible.setText("Total exigible: error de consulta");
            }
        }
        actualizarBotones();
    }

    private CuotaDetalle obtenerCuotaSeleccionada() {

        int filaVista = tabla.getSelectedRow();

        if (filaVista < 0) {
            return null;
        }

        int filaModelo =
                tabla.convertRowIndexToModel(filaVista);

        int idCuota =
                ((Number) modelo.getValueAt(
                        filaModelo, 0)).intValue();

        for (CuotaDetalle c : cuotasActuales) {
            if (c.idCuota == idCuota) {
                return c;
            }
        }

        return null;
    }

    private void actualizarBotones() {

        boolean consultaValida =
                idPrestamoActual > 0 && !ocupado;

        CuotaDetalle cuota =
                obtenerCuotaSeleccionada();

        btnConsultar.setEnabled(!ocupado);
        btnActualizar.setEnabled(!ocupado);

        btnHistorialPagos.setEnabled(consultaValida);

        btnDetalle.setEnabled(
                consultaValida && cuota != null);

        btnCobrarCuota.setEnabled(
                consultaValida
                && cuota != null
                && (cuota.saldo.compareTo(BigDecimal.ZERO) > 0
                    || MoraVistaCobranzaV2.moraPendiente(cuota.idCuota).signum() > 0));

        btnCobroDistribuido.setEnabled(
                consultaValida);
    }

    private void abrirHistorialPagos() {
        if (ocupado || idPrestamoActual <= 0) {
            mostrarAviso("Consultá un préstamo primero.");
            return;
        }
        Window ventana = SwingUtilities.getWindowAncestor(this);
        DialogHistorialPagosV2 dialogo = new DialogHistorialPagosV2(
                ventana, idPrestamoActual, this::consultar);
        dialogo.setVisible(true);
    }

    private void abrirDetalle() {

        CuotaDetalle cuota =
                obtenerCuotaSeleccionada();

        if (cuota == null || ocupado) {
            mostrarAviso("Seleccioná una cuota.");
            return;
        }

        Window ventana =
                SwingUtilities.getWindowAncestor(this);

        DialogDetalleCuotaV2 dialogo =
                new DialogDetalleCuotaV2(
                        ventana, cuota.idCuota);

        dialogo.setVisible(true);
    }

    private BigDecimal leerImporte()
            throws NumberFormatException {

        String texto = txtImporte.getText().trim()
                .replace("$", "")
                .replace(" ", "");

        if (texto.isEmpty()) {
            throw new NumberFormatException(
                    "Ingresá el importe a cobrar.");
        }

        // Acepta 140000, 140000.50 o 140000,50.
        // Si aparecen ambos separadores,
        // interpreta el último como decimal.
        if (texto.contains(",") && texto.contains(".")) {
            if (texto.lastIndexOf(",")
                    > texto.lastIndexOf(".")) {
                texto = texto.replace(".", "")
                        .replace(",", ".");
            } else {
                texto = texto.replace(",", "");
            }
        } else if (texto.contains(",")) {
            texto = texto.replace(",", ".");
        }

        BigDecimal importe = new BigDecimal(texto);

        if (importe.signum() <= 0
                || importe.scale() > 2) {
            throw new NumberFormatException(
                    "El importe debe ser positivo "
                    + "y tener como máximo dos decimales.");
        }

        return importe;
    }

    private void cobrarCuota() {

        CuotaDetalle cuota =
                obtenerCuotaSeleccionada();

        if (cuota == null || ocupado) {
            mostrarAviso("Seleccioná una cuota.");
            return;
        }

        final BigDecimal importe;

        try {
            importe = leerImporte();
        } catch (NumberFormatException ex) {
            mostrarAviso(ex.getMessage());
            return;
        }

        try {
            var deuda = new CobranzaMixtaV2().simularCuota(cuota.idCuota, LocalDate.now());
            if (importe.compareTo(deuda.total) > 0) {
                mostrarAviso("El importe supera cuota + mora: " + moneda.format(deuda.total));
                return;
            }
        } catch (Exception ex) { mostrarAviso("No se pudo calcular la mora: " + ex.getMessage()); return; }

        String mensaje =
                "¿Confirmás el cobro?\n\n"
                + "Préstamo: " + idPrestamoActual
                + "\nCuota: " + cuota.numero
                + "\nImporte: " + moneda.format(importe);

        if (!confirmar(mensaje)) {
            return;
        }

        String referencia = crearReferencia("CUOTA");

        ejecutarCobro(
                "COBRO DE CUOTA",
                referencia,
                () -> new CobranzaMixtaV2()
                        .cobrarCuota(cuota.idCuota, importe, referencia, LocalDate.now()));
    }

    private void cobrarDistribuido() {

        if (idPrestamoActual <= 0 || ocupado) {
            mostrarAviso("Consultá un préstamo primero.");
            return;
        }

        final BigDecimal importe;

        try {
            importe = leerImporte();
        } catch (NumberFormatException ex) {
            mostrarAviso(ex.getMessage());
            return;
        }

        BigDecimal deuda;
        try { deuda = new CobranzaMixtaV2().simular(idPrestamoActual, LocalDate.now()).total; }
        catch (Exception ex) { mostrarAviso("No se pudo calcular la deuda: " + ex.getMessage()); return; }

        if (importe.compareTo(deuda) > 0) {
            mostrarAviso(
                    "El importe supera la deuda pendiente: "
                    + moneda.format(deuda));
            return;
        }

        String mensaje =
                "¿Confirmás el cobro distribuido?\n\n"
                + "Préstamo: " + idPrestamoActual
                + "\nImporte: " + moneda.format(importe)
                + "\n\nEl sistema aplicará el pago "
                + "a cuotas y moras pendientes "
                + "en orden de vencimiento.";

        if (!confirmar(mensaje)) {
            return;
        }

        final int idPrestamo = idPrestamoActual;
        String referencia = crearReferencia("DISTRIBUIDO");

        ejecutarCobro(
                "COBRO DISTRIBUIDO",
                referencia,
                () -> new CobranzaMixtaV2()
                        .cobrar(idPrestamo, importe, referencia, LocalDate.now()));
    }

    private void ejecutarCobro(
            String operacion,
            String referencia,
            OperacionCobro accion) {

        ocupado = true;
        actualizarBotones();

        lblInfo.setText(
                "Procesando " + operacion + "...");

        new SwingWorker<Long, Void>() {

            @Override
            protected Long doInBackground()
                    throws Exception {
                return accion.ejecutar();
            }

            @Override
            protected void done() {

                ocupado = false;

                try {
                    long idPago = get();

                    JOptionPane.showMessageDialog(
                            PanelCobranza.this,
                            "Cobro registrado correctamente.\n\n"
                            + "ID de pago: " + idPago
                            + "\nReferencia: " + referencia,
                            operacion,
                            JOptionPane.INFORMATION_MESSAGE);

                    if(new ServicioV2.CierreCreditoServiceV2().pagoFinalizoPrestamo(idPago)){
                        int opcion=JOptionPane.showConfirmDialog(PanelCobranza.this,"¡CRÉDITO FINALIZADO!\nEl cliente terminó de pagar todas las cuotas.\n¿Imprimir constancia de cancelación?","Préstamo cancelado",JOptionPane.YES_NO_OPTION,JOptionPane.INFORMATION_MESSAGE);
                        if(opcion==JOptionPane.YES_OPTION){try{int id=new ServicioV2.CierreCreditoServiceV2().prestamoDePago(idPago);net.sf.jasperreports.view.JasperViewer.viewReport(new ServicioV2.ReporteCancelacionCreditoV2().generar(id),false);}catch(Exception ex){JOptionPane.showMessageDialog(PanelCobranza.this,ex.getMessage(),"Impresión",JOptionPane.WARNING_MESSAGE);}}
                    }
                    txtImporte.setText("");
                    consultar();

                } catch (Exception ex) {
                    mostrarError(ex);
                    lblInfo.setText(
                            "No se confirmó el cobro. "
                            + "Conservá la referencia: "
                            + referencia);
                    actualizarBotones();
                }
            }

        }.execute();
    }

    private String crearReferencia(String tipo) {
        return "V2-" + tipo + "-"
                + UUID.randomUUID().toString();
    }

    private boolean confirmar(String mensaje) {
        return JOptionPane.showConfirmDialog(
                this,
                mensaje,
                "Confirmar operación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private void mostrarAviso(String mensaje) {
        JOptionPane.showMessageDialog(
                this,
                mensaje,
                "Prestamin V2",
                JOptionPane.WARNING_MESSAGE);
    }

    private void mostrarError(Exception ex) {

        Throwable causa = ex;

        if (ex instanceof ExecutionException
                && ex.getCause() != null) {
            causa = ex.getCause();
        }

        JOptionPane.showMessageDialog(
                this,
                "No se pudo completar la operación:\n"
                + causa.getMessage(),
                "Error - Prestamin V2",
                JOptionPane.ERROR_MESSAGE);
    }

    private JLabel crearLabel(
            String texto, int tam,
            Color color, boolean negrita) {

        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font(
                "Segoe UI",
                negrita ? Font.BOLD : Font.PLAIN,
                tam));
        lbl.setForeground(color);
        return lbl;
    }

    private JPanel crearTarjeta(
            String titulo, JLabel valor) {

        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setBackground(Color.WHITE);
        panel.setBorder(
                new EmptyBorder(7, 12, 7, 12));

        panel.add(
                crearLabel(titulo, 11, GRIS, true),
                BorderLayout.NORTH);
        panel.add(valor, BorderLayout.CENTER);

        return panel;
    }

    private JButton crearBoton(
            String texto, Color color, int ancho) {

        JButton boton = new BotonRedondeadoV2(texto, color);
        boton.setFont(
                new Font("Segoe UI", Font.BOLD, 12));
        boton.setBackground(color);
        boton.setForeground(Color.WHITE);
        boton.setFocusPainted(false);
        boton.setBorderPainted(false);
        boton.setOpaque(true);
        boton.setPreferredSize(
                new Dimension(ancho, 32));
        boton.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR));

        boton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (boton.isEnabled()) {
                    boton.setBackground(AZUL_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                boton.setBackground(color);
            }
        });

        return boton;
    }

    private static class DatosConsulta {

        final ResumenPrestamo resumen;
        final List<CuotaDetalle> cuotas;
        final String estado;

        DatosConsulta(
                ResumenPrestamo resumen,
                List<CuotaDetalle> cuotas,
                String estado) {

            this.resumen = resumen;
            this.cuotas = cuotas;
            this.estado = estado;
        }
    }

    @FunctionalInterface
    private interface OperacionCobro {
        long ejecutar() throws Exception;
    }

    private static class EncabezadoRenderer
            extends DefaultTableCellRenderer {

        EncabezadoRenderer() {
            setOpaque(true);
            setBackground(AZUL);
            setForeground(Color.WHITE);
            setFont(new Font(
                    "Segoe UI", Font.BOLD, 12));
            setHorizontalAlignment(CENTER);
            setBorder(
                    new EmptyBorder(0, 7, 0, 7));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            super.getTableCellRendererComponent(
                    t, v, s, f, fila, columna);
            setBackground(AZUL);
            setForeground(Color.WHITE);
            return this;
        }
    }

    private static class FilaRenderer
            extends DefaultTableCellRenderer {

        FilaRenderer() {
            setOpaque(true);
            setBorder(
                    new EmptyBorder(0, 9, 0, 9));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            super.getTableCellRendererComponent(
                    t, v, s, f, fila, columna);

            setBackground(
                    s ? new Color(215, 232, 249)
                      : fila % 2 == 0
                        ? Color.WHITE
                        : new Color(247, 249, 252));

            setForeground(new Color(35, 47, 62));
            return this;
        }
    }

    private static class EstadoRenderer
            extends FilaRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            super.getTableCellRendererComponent(
                    t, v, s, f, fila, columna);

            setHorizontalAlignment(CENTER);
            setFont(getFont().deriveFont(Font.BOLD));

            if (!s) {
                String estado = String.valueOf(v);

                if ("PAGADA".equalsIgnoreCase(estado)) {
                    setForeground(VERDE);
                } else if ("PARCIAL".equalsIgnoreCase(estado)) {
                    setForeground(NARANJA);
                } else {
                    setForeground(ROJO);
                }
            }

            return this;
        }
    }
    /** Colores independientes para el estado de mora (columna 7 visible). */
    private static class EstadoMoraRenderer extends FilaRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, v, selected, focus, row, column);
            setHorizontalAlignment(CENTER);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            String estado = v == null ? "" : v.toString().trim().toUpperCase(java.util.Locale.ROOT);
            if (!selected) {
                switch (estado) {
                    case "PENDIENTE": setForeground(new Color(190, 103, 10)); break;
                    case "AL DÍA": setForeground(new Color(0, 132, 79)); break;
                    case "NO APLICA": setForeground(new Color(105, 116, 130)); break;
                    default: setForeground(new Color(188, 45, 45)); break;
                }
            }
            return this;
        }
    }

}
