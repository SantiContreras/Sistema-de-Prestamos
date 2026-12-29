
package VistaV2;

import Config.ConexionV2;
import ServicioV2.CobranzaMixtaV2;
import ServicioV2.AgendaCuotasV2;
import ServicioV2.ComprobantePagoServiceV2;
import ServicioV2.CobroOperacionServiceV2;
import ServicioV2.VerificacionCobroServiceV2;
import ServicioV2.VerificacionCobroServiceV2.ResultadoVerificacion;
import ServicioV2.VerificacionCobroServiceV2.EstadoVerificacion;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

public class PanelCobranzaRapidaV2 extends JPanel {

    private static final Color AZUL = PremiumUIV2.AZUL;
    private static final Color FONDO = PremiumUIV2.FONDO;
    private static final Color VERDE = PremiumUIV2.VERDE;
    private static final Color ROJO = new Color(185, 53, 65);
    private static final Color NARANJA = new Color(173, 109, 26);
    private static final Color GRIS = PremiumUIV2.SUAVE;

    private final NumberFormat moneda =
            NumberFormat.getCurrencyInstance(
                    Locale.forLanguageTag("es-AR"));

    private final DateTimeFormatter formatoFecha =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private JTextField txtBuscar; // Campo interno: no se muestra en la pantalla
    private JLabel lblClienteSeleccionado;
    private JButton btnBuscarCliente;
    private JTextField txtImporte;

    private JComboBox<String> cmbEstado;
    private JComboBox<OpcionPrestamo> cmbPrestamo;
    private JComboBox<OpcionCliente> cmbCliente;
    private JPanel panelTarjetasPrestamo;
    private int prestamoActivo = -1;
    private boolean reconstruyendoClientes = false;
    private JLabel lblPrestamo;
    private JLabel lblResumenCliente;
    private JLabel lblSaldoCuota;
    private JLabel lblMora;
    private JLabel lblTotalCobrar;
    private JPanel panelResumenPrestamos;
    private boolean reconstruyendoPrestamos = false;

    private JButton btnActualizar;
    private JButton btnCobrar;
    private JButton btnDetalle;
    private JButton btnVerificar;
    private JButton btnDistribuido;
    private JButton btnHistorial, btnTotal, btnAgenda, btnRecomendada;
    private final java.util.Map<Integer,RegistroCuota> porCuota=new java.util.HashMap<>();
    private boolean abrirAgendaInicial;
    private int elegirPrestamoInicial=-1, elegirClienteInicial=-1, elegirCuotaInicial=-1, ultimaSeleccion=-1;

    private JLabel lblTotal;
    private JLabel lblPendientes;
    private JLabel lblParciales;
    private JLabel lblSeleccion;
    private JLabel lblMensaje;

    private JTable tabla;
    private DefaultTableModel modelo;
    private TableRowSorter<DefaultTableModel> sorter;

    private List<RegistroCuota> registros = new ArrayList<>();

    private boolean ocupado = false;
    private boolean controlInicializado = false;
    private int cantidadSinResolver = 0;

    // Se conserva la referencia si el resultado de un
    // cobro queda incierto, para evitar duplicaciones.
    private String referenciaPendiente;
    private int cuotaPendiente = -1;
    private BigDecimal importePendiente;

    public PanelCobranzaRapidaV2() { this(true); }
    public PanelCobranzaRapidaV2(int idPrestamo) { this(false); elegirPrestamoInicial=idPrestamo; recuperarOperacionesAlInicio(); }
    public PanelCobranzaRapidaV2(int idPrestamo,int idCuota) { this(false); elegirPrestamoInicial=idPrestamo; elegirCuotaInicial=idCuota; recuperarOperacionesAlInicio(); }
    public static PanelCobranzaRapidaV2 paraCliente(int cliente){PanelCobranzaRapidaV2 p=new PanelCobranzaRapidaV2();p.elegirClienteInicial=cliente;return p;}
    public static PanelCobranzaRapidaV2 conAgenda(){PanelCobranzaRapidaV2 p=new PanelCobranzaRapidaV2();p.abrirAgendaInicial=true;return p;}
    PanelCobranzaRapidaV2(boolean consultarDatos) {
        construirInterfaz();
        DisenoAdaptativoV2.contenidoDesplazable(this, 490);
        if(consultarDatos) recuperarOperacionesAlInicio();
    }

    // Consulta persistente: al abrir el panel, bloquear cobros hasta
    // conocer el estado de todas las operaciones inconclusas.
    private void recuperarOperacionesAlInicio() {
        ocupado = true;
        controlInicializado = false;
        actualizarBotones();
        lblMensaje.setText("Revisando operaciones pendientes en MariaDB...");

        new SwingWorker<List<CobroOperacionServiceV2.Operacion>, Void>() {
            @Override
            protected List<CobroOperacionServiceV2.Operacion> doInBackground()
                    throws Exception {
                return new CobroOperacionServiceV2().listarSinResolver();
            }

            @Override
            protected void done() {
                ocupado = false;
                try {
                    List<CobroOperacionServiceV2.Operacion> lista = get();
                    cantidadSinResolver = lista.size();
                    controlInicializado = true;
                    if (lista.isEmpty()) {
                        limpiarOperacionPendiente();
                        lblMensaje.setText("Sin operaciones pendientes de verificación.");
                    } else {
                        CobroOperacionServiceV2.Operacion op = lista.get(0);
                        referenciaPendiente = op.getReferencia();
                        cuotaPendiente = op.getIdCuota();
                        importePendiente = op.getImporte();
                        lblMensaje.setText("ATENCIÓN: " + lista.size()
                                + " operación(es) sin resolver. Verificar cobro: "
                                + referenciaPendiente);
                        JOptionPane.showMessageDialog(
                                PanelCobranzaRapidaV2.this,
                                "Se recuperaron " + lista.size()
                                + " operación(es) pendientes desde MariaDB.\n"
                                + "Referencia a verificar: " + referenciaPendiente
                                + "\nNo se permiten nuevos cobros hasta resolverlas.",
                                "Recuperación de cobranzas", JOptionPane.WARNING_MESSAGE);
                    }
                    cargarCuotas();
                } catch (Exception ex) {
                    controlInicializado = false;
                    cantidadSinResolver = 1; // Bloqueo seguro ante falla de conexión
                    lblMensaje.setText("No se pudo revisar operaciones: COBROS BLOQUEADOS.");
                    mostrarError(ex);
                } finally {
                    actualizarBotones();
                }
            }
        }.execute();
    }

