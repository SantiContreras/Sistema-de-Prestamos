package Vistas;

import Modelo.Cliente;
import ModeloDao.ClienteDao;
import Vistas.componentes.BotonModerno;
import Vistas.componentes.CampoRedondeado;
import Vistas.componentes.PanelRedondeado;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/**
 * Diálogo moderno para buscar y seleccionar clientes.
 */
public class DialogoBuscarCliente extends JDialog {

    // =========================================================
    // COLORES
    // =========================================================
    private final Color COLOR_FONDO
            = new Color(245, 248, 252);

    private final Color COLOR_AZUL
            = new Color(18, 83, 170);

    private final Color COLOR_AZUL_HEADER
            = new Color(20, 82, 160);

    private final Color COLOR_AZUL_SELECCION
            = new Color(220, 237, 255);

    private final Color COLOR_TEXTO
            = new Color(35, 55, 80);

    private final Color COLOR_SECUNDARIO
            = new Color(100, 115, 135);

    private final Color COLOR_GRID
            = new Color(220, 225, 232);

    // =========================================================
    // DAO
    // =========================================================
    private final ClienteDao clienteDao
            = new ClienteDao();

    // =========================================================
    // COMPONENTES
    // =========================================================
    private CampoRedondeado txtBuscar;

    private JTable tablaClientes;

    private DefaultTableModel modelo;

    private TableRowSorter<DefaultTableModel> sorter;

    private JLabel lblCantidad;

    private BotonModerno btnSeleccionar;

    private BotonModerno btnCancelar;

    // =========================================================
    // CLIENTE SELECCIONADO
    // =========================================================
    private Cliente clienteSeleccionado = null;

    private String dniSeleccionado = "";

    private String nombreSeleccionado = "";

    private String telefonoSeleccionado = "";

    private String direccionSeleccionada = "";

    private String estadoSeleccionado = "";

    private List<Cliente> listaClientes = new ArrayList<>();

    // =========================================================
    // CONSTRUCTOR
    // =========================================================
    public DialogoBuscarCliente(Window parent) {

        super(
                parent,
                "Buscar Cliente",
                ModalityType.APPLICATION_MODAL
        );

        configurarDialogo();

        inicializarComponentes();

        construirInterfaz();

        configurarEventos();

        // Apenas se abre el diálogo,
        // carga los clientes desde MySQL.
        cargarClientes();

        setLocationRelativeTo(parent);
    }

    // =========================================================
    // CONFIGURAR DIÁLOGO
    // =========================================================
    private void configurarDialogo() {

        setSize(
                850,
                560
        );

        setMinimumSize(
                new Dimension(
                        720,
                        480
                )
        );

        setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
        );

        setResizable(true);

