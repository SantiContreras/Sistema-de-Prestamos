package Vistas;

import Modelo.Cliente;
import Modelo.Cuota;
import Modelo.CuotaPrestamoDiferenciado;
import Modelo.Prestamo;
import Modelo.SaldoCliente;
import ModeloDao.CuotaDao;
import ModeloDao.PrestamoDao;
import ModeloDao.SaldoDao;
import Vistas.componentes.BotonModerno;
import Vistas.componentes.CampoRedondeado;
import Vistas.componentes.PanelRedondeado;

import java.awt.*;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.view.JasperViewer;

/**
 * Pantalla para generar préstamos con tasa personalizada.
 *
 * Primera etapa: INTERFAZ GRÁFICA.
 *
 * La lógica de clientes, préstamos, cuotas y base de datos se agregará
 * posteriormente.
 */
public class PrestamoDiferenciado extends javax.swing.JInternalFrame {

    //=========================================================
    //================= VARIABLES DE LAS OTRAS CLASES RELACIONADAS=======
    //========================================================
    private final PrestamoDao prestamoDao = new PrestamoDao();
    private final CuotaDao cuotaDao = new CuotaDao();
    private final SaldoDao saldoDao = new SaldoDao();

    private final Prestamo prestamo = new Prestamo();
    // =========================================================
    // COLORES GENERALES
    // =========================================================
    private final Color COLOR_FONDO
            = new Color(244, 248, 253);

    private final Color COLOR_AZUL
            = new Color(18, 83, 170);

    private final Color COLOR_AZUL_CLARO
            = new Color(235, 245, 255);

    private final Color COLOR_TEXTO
            = new Color(30, 55, 90);

    private final Color COLOR_TEXTO_SECUNDARIO
            = new Color(95, 115, 140);

    private final Color COLOR_VERDE
            = new Color(16, 150, 95);

    private final Color COLOR_ROJO
            = new Color(220, 50, 65);

    // =========================================================
    // COMPONENTES - CLIENTE
    // =========================================================
    private CampoRedondeado txtCliente;
    private CampoRedondeado txtTelefono;
    private CampoRedondeado txtDireccion;
    private int idClienteSeleccionado = 0;
    private JLabel lblEstado;
    private com.toedter.calendar.JDateChooser fechaPrimerPago;

    private Cliente clienteSeleccionado = null;

    private BotonModerno btnBuscarCliente;
    private CampoRedondeado txtDni;

    private JLabel lblEstadoCliente;

    // =========================================================
    // COMPONENTES - CLIENTE
    // =========================================================
    private JTable tablaDetalleCuotas;
    private DefaultTableModel modeloDetalleCuotas;

    private JLabel lblDetalleCapital;
    private JLabel lblDetalleInteres;
    private JLabel lblDetalleTotal;
    private JLabel lblDetalleCantidad;

    // =========================================================
    // COMPONENTES - PRÉSTAMO
    // =========================================================
    private CampoRedondeado txtMonto;
    private CampoRedondeado txtTasa;
    private double montoPrestado = 0;
    private double porcentajeInteres = 0;
    private double factorInteres = 0;
    private double montoInteres = 0;
    private double totalPagar = 0;
    private double montoCuota = 0;

    private int cantidadCuotas = 0;
    private String formaPago = "";

    private JComboBox<String> cboFormaPago;
    private JComboBox<String> cboCantidadCuotas;

    private BotonModerno btnCalcular;

    // =========================================================
    // CABECERA
    // =========================================================
    private JLabel lblNumeroPrestamo;
    private JLabel lblFecha;

    // =========================================================
    // RESUMEN
    // =========================================================
    private JLabel lblCapital;
    private JLabel lblInteres;
    private JLabel lblTotal;
    private JLabel lblValorCuota;
    private JLabel lblCantidadResultado;

    // =========================================================
    // OBSERVACIONES
    // =========================================================
    private JTextArea txtObservaciones;

    // =========================================================
    // BOTONES INFERIORES
    // =========================================================
    private BotonModerno btnLimpiar;
    private BotonModerno btnGenerarPrestamo;
    private BotonModerno btnCancelar;

    // =========================================================
    // TABS
    // =========================================================
    private JTabbedPane tabs;

    // =========================================================
    // CONSTRUCTOR
    // =========================================================
    public PrestamoDiferenciado() {

        super(
                "Préstamo Diferenciado",
                true,
                true,
                true,
                true
        );

        configurarVentana();
        inicializarComponentes();
        construirInterfaz();
        cargarDatosIniciales();
        configurarEventosBasicos();
        actualizarNumeroPrestamo();
         // SOLO PARA CREAR EL .JASPER
        // compilarReportePrestamoDiferenciado();
    }
    
