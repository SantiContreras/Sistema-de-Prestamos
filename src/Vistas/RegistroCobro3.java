/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JInternalFrame.java to edit this template
 */
package Vistas;

import Modelo.ClienteTicket;
import Modelo.Prestamo;
import Modelo.SaldoCliente;
import ModeloDao.CuotaDao;
import ModeloDao.PagosDao;
import ModeloDao.PrestamoDao;
import ModeloDao.SaldoDao;
import configuracion.ColorearHeaderCuotaTikect;
import configuracion.Fecha;
import configuracion.FechaNueva;
import java.awt.event.KeyEvent;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author santi
 */
public class RegistroCobro3 extends javax.swing.JInternalFrame {

    DefaultTableModel modelo3 = new DefaultTableModel();
    CuotaDao cuodao = new CuotaDao();
    SaldoDao saldodao = new SaldoDao();
    PrestamoDao predao = new PrestamoDao();
    PagosDao pagosdao = new PagosDao();
    Prestamo prestamo = new Prestamo();
    Fecha FechaCal = new Fecha();
    ColorearHeaderCuotaTikect ColorHeaderTicket = new ColorearHeaderCuotaTikect();

    Integer item = 0;
    double capital;
    int idcliente;

    public RegistroCobro3() {
        initComponents();
        tablaclientes.getTableHeader().setDefaultRenderer(ColorHeaderTicket);
        btnpagar.setEnabled(false);
    }

    void buscarpagos() {
        modelo3 = (DefaultTableModel) tablaclientes.getModel();
        String diaini = Integer.toString(desde.getCalendar().get(Calendar.DAY_OF_MONTH));
        String mesini = Integer.toString(desde.getCalendar().get(Calendar.MONTH) + 1);
        String yearini = Integer.toString(desde.getCalendar().get(Calendar.YEAR));
        String fechainicial = yearini + "-" + mesini + "-" + diaini;

        String diafin = Integer.toString(hasta.getCalendar().get(Calendar.DAY_OF_MONTH));
        String mesfin = Integer.toString(hasta.getCalendar().get(Calendar.MONTH) + 1);
        String yearfin = Integer.toString(hasta.getCalendar().get(Calendar.YEAR));
        String fechafinal = yearfin + "-" + mesfin + "-" + diafin;

        List<ClienteTicket> lista = cuodao.BuscarCuotasPorRangos(fechainicial, fechafinal);
        List<ClienteTicket> lista2 = cuodao.BuscarCuotasAtradas(fechainicial);

        Object[] objeto = new Object[9];

        double sumar = 0;
        for (int i = 0; i < lista.size(); i++) {
            item = item + 1;
            Double sm = Double.parseDouble(lista.get(i).getSaldomoroso());
            Double montocuota = Double.parseDouble(lista.get(i).getMontocuota());
            sumar = sumar + montocuota;
            //Double total = cuodao.calculartotalpagar(montocuota, sm);

            objeto[0] = item;
            objeto[1] = lista.get(i).getIdcliente();
            objeto[2] = lista.get(i).getNombre();
            objeto[3] = lista.get(i).getApellido();
            objeto[4] = lista.get(i).getIdcuota();
            objeto[5] = lista.get(i).getNrocuota();
            objeto[6] = lista.get(i).getMontocuota();
            objeto[7] = lista.get(i).getFechalimitepago();
            objeto[8] = lista.get(i).getEstado();

            modelo3.addRow(objeto);

        }

        for (int i = 0; i < lista2.size(); i++) {
            item = item + 1;
            Double sm = Double.parseDouble(lista2.get(i).getSaldomoroso());
            Double montocuota = Double.parseDouble(lista2.get(i).getMontocuota());
            //sumar = sumar + montocuota;
            //Double total = cuodao.calculartotalpagar(montocuota, sm);

            objeto[0] = item;
            objeto[1] = lista2.get(i).getIdcliente();
            objeto[2] = lista2.get(i).getNombre();
            objeto[3] = lista2.get(i).getApellido();
            objeto[4] = lista2.get(i).getIdcuota();
            objeto[5] = lista2.get(i).getNrocuota();
            objeto[6] = lista2.get(i).getSaldomoroso();
            objeto[7] = lista2.get(i).getFechalimitepago();
            objeto[8] = lista2.get(i).getEstado();

            modelo3.addRow(objeto);

            tablaclientes.setModel(modelo3);
        }
    }
    