    private void construirInterfaz() {
        setLayout(new BorderLayout(0, 5));
        setBackground(FONDO);
        setBorder(new EmptyBorder(5, 9, 5, 9));
        txtBuscar = new JTextField();
        lblTotal = etiqueta("0", 12, AZUL, true);
        lblPendientes = etiqueta("0", 12, ROJO, true);
        lblParciales = etiqueta("0", 12, NARANJA, true);

        // Cabecera compacta. El título general ya lo dibuja la ventana principal.
        JPanel superior = new JPanel(new BorderLayout(0, 5));
        superior.setOpaque(false);
        JPanel acciones = new JPanel(new BorderLayout(10, 0));
        acciones.setOpaque(false);
        JLabel titulo = etiqueta("Cobranza rápida", 17, AZUL, true);
        
        JPanel herramientas = new JPanel(new TemaPremiumV2.Flujo(FlowLayout.RIGHT, 7, 3));
        herramientas.setOpaque(false);
        cmbEstado = new JComboBox<>(new String[]{"TODAS", "POR COBRAR", "VENCIDA", "VENCE HOY", "ESTA SEMANA", "ESTE MES", "FUTURA", "MORA PENDIENTE", "PARCIAL", "PAGADA", "REVISAR"});
        cmbEstado.setPreferredSize(new Dimension(165, 36));
        cmbEstado.setToolTipText("Filtrar cuotas por estado");
        herramientas.add(cmbEstado);
        btnActualizar = boton("Actualizar", AZUL, 112);
        btnActualizar.addActionListener(e -> recuperarOperacionesAlInicio());
        herramientas.add(btnActualizar);
        btnBuscarCliente = boton("Buscar cliente", AZUL, 140);
        btnBuscarCliente.addActionListener(e -> abrirDialogoClientes());
        herramientas.add(btnBuscarCliente);
        btnAgenda=boton("Agenda", AZUL,95);btnAgenda.addActionListener(e->abrirAgenda());herramientas.add(btnAgenda);
        btnVerificar = boton("Verificar cobro", NARANJA, 135);
        btnVerificar.setToolTipText("Resolver cobros de resultado incierto");
        btnVerificar.addActionListener(e -> verificarCobroPendiente());
        herramientas.add(btnVerificar);
        acciones.add(herramientas, BorderLayout.CENTER);
        superior.add(acciones, BorderLayout.NORTH);

        cmbCliente = new JComboBox<>();
        cmbCliente.addActionListener(e -> {
            if (!reconstruyendoClientes) {
                prestamoActivo = -1;
                if (txtImporte != null) txtImporte.setText("");
                if (tabla != null) tabla.clearSelection();
                actualizarClienteVisual();
                actualizarTarjetas();
                aplicarFiltros();
            }
        });
        lblClienteSeleccionado = etiqueta("Ningún cliente seleccionado", 13, AZUL, true);
        lblResumenCliente = etiqueta("Seleccioná un cliente para consultar sus préstamos", 12, GRIS, false);
        lblPrestamo = etiqueta("", 12, AZUL, true);
        JPanel cliente = new JPanel(new BorderLayout(12, 0));
        cliente.setBackground(new Color(225, 236, 252));
        cliente.setBorder(new EmptyBorder(5, 10, 5, 10));
        JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
        info.setOpaque(false);
        info.add(lblClienteSeleccionado);
        info.add(lblResumenCliente);
        info.setPreferredSize(new Dimension(350, 46));
        cliente.add(info, BorderLayout.WEST);
        panelTarjetasPrestamo = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panelTarjetasPrestamo.setOpaque(false);
        JScrollPane prestamos = new JScrollPane(panelTarjetasPrestamo,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        prestamos.setBorder(null);
        prestamos.setOpaque(false);
        prestamos.getViewport().setOpaque(false);
        prestamos.setPreferredSize(new Dimension(720, 68));
        prestamos.setMinimumSize(new Dimension(120, 46));
        prestamos.getHorizontalScrollBar().setUnitIncrement(18);
        cliente.add(prestamos, BorderLayout.CENTER);
        superior.add(cliente, BorderLayout.CENTER);
        add(superior, BorderLayout.NORTH);

        modelo = new DefaultTableModel(new String[]{"ID_CUOTA", "Cliente", "DNI", "Préstamo",
                "Cuota", "Vencimiento", "Importe", "Abonado", "Saldo", "Estado", "Mora pendiente", "Estado mora", "Vencimiento / situación"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
            @Override public Class<?> getColumnClass(int col) {
                if (col == 0 || col == 3 || col == 4) return Integer.class;
                if ((col >= 6 && col <= 8)||col==10) return BigDecimal.class;
                return String.class;
            }
        };
        tabla = new JTable(modelo);
        tabla.setRowHeight(27);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(new Color(215, 232, 249));
        tabla.setSelectionForeground(AZUL);
        tabla.setShowGrid(false);
        tabla.setFillsViewportHeight(true);
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        // Los datos de cliente, DNI y préstamo están arriba; no repetirlos en cada fila.
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        sorter = new TableRowSorter<>(modelo);
        tabla.setRowSorter(sorter);
        sorter.setComparator(5, (a, b) -> {
            String x = String.valueOf(a), y = String.valueOf(b);
            if ("-".equals(x)) return "-".equals(y) ? 0 : 1;
            if ("-".equals(y)) return -1;
            return LocalDate.parse(x, formatoFecha).compareTo(LocalDate.parse(y, formatoFecha));
        });
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 30));
        tabla.getTableHeader().setDefaultRenderer(new EncabezadoRenderer());
        tabla.setDefaultRenderer(Object.class, new FilaRenderer());
        tabla.setDefaultRenderer(Integer.class, new FilaRenderer());
        tabla.setDefaultRenderer(BigDecimal.class, new DineroRenderer());
        tabla.getColumnModel().getColumn(5).setCellRenderer(new EstadoRenderer());
        tabla.getColumnModel().getColumn(7).setCellRenderer(new EstadoMoraRenderer());
        tabla.getColumnModel().getColumn(0).setPreferredWidth(55);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(130);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(105);
        tabla.getColumnModel().getColumn(8).setPreferredWidth(142);
        tabla.putClientProperty("prestamin.agenda.columna",12);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) actualizarSeleccion();
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) verDetalle();
            }
        });
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(216, 226, 240)));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        // Tabla deliberadamente compacta: deja el formulario de pago a la vista.
        // La altura se ajusta al tamaño real de la ventana, sin ocupar todo el centro.
        scroll.setPreferredSize(new Dimension(0, 180));

        // Cobro fijo abajo: siempre visible incluso en notebooks de poca altura.
        JPanel inferior = new JPanel(new BorderLayout(0, 4));
        inferior.setBackground(Color.WHITE);
        inferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(188, 207, 231)),
                new EmptyBorder(7, 10, 6, 10)));
        lblSeleccion = etiqueta("Seleccioná una cuota para cobrar", 13, AZUL, true);
        JPanel cabPago=new JPanel(new BorderLayout(6,0));cabPago.setOpaque(false);
        cabPago.add(lblSeleccion,BorderLayout.CENTER);
        btnRecomendada=boton("Primera pendiente",AZUL,156);
        btnRecomendada.setToolTipText("Volver a la primera obligación pendiente, incluyendo mora");
        btnRecomendada.addActionListener(e->{cmbEstado.setSelectedItem("TODAS");tabla.clearSelection();seleccionarRecomendada();actualizarSeleccion();});
        cabPago.add(btnRecomendada,BorderLayout.EAST);inferior.add(cabPago, BorderLayout.NORTH);
        JPanel cobro = new JPanel(new GridLayout(1, 2, 10, 0));
        cobro.setOpaque(false);
        JPanel resumen = new JPanel(new GridLayout(1, 3, 5, 0));
        resumen.setOpaque(false);
        lblSaldoCuota = etiqueta("—", 16, AZUL, true);
        lblMora = etiqueta("No incluida", 14, NARANJA, true);
        lblTotalCobrar = etiqueta("—", 16, AZUL, true);
        resumen.add(bloqueImporte("Saldo de la cuota", lblSaldoCuota));
        resumen.add(bloqueImporte("Mora", lblMora));
        resumen.add(bloqueImporte("Total cuota + mora", lblTotalCobrar));
        cobro.add(resumen);
        JPanel entrada = new JPanel(new BorderLayout(0, 6));
        entrada.setOpaque(false);
        entrada.add(etiqueta("Importe recibido ($)", 12, AZUL, true), BorderLayout.NORTH);
        txtImporte = new JTextField();
        txtImporte.setFont(new Font("Segoe UI", Font.BOLD, 17));
        txtImporte.setPreferredSize(new Dimension(130, 32));
        txtImporte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(178, 198, 224)), new EmptyBorder(5, 10, 5, 10)));
        entrada.add(txtImporte, BorderLayout.CENTER);
        JPanel botones = new JPanel(new GridLayout(2, 3, 6, 4));
        botones.setOpaque(false);
        btnCobrar = boton("Cobrar importe", VERDE, 135);
        btnTotal=boton("Cobrar total", VERDE, 125);btnTotal.addActionListener(e->{RegistroCuota r=cuotaSeleccionada();if(r!=null&&r.mora!=null){txtImporte.setText(r.saldo.add(r.mora).toPlainString().replace(".",","));registrarCobro();}});
        botones.add(btnTotal);
        btnDetalle = boton("Ver detalle", AZUL, 125);
        botones.add(btnCobrar);
        botones.add(btnDetalle);
        btnDistribuido = boton("Cobro distribuido", AZUL, 160);
        btnHistorial = boton("Historial / Anular", NARANJA, 160);
        botones.add(btnDistribuido);
        botones.add(btnHistorial);
        JButton buscarPrestamo=boton("Nº préstamo", AZUL,120);buscarPrestamo.addActionListener(e->{if(ocupado)return;String id=JOptionPane.showInputDialog(this,"Número de préstamo");if(id!=null)try{if(!abrirPrestamo(Integer.parseInt(id.trim())))aviso("No se encontró ese préstamo.");}catch(NumberFormatException ex){aviso("Número inválido.");}});botones.add(buscarPrestamo);
        entrada.add(botones, BorderLayout.SOUTH);
        cobro.add(entrada);
        DisenoAdaptativoV2.columnas(cobro, 850, 2, 1, 2, 7);
        inferior.add(cobro, BorderLayout.CENTER);
        lblMensaje = etiqueta("Cargando cuotas...", 11, GRIS, false);
        inferior.add(lblMensaje, BorderLayout.SOUTH);
        // Tabla y formulario forman un único bloque, sin un vacío entre ambos.
        // El espacio libre queda DEBAJO del formulario, no antes del importe.
        JPanel bloqueTrabajo = new JPanel();
        bloqueTrabajo.setOpaque(false);
        bloqueTrabajo.setLayout(new BoxLayout(bloqueTrabajo, BoxLayout.Y_AXIS));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        inferior.setAlignmentX(Component.LEFT_ALIGNMENT);
        bloqueTrabajo.add(inferior);
        bloqueTrabajo.add(Box.createVerticalStrut(7));
        bloqueTrabajo.add(scroll);
        JPanel zonaCentral = new JPanel(new BorderLayout());
        zonaCentral.setOpaque(false);
        zonaCentral.add(bloqueTrabajo, BorderLayout.NORTH);
        add(zonaCentral, BorderLayout.CENTER);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int alto = Math.max(155, Math.min(255, (int) (getHeight() * 0.29)));
                if (scroll.getPreferredSize().height != alto) {
                    scroll.setPreferredSize(new Dimension(0, alto));
                    zonaCentral.revalidate();
                }
            }
        });
        btnCobrar.addActionListener(e -> registrarCobro());
        btnDetalle.addActionListener(e -> verDetalle());
        btnDistribuido.addActionListener(e -> registrarCobroDistribuido());
        btnHistorial.addActionListener(e -> abrirHistorialPrestamo());
        txtImporte.addActionListener(e -> registrarCobro());
        cmbEstado.addActionListener(e -> aplicarFiltros());
        actualizarBotones();
    }

    private JPanel bloqueImporte(String titulo, JLabel valor) {
        JPanel panel = new JPanel(new BorderLayout(0, 7));
        panel.setOpaque(false);
        panel.add(etiqueta(titulo, 12, GRIS, false), BorderLayout.NORTH);
        panel.add(valor, BorderLayout.CENTER);
        return panel;
    }

    // ===============================================
    // CONSULTAR CUOTAS DE TODOS LOS PRÉSTAMOS
    // ===============================================

    private void cargarCuotas() {

        if (ocupado) {
            return;
        }

        ocupado = true;
        actualizarBotones();

        lblMensaje.setText(
                "Consultando cuotas en MariaDB...");

        new SwingWorker<List<RegistroCuota>, Void>() {

            @Override
            protected List<RegistroCuota> doInBackground()
                    throws Exception {

                List<RegistroCuota> lista = new ArrayList<>();
                for(AgendaCuotasV2.Cuota q:new AgendaCuotasV2().consultar(LocalDate.now())){
                    RegistroCuota r=new RegistroCuota();
                    r.idCuota=q.id;r.idPrestamo=q.prestamo;r.idCliente=q.cliente;r.numero=q.numero;
                    r.vencimiento=q.vencimiento;r.importe=q.importe;r.abonado=q.abonado;r.saldo=q.saldo;r.estado=q.estadoCuota;
                    r.cliente=q.nombre;r.dni=q.dni;r.estadoPrestamo=q.estadoPrestamo;r.bien=q.bien;
                    r.mora=q.mora;r.situacion=q.situacion;r.estadoMora=q.estadoMora();r.error=q.error;
                    lista.add(r);
                }
                return lista;
            }

            @Override
            protected void done() {

                ocupado = false;

                try {

                    registros = get();
                    porCuota.clear();for(RegistroCuota r:registros)porCuota.put(r.idCuota,r);
                    modelo.setRowCount(0);

                    for (RegistroCuota r : registros) {

                        modelo.addRow(new Object[]{
                            r.idCuota,
                            r.cliente,
                            r.dni,
                            r.idPrestamo,
                            r.numero,
                            r.vencimiento == null
                                ? "-"
                                : r.vencimiento.format(
                                        formatoFecha),
                            r.importe,
                            r.abonado,
                            r.saldo,
                            r.saldo.signum()==0?"PAGADA":r.abonado.signum()>0?"PARCIAL":"PENDIENTE",
                            r.mora, r.estadoMora, r.situacion
                        });
                    }

                    actualizarOpcionesPrestamo();
                    if(elegirClienteInicial>0){for(int i=0;i<cmbCliente.getItemCount();i++)if(cmbCliente.getItemAt(i).id==elegirClienteInicial){cmbCliente.setSelectedIndex(i);break;}elegirClienteInicial=-1;}
                    if(elegirPrestamoInicial>0){
                        boolean encontrado=abrirPrestamo(elegirPrestamoInicial);
                        if(encontrado&&elegirCuotaInicial>0){
                            RegistroCuota solicitada=porCuota.get(elegirCuotaInicial);
                            // Si la agenda solicitó una cuota inconsistente, abrirla para revisar.
                            // En los demás casos, la cuota sugerida se calcula de nuevo al cargar.
                            if(solicitada!=null&&solicitada.idPrestamo==elegirPrestamoInicial&&(solicitada.mora==null||"REVISAR".equals(solicitada.situacion)||!"VIGENTE".equals(solicitada.estadoPrestamo)))
                                seleccionarCuota(solicitada.idCuota);
                        }
                        elegirPrestamoInicial=-1;elegirCuotaInicial=-1;
                    }
                    if(abrirAgendaInicial){abrirAgendaInicial=false;SwingUtilities.invokeLater(()->abrirAgenda());}
                    lblMensaje.setText(
                            "Consulta finalizada. "
                            + "Seleccioná una cuota para registrar el cobro.");

                } catch (Exception ex) {

                    registros.clear();porCuota.clear();modelo.setRowCount(0);controlInicializado=false;
                    mostrarError(ex);
                    lblMensaje.setText("No se pudieron cargar las cuotas.");

                } finally {

                    actualizarBotones();
                    if (referenciaPendiente == null) {
                        // La búsqueda se inicia desde el botón Buscar cliente.
                    }
                }
            }

        }.execute();
    }

    // ===============================================
    // FILTROS Y SELECCIÓN DE PRÉSTAMO
    // ===============================================

    private static class OpcionPrestamo {
        final int id;
        final String etiqueta;
        OpcionPrestamo(int id, String etiqueta) { this.id = id; this.etiqueta = etiqueta; }
        @Override public String toString() { return etiqueta; }
    }

    private static class OpcionCliente {
        final int id;
        final String nombre;
        OpcionCliente(int id, String nombre) { this.id = id; this.nombre = nombre; }
        @Override public String toString() { return nombre; }
    }

    private int clienteElegido() {
        OpcionCliente c = cmbCliente == null ? null : (OpcionCliente) cmbCliente.getSelectedItem();
        return c == null ? -1 : c.id;
    }

    private int prestamoElegido() { return prestamoActivo; }

    private void actualizarOpcionesPrestamo() {
        if (cmbCliente == null) return;
        int anterior = clienteElegido();
        java.util.Map<Integer, OpcionCliente> clientes = clientesDisponibles();
        reconstruyendoClientes = true;
        try {
            cmbCliente.removeAllItems();
            cmbCliente.addItem(new OpcionCliente(-1, "Seleccionar cliente..."));
            int indice = 0, seleccionado = 0;
            for (OpcionCliente c : clientes.values()) {
                cmbCliente.addItem(c);
                indice++;
                if (c.id == anterior) seleccionado = indice;
            }
            cmbCliente.setSelectedIndex(seleccionado);
        } finally {
            reconstruyendoClientes = false;
        }
        if (clienteElegido() < 0) prestamoActivo = -1;
        else {
            boolean existe = false;
            for (RegistroCuota r : registros) {
                if (r.idCliente == clienteElegido() && r.idPrestamo == prestamoActivo) {
                    existe = true;
                    break;
                }
            }
            if (!existe) prestamoActivo = -1;
        }
        actualizarClienteVisual();
        actualizarTarjetas();
        aplicarFiltros();
    }

    private java.util.Map<Integer, OpcionCliente> clientesDisponibles() {
        java.util.Map<Integer, OpcionCliente> mapa = new java.util.TreeMap<>();
        for (RegistroCuota r : registros) {
            mapa.putIfAbsent(r.idCliente,
                    new OpcionCliente(r.idCliente, r.cliente + " | DNI " + r.dni));
        }
        return mapa;
    }

    private void actualizarClienteVisual() {
        if (lblClienteSeleccionado == null) return;
        OpcionCliente c = (OpcionCliente) cmbCliente.getSelectedItem();
        lblClienteSeleccionado.setText(c == null || c.id < 0
                ? "Ningún cliente seleccionado" : "Cliente: " + c.nombre);
        if (lblResumenCliente != null) lblResumenCliente.setText(c == null || c.id < 0
                ? "Seleccioná un cliente para consultar sus préstamos"
                : "Seleccioná uno de sus préstamos para ver las cuotas");
    }

    private static String normalizarBusqueda(String valor) {
        String s = java.text.Normalizer.normalize(valor.toLowerCase(Locale.ROOT),
                java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return s.replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").trim();
    }

    // Se permiten pequeñas omisiones o errores de una letra en palabras largas.
    // La elección final siempre se hace por ID, nunca por coincidencia textual.
    private static boolean coincideBusqueda(String nombre, String busqueda) {
        String datos = normalizarBusqueda(nombre);
        String consulta = normalizarBusqueda(busqueda);
        if (consulta.isEmpty()) return true;
        for (String palabra : consulta.split(" ")) {
            boolean encontrado = false;
            for (String candidato : datos.split(" ")) {
                if (candidato.contains(palabra) || (palabra.length() >= 4
                        && distanciaHastaUno(candidato, palabra))) {
                    encontrado = true;
                    break;
                }
            }
            if (!encontrado) return false;
        }
        return true;
    }

    private static boolean distanciaHastaUno(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0, j = 0, errores = 0;
        while (i < a.length() && j < b.length()) {
            if (a.charAt(i) == b.charAt(j)) { i++; j++; continue; }
            if (++errores > 1) return false;
            if (a.length() > b.length()) i++;
            else if (a.length() < b.length()) j++;
            else { i++; j++; }
        }
        return errores + (a.length() - i) + (b.length() - j) <= 1;
    }

    private void abrirDialogoClientes() {
        if (ocupado) return;
        java.util.Map<Integer, OpcionCliente> mapa = clientesDisponibles();
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(owner, "Buscar cliente · Prestamin V2",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBackground(FONDO);
        raiz.setBorder(new EmptyBorder(20, 22, 18, 22));
        JPanel cabecera = new JPanel(new GridLayout(2, 1, 0, 4));
        cabecera.setOpaque(false);
        cabecera.add(etiqueta("BUSCAR CLIENTE", 21, AZUL, true));
        cabecera.add(etiqueta("Buscá por nombre, apellido o DNI y seleccioná una fila.",
                12, GRIS, false));
        raiz.add(cabecera, BorderLayout.NORTH);

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setOpaque(false);
        JTextField buscar = new JTextField();
        buscar.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        buscar.setPreferredSize(new Dimension(550, 40));
        buscar.setToolTipText("Ej.: Juan, Demo1 o 90000001");
        contenido.add(buscar, BorderLayout.NORTH);

        DefaultTableModel datos = new DefaultTableModel(
                new Object[]{"ID", "Cliente / DNI", "Préstamos"}, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
        JTable lista = new JTable(datos);
        lista.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lista.setRowHeight(35);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setSelectionBackground(new Color(218, 239, 255));
        lista.setSelectionForeground(AZUL);
        lista.setGridColor(new Color(225, 234, 243));
        lista.getTableHeader().setBackground(AZUL);
        lista.getTableHeader().setForeground(Color.WHITE);
        lista.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        lista.getColumnModel().getColumn(0).setPreferredWidth(55);
        lista.getColumnModel().getColumn(1).setPreferredWidth(400);
        lista.getColumnModel().getColumn(2).setPreferredWidth(100);
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setPreferredSize(new Dimension(680, 340));
        contenido.add(scroll, BorderLayout.CENTER);
        JLabel resultado = etiqueta("", 12, GRIS, false);
        contenido.add(resultado, BorderLayout.SOUTH);
        raiz.add(contenido, BorderLayout.CENTER);

        JButton elegir = boton("Seleccionar cliente", VERDE, 185);
        elegir.setEnabled(false);
        JButton cancelar = boton("Cancelar", GRIS, 115);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        acciones.setOpaque(false);
        acciones.add(cancelar);
        acciones.add(elegir);
        raiz.add(acciones, BorderLayout.SOUTH);

        java.util.Map<Integer, Integer> prestamosPorCliente = new java.util.HashMap<>();
        java.util.Map<Integer, java.util.Set<Integer>> ids = new java.util.HashMap<>();
        for (RegistroCuota r : registros) {
            ids.computeIfAbsent(r.idCliente, k -> new java.util.HashSet<>()).add(r.idPrestamo);
        }
        for (java.util.Map.Entry<Integer, java.util.Set<Integer>> e : ids.entrySet()) {
            prestamosPorCliente.put(e.getKey(), e.getValue().size());
        }
        Runnable refrescar = () -> {
            datos.setRowCount(0);
            String texto = buscar.getText();
            for (OpcionCliente c : mapa.values()) {
                if (coincideBusqueda(c.nombre, texto)) {
                    datos.addRow(new Object[]{c.id, c.nombre,
                            prestamosPorCliente.getOrDefault(c.id, 0)});
                }
            }
            elegir.setEnabled(false);
            resultado.setText(datos.getRowCount() + " cliente(s) encontrado(s)");
        };
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refrescar.run(); }
            @Override public void removeUpdate(DocumentEvent e) { refrescar.run(); }
            @Override public void changedUpdate(DocumentEvent e) { refrescar.run(); }
        });
        lista.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) elegir.setEnabled(lista.getSelectedRow() >= 0);
        });
        Runnable confirmar = () -> {
            int fila = lista.getSelectedRow();
            if (fila < 0) return;
            int id = ((Number) datos.getValueAt(lista.convertRowIndexToModel(fila), 0)).intValue();
            for (int i = 1; i < cmbCliente.getItemCount(); i++) {
                if (cmbCliente.getItemAt(i).id == id) {
                    cmbCliente.setSelectedIndex(i);
                    actualizarClienteVisual();
                    dialogo.dispose();
                    break;
                }
            }
        };
        elegir.addActionListener(e -> confirmar.run());
        cancelar.addActionListener(e -> dialogo.dispose());
        lista.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) confirmar.run();
            }
        });
        refrescar.run();
        dialogo.setContentPane(raiz);
        dialogo.pack();
        VentanasAdaptativasV2.ajustar(dialogo, this, 740, 565);
        dialogo.setVisible(true);
    }

    private void actualizarTarjetas() {
        if (panelTarjetasPrestamo == null) return;
        panelTarjetasPrestamo.removeAll();
        int cliente = clienteElegido();
        if (cliente < 0) {
            panelTarjetasPrestamo.add(etiqueta("Buscá y seleccioná un cliente para ver sus créditos.", 13, GRIS, false));
        } else {
            java.util.Map<Integer, BigDecimal> saldos = new java.util.TreeMap<>();
            java.util.Map<Integer, Integer> cuotas = new java.util.TreeMap<>();
            for (RegistroCuota r : registros) {
                if (r.idCliente != cliente) continue;
                saldos.merge(r.idPrestamo, r.saldo.add(r.mora==null?BigDecimal.ZERO:r.mora), BigDecimal::add);
                cuotas.merge(r.idPrestamo, 1, Integer::sum);
            }
            if(prestamoActivo<0 && saldos.size()==1)prestamoActivo=saldos.keySet().iterator().next();
            for (java.util.Map.Entry<Integer, BigDecimal> e : saldos.entrySet()) {
                final int id = e.getKey();
                boolean elegido = id == prestamoActivo;
                RegistroCuota ejemplo=registros.stream().filter(r->r.idPrestamo==id).findFirst().orElseThrow();
                String bien=ejemplo.bien==null?"":ejemplo.bien;
                boolean revisar=registros.stream().anyMatch(r->r.idPrestamo==id&&r.mora==null);
                String referencia = bien.isEmpty() ? "" : "<br><small>" + bien.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</small>";
                JButton tarjeta = new JButton("<html><center><b>Préstamo #" + id
                        + "</b> · " + (revisar?"REVISAR":moneda.format(e.getValue())) + "<br><small>"+ejemplo.estadoPrestamo+"</small>"+referencia+"</center></html>");
                tarjeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                tarjeta.setBackground(elegido ? new Color(218, 239, 255) : Color.WHITE);
                tarjeta.setForeground(AZUL);
                tarjeta.setFocusPainted(false);
                tarjeta.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(elegido ? new Color(0, 157, 219) : new Color(205, 219, 233), elegido ? 2 : 1),
                        new EmptyBorder(5, 10, 5, 10)));
                tarjeta.setPreferredSize(new Dimension(210, bien.isEmpty()?44:58));
                tarjeta.setToolTipText(bien.isEmpty() ? "Préstamo #" + id : "Bien financiado: " + bien);
                tarjeta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                tarjeta.addActionListener(ev -> {
                    prestamoActivo = id;
                    txtImporte.setText("");
                    tabla.clearSelection();
                    actualizarTarjetas();
                    aplicarFiltros();
                });
                panelTarjetasPrestamo.add(tarjeta);
            }
        }
        panelTarjetasPrestamo.revalidate();
        panelTarjetasPrestamo.repaint();
    }

    private void aplicarFiltros() {

        if (sorter == null) {
            return;
        }

        String estado =
                String.valueOf(cmbEstado.getSelectedItem());
        final int prestamoSeleccionado = prestamoElegido();
        if (lblPrestamo != null) {
            lblPrestamo.setText(clienteElegido() < 0 ? "Primero seleccioná un cliente"
                    : prestamoSeleccionado < 0 ? "Elegí una tarjeta para mostrar las cuotas"
                    : "Préstamo #" + prestamoSeleccionado + " seleccionado");
        }

        sorter.setRowFilter(
                new RowFilter<DefaultTableModel, Integer>() {

            @Override
            public boolean include(Entry<
                    ? extends DefaultTableModel,
                    ? extends Integer> entry) {

                RegistroCuota r=porCuota.get((Integer)entry.getValue(0));
                if(r==null||r.idCliente!=clienteElegido()||r.idPrestamo!=prestamoSeleccionado)return false;
                return switch(estado){
                    case "TODAS"->true;
                    case "POR COBRAR"->r.cobrable();
                    case "MORA PENDIENTE"->r.mora!=null&&r.mora.signum()>0;
                    case "ESTA SEMANA"->r.cobrable()&&!r.vencimiento.isBefore(AgendaCuotasV2.inicioSemana(LocalDate.now()))&&!r.vencimiento.isAfter(AgendaCuotasV2.inicioSemana(LocalDate.now()).plusDays(6));
                    case "ESTE MES"->r.cobrable()&&java.time.YearMonth.from(r.vencimiento).equals(java.time.YearMonth.now());
                    case "PARCIAL","PAGADA"->estado.equals(entry.getValue(9));
                    default->estado.equals(r.situacion);
                };
            }
        });

        int total = tabla.getRowCount();
        int pendientes = 0;
        int parciales = 0;

        for (int i = 0; i < total; i++) {

            int fila = tabla.convertRowIndexToModel(i);

            String estadoFila = String.valueOf(
                    modelo.getValueAt(fila, 9));

            if ("PENDIENTE".equalsIgnoreCase(
                    estadoFila)) {
                pendientes++;
            }

            if ("PARCIAL".equalsIgnoreCase(
                    estadoFila)) {
                parciales++;
            }
        }

        lblTotal.setText(String.valueOf(total));
        lblPendientes.setText(
                String.valueOf(pendientes));
        lblParciales.setText(
                String.valueOf(parciales));

        if (prestamoSeleccionado < 0) {
            tabla.clearSelection();
            txtImporte.setText("");
        }
        if (lblResumenCliente != null && prestamoSeleccionado > 0) {
            BigDecimal saldoPrestamo = BigDecimal.ZERO;
            int cantidad = 0;
            for (RegistroCuota r : registros) if (r.idPrestamo == prestamoSeleccionado) {
                saldoPrestamo = saldoPrestamo.add(r.saldo);
                cantidad++;
            }
            lblResumenCliente.setText("Préstamo #" + prestamoSeleccionado + " · "
                    + cantidad + " cuotas · Saldo contractual: " + moneda.format(saldoPrestamo));

        }
        seleccionarRecomendada();
        actualizarSeleccion();
    }

    // ===============================================
    // CUOTA SELECCIONADA
    // ===============================================

    private RegistroCuota cuotaSeleccionada() {

        int filaVista = tabla.getSelectedRow();

        if (filaVista < 0) {
            return null;
        }

        int filaModelo =
                tabla.convertRowIndexToModel(filaVista);

        int idCuota = ((Number)
                modelo.getValueAt(filaModelo, 0))
                .intValue();

        return porCuota.get(idCuota);
    }

    private void actualizarSeleccion() {

        RegistroCuota r = cuotaSeleccionada();
        int nueva=r==null?-1:r.idCuota;if(nueva!=ultimaSeleccion){ultimaSeleccion=nueva;if(txtImporte!=null)txtImporte.setText("");}

        if (r == null) {

            lblSeleccion.setText("Seleccioná un cliente y un préstamo para cobrar");lblSeleccion.setForeground(AZUL);

        } else {

            RegistroCuota primera=primeraPendiente();
            boolean sugerida=primera!=null&&primera.idCuota==r.idCuota;
            String prefijo=sugerida?"Cuota recomendada":"Cuota seleccionada";
            lblSeleccion.setText(prefijo+" · Nº "+r.numero+" · "+r.vencimiento.format(formatoFecha)+" · "+r.situacion
                    +(r.vencimiento.isAfter(LocalDate.now())?" · Anticipo":""));
            lblSeleccion.setForeground(sugerida?AZUL:NARANJA);
        }

        if (lblSaldoCuota != null) {
            lblSaldoCuota.setText(r == null ? "—" : moneda.format(r.saldo));
            if (r == null) { lblMora.setText("—"); lblTotalCobrar.setText("—"); }
            else if(r.mora!=null){
                lblMora.setText(moneda.format(r.mora));
                lblTotalCobrar.setText(moneda.format(r.saldo.add(r.mora)));
            }else{lblMora.setText("REVISAR");lblTotalCobrar.setText("—");}
            lblMora.setToolTipText("Mora exigible incluida en el cobro.");
        }
        actualizarBotones();
    }

    private void actualizarBotones() {

        if (btnCobrar == null) {
            return;
        }

        RegistroCuota r = cuotaSeleccionada();

        boolean seleccionValida =
                r != null && !ocupado;
        boolean prestamoValidado = r != null
                && prestamoElegido() == r.idPrestamo;

        boolean pendiente = referenciaPendiente != null || cantidadSinResolver > 0;
        btnActualizar.setEnabled(!ocupado);
        btnVerificar.setEnabled(!ocupado && pendiente);
        btnBuscarCliente.setEnabled(!ocupado);if(btnAgenda!=null)btnAgenda.setEnabled(!ocupado);
        txtImporte.setEnabled(!ocupado && !pendiente && prestamoElegido() > 0);

        btnDetalle.setEnabled(seleccionValida);
        if (btnHistorial != null) btnHistorial.setEnabled(!ocupado && prestamoElegido() > 0);
        if (btnDistribuido != null) btnDistribuido.setEnabled(
                controlInicializado && !ocupado && !pendiente && prestamoElegido() > 0 && registros.stream().anyMatch(q->q.idPrestamo==prestamoElegido()&&q.cobrable()) && registros.stream().noneMatch(q->q.idPrestamo==prestamoElegido()&&q.mora==null));

        btnCobrar.setEnabled(
                controlInicializado && !pendiente && seleccionValida
                && prestamoValidado && clienteElegido() == r.idCliente
                && "VIGENTE".equalsIgnoreCase(
                        r.estadoPrestamo)
                && r.cobrable());
        if(btnTotal!=null)btnTotal.setEnabled(btnCobrar.isEnabled());
        if(btnRecomendada!=null){RegistroCuota primera=primeraPendiente();btnRecomendada.setEnabled(!ocupado&&primera!=null&&(r==null||r.idCuota!=primera.idCuota));}
    }

    private RegistroCuota primeraPendiente(){
        int prestamo=prestamoElegido();
        return registros.stream().filter(q->q.idPrestamo==prestamo&&"VIGENTE".equals(q.estadoPrestamo)&&(q.mora==null||q.cobrable()))
                .min(java.util.Comparator.comparing((RegistroCuota q)->q.vencimiento).thenComparingInt(q->q.numero).thenComparingInt(q->q.idCuota)).orElse(null);
    }
    private void seleccionarCuota(int id){
        for(int v=0;v<tabla.getRowCount();v++){
            if(((Number)modelo.getValueAt(tabla.convertRowIndexToModel(v),0)).intValue()==id){
                tabla.setRowSelectionInterval(v,v);tabla.scrollRectToVisible(tabla.getCellRect(v,0,true));return;
            }
        }
    }
    private void seleccionarRecomendada(){
        if(tabla.getSelectedRow()>=0)return;
        RegistroCuota primera=primeraPendiente();
        if(primera!=null)seleccionarCuota(primera.idCuota);
    }
    private boolean abrirPrestamo(int id){
        RegistroCuota r=registros.stream().filter(q->q.idPrestamo==id).findFirst().orElse(null);
        if(r==null)return false;
        for(int i=0;i<cmbCliente.getItemCount();i++)if(cmbCliente.getItemAt(i).id==r.idCliente){cmbCliente.setSelectedIndex(i);break;}
        prestamoActivo=id;cmbEstado.setSelectedItem("TODAS");tabla.clearSelection();actualizarTarjetas();aplicarFiltros();return true;
    }
    private void abrirAgenda(){
        if(ocupado)return;
        if(SwingUtilities.getWindowAncestor(this) instanceof PrincipalV2 principal){
            principal.abrirAgenda();return;
        }
        // Compatibilidad para una cobranza alojada por fuera de la ventana principal.
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(this),"Agenda de cobros",Dialog.ModalityType.APPLICATION_MODAL);
        PanelAgendaCobrosV2 agenda=new PanelAgendaCobrosV2((prestamo,cuota)->{
            d.dispose();if(abrirPrestamo(prestamo)){
                RegistroCuota r=porCuota.get(cuota);if(r!=null&&(r.mora==null||"REVISAR".equals(r.situacion)||!"VIGENTE".equals(r.estadoPrestamo)))seleccionarCuota(cuota);
            }
        });
        d.setContentPane(agenda);TemaPremiumV2.aplicar(agenda);d.setSize(910,580);d.setLocationRelativeTo(this);d.setVisible(true);
    }

    /** Permite anular pagos ordinarios, mixtos o exclusivamente de mora desde el historial. */
    private void abrirHistorialPrestamo() {
        int prestamo = prestamoElegido();
        if (ocupado || prestamo <= 0) {
            aviso("Seleccioná primero un préstamo.");
            return;
        }
        Window ventana = SwingUtilities.getWindowAncestor(this);
        new DialogHistorialPagosV2(ventana, prestamo, this::cargarCuotas).setVisible(true);
    }

    /** Cobro mixto distribuido de un préstamo completo, sin limitarse a la cuota seleccionada. */
    private void registrarCobroDistribuido() {
        final int prestamo = prestamoElegido();
        if (prestamo <= 0 || ocupado || !controlInicializado
                || referenciaPendiente != null || cantidadSinResolver > 0) {
            aviso("Seleccioná un préstamo y resolvé los cobros pendientes antes de continuar.");
            return;
        }
        final BigDecimal importe;
        try { importe = leerImporte(); }
        catch (Exception ex) { aviso(ex.getMessage()); return; }
        final BigDecimal deuda;
        final String desglose;
        try { deuda = new CobranzaMixtaV2().simular(prestamo, LocalDate.now()).total; desglose=new CobranzaMixtaV2().previsualizar(prestamo,0,importe,LocalDate.now()); }
        catch (Exception ex) { aviso("No se pudo consultar la deuda: " + ex.getMessage()); return; }
        if (importe.compareTo(deuda) > 0) {
            aviso("El cobro supera la deuda total: " + moneda.format(deuda));
            return;
        }
        int confirmar = JOptionPane.showConfirmDialog(this,
                "¿Confirmás el cobro DISTRIBUIDO?\n\nPréstamo: " + prestamo
                + "\nImporte: " + moneda.format(importe)
                + "\nDeuda cuota + mora: " + moneda.format(deuda)
                + "\n\n"+desglose+"\nPuede incluir cuotas futuras. Se aplicará según la prioridad contractual.",
                "Confirmar cobro distribuido", JOptionPane.YES_NO_OPTION);
        if (confirmar != JOptionPane.YES_OPTION) return;
        final String referencia = "V2-RAPIDA-DISTR-" + UUID.randomUUID();
        final int ancla=registros.stream().filter(r->r.idPrestamo==prestamo).findFirst().orElseThrow().idCuota;
        referenciaPendiente=referencia;cuotaPendiente=ancla;importePendiente=importe;
        ocupado = true;
        actualizarBotones();
        lblMensaje.setText("Procesando cobro distribuido: " + referencia);
        new SwingWorker<Long, Void>() {
            @Override protected Long doInBackground() throws Exception {
                CobroOperacionServiceV2 control=new CobroOperacionServiceV2();
                control.registrarPendiente(ancla,importe,referencia);
                long pago=new CobranzaMixtaV2().cobrar(prestamo,importe,referencia,LocalDate.now());
                var op=control.verificarYActualizar(referencia);
                if(!"CONFIRMADO".equals(op.getEstado())||op.getIdPago()==null||op.getIdPago()!=pago)throw new SQLException("Requiere verificación");
                return pago;
            }
            @Override protected void done() {
                ocupado = false;
                try {
                    long idPago = get();
                    limpiarOperacionPendiente();cantidadSinResolver=0;
                    JOptionPane.showMessageDialog(PanelCobranzaRapidaV2.this,
                            "Cobro distribuido confirmado.\nPago: " + idPago
                            + "\nImporte: " + moneda.format(importe)
                            + "\nReferencia: " + referencia,
                            "Cobro confirmado", JOptionPane.INFORMATION_MESSAGE);
                    cargarCuotas();
                    avisarFinalizacion(idPago);
                    mostrarComprobantePago(idPago);
                } catch (Exception ex) {
                    // El commit puede haber ocurrido antes de una pérdida de conexión.
                    // No reintentar automáticamente: consultar historial por referencia.
                    JOptionPane.showMessageDialog(PanelCobranzaRapidaV2.this,
                            "Resultado no confirmado. NO repitas el cobro.\n"
                            + "Revisá Historial / Anular y buscá esta referencia:\n"
                            + referencia + "\n\n" + causaReal(ex).getMessage(),
                            "Verificar operación", JOptionPane.WARNING_MESSAGE);
                    lblMensaje.setText("VERIFICAR COBRO: " + referencia);
                    recuperarOperacionesAlInicio();
                }
            }
        }.execute();
    }

    private void avisarFinalizacion(long idPago) {
        try {
            ServicioV2.CierreCreditoServiceV2 cierre = new ServicioV2.CierreCreditoServiceV2();
            if (cierre.pagoFinalizoPrestamo(idPago)) {
                int op = JOptionPane.showConfirmDialog(this,
                        "¡CRÉDITO FINALIZADO!\nTodas las cuotas y moras están saldadas.\n¿Imprimir constancia de cancelación?",
                        "Préstamo finalizado", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
                if (op == JOptionPane.YES_OPTION) {
                    int id = cierre.prestamoDePago(idPago);
                    VisorReportePremiumV2.mostrar(
                            new ServicioV2.ReporteCancelacionCreditoV2().generar(id), false);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "El cobro fue confirmado, pero no se pudo consultar/imprimir el cierre: " + ex.getMessage(),
                    "Aviso de cierre", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ===============================================
    // IMPORTE
    // ===============================================

    private BigDecimal leerImporte() {

        String texto = txtImporte.getText()
                .trim()
                .replace("$", "")
                .replace(" ", "");

        if (texto.isEmpty()) {
            throw new NumberFormatException(
                    "Ingresá un importe.");
        }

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
                    + "y tener máximo dos decimales.");
        }

        return importe;
    }

    // ===============================================
    // REGISTRAR COBRO
    // ===============================================

    private void registrarCobro() {

        if (ocupado) {
            return;
        }
        if (!controlInicializado || cantidadSinResolver > 0 || referenciaPendiente != null) {
            aviso("Existen operaciones sin verificar o aún se está revisando el registro.\n"
                    + "Usá Verificar cobro antes de continuar.");
            return;
        }

        RegistroCuota cuota = cuotaSeleccionada();

        if (cuota == null) {
            aviso("Seleccioná una cuota.");
            return;
        }
        if (prestamoElegido() != cuota.idPrestamo) {
            aviso("Primero seleccioná el préstamo específico en el filtro.\n"
                    + "La vista general es únicamente de consulta.");
            return;
        }

        if (!"VIGENTE".equalsIgnoreCase(
                cuota.estadoPrestamo)) {

            aviso("El préstamo no está vigente.");
            return;
        }

        final BigDecimal importe;

        try {

            importe = leerImporte();

        } catch (NumberFormatException ex) {

            aviso(ex.getMessage());
            return;
        }

        try {
            var deuda = new CobranzaMixtaV2().simularCuota(cuota.idCuota, LocalDate.now());
            if (importe.compareTo(deuda.total) > 0) {
                aviso("El importe supera cuota + mora: " + moneda.format(deuda.total)); return;
            }
        } catch (Exception ex) { aviso("Error calculando mora: " + ex.getMessage()); return; }

        // Jamás repetir automáticamente un cobro incierto.
        if (referenciaPendiente != null) {
            aviso("Existe una operación pendiente de verificar.\n"
                    + "Referencia: " + referenciaPendiente
                    + "\nUsá el botón Verificar cobro.");
            return;
        }

        String preview;try{preview=new CobranzaMixtaV2().previsualizar(cuota.idPrestamo,cuota.idCuota,importe,LocalDate.now());}catch(Exception ex){aviso(ex.getMessage());return;}
        String mensaje =
                "¿Confirmás el cobro?\n\n"
                + "Cliente: " + cuota.cliente
                + "\nPréstamo: " + cuota.idPrestamo
                + "\nCuota: " + cuota.numero
                + "\nImporte: " + moneda.format(importe)+"\n"+preview+(cuota.vencimiento.isAfter(LocalDate.now())?"\nATENCIÓN: pago anticipado.":"");

        int confirmacion = JOptionPane.showConfirmDialog(
                this,
                mensaje,
                "Confirmar cobranza",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        final String referencia = "V2-RAPIDA-" + UUID.randomUUID();
        referenciaPendiente = referencia;
        cuotaPendiente = cuota.idCuota;
        importePendiente = importe;

        ocupado = true;
        actualizarBotones();

        lblMensaje.setText(
                "Registrando cobro...");

        new SwingWorker<Long, Void>() {

            @Override
            protected Long doInBackground()
                    throws Exception {

                CobroOperacionServiceV2 control = new CobroOperacionServiceV2();
                // La referencia se guarda ANTES de enviar el cobro.
                // Si falla el INSERT, nunca se intenta cobrar.
                control.registrarPendiente(cuota.idCuota, importe, referencia);
                long idPago = new CobranzaMixtaV2()
                        .cobrarCuota(cuota.idCuota, importe, referencia, LocalDate.now());
                // Una falla de verificación NO autoriza repetir el cobro.
                CobroOperacionServiceV2.Operacion verificada =
                        control.verificarYActualizar(referencia);
                if (!"CONFIRMADO".equals(verificada.getEstado())
                        || verificada.getIdPago() == null
                        || verificada.getIdPago().longValue() != idPago) {
                    throw new SQLException("El cobro requiere verificación. Referencia: " + referencia);
                }
                return idPago;
            }

            @Override
            protected void done() {

                ocupado = false;

                try {

                    long idPago = get();

                    limpiarOperacionPendiente();
                    cantidadSinResolver = 0;

                    int opcionImpresion = JOptionPane.showOptionDialog(
                            PanelCobranzaRapidaV2.this,
                            "COBRO REGISTRADO CORRECTAMENTE\n\n"
                            + "Cliente: " + cuota.cliente
                            + "\nCuota: " + cuota.numero
                            + "\nImporte: " + moneda.format(importe)
                            + "\nID de pago: " + idPago
                            + "\nReferencia: " + referencia
                            + "\n\n¿Querés ver e imprimir el comprobante?",
                            "Prestamin V2 · Cobro confirmado",
                            JOptionPane.DEFAULT_OPTION,
                            JOptionPane.INFORMATION_MESSAGE,
                            null,
                            new Object[]{"Imprimir comprobante", "Cerrar"},
                            "Imprimir comprobante");
                    if (opcionImpresion == 0) {
                        mostrarComprobantePago(idPago);
                    }

                    avisarFinalizacion(idPago);
                    prepararSiguienteCobro();

                } catch (Exception ex) {

                    Throwable causa = causaReal(ex);
                    JOptionPane.showMessageDialog(
                            PanelCobranzaRapidaV2.this,
                            "No se pudo confirmar el resultado del cobro.\n"
                            + "NO vuelvas a registrarlo.\n\n"
                            + "Referencia: " + referencia + "\n"
                            + "Detalle: " + causa.getMessage() + "\n\n"
                            + "Presioná Verificar cobro.",
                            "Operación pendiente de verificación",
                            JOptionPane.WARNING_MESSAGE);
                    lblMensaje.setText("OPERACIÓN SIN VERIFICAR: " + referencia);
                    recuperarOperacionesAlInicio();
                }
            }

        }.execute();
    }

    // ===============================================
    // VERIFICACIÓN SEGURA DE COBRO INCIERTO
    // ===============================================

    private void verificarCobroPendiente() {
        if (ocupado || referenciaPendiente == null) {
            return;
        }

        final String referencia = referenciaPendiente;
        final int idCuota = cuotaPendiente;
        final BigDecimal importe = importePendiente;

        ocupado = true;
        actualizarBotones();
        lblMensaje.setText("Verificando operación " + referencia + "...");

        new SwingWorker<ResultadoVerificacion, Void>() {
            @Override
            protected ResultadoVerificacion doInBackground() throws Exception {
                CobroOperacionServiceV2 control = new CobroOperacionServiceV2();
                CobroOperacionServiceV2.Operacion operacion =
                        control.verificarYActualizar(referencia);
                // El verificador existente distingue CONFIRMADO, ANULADO,
                // NO_ENCONTRADO e INCONSISTENTE.
                return new VerificacionCobroServiceV2()
                        .verificar(referencia, idCuota, importe);
            }

            @Override
            protected void done() {
                ocupado = false;
                try {
                    ResultadoVerificacion resultado = get();
                    EstadoVerificacion estado = resultado.getEstado();

                    if (estado == EstadoVerificacion.CONFIRMADO) {
                        limpiarOperacionPendiente();
                        cantidadSinResolver = Math.max(0, cantidadSinResolver - 1);
                        JOptionPane.showMessageDialog(
                                PanelCobranzaRapidaV2.this,
                                "COBRO CONFIRMADO EN MARIA DB\n\n"
                                + "ID de pago: " + resultado.getIdPago()
                                + "\nImporte: " + moneda.format(importe)
                                + "\nReferencia: " + referencia,
                                "Cobro verificado", JOptionPane.INFORMATION_MESSAGE);
                        prepararSiguienteCobro();
                        recuperarOperacionesAlInicio();
                        return;
                    }

                    if (estado == EstadoVerificacion.ANULADO) {
                        lblMensaje.setText("PAGO ANULADO: requiere revisión administrativa.");
                        JOptionPane.showMessageDialog(
                                PanelCobranzaRapidaV2.this,
                                "El pago existe pero fue ANULADO.\n"
                                + "La operación sigue en REVISAR.\n"
                                + "Referencia: " + referencia,
                                "Revisión necesaria", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    if (estado == EstadoVerificacion.NO_ENCONTRADO) {
                        lblMensaje.setText("REFERENCIA NO ENCONTRADA. "
                                + "No se liberó el cobro automáticamente.");
                        JOptionPane.showMessageDialog(
                                PanelCobranzaRapidaV2.this,
                                "No se encontró la referencia en la base consultada.\n"
                                + "El resultado original sigue siendo incierto.\n\n"
                                + "Referencia: " + referencia + "\n"
                                + "Solicitá revisión administrativa antes de\n"
                                + "registrar nuevamente ese dinero.",
                                "Revisión necesaria", JOptionPane.WARNING_MESSAGE);
                        var u=SeguridadV2.SesionV2.obtener();
                        if(u!=null&&u.administrador()&&JOptionPane.showConfirmDialog(PanelCobranzaRapidaV2.this,"¿Descartar la operación sin pago registrado? Solo después de verificar el efectivo y que no quede otro operador procesándola.","Administración",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
                            String motivo=JOptionPane.showInputDialog(PanelCobranzaRapidaV2.this,"Motivo documentado (mínimo 15 caracteres)");
                            if(motivo!=null){new CobroOperacionServiceV2().descartarSinPago(referencia,motivo);recuperarOperacionesAlInicio();}
                        }
                    } else {
                        lblMensaje.setText("INCONSISTENCIA. Requiere revisión administrativa.");
                        JOptionPane.showMessageDialog(
                                PanelCobranzaRapidaV2.this,
                                resultado.getDetalle() + "\nReferencia: " + referencia,
                                "Revisión necesaria", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    mostrarError(ex);
                    lblMensaje.setText("No se pudo verificar; la operación sigue bloqueada.");
                } finally {
                    actualizarBotones();
                }
            }
        }.execute();
    }

    private void limpiarOperacionPendiente() {
        referenciaPendiente = null;
        cuotaPendiente = -1;
        importePendiente = null;
    }

    // Consulta el pago ya confirmado. No registra ni modifica movimientos.
    private void mostrarComprobantePago(long idPago) {
        new SwingWorker<net.sf.jasperreports.engine.JasperPrint, Void>() {
            @Override
            protected net.sf.jasperreports.engine.JasperPrint doInBackground() throws Exception {
                return new ComprobantePagoServiceV2().preparar(idPago);
            }
            @Override
            protected void done() {
                try {
                    VisorReportePremiumV2.mostrar(get(), false);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PanelCobranzaRapidaV2.this,
                            "El pago fue confirmado, pero no se pudo abrir el comprobante.\n"
                            + "Podés reimprimirlo después usando el ID del pago.\nDetalle: "
                            + causaReal(ex).getMessage(),
                            "Error de impresión (el cobro sigue confirmado)",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void prepararSiguienteCobro() {
        txtImporte.setText("");
        tabla.clearSelection();
        cargarCuotas();
    }

    private Throwable causaReal(Exception ex) {
        if (ex instanceof ExecutionException && ex.getCause() != null) {
            return ex.getCause();
        }
        return ex;
    }

    // ===============================================
    // VER DETALLE DE CUOTA
    // ===============================================

    private void verDetalle() {

        if (ocupado) {
            return;
        }

        RegistroCuota cuota = cuotaSeleccionada();

        if (cuota == null) {
            aviso("Seleccioná una cuota.");
            return;
        }

        Window ventana =
                SwingUtilities.getWindowAncestor(this);

        DialogDetalleCuotaV2 dialogo =
                new DialogDetalleCuotaV2(
                        ventana, cuota.idCuota);

        dialogo.setVisible(true);

        cargarCuotas();
    }

    // ===============================================
    // COMPONENTES
    // ===============================================

    private JLabel etiqueta(
            String texto,
            int tamanio,
            Color color,
            boolean negrita) {

        JLabel label = new JLabel(texto);

        label.setFont(new Font(
                "Segoe UI",
                negrita ? Font.BOLD : Font.PLAIN,
                tamanio));

        label.setForeground(color);

        return label;
    }

    private JPanel tarjeta(
            String titulo, JLabel valor) {

        JPanel panel = new JPanel(
                new BorderLayout(0, 3));

        panel.setBackground(Color.WHITE);

        panel.setBorder(
                new EmptyBorder(6, 10, 6, 10));

        panel.add(
                etiqueta(titulo, 11, GRIS, true),
                BorderLayout.NORTH);

        panel.add(valor, BorderLayout.CENTER);

        return panel;
    }

    private JButton boton(
            String texto, Color color, int ancho) {

        JButton b = new BotonRedondeadoV2(texto, color);

        b.setFont(
                new Font("Segoe UI", Font.BOLD, 12));

        b.setBackground(color);
        b.setForeground(Color.WHITE);

        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);

        b.setPreferredSize(
                new Dimension(ancho, 32));

        b.setCursor(Cursor.getPredefinedCursor(
                Cursor.HAND_CURSOR));

        return b;
    }

    private void aviso(String texto) {

        JOptionPane.showMessageDialog(
                this,
                texto,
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
                "Error:\n" + causa.getMessage(),
                "Prestamin V2",
                JOptionPane.ERROR_MESSAGE);
    }

    // ===============================================
    // DATOS INTERNOS
    // ===============================================

    private static class RegistroCuota {

        int idCliente;
        int idCuota;
        int idPrestamo;
        int numero;

        String cliente;
        String dni;
        String estado;
        String estadoPrestamo;

        LocalDate vencimiento;

        BigDecimal importe;
        BigDecimal abonado;
        BigDecimal saldo,mora;
        String situacion,estadoMora,bien,error;
        boolean cobrable(){return "VIGENTE".equals(estadoPrestamo)&&mora!=null&&saldo.add(mora).signum()>0;}
    }

    // ===============================================
    // ENCABEZADO AZUL
    // ===============================================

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
                    new EmptyBorder(0, 8, 0, 8));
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

    // ===============================================
    // FILAS ALTERNADAS
    // ===============================================

    private static class FilaRenderer
            extends DefaultTableCellRenderer {

        FilaRenderer() {

            setOpaque(true);
            setBorder(
                    new EmptyBorder(0, 8, 0, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            super.getTableCellRendererComponent(
                    t, v, s, f, fila, columna);

            setBackground(
                    s
                    ? new Color(215, 232, 249)
                    : fila % 2 == 0
                        ? Color.WHITE
                        : new Color(247, 249, 252));

            setForeground(AZUL);

            return this;
        }
    }

    private class DineroRenderer extends FilaRenderer {

        DineroRenderer() {
            setHorizontalAlignment(RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            Object valor = v;

            if (v instanceof BigDecimal) {
                valor = moneda.format(v);
            }

            return super.getTableCellRendererComponent(
                    t, valor, s, f, fila, columna);
        }
    }

    private static class EstadoRenderer
            extends FilaRenderer {

        EstadoRenderer() {
            setHorizontalAlignment(CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean s,
                boolean f, int fila, int columna) {

            super.getTableCellRendererComponent(
                    t, v, s, f, fila, columna);

            setFont(new Font(
                    "Segoe UI", Font.BOLD, 12));

            if (!s) {

                String estado = String.valueOf(v);

                if ("PAGADA".equalsIgnoreCase(estado)) {
                    setForeground(VERDE);

                } else if ("PARCIAL".equalsIgnoreCase(
                        estado)) {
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