    //========================================================
    //==== metodo temporal para crear el archivo jasper ==================
    //========================================================
    private void compilarReportePrestamoDiferenciado() {

    try {

        String rutaProyecto = System.getProperty("user.dir");

        String rutaJrxml
                = rutaProyecto
                + "\\src\\Reportes\\PrestamoDiferenciado.jrxml";

        String rutaJasper
                = rutaProyecto
                + "\\src\\Reportes\\PrestamoDiferenciado.jasper";

        JasperCompileManager.compileReportToFile(
                rutaJrxml,
                rutaJasper
        );

        JOptionPane.showMessageDialog(
                this,
                "REPORTE COMPILADO CORRECTAMENTE.\n\n"
                + "Se creó:\n"
                + rutaJasper,
                "Jasper",
                JOptionPane.INFORMATION_MESSAGE
        );

    } catch (Exception e) {

        e.printStackTrace();

        JOptionPane.showMessageDialog(
                this,
                "ERROR AL COMPILAR EL REPORTE.\n\n"
                + e.getMessage(),
                "Jasper",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
    
    //=========================================================
    // CREAMOS LOS DATOS PARA LAS CUOTAS PARA IMPRIMIR EN JASPER
    //=========================================================
    
    private List<CuotaPrestamoDiferenciado> crearListaCuotasImpresion() {

    List<CuotaPrestamoDiferenciado> lista
            = new ArrayList<>();

    for (int fila = 0;
            fila < modeloDetalleCuotas.getRowCount();
            fila++) {

        CuotaPrestamoDiferenciado cuota
                = new CuotaPrestamoDiferenciado();

        cuota.setNumero(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 0)
                )
        );

        cuota.setVencimiento(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 1)
                )
        );

        cuota.setCapital(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 2)
                )
        );

        cuota.setInteres(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 3)
                )
        );

        cuota.setImporteCuota(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 4)
                )
        );

        cuota.setSaldo(
                String.valueOf(
                        modeloDetalleCuotas.getValueAt(fila, 5)
                )
        );

        lista.add(cuota);
    }

    return lista;
}
    
    //==========================================================
    //====== METODO QUE VA SOBRE EL BOTON IMPRIMIR 
    //==========================================================
    private void imprimirPrestamoDiferenciado(
        int numeroPrestamoGenerado) {

    // =====================================================
    // VALIDACIONES
    // =====================================================

    if (clienteSeleccionado == null) {

        JOptionPane.showMessageDialog(
                this,
                "No hay un cliente seleccionado.",
                "Imprimir préstamo",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    if (modeloDetalleCuotas == null
            || modeloDetalleCuotas.getRowCount() == 0) {

        JOptionPane.showMessageDialog(
                this,
                "No existe un detalle de cuotas para imprimir.",
                "Imprimir préstamo",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    try {

        // =================================================
        // LISTA DE CUOTAS
        // =================================================

        List<CuotaPrestamoDiferenciado> listaCuotas
                = crearListaCuotasImpresion();

        JRBeanCollectionDataSource dataSource
                = new JRBeanCollectionDataSource(listaCuotas);

        // =================================================
        // PARÁMETROS DEL REPORTE
        // =================================================

        Map parametros = new HashMap();

        // ---------------------------------------------
        // DATOS GENERALES
        // ---------------------------------------------

        parametros.put(
                "numeroPrestamo",
                String.format(
                        "%06d",
                        numeroPrestamoGenerado
                )
        );

        parametros.put(
                "fechaPrestamo",
                new SimpleDateFormat(
                        "dd/MM/yyyy"
                ).format(new java.util.Date())
        );

        // ---------------------------------------------
        // CLIENTE
        // ---------------------------------------------

        parametros.put(
                "dni",
                txtDni.getText()
        );

        parametros.put(
                "cliente",
                txtCliente.getText()
        );

        parametros.put(
                "telefono",
                txtTelefono.getText()
        );

        parametros.put(
                "direccion",
                txtDireccion.getText()
        );

        // ---------------------------------------------
        // PRÉSTAMO
        // ---------------------------------------------

        parametros.put(
                "capital",
                formatearDinero(montoPrestado)
        );

        parametros.put(
                "porcentajeInteres",
                formatearPorcentaje(
                        porcentajeInteres
                )
        );

        parametros.put(
                "montoInteres",
                formatearDinero(
                        montoInteres
                )
        );

        parametros.put(
                "totalPagar",
                formatearDinero(
                        totalPagar
                )
        );

        parametros.put(
                "formaPago",
                formaPago
        );

        parametros.put(
                "cantidadCuotas",
                String.valueOf(
                        cantidadCuotas
                )
        );

        parametros.put(
                "valorCuota",
                formatearDinero(
                        montoCuota
                )
        );

        // ---------------------------------------------
        // PRIMER VENCIMIENTO
        // ---------------------------------------------

        String primerVencimiento = "";

        if (fechaPrimerPago != null
                && fechaPrimerPago.getDate() != null) {

            primerVencimiento
                    = new SimpleDateFormat(
                            "dd/MM/yyyy"
                    ).format(
                            fechaPrimerPago.getDate()
                    );
        }

        parametros.put(
                "primerVencimiento",
                primerVencimiento
        );

        // ---------------------------------------------
        // OBSERVACIONES
        // ---------------------------------------------

        String observaciones = "";

        if (txtObservaciones != null) {

            observaciones
                    = txtObservaciones.getText();
        }

        parametros.put(
                "observaciones",
                observaciones
        );

        // =================================================
        // LOGO
        // =================================================

        InputStream logo
                = getClass().getResourceAsStream(
                        "/Iconos/Prestamin2.png"
                );

        parametros.put(
                "logo",
                logo
        );

        // =================================================
        // CARGAR REPORTE
        // =================================================

        InputStream archivoJasper
                = getClass().getResourceAsStream(
                        "/Reportes/PrestamoDiferenciado.jasper"
                );

        if (archivoJasper == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "No se encontró el reporte:\n"
                    + "/Reportes/PrestamoDiferenciado.jasper",
                    "Reporte no encontrado",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        JasperReport reporte
                = (JasperReport) JRLoader.loadObject(
                        archivoJasper
                );

        // =================================================
        // GENERAR
        // =================================================

        JasperPrint print
                = JasperFillManager.fillReport(
                        reporte,
                        parametros,
                        dataSource
                );

        // =================================================
        // VISUALIZAR
        // =================================================

        JasperViewer.viewReport(
                print,
                false
        );

    } catch (Exception e) {

        e.printStackTrace();

        JOptionPane.showMessageDialog(
                this,
                "No se pudo generar el comprobante.\n\n"
                + e.getMessage(),
                "Error de impresión",
                JOptionPane.ERROR_MESSAGE
        );
    }
}

    private String valorSeguro(Object valor) {

        if (valor == null) {
            return "";
        }

        return valor.toString();
    }

    private void calcularPrestamo() {

        // ---------------------------------------------------------
        // 1. VALIDAR CLIENTE
        // ---------------------------------------------------------
        if (clienteSeleccionado == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Primero debe seleccionar un cliente.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        // ---------------------------------------------------------
        // 2. VALIDAR MONTO
        // ---------------------------------------------------------
        String textoMonto = txtMonto.getText().trim();

        if (textoMonto.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ingrese el monto a prestar.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtMonto.requestFocus();
            return;
        }

        // Permitimos que escriba:
        // 100000
        // 100000,50
        textoMonto = textoMonto.replace(",", ".");

        try {

            montoPrestado = Double.parseDouble(textoMonto);

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "El monto ingresado no es válido.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtMonto.requestFocus();
            return;
        }

        if (montoPrestado <= 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "El monto debe ser mayor a cero.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtMonto.requestFocus();
            return;
        }

        // ---------------------------------------------------------
        // 3. VALIDAR FORMA DE PAGO
        // ---------------------------------------------------------
        if (cboFormaPago.getSelectedItem() == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione la forma de pago.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        formaPago = cboFormaPago
                .getSelectedItem()
                .toString()
                .trim()
                .toLowerCase();

        if (!formaPago.equals("semanal")
                && !formaPago.equals("mensual")) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione una forma de pago válida.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        // ---------------------------------------------------------
        // 4. VALIDAR CANTIDAD DE CUOTAS
        // ---------------------------------------------------------
        if (cboCantidadCuotas.getSelectedItem() == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione la cantidad de cuotas.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        try {

            cantidadCuotas = Integer.parseInt(
                    cboCantidadCuotas
                            .getSelectedItem()
                            .toString()
                            .trim()
            );

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "La cantidad de cuotas no es válida.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        if (cantidadCuotas <= 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "La cantidad de cuotas debe ser mayor a cero.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        // ---------------------------------------------------------
        // 5. VALIDAR TASA PERSONALIZADA
        // ---------------------------------------------------------
        String textoTasa = txtTasa.getText().trim();

        if (textoTasa.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ingrese la tasa de interés personalizada.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtTasa.requestFocus();
            return;
        }

        textoTasa = textoTasa
                .replace("%", "")
                .replace(",", ".")
                .trim();

        try {

            porcentajeInteres = Double.parseDouble(textoTasa);

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "La tasa de interés ingresada no es válida.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtTasa.requestFocus();
            return;
        }

        if (porcentajeInteres < 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "La tasa de interés no puede ser negativa.",
                    "Préstamo Diferenciado",
                    JOptionPane.WARNING_MESSAGE
            );

            txtTasa.requestFocus();
            return;
        }

        // ---------------------------------------------------------
        // 6. CALCULAR FACTOR DE INTERÉS
        // ---------------------------------------------------------
        //
        // Ejemplo:
        //
        // 30 % = 1.30
        // 45 % = 1.45
        // 60 % = 1.60
        //
        // Este es el formato que utiliza actualmente
        // la columna intereses de la tabla prestamo.
        //
        factorInteres = 1 + (porcentajeInteres / 100.0);

        // ---------------------------------------------------------
        // 7. CALCULAR INTERÉS EN PESOS
        // ---------------------------------------------------------
        montoInteres
                = montoPrestado
                * (porcentajeInteres / 100.0);

        // ---------------------------------------------------------
        // 8. CALCULAR TOTAL A PAGAR
        // ---------------------------------------------------------
        totalPagar
                = montoPrestado
                + montoInteres;

        // También equivaldría a:
        //
        // totalPagar = montoPrestado * factorInteres;
        // ---------------------------------------------------------
        // 9. CALCULAR VALOR DE CUOTA
        // ---------------------------------------------------------
        montoCuota
                = totalPagar
                / cantidadCuotas;

        // ---------------------------------------------------------
        // 10. REDONDEAR A DOS DECIMALES
        // ---------------------------------------------------------
        montoPrestado
                = redondearDosDecimales(montoPrestado);

        montoInteres
                = redondearDosDecimales(montoInteres);

        totalPagar
                = redondearDosDecimales(totalPagar);

        montoCuota
                = redondearDosDecimales(montoCuota);

        factorInteres
                = redondearDosDecimales(factorInteres);

        // ---------------------------------------------------------
        // 11. MOSTRAR RESULTADOS
        // ---------------------------------------------------------
        actualizarResumenPrestamo();

        // ---------------------------------------------------------
        // 12. GENERAR CRONOGRAMA VISUAL
        // ---------------------------------------------------------
        generarCronogramaCuotas();
    }

    private void generarCronogramaCuotas() {

        // =====================================================
        // LIMPIAR TABLA
        // =====================================================
        modeloDetalleCuotas.setRowCount(0);

        // =====================================================
        // VALIDACIONES
        // =====================================================
        if (cantidadCuotas <= 0) {
            return;
        }

        if (totalPagar <= 0) {
            return;
        }

        if (fechaPrimerPago == null
                || fechaPrimerPago.getDate() == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Debe seleccionar la fecha del primer pago.",
                    "Fecha requerida",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        // =====================================================
        // FECHA DE LA PRIMERA CUOTA
        // =====================================================
        Calendar fechaCuota = Calendar.getInstance();

        fechaCuota.setTime(
                fechaPrimerPago.getDate()
        );

        // Dejamos solamente la fecha
        fechaCuota.set(Calendar.HOUR_OF_DAY, 0);
        fechaCuota.set(Calendar.MINUTE, 0);
        fechaCuota.set(Calendar.SECOND, 0);
        fechaCuota.set(Calendar.MILLISECOND, 0);

        SimpleDateFormat formatoFecha
                = new SimpleDateFormat("dd/MM/yyyy");

        // =====================================================
        // SALDO INICIAL
        // =====================================================
        double saldo = totalPagar;

        // Capital correspondiente a cada cuota
        double capitalCuota
                = redondearDosDecimales(
                        montoPrestado / cantidadCuotas
                );

        // =====================================================
        // GENERAR CUOTAS
        // =====================================================
        for (int i = 1; i <= cantidadCuotas; i++) {

            double importeCuota;

            // -------------------------------------------------
            // AJUSTE DE LA ÚLTIMA CUOTA
            // -------------------------------------------------
            // Esto evita diferencias de centavos por redondeo.
            if (i == cantidadCuotas) {

                importeCuota
                        = redondearDosDecimales(saldo);

            } else {

                importeCuota = montoCuota;
            }

            // -------------------------------------------------
            // INTERÉS DE LA CUOTA
            // -------------------------------------------------
            double interesCuota
                    = redondearDosDecimales(
                            importeCuota - capitalCuota
                    );

            // -------------------------------------------------
            // ACTUALIZAR SALDO
            // -------------------------------------------------
            saldo
                    = redondearDosDecimales(
                            saldo - importeCuota
                    );

            if (saldo < 0.01) {
                saldo = 0;
            }

            // -------------------------------------------------
            // AGREGAR CUOTA A LA TABLA
            // -------------------------------------------------
            modeloDetalleCuotas.addRow(
                    new Object[]{
                        i,
                        formatoFecha.format(
                                fechaCuota.getTime()
                        ),
                        formatearDinero(capitalCuota),
                        formatearDinero(interesCuota),
                        formatearDinero(importeCuota),
                        formatearDinero(saldo)
                    }
            );

            // -------------------------------------------------
            // CALCULAR FECHA DE LA SIGUIENTE CUOTA
            // -------------------------------------------------
            if (i < cantidadCuotas) {

                if ("semanal".equalsIgnoreCase(formaPago)) {

                    fechaCuota.add(
                            Calendar.DAY_OF_MONTH,
                            7
                    );

                } else if ("mensual".equalsIgnoreCase(formaPago)) {

                    fechaCuota.add(
                            Calendar.MONTH,
                            1
                    );
                }
            }
        }
    }

    //============================================================================
    //=============================== METODO PARA CALCULAR PRESTAMO =================
    //============================================================================
   private void generarPrestamoDiferenciado() {

    // =========================================================
    // 1. VALIDAR CLIENTE
    // =========================================================
    if (clienteSeleccionado == null) {

        JOptionPane.showMessageDialog(
                this,
                "Debe seleccionar un cliente antes de generar el préstamo.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    // =========================================================
    // 2. VALIDAR QUE EL PRÉSTAMO ESTÉ CALCULADO
    // =========================================================
    if (montoPrestado <= 0
            || porcentajeInteres < 0
            || factorInteres <= 0
            || totalPagar <= 0
            || montoCuota <= 0
            || cantidadCuotas <= 0) {

        JOptionPane.showMessageDialog(
                this,
                "Primero debe calcular correctamente el préstamo.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    // =========================================================
    // 3. VALIDAR FORMA DE PAGO
    // =========================================================
    if (formaPago == null
            || formaPago.trim().isEmpty()) {

        JOptionPane.showMessageDialog(
                this,
                "Debe seleccionar una forma de pago.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    // =========================================================
    // 4. VALIDAR FECHA DEL PRIMER PAGO
    // =========================================================
    if (fechaPrimerPago == null
            || fechaPrimerPago.getDate() == null) {

        JOptionPane.showMessageDialog(
                this,
                "Debe seleccionar la fecha del primer pago.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    // =========================================================
    // 5. VALIDAR CRONOGRAMA
    // =========================================================
    if (modeloDetalleCuotas == null
            || modeloDetalleCuotas.getRowCount() == 0) {

        JOptionPane.showMessageDialog(
                this,
                "No existe un cronograma de cuotas.\n"
                + "Primero calcule el préstamo.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    if (modeloDetalleCuotas.getRowCount() != cantidadCuotas) {

        JOptionPane.showMessageDialog(
                this,
                "La cantidad de cuotas del cronograma no coincide\n"
                + "con la cantidad seleccionada.\n\n"
                + "Vuelva a calcular el préstamo.",
                "Préstamo Diferenciado",
                JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    try {

        // =====================================================
        // 6. ID CLIENTE
        // =====================================================
        int idCliente
                = clienteSeleccionado.getId();

        // =====================================================
        // 7. VERIFICAR QUE NO TENGA OTRO PRÉSTAMO VIGENTE
        // =====================================================
        boolean tienePrestamoVigente
                = prestamoDao.tienePrestamoVigente(
                        idCliente
                );

        if (tienePrestamoVigente) {

            JOptionPane.showMessageDialog(
                    this,
                    "El cliente ya posee un préstamo vigente.\n\n"
                    + "No se puede generar otro préstamo hasta cancelar "
                    + "el préstamo actual.",
                    "Cliente con préstamo vigente",
                    JOptionPane.WARNING_MESSAGE
            );

            actualizarEstadoCliente();

            return;
        }

        // =====================================================
        // 8. CONFIRMAR GENERACIÓN
        // =====================================================
        int confirmar
                = JOptionPane.showConfirmDialog(
                        this,
                        "¿Desea generar el préstamo diferenciado?\n\n"
                        + "Cliente: " + txtCliente.getText() + "\n"
                        + "DNI: " + txtDni.getText() + "\n"
                        + "Capital: " + formatearDinero(montoPrestado) + "\n"
                        + "Interés: " + formatearPorcentaje(porcentajeInteres) + "\n"
                        + "Total: " + formatearDinero(totalPagar) + "\n"
                        + "Forma de pago: " + formaPago + "\n"
                        + "Cuotas: " + cantidadCuotas + "\n"
                        + "Valor cuota: " + formatearDinero(montoCuota),
                        "Confirmar Préstamo",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );

        if (confirmar != JOptionPane.YES_OPTION) {
            return;
        }

        // =====================================================
        // 9. OBTENER NÚMERO DEL NUEVO PRÉSTAMO
        // =====================================================
        String ultimaSerie
                = prestamoDao.GenerarSerie();

        int idNuevoPrestamo;

        if (ultimaSerie == null
                || ultimaSerie.trim().isEmpty()) {

            idNuevoPrestamo = 1;

        } else {

            idNuevoPrestamo
                    = Integer.parseInt(
                            ultimaSerie
                    ) + 1;
        }

        // =====================================================
        // 10. FECHA DE CREACIÓN DEL PRÉSTAMO
        // =====================================================
        java.sql.Date fechaInicio
                = new java.sql.Date(
                        System.currentTimeMillis()
                );

        // =====================================================
        // 11. PREPARAR OBJETO PRESTAMO
        // =====================================================
        prestamo.setId_cliente(
                idCliente
        );

        prestamo.setFecha_inicio(
                fechaInicio
        );

        prestamo.setMontoprestado(
                montoPrestado
        );

        prestamo.setTotalpagar(
                totalPagar
        );
        
        prestamo.setTipoPrestamo("DIFERENCIADO");

        /*
         * IMPORTANTE:
         *
         * En Prestamin el campo intereses guarda el FACTOR.
         *
         * 30 % -> 1.30
         * 50 % -> 1.50
         * 80 % -> 1.80
         */
        prestamo.setIntereses(
                factorInteres
        );

        prestamo.setCantidadcuotas(
                cantidadCuotas
        );

        prestamo.setEstado(
                "vigente"
        );

        prestamo.setFormapago(
                formaPago
        );

        // =====================================================
        // 12. GUARDAR PRÉSTAMO
        // =====================================================
        int resultadoPrestamo
                = prestamoDao.GuardarPrestamo(
                        prestamo
                );

        if (resultadoPrestamo <= 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo guardar el préstamo.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        // =====================================================
        // 13. BUSCAR SALDO DEL CLIENTE
        // =====================================================
        SaldoCliente saldoCliente
                = saldoDao.BuscarSaldo(
                        idCliente
                );

        // =====================================================
        // 14. CREAR O ACTUALIZAR SALDO
        // =====================================================
        if (saldoCliente == null
                || saldoCliente.getIdcliente() != idCliente) {

            SaldoCliente saldoNuevo
                    = new SaldoCliente();

            saldoNuevo.setIdcliente(
                    idCliente
            );

            saldoNuevo.setSalgodeudor(
                    totalPagar
            );

            saldoNuevo.setSaldoacreedor(
                    0
            );

            saldoNuevo.setSaldomoroso(
                    0
            );

            int resultadoSaldo
                    = saldoDao.InsertarSaldoCliente(
                            saldoNuevo
                    );

            if (resultadoSaldo <= 0) {

                throw new Exception(
                        "El préstamo fue guardado, pero no se pudo "
                        + "crear el saldo del cliente."
                );
            }

        } else {

            int resultadoSaldo
                    = saldoDao.ActualizarSaldo(
                            totalPagar,
                            0,
                            0,
                            idCliente
                    );

            if (resultadoSaldo <= 0) {

                throw new Exception(
                        "El préstamo fue guardado, pero no se pudo "
                        + "actualizar el saldo del cliente."
                );
            }
        }

        // =====================================================
        // 15. FORMATO DE FECHA
        // =====================================================
        SimpleDateFormat formatoFecha
                = new SimpleDateFormat(
                        "dd/MM/yyyy"
                );

        formatoFecha.setLenient(
                false
        );

        // =====================================================
        // 16. LISTA QUE ENVIAREMOS AL JASPER
        // =====================================================
        List<Map<String, ?>> listaCuotasReporte
                = new ArrayList<Map<String, ?>>();

        // =====================================================
        // 17. RECORRER Y GUARDAR TODAS LAS CUOTAS
        // =====================================================
        for (int i = 0;
                i < modeloDetalleCuotas.getRowCount();
                i++) {

            // -------------------------------------------------
            // NÚMERO DE CUOTA
            // -------------------------------------------------
            int numeroCuota
                    = Integer.parseInt(
                            modeloDetalleCuotas
                                    .getValueAt(i, 0)
                                    .toString()
                    );

            // -------------------------------------------------
            // FECHA DE VENCIMIENTO
            // -------------------------------------------------
            String fechaTexto
                    = modeloDetalleCuotas
                            .getValueAt(i, 1)
                            .toString();

            java.util.Date fechaUtil
                    = formatoFecha.parse(
                            fechaTexto
                    );

            java.sql.Date fechaPago
                    = new java.sql.Date(
                            fechaUtil.getTime()
                    );

            // -------------------------------------------------
            // IMPORTE REAL DE ESTA CUOTA
            // -------------------------------------------------
            double importeCuota;

            if (i == cantidadCuotas - 1) {

                /*
                 * Ajustamos la última cuota para evitar
                 * diferencias de centavos por redondeo.
                 */
                double totalCuotasAnteriores
                        = redondearDosDecimales(
                                montoCuota
                                * (cantidadCuotas - 1)
                        );

                importeCuota
                        = redondearDosDecimales(
                                totalPagar
                                - totalCuotasAnteriores
                        );

            } else {

                importeCuota
                        = montoCuota;
            }

            // -------------------------------------------------
            // CREAR CUOTA
            // -------------------------------------------------
            Cuota cuotaNueva
                    = new Cuota();

            cuotaNueva.setIdprestamo(
                    idNuevoPrestamo
            );

            cuotaNueva.setMonto(
                    importeCuota
            );

            cuotaNueva.setFechapago(
                    fechaPago
            );

            cuotaNueva.setEstadocuota(
                    "PENDIENTE"
            );

            cuotaNueva.setNumero_cuota(
                    numeroCuota
            );

            // -------------------------------------------------
            // GUARDAR CUOTA EN BD
            // -------------------------------------------------
            int resultadoCuota
                    = cuotaDao.GuardarCuota(
                            cuotaNueva
                    );

            if (resultadoCuota <= 0) {

                throw new Exception(
                        "No se pudo guardar la cuota N.º "
                        + numeroCuota
                );
            }

            // =================================================
            // 18. PREPARAR LA MISMA FILA PARA JASPER
            // =================================================
            Map<String, Object> filaReporte
                    = new HashMap<String, Object>();

            filaReporte.put(
                    "numero",
                    String.valueOf(
                            numeroCuota
                    )
            );

            filaReporte.put(
                    "vencimiento",
                    fechaTexto
            );

            filaReporte.put(
                    "capital",
                    String.valueOf(
                            modeloDetalleCuotas
                                    .getValueAt(i, 2)
                    )
            );

            filaReporte.put(
                    "interes",
                    String.valueOf(
                            modeloDetalleCuotas
                                    .getValueAt(i, 3)
                    )
            );

            filaReporte.put(
                    "importeCuota",
                    String.valueOf(
                            modeloDetalleCuotas
                                    .getValueAt(i, 4)
                    )
            );

            filaReporte.put(
                    "saldo",
                    String.valueOf(
                            modeloDetalleCuotas
                                    .getValueAt(i, 5)
                    )
            );

            listaCuotasReporte.add(
                    filaReporte
            );
        }

        // =====================================================
        // 19. MENSAJE DE ÉXITO
        // =====================================================
        JOptionPane.showMessageDialog(
                this,
                "PRÉSTAMO DIFERENCIADO GENERADO CORRECTAMENTE.\n\n"
                + "Préstamo N.º: "
                + String.format("%06d", idNuevoPrestamo)
                + "\n"
                + "Cliente: " + txtCliente.getText()
                + "\n"
                + "Capital: " + formatearDinero(montoPrestado)
                + "\n"
                + "Interés: " + formatearPorcentaje(porcentajeInteres)
                + "\n"
                + "Total: " + formatearDinero(totalPagar)
                + "\n"
                + "Cuotas: " + cantidadCuotas
                + "\n"
                + "Valor cuota: " + formatearDinero(montoCuota),
                "Préstamo generado",
                JOptionPane.INFORMATION_MESSAGE
        );

        // =====================================================
        // 20. PREGUNTAR SI DESEA IMPRIMIR
        // =====================================================
        int respuestaImprimir
                = JOptionPane.showConfirmDialog(
                        this,
                        "¿Desea imprimir el comprobante del préstamo?",
                        "Imprimir comprobante",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );

        // =====================================================
        // 21. IMPRIMIR CON JASPER
        // =====================================================
        if (respuestaImprimir
                == JOptionPane.YES_OPTION) {

            try {

                // =============================================
                // BUSCAR PrestamoDiferenciado.jasper
                // =============================================
                InputStream reporteStream
                        = getClass()
                                .getResourceAsStream(
                                        "/Reportes/PrestamoDiferenciado.jasper"
                                );

                if (reporteStream == null) {

                    throw new Exception(
                            "No se encontró el archivo:\n"
                            + "/Reportes/PrestamoDiferenciado.jasper"
                    );
                }

                // =============================================
                // CARGAR JASPER
                // =============================================
                JasperReport reporte
                        = (JasperReport) JRLoader.loadObject(
                                reporteStream
                        );

                // =============================================
                // PARÁMETROS DEL REPORTE
                // =============================================
                Map<String, Object> parametros
                        = new HashMap<String, Object>();

                // ---------------------------------------------
                // PRÉSTAMO
                // ---------------------------------------------
                parametros.put(
                        "numeroPrestamo",
                        String.format(
                                "%06d",
                                idNuevoPrestamo
                        )
                );

                parametros.put(
                        "fechaPrestamo",
                        formatoFecha.format(
                                fechaInicio
                        )
                );

                // ---------------------------------------------
                // CLIENTE
                // ---------------------------------------------
                parametros.put(
                        "cliente",
                        txtCliente.getText()
                );

                parametros.put(
                        "dni",
                        txtDni.getText()
                );

                parametros.put(
                        "telefono",
                        txtTelefono.getText()
                );

                parametros.put(
                        "direccion",
                        txtDireccion.getText()
                );

                // ---------------------------------------------
                // IMPORTES
                // ---------------------------------------------
                parametros.put(
                        "capital",
                        formatearDinero(
                                montoPrestado
                        )
                );

                parametros.put(
                        "porcentajeInteres",
                        formatearPorcentaje(
                                porcentajeInteres
                        )
                );

                parametros.put(
                        "montoInteres",
                        formatearDinero(
                                montoInteres
                        )
                );

                parametros.put(
                        "totalPagar",
                        formatearDinero(
                                totalPagar
                        )
                );

                parametros.put(
                        "formaPago",
                        formaPago.toUpperCase()
                );

                parametros.put(
                        "cantidadCuotas",
                        String.valueOf(
                                cantidadCuotas
                        )
                );

                parametros.put(
                        "valorCuota",
                        formatearDinero(
                                montoCuota
                        )
                );

                parametros.put(
                        "primerVencimiento",
                        formatoFecha.format(
                                fechaPrimerPago.getDate()
                        )
                );

                // ---------------------------------------------
                // OBSERVACIONES
                // ---------------------------------------------
                parametros.put(
                        "observaciones",
                        txtObservaciones.getText() == null
                                ? ""
                                : txtObservaciones
                                        .getText()
                                        .trim()
                );

                // =============================================
                // LOGO
                // =============================================
                URL urlLogo
                        = getClass()
                                .getResource(
                                        "/Iconos/Prestamin2.png"
                                );

                if (urlLogo != null) {

                    parametros.put(
                            "logo",
                            urlLogo.toExternalForm()
                    );

                } else {

                    /*
                     * Si no encuentra el logo,
                     * igualmente genera el reporte.
                     */
                    parametros.put(
                            "logo",
                            ""
                    );
                }

                // =============================================
                // DATASOURCE DE LAS CUOTAS
                // =============================================
                JRMapCollectionDataSource dataSource
                        = new JRMapCollectionDataSource(
                                listaCuotasReporte
                        );

                // =============================================
                // LLENAR REPORTE
                // =============================================
                JasperPrint jasperPrint
                        = JasperFillManager.fillReport(
                                reporte,
                                parametros,
                                dataSource
                        );

                // =============================================
                // ABRIR VISTA PREVIA
                // =============================================
                JasperViewer.viewReport(
                        jasperPrint,
                        false
                );

            } catch (Exception ex) {

                ex.printStackTrace();

                JOptionPane.showMessageDialog(
                        this,
                        "El préstamo se guardó correctamente,\n"
                        + "pero no se pudo abrir el comprobante.\n\n"
                        + "Detalle:\n"
                        + ex.getMessage(),
                        "Error de impresión",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }

        // =====================================================
        // 22. LIMPIAR FORMULARIO
        // =====================================================
        limpiarFormulario();

        // =====================================================
        // 23. ACTUALIZAR EL PRÓXIMO NÚMERO
        // =====================================================
        actualizarNumeroPrestamo();

    } catch (Exception e) {

        e.printStackTrace();

        JOptionPane.showMessageDialog(
                this,
                "Ocurrió un error al generar el préstamo.\n\n"
                + "Detalle:\n"
                + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}

    private void actualizarEstadoCliente() {

        // =====================================================
        // SIN CLIENTE SELECCIONADO
        // =====================================================
        if (clienteSeleccionado == null) {

            lblEstadoCliente.setText(
                    "● Seleccione un cliente"
            );

            lblEstadoCliente.setForeground(
                    new Color(100, 116, 139)
            );

            btnCalcular.setEnabled(false);
            btnGenerarPrestamo.setEnabled(false);

            return;
        }

        try {

            int idCliente = clienteSeleccionado.getId();

            boolean tienePrestamoVigente
                    = prestamoDao.tienePrestamoVigente(idCliente);

            // =================================================
            // TIENE PRÉSTAMO VIGENTE
            // =================================================
            if (tienePrestamoVigente) {

                lblEstadoCliente.setText(
                        "● Tiene préstamo vigente por pagar"
                );

                lblEstadoCliente.setForeground(
                        new Color(220, 38, 38)
                );

                // No permitir generar otro préstamo
                btnCalcular.setEnabled(false);
                btnGenerarPrestamo.setEnabled(false);

            } else {

                // =============================================
                // NO TIENE PRÉSTAMO VIGENTE
                // =============================================
                lblEstadoCliente.setText(
                        "● No tiene préstamos vigentes"
                );

                lblEstadoCliente.setForeground(
                        new Color(22, 163, 74)
                );

                btnCalcular.setEnabled(true);
                btnGenerarPrestamo.setEnabled(true);
            }

        } catch (Exception e) {

            lblEstadoCliente.setText(
                    "● Error al verificar estado"
            );

            lblEstadoCliente.setForeground(
                    new Color(220, 38, 38)
            );

            btnCalcular.setEnabled(false);
            btnGenerarPrestamo.setEnabled(false);

            System.err.println(
                    "Error al verificar estado del cliente: "
                    + e.getMessage()
            );
        }
    }

    private String formatearDinero(double valor) {

        DecimalFormat formato
                = new DecimalFormat("#,##0.00");

        return "$ " + formato.format(valor);
    }

    private String formatearPorcentaje(double valor) {

        DecimalFormat formato
                = new DecimalFormat("#,##0.##");

        return formato.format(valor) + " %";
    }

    private void actualizarResumenPrestamo() {

        // =====================================================
        // RESUMEN - PESTAÑA PRÉSTAMO DIFERENCIADO
        // =====================================================
        lblCapital.setText(
                formatearDinero(montoPrestado)
        );

        lblInteres.setText(
                formatearPorcentaje(porcentajeInteres)
        );

        lblTotal.setText(
                formatearDinero(totalPagar)
        );

        lblValorCuota.setText(
                formatearDinero(montoCuota)
        );

        lblCantidadResultado.setText(
                String.valueOf(cantidadCuotas)
        );

        // =====================================================
        // RESUMEN - PESTAÑA DETALLE DE CUOTAS
        // =====================================================
        lblDetalleCapital.setText(
                formatearDinero(montoPrestado)
        );

        lblDetalleInteres.setText(
                formatearPorcentaje(porcentajeInteres)
        );

        lblDetalleTotal.setText(
                formatearDinero(totalPagar)
        );

        lblDetalleCantidad.setText(
                String.valueOf(cantidadCuotas)
        );
    }

    private double redondearDosDecimales(double valor) {

        return Math.round(valor * 100.0) / 100.0;
    }

    // =========================================================
    // CONFIGURACIÓN VENTANA
    // =========================================================
    private void configurarVentana() {

        setSize(1300, 790);

        setMinimumSize(
                new Dimension(1120, 690)
        );

        setDefaultCloseOperation(
                JInternalFrame.DISPOSE_ON_CLOSE
        );

        setBackground(COLOR_FONDO);
    }

    // =========================================================
    // INICIALIZAR COMPONENTES
    // =========================================================
    private void inicializarComponentes() {
// =====================================================
// DETALLE DE CUOTAS
// =====================================================

        lblDetalleCapital = new JLabel("$ 0,00");
        lblDetalleInteres = new JLabel("0 %");
        lblDetalleTotal = new JLabel("$ 0,00");
        lblDetalleCantidad = new JLabel("0");

        modeloDetalleCuotas = new DefaultTableModel(
                new Object[]{
                    "CUOTA",
                    "VENCIMIENTO",
                    "CAPITAL",
                    "INTERÉS",
                    "IMPORTE CUOTA",
                    "SALDO"
                },
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaDetalleCuotas = new JTable(modeloDetalleCuotas);
        // -----------------------------------------------------
        // CLIENTE
        // -----------------------------------------------------
        txtDni
                = new CampoRedondeado(
                        "Ingrese DNI / Cédula..."
                );

        txtCliente
                = new CampoRedondeado();

        txtTelefono
                = new CampoRedondeado();

        txtDireccion
                = new CampoRedondeado();

        txtCliente.configurarSoloLectura();
        txtTelefono.configurarSoloLectura();
        txtDireccion.configurarSoloLectura();

        lblEstadoCliente
                = new JLabel("●  Seleccione un cliente");

        lblEstadoCliente.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        lblEstadoCliente.setForeground(
                new Color(120, 135, 155)
        );

        btnBuscarCliente
                = new BotonModerno(
                        "Buscar Cliente"
                );

        btnBuscarCliente.estiloAzul();

        // -----------------------------------------------------
        // PRÉSTAMO
        // -----------------------------------------------------
        txtMonto
                = new CampoRedondeado(
                        "Ingrese el monto..."
                );

        txtTasa
                = new CampoRedondeado(
                        "Ej: 30"
                );

        cboFormaPago
                = new JComboBox<>();

        cboFormaPago.addItem("Seleccione");
        cboFormaPago.addItem("Semanal");
        cboFormaPago.addItem("Mensual");

        cboCantidadCuotas
                = new JComboBox<>();

        cboCantidadCuotas.addItem("Seleccione");

        configurarCombo(cboFormaPago);
        configurarCombo(cboCantidadCuotas);

        btnCalcular
                = new BotonModerno(
                        "Calcular Préstamo"
                );

        btnCalcular.estiloAzul();

        // -----------------------------------------------------
        // CABECERA
        // -----------------------------------------------------
        lblNumeroPrestamo
                = crearLabelValorCabecera(
                        "A generar"
                );

        lblFecha
                = crearLabelValorCabecera(
                        ""
                );

        // -----------------------------------------------------
        // RESUMEN
        // -----------------------------------------------------
        lblCapital
                = crearLabelResultado("$ 0,00");

        lblInteres
                = crearLabelResultado("0 %");

        lblTotal
                = crearLabelResultado("$ 0,00");

        lblValorCuota
                = crearLabelResultado("$ 0,00");

        lblCantidadResultado
                = crearLabelResultado("0");

        lblTotal.setForeground(COLOR_VERDE);

        // -----------------------------------------------------
        // OBSERVACIONES
        // -----------------------------------------------------
        txtObservaciones
                = new JTextArea();

        txtObservaciones.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        13
                )
        );

        txtObservaciones.setForeground(
                COLOR_TEXTO
        );

        txtObservaciones.setLineWrap(true);
        txtObservaciones.setWrapStyleWord(true);

        txtObservaciones.setBorder(
                new EmptyBorder(
                        8,
                        10,
                        8,
                        10
                )
        );

        // -----------------------------------------------------
        // BOTONES
        // -----------------------------------------------------
        btnLimpiar
                = new BotonModerno(
                        "Limpiar"
                );

        btnLimpiar.estiloSecundario();

        btnGenerarPrestamo
                = new BotonModerno(
                        "Generar Préstamo"
                );

        btnGenerarPrestamo.estiloVerde();

        btnCancelar
                = new BotonModerno(
                        "Cancelar"
                );

        btnCancelar.estiloRojo();
    }

    private void configurarTablaDetalleCuotas() {

        tablaDetalleCuotas.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        12
                )
        );

        tablaDetalleCuotas.setRowHeight(34);

        tablaDetalleCuotas.setBackground(
                Color.WHITE
        );

        tablaDetalleCuotas.setForeground(
                new Color(40, 55, 75)
        );

        tablaDetalleCuotas.setGridColor(
                new Color(225, 230, 238)
        );

        tablaDetalleCuotas.setShowGrid(true);

        tablaDetalleCuotas.setShowHorizontalLines(true);

        tablaDetalleCuotas.setShowVerticalLines(true);

        tablaDetalleCuotas.setSelectionBackground(
                new Color(220, 235, 252)
        );

        tablaDetalleCuotas.setSelectionForeground(
                new Color(20, 50, 90)
        );

        tablaDetalleCuotas.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        tablaDetalleCuotas.setFillsViewportHeight(true);

        // =====================================================
        // HEADER
        // =====================================================
        JTableHeader header
                = tablaDetalleCuotas.getTableHeader();

        header.setBackground(
                new Color(31, 94, 170)
        );

        header.setForeground(
                Color.WHITE
        );

        header.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        11
                )
        );

        header.setPreferredSize(
                new Dimension(
                        header.getPreferredSize().width,
                        36
                )
        );

        header.setReorderingAllowed(false);

        // =====================================================
        // ANCHO COLUMNAS
        // =====================================================
        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(0)
                .setPreferredWidth(60);

        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(1)
                .setPreferredWidth(130);

        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(2)
                .setPreferredWidth(120);

        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(3)
                .setPreferredWidth(120);

        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(4)
                .setPreferredWidth(140);

        tablaDetalleCuotas
                .getColumnModel()
                .getColumn(5)
                .setPreferredWidth(140);
    }
    // =========================================================
    // tarjeta mini resumen
    // =========================================================

    private JPanel crearMiniResumenDetalle(
            String titulo,
            JLabel valor) {

        PanelRedondeado panel
                = new PanelRedondeado();

        panel.setLayout(
                new BorderLayout(0, 3)
        );

        panel.setBackground(
                new Color(248, 250, 252)
        );

        panel.setPreferredSize(
                new Dimension(
                        125,
                        55
                )
        );

        panel.setBorder(
                new EmptyBorder(
                        7,
                        12,
                        7,
                        12
                )
        );

        JLabel lblTitulo
                = new JLabel(titulo);

        lblTitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        10
                )
        );

        lblTitulo.setForeground(
                new Color(100, 116, 139)
        );

        valor.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        14
                )
        );

        valor.setForeground(
                new Color(15, 76, 150)
        );

        panel.add(
                lblTitulo,
                BorderLayout.NORTH
        );

        panel.add(
                valor,
                BorderLayout.CENTER
        );

        return panel;
    }

    // =========================================================
    // CONSTRUIR INTERFAZ
    // =========================================================
    private void construirInterfaz() {

        JPanel contenido
                = new JPanel(
                        new BorderLayout(
                                0,
                                4
                        )
                );

        contenido.setBackground(COLOR_FONDO);

        contenido.setBorder(
                new EmptyBorder(
                        12,
                        20,
                        12,
                        20
                )
        );

        // =====================================================
        // CABECERA
        // =====================================================
        contenido.add(
                crearCabecera(),
                BorderLayout.NORTH
        );

        // =====================================================
        // TABS
        // =====================================================
        tabs = new JTabbedPane();

        tabs.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        tabs.addTab(
                "Préstamo Diferenciado",
                crearPanelPrestamo()
        );

        tabs.addTab(
                "Detalle de Cuotas",
                crearPanelDetalleCuotas()
        );

        contenido.add(
                tabs,
                BorderLayout.CENTER
        );

        setContentPane(contenido);
    }

    // =========================================================
    // CABECERA
    // =========================================================
    private JPanel crearCabecera() {

        JPanel panel = new JPanel(
                new BorderLayout()
        );

        panel.setOpaque(false);

        // Reducimos la altura para acercar las pestañas
        // al título y aprovechar mejor la pantalla.
        panel.setPreferredSize(
                new Dimension(
                        100,
                        68
                )
        );

        // =====================================================
        // TÍTULO
        // =====================================================
        JPanel panelTitulo = new JPanel();

        panelTitulo.setOpaque(false);

        panelTitulo.setLayout(
                new BoxLayout(
                        panelTitulo,
                        BoxLayout.Y_AXIS
                )
        );

        panelTitulo.setBorder(
                new EmptyBorder(
                        0,
                        0,
                        0,
                        0
                )
        );

        JLabel titulo = new JLabel(
                "PRÉSTAMO DIFERENCIADO"
        );

        titulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        26
                )
        );

        titulo.setForeground(
                COLOR_AZUL
        );

        titulo.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        JLabel subtitulo = new JLabel(
                "Generación de préstamos con tasa de interés personalizada"
        );

        subtitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        13
                )
        );

        subtitulo.setForeground(
                COLOR_TEXTO_SECUNDARIO
        );

        subtitulo.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        panelTitulo.add(titulo);

        panelTitulo.add(
                Box.createVerticalStrut(2)
        );

        panelTitulo.add(subtitulo);

        // =====================================================
        // TARJETAS DERECHA
        // =====================================================
        JPanel panelDerecha = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        12,
                        0
                )
        );

        panelDerecha.setOpaque(false);

        panelDerecha.add(
                crearTarjetaCabecera(
                        "N.º PRÉSTAMO",
                        lblNumeroPrestamo
                )
        );

        panelDerecha.add(
                crearTarjetaCabecera(
                        "FECHA",
                        lblFecha
                )
        );

        // =====================================================
        // AGREGAR
        // =====================================================
        panel.add(
                panelTitulo,
                BorderLayout.WEST
        );

        panel.add(
                panelDerecha,
                BorderLayout.EAST
        );

        return panel;
    }

    // =========================================================
    // TARJETA CABECERA
    // =========================================================
    private PanelRedondeado crearTarjetaCabecera(
            String titulo,
            JLabel valor) {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(),
                        Color.WHITE,
                        14
                );

        tarjeta.setColorBorde(
                new Color(
                        215,
                        228,
                        243
                )
        );

        tarjeta.setPreferredSize(
                new Dimension(
                        145,
                        62
                )
        );

        JPanel interior
                = new JPanel();

        interior.setOpaque(false);

        interior.setLayout(
                new BoxLayout(
                        interior,
                        BoxLayout.Y_AXIS
                )
        );

        interior.setBorder(
                new EmptyBorder(
                        8,
                        12,
                        8,
                        12
                )
        );

        JLabel lblTitulo
                = new JLabel(titulo);

        lblTitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        10
                )
        );

        lblTitulo.setForeground(
                COLOR_TEXTO_SECUNDARIO
        );

        lblTitulo.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        valor.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        interior.add(lblTitulo);

        interior.add(
                Box.createVerticalStrut(4)
        );

        interior.add(valor);

        tarjeta.add(
                interior,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // PANEL PRINCIPAL DEL PRÉSTAMO
    // =========================================================
    private JPanel crearPanelPrestamo() {

        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout());
        panel.setBackground(COLOR_FONDO);

        panel.setBorder(
                new EmptyBorder(5, 12, 10, 12)
        );

        // =====================================================
        // CONTENEDOR VERTICAL
        // =====================================================
        JPanel contenido = new JPanel();
        contenido.setOpaque(false);

        contenido.setLayout(
                new BoxLayout(
                        contenido,
                        BoxLayout.Y_AXIS
                )
        );

        // =====================================================
        // PARTE SUPERIOR
        // CLIENTE + DATOS PRÉSTAMO
        // =====================================================
        JPanel superior = new JPanel(
                new GridLayout(
                        1,
                        2,
                        14,
                        0
                )
        );

        superior.setOpaque(false);

        superior.add(
                crearPanelCliente()
        );

        superior.add(
                crearPanelDatosPrestamo()
        );

        // IMPORTANTE:
        // controlamos la altura de esta zona
        superior.setPreferredSize(
                new Dimension(
                        100,
                        300
                )
        );

        superior.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        300
                )
        );

        superior.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        // =====================================================
        // RESUMEN
        // =====================================================
        JPanel resumen
                = crearPanelResumen();

        resumen.setPreferredSize(
                new Dimension(
                        100,
                        105
                )
        );

        resumen.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        105
                )
        );

        resumen.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        // =====================================================
        // OBSERVACIONES
        // =====================================================
        JPanel observaciones
                = crearPanelObservaciones();

        observaciones.setPreferredSize(
                new Dimension(
                        100,
                        70
                )
        );

        observaciones.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        70
                )
        );

        observaciones.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        // =====================================================
        // AGREGAMOS TODO
        // =====================================================
        contenido.add(superior);

        contenido.add(
                Box.createVerticalStrut(10)
        );

        contenido.add(resumen);

        contenido.add(
                Box.createVerticalStrut(10)
        );

        contenido.add(observaciones);

        // =====================================================
        // SCROLL DE SEGURIDAD
        // =====================================================
        JScrollPane scroll
                = new JScrollPane(contenido);

        scroll.setBorder(null);

        scroll.setOpaque(false);

        scroll.getViewport().setOpaque(false);

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scroll.getVerticalScrollBar()
                .setUnitIncrement(15);

        // =====================================================
        // CENTRO
        // =====================================================
        panel.add(
                scroll,
                BorderLayout.CENTER
        );

        // =====================================================
        // BOTONES SIEMPRE VISIBLES ABAJO
        // =====================================================
        JPanel botones
                = crearPanelBotones();

        botones.setPreferredSize(
                new Dimension(
                        100,
                        52
                )
        );

        panel.add(
                botones,
                BorderLayout.SOUTH
        );

        return panel;
    }

    private void abrirDialogoBuscarCliente() {

        Window ventana
                = SwingUtilities.getWindowAncestor(this);

        DialogoBuscarCliente dialogo
                = new DialogoBuscarCliente(ventana);

        dialogo.setVisible(true);

        // Recuperamos el cliente elegido en el diálogo
        Cliente cliente
                = dialogo.getClienteSeleccionado();

        // Si cerró o canceló
        if (cliente == null) {
            return;
        }

        // Guardamos el cliente completo
        clienteSeleccionado = cliente;

        // -------------------------------------------------
        // DNI
        // -------------------------------------------------
        txtDni.setText(
                valorSeguro(cliente.getDni())
        );

        // -------------------------------------------------
        // NOMBRE + APELLIDO
        // -------------------------------------------------
        String nombreCompleto
                = valorSeguro(cliente.getNombre())
                + " "
                + valorSeguro(cliente.getApellido());

        txtCliente.setText(
                nombreCompleto.trim()
        );

        // -------------------------------------------------
        // TELÉFONO
        // -------------------------------------------------
        txtTelefono.setText(
                valorSeguro(cliente.getTelefono())
        );

        // -------------------------------------------------
        // DIRECCIÓN
        // -------------------------------------------------
        txtDireccion.setText(
                valorSeguro(cliente.getDireccion())
        );

        // -------------------------------------------------
        // ESTADO
        // -------------------------------------------------
        String estado
                = valorSeguro(cliente.getEstado());

        if (estado.trim().isEmpty()) {

            lblEstadoCliente.setText(
                    "● Cliente seleccionado"
            );

        } else {

            lblEstadoCliente.setText(
                    "● " + estado
            );
        }

        actualizarEstadoCliente();
    }

    // =========================================================
    // PANEL CLIENTE
    // =========================================================
    private PanelRedondeado crearPanelCliente() {

        PanelRedondeado tarjeta
                = crearTarjetaPrincipal();

        JPanel contenido
                = new JPanel(
                        new GridBagLayout()
                );

        contenido.setOpaque(false);

        contenido.setBorder(
                new EmptyBorder(
                        10,
                        18,
                        10,
                        18
                )
        );

        GridBagConstraints gbc
                = crearGbc();

        // -----------------------------------------------------
        // TÍTULO
        // -----------------------------------------------------
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        contenido.add(
                crearTituloSeccion(
                        "DATOS DEL CLIENTE",
                        "Seleccione el cliente que recibirá el préstamo"
                ),
                gbc
        );

        gbc.gridwidth = 1;

        // -----------------------------------------------------
        // DNI
        // -----------------------------------------------------
        agregarEtiqueta(
                contenido,
                "DNI / Cédula",
                1
        );

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        contenido.add(
                txtDni,
                gbc
        );

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.insets
                = new Insets(
                        6,
                        10,
                        6,
                        0
                );

        btnBuscarCliente.setPreferredSize(
                new Dimension(
                        150,
                        38
                )
        );

        contenido.add(
                btnBuscarCliente,
                gbc
        );

        // -----------------------------------------------------
        // CLIENTE
        // -----------------------------------------------------
        agregarEtiqueta(
                contenido,
                "Cliente",
                2
        );

        agregarCampoCliente(
                contenido,
                txtCliente,
                2
        );

        // -----------------------------------------------------
        // TELÉFONO
        // -----------------------------------------------------
        agregarEtiqueta(
                contenido,
                "Teléfono",
                3
        );

        agregarCampoCliente(
                contenido,
                txtTelefono,
                3
        );

        // -----------------------------------------------------
        // DIRECCIÓN
        // -----------------------------------------------------
        agregarEtiqueta(
                contenido,
                "Dirección",
                4
        );

        agregarCampoCliente(
                contenido,
                txtDireccion,
                4
        );

        // -----------------------------------------------------
        // ESTADO
        // -----------------------------------------------------
        agregarEtiqueta(
                contenido,
                "Estado",
                5
        );

        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.insets
                = new Insets(
                        10,
                        8,
                        5,
                        0
                );

        contenido.add(
                lblEstadoCliente,
                gbc
        );

        tarjeta.add(
                contenido,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // PANEL DATOS DEL PRÉSTAMO
    // =========================================================
    private PanelRedondeado crearPanelDatosPrestamo() {

        PanelRedondeado tarjeta
                = crearTarjetaPrincipal();

        JPanel contenido
                = new JPanel(
                        new GridBagLayout()
                );

        contenido.setOpaque(false);

        contenido.setBorder(
                new EmptyBorder(
                        4,
                        18,
                        4,
                        18
                )
        );

        GridBagConstraints gbc
                = crearGbc();

        // -----------------------------------------------------
        // TÍTULO
        // -----------------------------------------------------
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        contenido.add(
                crearTituloSeccion(
                        "DATOS DEL PRÉSTAMO",
                        "Defina las condiciones especiales de esta operación"
                ),
                gbc
        );

        gbc.gridwidth = 1;

        // -----------------------------------------------------
        // MONTO
        // -----------------------------------------------------
        agregarEtiquetaPrestamo(
                contenido,
                "Monto a prestar",
                1
        );

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 6, 3, 0);

        contenido.add(
                txtMonto,
                gbc
        );

        // -----------------------------------------------------
        // FORMA DE PAGO
        // -----------------------------------------------------
        agregarEtiquetaPrestamo(
                contenido,
                "Forma de pago",
                2
        );

        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 6, 3, 0);

        contenido.add(
                cboFormaPago,
                gbc
        );

        // -----------------------------------------------------
        // CANTIDAD DE CUOTAS
        // -----------------------------------------------------
        agregarEtiquetaPrestamo(
                contenido,
                "Cantidad de cuotas",
                3
        );

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 6, 3, 0);

        contenido.add(
                cboCantidadCuotas,
                gbc
        );

        // -----------------------------------------------------
        // TASA PERSONALIZADA
        // -----------------------------------------------------
        agregarEtiquetaPrestamo(
                contenido,
                "Tasa personalizada",
                4
        );

        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 6, 3, 0);

        contenido.add(
                txtTasa,
                gbc
        );

        JLabel porcentaje
                = new JLabel("%");

        porcentaje.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        14
                )
        );

        porcentaje.setForeground(
                COLOR_AZUL
        );

        gbc.gridx = 2;
        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;

        gbc.insets
                = new Insets(
                        6,
                        8,
                        6,
                        0
                );

        contenido.add(
                porcentaje,
                gbc
        );

        // -----------------------------------------------------
        // FECHA DEL PRIMER PAGO
        // -----------------------------------------------------
        agregarEtiquetaPrestamo(
                contenido,
                "Fecha del primer pago",
                5
        );

        fechaPrimerPago
                = new com.toedter.calendar.JDateChooser();

        fechaPrimerPago.setDateFormatString(
                "dd/MM/yyyy"
        );

        fechaPrimerPago.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        14
                )
        );

        fechaPrimerPago.setPreferredSize(
                new Dimension(
                        180,
                        38
                )
        );

        /*
     * Por defecto dejamos la fecha actual.
     * También puede seleccionarse una fecha anterior
     * para cargar préstamos que ya habían comenzado.
         */
        fechaPrimerPago.setDate(
                new java.util.Date()
        );

        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.insets
                = new Insets(
                        3,
                        6,
                        3,
                        0
                );

        contenido.add(
                fechaPrimerPago,
                gbc
        );

        // -----------------------------------------------------
        // ACLARACIÓN
        // -----------------------------------------------------
        // -----------------------------------------------------
        // CALCULAR
        // -----------------------------------------------------
        gbc.gridx = 1;
        gbc.gridy = 7;
        gbc.gridwidth = 2;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.fill = GridBagConstraints.NONE;

        gbc.insets
                = new Insets(
                        3,
                        6,
                        3,
                        0
                );

        btnCalcular.setPreferredSize(
                new Dimension(
                        175,
                        38
                )
        );

        contenido.add(
                btnCalcular,
                gbc
        );

        tarjeta.add(
                contenido,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // PANEL RESUMEN
    // =========================================================
    private JPanel crearPanelResumen() {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(
                                0,
                                8
                        ),
                        new Color(
                                247,
                                255,
                                251
                        ),
                        18
                );

        tarjeta.setColorBorde(
                new Color(
                        184,
                        228,
                        210
                )
        );

        tarjeta.setBorder(
                new EmptyBorder(
                        10,
                        14,
                        10,
                        14
                )
        );

        // =====================================================
        // TÍTULO
        // =====================================================
        JLabel titulo
                = new JLabel(
                        "RESUMEN DEL PRÉSTAMO"
                );

        titulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        14
                )
        );

        titulo.setForeground(
                COLOR_AZUL
        );

        // =====================================================
        // TARJETAS DE RESULTADO
        // =====================================================
        JPanel tarjetas
                = new JPanel(
                        new GridLayout(
                                1,
                                5,
                                10,
                                0
                        )
                );

        tarjetas.setOpaque(false);

        tarjetas.add(
                crearTarjetaResultado(
                        "Capital",
                        lblCapital,
                        "Monto del préstamo"
                )
        );

        tarjetas.add(
                crearTarjetaResultado(
                        "Interés aplicado",
                        lblInteres,
                        "Tasa personalizada"
                )
        );

        tarjetas.add(
                crearTarjetaResultado(
                        "Total a pagar",
                        lblTotal,
                        "Capital + interés"
                )
        );

        tarjetas.add(
                crearTarjetaResultado(
                        "Valor de cuota",
                        lblValorCuota,
                        "Importe por cuota"
                )
        );

        tarjetas.add(
                crearTarjetaResultado(
                        "Cantidad de cuotas",
                        lblCantidadResultado,
                        "Cuotas totales"
                )
        );

        // =====================================================
        // AGREGAR
        // =====================================================
        tarjeta.add(
                titulo,
                BorderLayout.NORTH
        );

        tarjeta.add(
                tarjetas,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // TARJETA RESULTADO
    // =========================================================
    private PanelRedondeado crearTarjetaResultado(
            String titulo,
            JLabel valor,
            String descripcion) {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(),
                        Color.WHITE,
                        14
                );

        tarjeta.setColorBorde(
                new Color(
                        218,
                        230,
                        241
                )
        );

        JPanel contenido
                = new JPanel();

        contenido.setOpaque(false);

        contenido.setLayout(
                new BoxLayout(
                        contenido,
                        BoxLayout.Y_AXIS
                )
        );

        contenido.setBorder(
                new EmptyBorder(
                        8,
                        12,
                        8,
                        12
                )
        );

        JLabel lblTitulo
                = new JLabel(titulo);

        lblTitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        12
                )
        );

        lblTitulo.setForeground(
                COLOR_TEXTO
        );

        JLabel lblDescripcion
                = new JLabel(descripcion);

        lblDescripcion.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        10
                )
        );

        lblDescripcion.setForeground(
                COLOR_TEXTO_SECUNDARIO
        );

        lblTitulo.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        valor.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        lblDescripcion.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        contenido.add(lblTitulo);

        contenido.add(
                Box.createVerticalStrut(4)
        );

        contenido.add(valor);

        contenido.add(
                Box.createVerticalStrut(3)
        );

        contenido.add(lblDescripcion);

        tarjeta.add(
                contenido,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // OBSERVACIONES
    // =========================================================
    private JPanel crearPanelObservaciones() {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(
                                0,
                                6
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
                        9,
                        14,
                        9,
                        14
                )
        );

        // =====================================================
        // TÍTULO
        // =====================================================
        JLabel titulo
                = new JLabel(
                        "OBSERVACIONES"
                );

        titulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        13
                )
        );

        titulo.setForeground(
                COLOR_AZUL
        );

        // =====================================================
        // TEXT AREA
        // =====================================================
        txtObservaciones.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        12
                )
        );

        txtObservaciones.setForeground(
                COLOR_TEXTO
        );

        txtObservaciones.setBackground(
                new Color(
                        250,
                        252,
                        255
                )
        );

        txtObservaciones.setLineWrap(true);

        txtObservaciones.setWrapStyleWord(true);

        // =====================================================
        // SCROLL
        // =====================================================
        JScrollPane scroll
                = new JScrollPane(
                        txtObservaciones
                );

        scroll.setBorder(
                BorderFactory.createLineBorder(
                        new Color(
                                205,
                                220,
                                238
                        ),
                        1
                )
        );

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        tarjeta.add(
                titulo,
                BorderLayout.NORTH
        );

        tarjeta.add(
                scroll,
                BorderLayout.CENTER
        );

        return tarjeta;
    }

    // =========================================================
    // BOTONES INFERIORES
    // =========================================================
    private JPanel crearPanelBotones() {

        JPanel panel
                = new JPanel(
                        new BorderLayout()
                );

        panel.setOpaque(false);

        JPanel izquierda
                = new JPanel(
                        new FlowLayout(
                                FlowLayout.LEFT,
                                0,
                                0
                        )
                );

        izquierda.setOpaque(false);

        izquierda.add(
                btnLimpiar
        );

        JPanel derecha
                = new JPanel(
                        new FlowLayout(
                                FlowLayout.RIGHT,
                                8,
                                0
                        )
                );

        derecha.setOpaque(false);

        btnGenerarPrestamo.setPreferredSize(
                new Dimension(
                        180,
                        40
                )
        );

        btnCancelar.setPreferredSize(
                new Dimension(
                        120,
                        40
                )
        );

        derecha.add(
                btnGenerarPrestamo
        );

        derecha.add(
                btnCancelar
        );

        panel.add(
                izquierda,
                BorderLayout.WEST
        );

        panel.add(
                derecha,
                BorderLayout.EAST
        );

        return panel;
    }

    // =========================================================
    // DETALLE CUOTAS
    // =========================================================
    private JPanel crearPanelDetalleCuotas() {

        JPanel principal = new JPanel(new BorderLayout(0, 12));

        principal.setBackground(COLOR_FONDO);

        principal.setBorder(
                new EmptyBorder(15, 18, 15, 18)
        );

        // =====================================================
        // CABECERA DEL DETALLE
        // =====================================================
        PanelRedondeado panelResumen = new PanelRedondeado();

        panelResumen.setLayout(
                new BorderLayout(20, 0)
        );

        panelResumen.setBackground(Color.WHITE);

        panelResumen.setBorder(
                new EmptyBorder(12, 18, 12, 18)
        );

        // -----------------------------------------------------
        // TÍTULO
        // -----------------------------------------------------
        JPanel panelTitulo = new JPanel();

        panelTitulo.setOpaque(false);

        panelTitulo.setLayout(
                new BoxLayout(
                        panelTitulo,
                        BoxLayout.Y_AXIS
                )
        );

        JLabel titulo = new JLabel(
                "CRONOGRAMA DE CUOTAS"
        );

        titulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        15
                )
        );

        titulo.setForeground(
                new Color(20, 82, 160)
        );

        JLabel subtitulo = new JLabel(
                "Detalle de vencimientos del préstamo diferenciado"
        );

        subtitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        11
                )
        );

        subtitulo.setForeground(
                new Color(100, 116, 139)
        );

        panelTitulo.add(titulo);
        panelTitulo.add(Box.createVerticalStrut(3));
        panelTitulo.add(subtitulo);

        panelResumen.add(
                panelTitulo,
                BorderLayout.WEST
        );

        // =====================================================
        // RESUMEN
        // =====================================================
        JPanel datosResumen = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        10,
                        0
                )
        );

        datosResumen.setOpaque(false);

        datosResumen.add(
                crearMiniResumenDetalle(
                        "CAPITAL",
                        lblDetalleCapital
                )
        );

        datosResumen.add(
                crearMiniResumenDetalle(
                        "INTERÉS",
                        lblDetalleInteres
                )
        );

        datosResumen.add(
                crearMiniResumenDetalle(
                        "TOTAL",
                        lblDetalleTotal
                )
        );

        datosResumen.add(
                crearMiniResumenDetalle(
                        "CUOTAS",
                        lblDetalleCantidad
                )
        );

        panelResumen.add(
                datosResumen,
                BorderLayout.EAST
        );

        // =====================================================
        // TABLA
        // =====================================================
        configurarTablaDetalleCuotas();

        JScrollPane scrollTabla
                = new JScrollPane(tablaDetalleCuotas);

        scrollTabla.setBorder(
                BorderFactory.createLineBorder(
                        new Color(210, 220, 235)
                )
        );

        scrollTabla.getViewport().setBackground(
                Color.WHITE
        );

        // =====================================================
        // PANEL INFERIOR
        // =====================================================
        JPanel panelInferior
                = new JPanel(new BorderLayout());

        panelInferior.setOpaque(false);

        JLabel lblInfo = new JLabel(
                "Seleccione un cliente y calcule el préstamo para generar el cronograma."
        );

        lblInfo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        11
                )
        );

        lblInfo.setForeground(
                new Color(100, 116, 139)
        );

        panelInferior.add(
                lblInfo,
                BorderLayout.WEST
        );

        // =====================================================
        // ARMADO FINAL
        // =====================================================
        principal.add(
                panelResumen,
                BorderLayout.NORTH
        );

        principal.add(
                scrollTabla,
                BorderLayout.CENTER
        );

        principal.add(
                panelInferior,
                BorderLayout.SOUTH
        );

        return principal;
    }

    // =========================================================
    // TARJETA PRINCIPAL
    // =========================================================
    private PanelRedondeado crearTarjetaPrincipal() {

        PanelRedondeado tarjeta
                = new PanelRedondeado(
                        new BorderLayout(),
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

        return tarjeta;
    }

    // =========================================================
    // TÍTULO DE SECCIÓN
    // =========================================================
    private JPanel crearTituloSeccion(
            String titulo,
            String descripcion) {

        JPanel panel
                = new JPanel();

        panel.setOpaque(false);

        panel.setLayout(
                new BoxLayout(
                        panel,
                        BoxLayout.Y_AXIS
                )
        );

        JLabel lblTitulo
                = new JLabel(titulo);

        lblTitulo.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        15
                )
        );

        lblTitulo.setForeground(
                COLOR_AZUL
        );

        JLabel lblDescripcion
                = new JLabel(descripcion);

        lblDescripcion.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        11
                )
        );

        lblDescripcion.setForeground(
                COLOR_TEXTO_SECUNDARIO
        );

        panel.add(lblTitulo);

        panel.add(
                Box.createVerticalStrut(3)
        );

        panel.add(lblDescripcion);

        panel.add(
                Box.createVerticalStrut(5)
        );

        return panel;
    }

    // =========================================================
    // ETIQUETAS CLIENTE
    // =========================================================
    private void agregarEtiqueta(
            JPanel panel,
            String texto,
            int fila) {

        JLabel label
                = crearEtiqueta(texto);

        GridBagConstraints gbc
                = crearGbc();

        gbc.gridx = 0;
        gbc.gridy = fila;

        gbc.weightx = 0;

        gbc.fill
                = GridBagConstraints.NONE;

        gbc.anchor
                = GridBagConstraints.WEST;

        panel.add(
                label,
                gbc
        );
    }

    private void agregarCampoCliente(
            JPanel panel,
            Component componente,
            int fila) {

        GridBagConstraints gbc
                = crearGbc();

        gbc.gridx = 1;
        gbc.gridy = fila;

        gbc.gridwidth = 2;

        gbc.weightx = 1;

        gbc.fill
                = GridBagConstraints.HORIZONTAL;

        panel.add(
                componente,
                gbc
        );
    }

    // =========================================================
    // ETIQUETAS PRÉSTAMO
    // =========================================================
    private void agregarEtiquetaPrestamo(
            JPanel panel,
            String texto,
            int fila) {

        JLabel label
                = crearEtiqueta(texto);

        GridBagConstraints gbc
                = crearGbc();

        gbc.gridx = 0;
        gbc.gridy = fila;

        gbc.weightx = 0;

        gbc.fill
                = GridBagConstraints.NONE;

        gbc.anchor
                = GridBagConstraints.WEST;

        panel.add(
                label,
                gbc
        );
    }

    // =========================================================
    // ETIQUETA NORMAL
    // =========================================================
    private JLabel crearEtiqueta(
            String texto) {

        JLabel label
                = new JLabel(texto);

        label.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        label.setForeground(
                COLOR_TEXTO
        );

        return label;
    }

    // =========================================================
    // LABEL RESULTADO
    // =========================================================
    private JLabel crearLabelResultado(
            String texto) {

        JLabel label
                = new JLabel(texto);

        label.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        18
                )
        );

        label.setForeground(
                COLOR_AZUL
        );

        return label;
    }

    // =========================================================
    // LABEL CABECERA
    // =========================================================
    private JLabel crearLabelValorCabecera(
            String texto) {

        JLabel label
                = new JLabel(texto);

        label.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        15
                )
        );

        label.setForeground(
                COLOR_AZUL
        );

        return label;
    }

    // =========================================================
    // COMBOS
    // =========================================================
    private void configurarCombo(
            JComboBox<String> combo) {

        combo.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        13
                )
        );

        combo.setForeground(
                COLOR_TEXTO
        );

        combo.setBackground(
                Color.WHITE
        );

        combo.setPreferredSize(
                new Dimension(
                        220,
                        38
                )
        );
    }

    // =========================================================
    // GRID BAG BASE
    // =========================================================
    private GridBagConstraints crearGbc() {

        GridBagConstraints gbc
                = new GridBagConstraints();

        gbc.insets
                = new Insets(
                        6,
                        6,
                        6,
                        6
                );

        gbc.anchor
                = GridBagConstraints.WEST;

        return gbc;
    }

    // =========================================================
    // DATOS INICIALES
    // =========================================================
    private void cargarDatosIniciales() {

        SimpleDateFormat formato
                = new SimpleDateFormat(
                        "dd/MM/yyyy"
                );

        lblFecha.setText(
                formato.format(
                        new Date()
                )
        );

        lblNumeroPrestamo.setText(
                "A generar"
        );
    }

    private void actualizarNumeroPrestamo() {

        try {

            String ultimaSerie = prestamoDao.GenerarSerie();

            int proximoNumero;

            if (ultimaSerie == null || ultimaSerie.trim().isEmpty()) {
                proximoNumero = 1;
            } else {
                proximoNumero = Integer.parseInt(ultimaSerie) + 1;
            }

            lblNumeroPrestamo.setText(
                    String.format("%06d", proximoNumero)
            );

        } catch (Exception e) {

            lblNumeroPrestamo.setText("ERROR");

            System.err.println(
                    "Error al obtener número de préstamo: "
                    + e.getMessage()
            );
        }
    }

    // =========================================================
    // EVENTOS BÁSICOS
    // =========================================================
    private void configurarEventosBasicos() {

        // -----------------------------------------------------
        // CANCELAR
        // -----------------------------------------------------
        btnCancelar.addActionListener(
                e -> dispose()
        );

        // -----------------------------------------------------
        // LIMPIAR
        // -----------------------------------------------------
        btnLimpiar.addActionListener(
                e -> limpiarFormulario()
        );

        // -----------------------------------------------------
        // FORMA DE PAGO
        // -----------------------------------------------------
        cboFormaPago.addActionListener(
                e -> cargarCuotasSegunFormaPago()
        );

        btnCalcular.addActionListener(e -> calcularPrestamo());

        // =====================================================
        // BUSCAR CLIENTE
        // =====================================================
        btnBuscarCliente.addActionListener(
                e -> abrirDialogoBuscarCliente()
        );

        // =====================================================
        // CALCULAR PRÉSTAMO
        // =====================================================
        btnCalcular.addActionListener(
                e -> calcularPrestamo()
        );

        // =====================================================
        // GENERAR PRÉSTAMO
        // =====================================================
        btnGenerarPrestamo.addActionListener(
                e -> generarPrestamoDiferenciado()
        );

        /*
         * Los siguientes eventos se implementarán
         * en las próximas etapas:
         *
         * btnBuscarCliente
         * btnCalcular
         * btnGenerarPrestamo
         */
    }

    // =========================================================
    // CARGAR CUOTAS
    // =========================================================
    private void cargarCuotasSegunFormaPago() {

        String forma
                = (String) cboFormaPago.getSelectedItem();

        cboCantidadCuotas.removeAllItems();

        cboCantidadCuotas.addItem(
                "Seleccione"
        );

        if ("Semanal".equals(forma)) {

            for (int cuota = 4;
                    cuota <= 48;
                    cuota += 2) {

                cboCantidadCuotas.addItem(
                        String.valueOf(cuota)
                );
            }

        } else if ("Mensual".equals(forma)) {

            for (int cuota = 2;
                    cuota <= 12;
                    cuota++) {

                cboCantidadCuotas.addItem(
                        String.valueOf(cuota)
                );
            }
        }
    }

    // =========================================================
    // LIMPIAR FORMULARIO
    // =========================================================
    private void limpiarFormulario() {

        txtDni.setText("");
        txtCliente.setText("");
        txtTelefono.setText("");
        txtDireccion.setText("");

        txtMonto.setText("");
        txtTasa.setText("");

        txtObservaciones.setText("");

        cboFormaPago.setSelectedIndex(0);

        cboCantidadCuotas.removeAllItems();

        cboCantidadCuotas.addItem(
                "Seleccione"
        );

        lblEstadoCliente.setText(
                "●  Seleccione un cliente"
        );

        lblEstadoCliente.setForeground(
                new Color(
                        120,
                        135,
                        155
                )
        );

        lblCapital.setText(
                "$ 0,00"
        );

        lblInteres.setText(
                "0 %"
        );

        lblTotal.setText(
                "$ 0,00"
        );

        lblValorCuota.setText(
                "$ 0,00"
        );

        lblCantidadResultado.setText(
                "0"
        );

        tabs.setSelectedIndex(0);

        txtDni.requestFocus();
    }

    // =========================================================
    // GETTERS
    // =========================================================
    public CampoRedondeado getTxtDocumento() {
        return txtDni;
    }

    public CampoRedondeado getTxtCliente() {
        return txtCliente;
    }

    public CampoRedondeado getTxtTelefono() {
        return txtTelefono;
    }

    public CampoRedondeado getTxtDireccion() {
        return txtDireccion;
    }

    public CampoRedondeado getTxtMonto() {
        return txtMonto;
    }

    public CampoRedondeado getTxtTasa() {
        return txtTasa;
    }

    public JComboBox<String> getCboFormaPago() {
        return cboFormaPago;
    }

    public JComboBox<String> getCboCantidadCuotas() {
        return cboCantidadCuotas;
    }

    public BotonModerno getBtnBuscarCliente() {
        return btnBuscarCliente;
    }

    public BotonModerno getBtnCalcular() {
        return btnCalcular;
    }

    public BotonModerno getBtnGenerarPrestamo() {
        return btnGenerarPrestamo;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 394, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 274, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}