    void obtenerinfoprestamo() {
        prestamo = predao.infoprestamo(idcliente);
        //nroprestamo.setText(Integer.toString(prestamo.getId_prestamo()));
        //capitalprestado.setText(Double.toString(prestamo.getMontoprestado()));
        //capitalpagar.setText(Double.toString(prestamo.getTotalpagar()));
        //cantidadcuotas.setText(Integer.toString(prestamo.getCantidadcuotas()));
        //EstadoPrestamo.setText(prestamo.getEstado());
        capital = prestamo.getTotalpagar();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jPanel3 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        desde = new com.toedter.calendar.JDateChooser();
        hasta = new com.toedter.calendar.JDateChooser();
        BtnBuscar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tablaclientes = new javax.swing.JTable();
        jPanel4 = new javax.swing.JPanel();
        btnpagar = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        btnhablilitar = new javax.swing.JButton();

        setClosable(true);
        setIconifiable(true);
        setResizable(true);

        jPanel2.setBackground(new java.awt.Color(0, 0, 0));

        jLabel1.setFont(new java.awt.Font("Tahoma", 0, 18)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(0, 204, 204));
        jLabel1.setText("Registrar Pagos");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel1)
                .addGap(57, 57, 57))
        );

        jPanel3.setBackground(new java.awt.Color(51, 51, 51));

        jLabel2.setForeground(new java.awt.Color(0, 204, 153));
        jLabel2.setText("Desde:");

        jLabel3.setForeground(new java.awt.Color(0, 204, 153));
        jLabel3.setText("Hasta:");

        BtnBuscar.setBackground(new java.awt.Color(102, 102, 255));
        BtnBuscar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/buscar4.png"))); // NOI18N
        BtnBuscar.setText("Buscar");
        BtnBuscar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BtnBuscarActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(213, 213, 213)
                .addComponent(jLabel2)
                .addGap(18, 18, 18)
                .addComponent(desde, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(52, 52, 52)
                .addComponent(jLabel3)
                .addGap(18, 18, 18)
                .addComponent(hasta, javax.swing.GroupLayout.PREFERRED_SIZE, 153, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(BtnBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 148, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(30, 30, 30))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(BtnBuscar)
                    .addComponent(hasta, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel2)
                        .addComponent(jLabel3))
                    .addComponent(desde, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );

        tablaclientes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "#", "idcliente", "nombre", "apellido", "idcuota", "nro cuota", "Monto", "fecha pago", "estado", "ABONADO"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.Object.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        tablaclientes.setRowHeight(28);
        jScrollPane1.setViewportView(tablaclientes);

        btnpagar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/usd-crypto-cryptocurrency-cryptocurrencies-cash-money-bank-payment_95707.png"))); // NOI18N
        btnpagar.setText("pagar");
        btnpagar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnpagarActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(btnpagar, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(21, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(btnpagar)
                .addContainerGap(229, Short.MAX_VALUE))
        );

        jLabel4.setFont(new java.awt.Font("Tahoma", 1, 18)); // NOI18N
        jLabel4.setText("Presione Finalizar carga y luego enter");

        btnhablilitar.setText("Finalizar caga");
        btnhablilitar.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                btnhablilitarKeyPressed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel4)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 822, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnhablilitar, javax.swing.GroupLayout.PREFERRED_SIZE, 157, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 348, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 18, Short.MAX_VALUE)
                .addComponent(btnhablilitar))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void BtnBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BtnBuscarActionPerformed
        buscarpagos();
    }//GEN-LAST:event_BtnBuscarActionPerformed

    private void btnpagarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnpagarActionPerformed
        String estado = "";
        Integer cantidadcuotas = 0;
        Integer numerocuotaactual = 0;
        for (int i = 0; i < modelo3.getRowCount(); i++) {
            String estadocuota = (String) modelo3.getValueAt(i, 8);

            if ("VENCIDA".equals(estadocuota)) {
                idcliente = Integer.parseInt((String) modelo3.getValueAt(i, 1));
                obtenerinfoprestamo();
                SaldoCliente saldocliente = saldodao.BuscarSaldo(idcliente);
                //double salgo_ac = saldodao.CalcularSalgoAcreedor((double) tablacuotas.getValueAt(i, 2));
                //double capiprestado = Double.parseDouble(capitalprestado.getText());
                double abonadoporcliente = Double.parseDouble((String) modelo3.getValueAt(i, 9));
                double sm = saldocliente.getSaldomoroso();
                double sa = saldocliente.getSaldoacreedor();

                //double montocu = (double) tablacuotas.getValueAt(i, 2);
                double saldo_ac = saldodao.CalcularSalgoAcreedor(sa, abonadoporcliente);
                double saldo_debe = capital - saldo_ac;
                //double morosidad = saldodao.CalcularAtraso(montocu, pagadoporelcliente, sm); 
                double saldo_m = sm - abonadoporcliente;
                saldodao.ActualizarSaldo(saldo_debe, saldo_ac, saldo_m, idcliente);
                   Calendar calendario = Calendar.getInstance();
                    String diavencido = Integer.toString(calendario.get(Calendar.DATE));
                    String mesvencido = Integer.toString(calendario.get(Calendar.MONTH));
                    String anovencido = Integer.toString(calendario.get(Calendar.YEAR));
                    FechaNueva fecnue = new FechaNueva();
                    fecnue.setDia(diavencido);
                    fecnue.setMes(mesvencido);
                    fecnue.setAño(anovencido);
                    FechaNueva FecNueVenCal = FechaCal.calcularfechaPagosParaCobrosVencidos(fecnue);
                    String diavennuevo = FecNueVenCal.getDia();
                    String mesvennuevo = FecNueVenCal.getMes();
                    String anovennuevo = FecNueVenCal.getAño();

                    String FechaVencida = mesvennuevo + "-" + mesvennuevo + "-" + anovennuevo;

                    Date fechapagoven = new Date();
                    SimpleDateFormat formato = new SimpleDateFormat("dd-MM-yyyy");
                    java.sql.Date fechaV = null;

                    try {
                        fechapagoven = formato.parse(FechaVencida);
                        fechaV = new java.sql.Date(fechapagoven.getTime()); // lo convertimos a un Date para la bd
                    } catch (ParseException ex) {
                        Logger.getLogger(NuevoPrestamo.class.getName()).log(Level.SEVERE, null, ex);
                        JOptionPane.showMessageDialog(this, "error al procesar la fecha fechapago");

                    }

                    //int idcliente = id;
                    int idcuotap = Integer.parseInt((String) tablaclientes.getValueAt(i, 4));
                    double abonadopago = abonadoporcliente;
                    int nrocuota = Integer.parseInt((String) modelo3.getValueAt(i, 5)) ;
                    pagosdao.GuardarCuota(idcliente, idcuotap, abonadopago, FechaVencida, nrocuota);
                    FinalizacionPrestamo();
            } else {
                idcliente = Integer.parseInt((String) modelo3.getValueAt(i, 1));
                int idcuota = Integer.parseInt((String) modelo3.getValueAt(i, 4));
                double montocu = Double.parseDouble((String) modelo3.getValueAt(i, 6));
                prestamo = predao.infoprestamo(idcliente);
                cantidadcuotas = prestamo.getCantidadcuotas();
                numerocuotaactual = Integer.parseInt((String) modelo3.getValueAt(i, 5));
                capital = prestamo.getTotalpagar();
                double monto = Double.parseDouble((String) modelo3.getValueAt(i, 6));
                double abonadoporcliente = Double.parseDouble((String) modelo3.getValueAt(i, 9));
                SaldoCliente saldocli = saldodao.BuscarSaldo(idcliente);
                double sm = saldocli.getSaldomoroso();
                double sa = saldocli.getSaldoacreedor();
                double saldo_ac = saldodao.CalcularSalgoAcreedor(sa, abonadoporcliente);
                double saldo_debe = capital - saldo_ac;
                double morosidad = saldodao.CalcularAtraso(monto, abonadoporcliente, sm); //calcula si paga de mas o de menos el saldo moroso
                double saldo_m = morosidad;
                saldodao.ActualizarSaldo(saldo_debe, saldo_ac, saldo_m, idcliente);
                double saldocuota = monto - abonadoporcliente;
                double atraso = saldo_m;
                //String estado = "PAGADA";
                if (abonadoporcliente < montocu && saldo_m > 0) {
                    estado = "ATRASADA";
                } else if (saldo_m <= 0) {
                    estado = "PAGADA";

                }

                if (cantidadcuotas == numerocuotaactual) {
                    if (saldo_m > 0) {
                        estado = "VENCIDA";
                        //Aviso.setText("El cliente tiene atrasos,pagar con la funcion pagar atrasos");
                    }
                }
                //ya teniendo todos los datos actualizamos la cuota y llemamos al metodo finalizacion de prestamo
                cuodao.ActualizarCuotar(estado, abonadoporcliente, saldocuota, atraso, idcuota);
                
                  //int idcliente = id;
                    int idcuotap = Integer.parseInt((String) tablaclientes.getValueAt(i, 4));
                    double abonadopago = abonadoporcliente;

                    SimpleDateFormat sf = new SimpleDateFormat("dd-MM-yyyy"); //formato date para la base de datos
                    String fechapago = tablaclientes.getValueAt(i, 7).toString();

                    int nrocuota = Integer.parseInt((String) tablaclientes.getValueAt(i, 5));

                    pagosdao.GuardarCuota(idcliente, idcuotap, abonadopago, fechapago, nrocuota);
                    FinalizacionPrestamo();

                String estadopagocuota = modelo3.getValueAt(i, 8).toString();
              
            }

        }
        JOptionPane.showMessageDialog(this, "PAGOS COMPLETADOS EXITOSAMENETE!!");
        limpiartablacuota();

    }//GEN-LAST:event_btnpagarActionPerformed

    private void btnhablilitarKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_btnhablilitarKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_ENTER) {
            btnpagar.setEnabled(true);
        }
    }//GEN-LAST:event_btnhablilitarKeyPressed

    void FinalizacionPrestamo() {
        SaldoCliente saldocli = new SaldoCliente(); // creamos una nueva clase saldo cliente
        saldocli = saldodao.BuscarSaldo(idcliente); // buscamos el saldo de ese cliente y lo volcamos al cliente salgo nuevo
        prestamo = predao.infoprestamo(idcliente); // buscamos el prestamo del cliente
        int idprestamo = prestamo.getId_prestamo();

        double saldodebe = saldocli.getSalgodeudor();
        double saldomoroso = saldocli.getSaldomoroso();

        if (saldodebe <= 0 && saldomoroso <= 0) {
            predao.ActualizarEstadoPrestamo(idcliente);
            //EstadoPrestamo.setText("CANCELADO");
            //idprestamo = Integer.parseInt(nroprestamo.getText());
            predao.EliminarPrestamo(idprestamo);
            JOptionPane.showMessageDialog(this, "El cliente ha finalizado el pago del prestamo");
            predao.ActualizarDespuesDeEliminacionAutomatica();
        }

    }
    void limpiartablacuota() {
        for (int i = 0; i < modelo3.getRowCount(); i++) {
            modelo3.removeRow(i);
            i = i - 1;
        }
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton BtnBuscar;
    private javax.swing.JButton btnhablilitar;
    private javax.swing.JButton btnpagar;
    private com.toedter.calendar.JDateChooser desde;
    private com.toedter.calendar.JDateChooser hasta;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tablaclientes;
    // End of variables declaration//GEN-END:variables
}