        getContentPane().setBackground(
                COLOR_FONDO
        );
    }

    // =========================================================
    // INICIALIZAR COMPONENTES
    // =========================================================
    private void inicializarComponentes() {

        // -----------------------------------------------------
        // BUSCADOR
        // -----------------------------------------------------
        txtBuscar
                = new CampoRedondeado(
                        "Buscar por nombre, apellido o DNI..."
                );

        txtBuscar.setPreferredSize(
                new Dimension(
                        500,
                        40
                )
        );

        // -----------------------------------------------------
        // MODELO DE LA TABLA
        // -----------------------------------------------------
        modelo
                = new DefaultTableModel(
                        new Object[]{
                            "ID",
                            "CLIENTE",
                            "TELEFONO",
                            "DIRECCION",
                            "DNI",
                            "ESTADO"
                        },
                        0
                ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column) {

                return false;
            }
        };

        tablaClientes
                = new JTable(modelo);

        // -----------------------------------------------------
        // SORTER PARA EL BUSCADOR
        // -----------------------------------------------------
        sorter
                = new TableRowSorter<>(
                        modelo
                );

        tablaClientes.setRowSorter(
                sorter
        );

        // -----------------------------------------------------
        // CONTADOR
        // -----------------------------------------------------
        lblCantidad
                = new JLabel(
                        "0 clientes encontrados"
                );

        lblCantidad.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        11
                )
        );

        lblCantidad.setForeground(
                COLOR_SECUNDARIO
        );

        // -----------------------------------------------------
        // BOTONES
        // -----------------------------------------------------
        btnSeleccionar
                = new BotonModerno(
                        "Seleccionar"
                );

        btnSeleccionar.estiloAzul();

        btnCancelar
                = new BotonModerno(
                        "Cancelar"
                );

        btnCancelar.estiloSecundario();
    }

    // =========================================================
    // CONSTRUIR INTERFAZ
    // =========================================================
    private void construirInterfaz() {

        JPanel principal
                = new JPanel(
                        new BorderLayout(
                                0,
                                12
                        )
                );

        principal.setBackground(
                COLOR_FONDO
        );

        principal.setBorder(
                new EmptyBorder(
                        18,
                        22,
                        18,
                        22
                )
        );

        principal.add(
                crearCabecera(),
                BorderLayout.NORTH
        );

        principal.add(
                crearPanelCentral(),
                BorderLayout.CENTER
        );

        principal.add(
                crearPanelInferior(),
                BorderLayout.SOUTH
        );

        setContentPane(
                principal
        );
    }

    // =========================================================
    // CABECERA
    // =========================================================
    private JPanel crearCabecera() {

        JPanel panel
                = new JPanel();

        panel.setOpaque(false);

        panel.setLayout(
                new BoxLayout(
                        panel,
                        BoxLayout.Y_AXIS
                )
        );

        JLabel titulo
                = new JLabel(
                        "BUSCAR CLIENTE"
                );

        titulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        22
                )
        );

        titulo.setForeground(
                COLOR_AZUL
        );

        JLabel subtitulo
                = new JLabel(
                        "Seleccione el cliente al que se asignará el préstamo"
                );

        subtitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        12
                )
        );

        subtitulo.setForeground(
                COLOR_SECUNDARIO
        );

        titulo.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        subtitulo.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        panel.add(
                titulo
        );

        panel.add(
                Box.createVerticalStrut(3)
        );

        panel.add(
                subtitulo
        );

        panel.add(
                Box.createVerticalStrut(8)
        );

        return panel;
    }

    // =========================================================
    // PANEL CENTRAL
    // =========================================================
    private JPanel crearPanelCentral() {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(
                                0,
                                12
                        ),
                        Color.WHITE,
                        18
                );

        tarjeta.setColorBorde(
                new Color(
                        213,
                        228,
                        244
                )
        );

        tarjeta.setBorder(
                new EmptyBorder(
                        15,
                        15,
                        15,
                        15
                )
        );

        // =====================================================
        // BUSCADOR
        // =====================================================
        JPanel panelBusqueda
                = new JPanel(
                        new BorderLayout(
                                10,
                                0
                        )
                );

        panelBusqueda.setOpaque(false);

        JLabel lblBuscar
                = new JLabel(
                        "Buscar:"
                );

        lblBuscar.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        lblBuscar.setForeground(
                COLOR_TEXTO
        );

        panelBusqueda.add(
                lblBuscar,
                BorderLayout.WEST
        );

        panelBusqueda.add(
                txtBuscar,
                BorderLayout.CENTER
        );

        // =====================================================
        // TABLA
        // =====================================================
        configurarTabla();

        JScrollPane scroll
                = new JScrollPane(
                        tablaClientes
                );

        scroll.setBorder(
                BorderFactory.createLineBorder(
                        COLOR_GRID,
                        1
                )
        );

        scroll.getViewport().setBackground(
                Color.WHITE
        );

        tarjeta.add(
                panelBusqueda,
                BorderLayout.NORTH
        );

        tarjeta.add(
                scroll,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // CONFIGURAR TABLA
    // =========================================================
    private void configurarTabla() {

        // -----------------------------------------------------
        // FUENTE
        // -----------------------------------------------------
        tablaClientes.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        12
                )
        );

        tablaClientes.setForeground(
                COLOR_TEXTO
        );

        tablaClientes.setBackground(
                Color.WHITE
        );

        // -----------------------------------------------------
        // ALTURA
        // -----------------------------------------------------
        tablaClientes.setRowHeight(
                32
        );

        // -----------------------------------------------------
        // GRID
        // -----------------------------------------------------
        tablaClientes.setShowGrid(
                true
        );

        tablaClientes.setShowHorizontalLines(
                true
        );

        tablaClientes.setShowVerticalLines(
                true
        );

        tablaClientes.setGridColor(
                COLOR_GRID
        );

        // -----------------------------------------------------
        // SELECCIÓN
        // -----------------------------------------------------
        tablaClientes.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        tablaClientes.setSelectionBackground(
                COLOR_AZUL_SELECCION
        );

        tablaClientes.setSelectionForeground(
                COLOR_AZUL
        );

        // -----------------------------------------------------
        // HEADER
        // -----------------------------------------------------
        JTableHeader header
                = tablaClientes.getTableHeader();

        header.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        header.setForeground(
                Color.WHITE
        );

        header.setBackground(
                COLOR_AZUL_HEADER
        );

        header.setPreferredSize(
                new Dimension(
                        header.getWidth(),
                        38
                )
        );

        header.setReorderingAllowed(
                false
        );

        // -----------------------------------------------------
        // RENDERER DEL HEADER
        // -----------------------------------------------------
        DefaultTableCellRenderer rendererHeader
                = new DefaultTableCellRenderer();

        rendererHeader.setBackground(
                COLOR_AZUL_HEADER
        );

        rendererHeader.setForeground(
                Color.WHITE
        );

        rendererHeader.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        rendererHeader.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        rendererHeader.setBorder(
                new EmptyBorder(
                        0,
                        10,
                        0,
                        5
                )
        );

        header.setDefaultRenderer(
                rendererHeader
        );

        // -----------------------------------------------------
        // RENDERER DE CELDAS
        // -----------------------------------------------------
        DefaultTableCellRenderer renderer
                = new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column) {

                Component componente
                        = super.getTableCellRendererComponent(
                                table,
                                value,
                                isSelected,
                                false,
                                row,
                                column
                        );

                if (isSelected) {

                    componente.setBackground(
                            COLOR_AZUL_SELECCION
                    );

                    componente.setForeground(
                            COLOR_AZUL
                    );

                } else {

                    componente.setBackground(
                            Color.WHITE
                    );

                    componente.setForeground(
                            COLOR_TEXTO
                    );
                }

                if (componente instanceof JLabel) {

                    ((JLabel) componente)
                            .setBorder(
                                    new EmptyBorder(
                                            0,
                                            10,
                                            0,
                                            5
                                    )
                            );
                }

                return componente;
            }
        };

        for (int i = 0;
                i < tablaClientes.getColumnCount();
                i++) {

            tablaClientes
                    .getColumnModel()
                    .getColumn(i)
                    .setCellRenderer(
                            renderer
                    );
        }

        // -----------------------------------------------------
        // ANCHO DE COLUMNAS
        // -----------------------------------------------------
        tablaClientes
                .getColumnModel()
                .getColumn(1)
                .setPreferredWidth(90);

        tablaClientes
                .getColumnModel()
                .getColumn(2)
                .setPreferredWidth(190);

        tablaClientes
                .getColumnModel()
                .getColumn(3)
                .setPreferredWidth(110);

        tablaClientes
                .getColumnModel()
                .getColumn(4)
                .setPreferredWidth(240);

        tablaClientes
                .getColumnModel()
                .getColumn(5)
                .setPreferredWidth(80);

        // -----------------------------------------------------
        // OCULTAR ID
        // -----------------------------------------------------
        tablaClientes
                .getColumnModel()
                .getColumn(0)
                .setMinWidth(0);

        tablaClientes
                .getColumnModel()
                .getColumn(0)
                .setMaxWidth(0);

        tablaClientes
                .getColumnModel()
                .getColumn(0)
                .setPreferredWidth(0);
    }

    // =========================================================
    // PANEL INFERIOR
    // =========================================================
    private JPanel crearPanelInferior() {

        JPanel panel
                = new JPanel(
                        new BorderLayout()
                );

        panel.setOpaque(false);

        // -----------------------------------------------------
        // CANTIDAD
        // -----------------------------------------------------
        panel.add(
                lblCantidad,
                BorderLayout.WEST
        );

        // -----------------------------------------------------
        // BOTONES
        // -----------------------------------------------------
        JPanel botones
                = new JPanel(
                        new FlowLayout(
                                FlowLayout.RIGHT,
                                8,
                                0
                        )
                );

        botones.setOpaque(false);

        btnCancelar.setPreferredSize(
                new Dimension(
                        115,
                        38
                )
        );

        btnSeleccionar.setPreferredSize(
                new Dimension(
                        135,
                        38
                )
        );

        botones.add(
                btnCancelar
        );

        botones.add(
                btnSeleccionar
        );

        panel.add(
                botones,
                BorderLayout.EAST
        );

        return panel;
    }

    // =========================================================
    // CARGAR CLIENTES DESDE MYSQL
    // =========================================================
   private void cargarClientes() {

    // Limpiamos la lista interna
    listaClientes.clear();

    // Obtenemos el modelo REAL que actualmente tiene la JTable
    DefaultTableModel modelo =
            (DefaultTableModel) tablaClientes.getModel();

    // Limpiamos las filas de la tabla
    modelo.setRowCount(0);

    // Traemos todos los clientes desde MySQL
    List<Cliente> clientes = clienteDao.Listar();

    for (Cliente cliente : clientes) {

        // Guardamos el objeto Cliente completo.
        // Esto es importante para después poder recuperarlo
        // cuando el usuario seleccione una fila.
        listaClientes.add(cliente);

        String nombreCompleto =
                valorSeguro(cliente.getNombre())
                + " "
                + valorSeguro(cliente.getApellido());

        modelo.addRow(new Object[]{
            valorSeguro(cliente.getDni()),
            nombreCompleto.trim(),
            valorSeguro(cliente.getTelefono()),
            valorSeguro(cliente.getDireccion()),
            valorSeguro(cliente.getEstado())
        });
    }

    actualizarCantidad();
}

    // =========================================================
    // EVENTOS
    // =========================================================
    private void configurarEventos() {

        // =====================================================
        // BUSCADOR EN TIEMPO REAL
        // =====================================================
        txtBuscar
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {

                    @Override
                    public void insertUpdate(
                            DocumentEvent e) {

                        filtrarTabla();
                    }

                    @Override
                    public void removeUpdate(
                            DocumentEvent e) {

                        filtrarTabla();
                    }

                    @Override
                    public void changedUpdate(
                            DocumentEvent e) {

                        filtrarTabla();
                    }
                });

        // =====================================================
        // BOTÓN SELECCIONAR
        // =====================================================
        btnSeleccionar.addActionListener(
                e -> seleccionarCliente()
        );

        // =====================================================
        // BOTÓN CANCELAR
        // =====================================================
        btnCancelar.addActionListener(
                e -> dispose()
        );

        // =====================================================
        // DOBLE CLICK
        // =====================================================
        tablaClientes.addMouseListener(
                new MouseAdapter() {

            @Override
            public void mouseClicked(
                    MouseEvent e) {

                if (e.getClickCount() == 2
                        && tablaClientes.getSelectedRow() != -1) {

                    seleccionarCliente();
                }
            }
        });

        // =====================================================
        // ENTER
        // =====================================================
        tablaClientes
                .getInputMap(
                        JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
                )
                .put(
                        KeyStroke.getKeyStroke(
                                KeyEvent.VK_ENTER,
                                0
                        ),
                        "seleccionarCliente"
                );

        tablaClientes
                .getActionMap()
                .put(
                        "seleccionarCliente",
                        new AbstractAction() {

                    @Override
                    public void actionPerformed(
                            ActionEvent e) {

                        seleccionarCliente();
                    }
                });

        // =====================================================
        // ESCAPE
        // =====================================================
        getRootPane()
                .registerKeyboardAction(
                        e -> dispose(),
                        KeyStroke.getKeyStroke(
                                KeyEvent.VK_ESCAPE,
                                0
                        ),
                        JComponent.WHEN_IN_FOCUSED_WINDOW
                );
    }

    // =========================================================
    // FILTRAR TABLA
    // =========================================================
    private void filtrarTabla() {

        String texto
                = txtBuscar
                        .getText()
                        .trim();

        // -----------------------------------------------------
        // SIN TEXTO = MOSTRAR TODOS
        // -----------------------------------------------------
        if (texto.isEmpty()) {

            sorter.setRowFilter(
                    null
            );

            actualizarCantidad();

            return;
        }

        // -----------------------------------------------------
        // FILTRAR
        // -----------------------------------------------------

        /*
         * (?i)
         *
         * Hace que no importe si el usuario escribe:
         *
         * juan
         * JUAN
         * Juan
         *
         * Pattern.quote evita problemas con caracteres
         * especiales.
         *
         * Columnas:
         *
         * 1 = DNI
         * 2 = Cliente
         * 3 = Teléfono
         * 4 = Dirección
         * 5 = Estado
         */
        sorter.setRowFilter(
                RowFilter.regexFilter(
                        "(?i)"
                        + Pattern.quote(texto),
                        1,
                        2,
                        3,
                        4,
                        5
                )
        );

        actualizarCantidad();
    }

    // =========================================================
    // ACTUALIZAR CANTIDAD
    // =========================================================
    private void actualizarCantidad() {

        int cantidad
                = tablaClientes.getRowCount();

        if (cantidad == 1) {

            lblCantidad.setText(
                    "1 cliente encontrado"
            );

        } else {

            lblCantidad.setText(
                    cantidad
                    + " clientes encontrados"
            );
        }
    }

    // =========================================================
    // SELECCIONAR CLIENTE
    // =========================================================
   private void seleccionarCliente() {

    int filaVista =
            tablaClientes.getSelectedRow();

    if (filaVista == -1) {

        JOptionPane.showMessageDialog(
                this,
                "Seleccione un cliente de la tabla.",
                "Buscar Cliente",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    // Como la tabla puede estar filtrada,
    // convertimos la fila visible a la fila real.
    int filaModelo =
            tablaClientes.convertRowIndexToModel(
                    filaVista
            );

    if (filaModelo < 0
            || filaModelo >= listaClientes.size()) {

        JOptionPane.showMessageDialog(
                this,
                "No se pudo obtener el cliente seleccionado.",
                "Error",
                JOptionPane.ERROR_MESSAGE
        );

        return;
    }

    // Recuperamos TODO el objeto Cliente
    clienteSeleccionado =
            listaClientes.get(filaModelo);

    dispose();
}

    // =========================================================
    // VALOR SEGURO
    // =========================================================
    private String valorSeguro(
            Object valor) {

        if (valor == null) {

            return "";
        }

        return valor.toString();
    }

    // =========================================================
    // GETTERS
    // =========================================================
    public Cliente getClienteSeleccionado() {
        return clienteSeleccionado;
    }

    


   
}
