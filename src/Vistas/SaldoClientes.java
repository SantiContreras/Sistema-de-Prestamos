/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JInternalFrame.java to edit this template
 */
package Vistas;

import Modelo.ClienteSaldos;
import ModeloDao.SaldoDao;
import configuracion.ColorearHeaderCuotaTikect;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class SaldoClientes extends javax.swing.JInternalFrame {

    SaldoDao saldodao = new SaldoDao();
    ColorearHeaderCuotaTikect ColorHeaderTicket = new ColorearHeaderCuotaTikect();
    DefaultTableModel modelo = new DefaultTableModel();
    int id;
    TableRowSorter trs;

    public SaldoClientes() {
        initComponents();
        modernizarSaldo();
        trs = Vistas.componentes.FiltroTabla.instalar(tablaclientessaldos, txtfiltro);
        listaclientesysaldos();
        tablaclientessaldos.getTableHeader().setDefaultRenderer(ColorHeaderTicket);
    }

    private void modernizarSaldo(){
        setTitle("Saldo de clientes · Administración");
        setResizable(true);
        getContentPane().setBackground(new java.awt.Color(245,248,253));
        jPanel2.setBackground(new java.awt.Color(22,62,105));
        jPanel1.setBackground(new java.awt.Color(245,248,253));
        txtfiltro.setFont(new java.awt.Font("Segoe UI",java.awt.Font.PLAIN,14));
        txtfiltro.setBackground(java.awt.Color.WHITE);
        txtfiltro.setForeground(new java.awt.Color(30,55,83));
        txtfiltro.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createLineBorder(new java.awt.Color(180,204,228)),
            javax.swing.BorderFactory.createEmptyBorder(5,8,5,8)));
        for(javax.swing.JButton b:new javax.swing.JButton[]{btnmodificar,btneliminar}){
            b.setFont(new java.awt.Font("Segoe UI",java.awt.Font.BOLD,12));
            b.setFocusPainted(false);
            b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            b.setBorder(javax.swing.BorderFactory.createEmptyBorder(8,15,8,15));
        }
        btnmodificar.setBackground(new java.awt.Color(35,104,198));
        btnmodificar.setForeground(java.awt.Color.WHITE);
        btneliminar.setBackground(new java.awt.Color(242,229,231));
        btneliminar.setForeground(new java.awt.Color(145,35,48));
        tablaclientessaldos.setFont(new java.awt.Font("Segoe UI",java.awt.Font.PLAIN,12));
        tablaclientessaldos.setRowHeight(30);
        tablaclientessaldos.setSelectionBackground(new java.awt.Color(214,231,253));
        tablaclientessaldos.setSelectionForeground(new java.awt.Color(24,55,95));
        tablaclientessaldos.setShowVerticalLines(false);
        tablaclientessaldos.setGridColor(new java.awt.Color(229,236,245));
        tablaclientessaldos.getTableHeader().setPreferredSize(new java.awt.Dimension(0,34));
        tablaclientessaldos.setDefaultRenderer(Object.class,new javax.swing.table.DefaultTableCellRenderer(){
            @Override public java.awt.Component getTableCellRendererComponent(javax.swing.JTable t,Object v,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                setHorizontalAlignment(col<3?javax.swing.SwingConstants.LEFT:javax.swing.SwingConstants.RIGHT);
                if(!selected){setBackground(row%2==0?java.awt.Color.WHITE:new java.awt.Color(241,247,254));setForeground(new java.awt.Color(30,55,83));}
                return this;
            }
        });
    }

    void listaclientesysaldos() {
        modelo = (DefaultTableModel) tablaclientessaldos.getModel();
        List<ClienteSaldos> listaclisal = saldodao.ListarClientesSaldos();
        Object[] objeto = new Object[6];

        for (int i = 0; i < listaclisal.size(); i++) {

            objeto[0] = listaclisal.get(i).getIdcliente();
            objeto[1] = listaclisal.get(i).getNombre();
            objeto[2] = listaclisal.get(i).getApellido();
            objeto[3] = listaclisal.get(i).getDebe();
            objeto[4] = listaclisal.get(i).getPagado();
            objeto[5] = listaclisal.get(i).getAtraso();

            modelo.addRow(objeto);

            tablaclientessaldos.setModel(modelo);

        }

    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        txtfiltro = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        tablaclientessaldos = new javax.swing.JTable();
        btnmodificar = new javax.swing.JButton();
        btneliminar = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        txtdebe = new javax.swing.JTextField();
        txtpagado = new javax.swing.JTextField();
        txtatraso = new javax.swing.JTextField();
        jLabel4 = new javax.swing.JLabel();
        txtid = new javax.swing.JTextField();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 0, Short.MAX_VALUE)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 466, Short.MAX_VALUE)
        );

        jPanel2.setBackground(new java.awt.Color(0, 0, 0));

        jLabel5.setFont(new java.awt.Font("Tahoma", 0, 18)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(0, 153, 102));
        jLabel5.setText("Buscar:");

        jLabel6.setFont(new java.awt.Font("Tahoma", 0, 24)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(0, 153, 102));
        jLabel6.setText("Saldo clientes");

        txtfiltro.setBackground(new java.awt.Color(51, 51, 51));
        txtfiltro.setFont(new java.awt.Font("Tahoma", 0, 14)); // NOI18N
        txtfiltro.setForeground(new java.awt.Color(0, 255, 153));
        txtfiltro.setBorder(javax.swing.BorderFactory.createEtchedBorder(javax.swing.border.EtchedBorder.RAISED));
        txtfiltro.setCaretColor(new java.awt.Color(255, 255, 255));
        txtfiltro.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                txtfiltroKeyTyped(evt);
            }
        });

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap(688, Short.MAX_VALUE)
                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 67, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(txtfiltro, javax.swing.GroupLayout.PREFERRED_SIZE, 188, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
            .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(jPanel2Layout.createSequentialGroup()
                    .addGap(30, 30, 30)
                    .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 164, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addContainerGap(777, Short.MAX_VALUE)))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap(28, Short.MAX_VALUE)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtfiltro, javax.swing.GroupLayout.PREFERRED_SIZE, 29, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel5))
                .addGap(21, 21, 21))
            .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                    .addContainerGap(32, Short.MAX_VALUE)
                    .addComponent(jLabel6)
                    .addGap(17, 17, 17)))
        );

        tablaclientessaldos.setFont(new java.awt.Font("Tahoma", 0, 14)); // NOI18N
        tablaclientessaldos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "IdClientes", "Nombre", "Apellido", "Saldo Debe", "Saldo Pagado", "Saldo atraso"
            }
        ));
        tablaclientessaldos.setRowHeight(20);
        tablaclientessaldos.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tablaclientessaldosMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(tablaclientessaldos);

        btnmodificar.setText("Modificar");
        btnmodificar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnmodificarActionPerformed(evt);
            }
        });

        btneliminar.setText("Eliminar");
        btneliminar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btneliminarActionPerformed(evt);
            }
        });

        jLabel1.setText("Saldo Debe");

        jLabel2.setText("Saldo Pagado");

        jLabel3.setText("Saldo Atraso:");

        jLabel4.setText("Id cliente:");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addGap(30, 30, 30)
                                .addComponent(txtdebe, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel2)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtpagado, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel3)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtatraso, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel4)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtid, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnmodificar, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(btneliminar, javax.swing.GroupLayout.PREFERRED_SIZE, 101, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 678, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addGap(18, 18, 18)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 221, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(17, 17, 17)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel1)
                                    .addComponent(txtdebe, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel2)
                                    .addComponent(txtpagado, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel3)
                                    .addComponent(txtatraso, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                    .addComponent(jLabel4)
                                    .addComponent(txtid, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(btnmodificar)
                            .addComponent(btneliminar))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void tablaclientessaldosMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tablaclientessaldosMouseClicked
        int seleccionar = tablaclientessaldos.getSelectedRow();
        id = Integer.parseInt((tablaclientessaldos.getValueAt(seleccionar, 0).toString()));
        txtdebe.setText(tablaclientessaldos.getValueAt(seleccionar, 3).toString());
        txtpagado.setText(tablaclientessaldos.getValueAt(seleccionar, 4).toString());
        txtatraso.setText(tablaclientessaldos.getValueAt(seleccionar, 5).toString());
        txtid.setText(tablaclientessaldos.getValueAt(seleccionar, 0).toString());
    }//GEN-LAST:event_tablaclientessaldosMouseClicked

    private void btnmodificarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnmodificarActionPerformed
        modificarsaldos();
        limpiartabla();
        listaclientesysaldos();
    }//GEN-LAST:event_btnmodificarActionPerformed

    private void btneliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btneliminarActionPerformed
        EliminarSaldo();
        limpiartabla();
        listaclientesysaldos();
    }//GEN-LAST:event_btneliminarActionPerformed

    private void txtfiltroKeyTyped(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtfiltroKeyTyped
        txtfiltro.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(final KeyEvent e) {
                // Llamamos al método encargado de realizar el filtro
                filtro();
            }
        });
        // Inicializamos el objeto trsfiltro de la clase TableRowSorter con
        // el modelo de la tabla, que para nuestro caso es tabladatos
        trs = new TableRowSorter(modelo);
        // Añadimos al Jtable el filtro trsfiltro
        tablaclientessaldos.setRowSorter(trs);
    }//GEN-LAST:event_txtfiltroKeyTyped

    void modificarsaldos() {
        double debe = Double.parseDouble(txtdebe.getText());
        double pagado = Double.parseDouble(txtpagado.getText());
        double atraso = Double.parseDouble(txtatraso.getText());

        saldodao.ActualizarSaldo(debe, pagado, atraso, id);
        JOptionPane.showConfirmDialog(this, "Desea actualizar el saldo del cliente?");

    }

    void EliminarSaldo() {
        JOptionPane.showConfirmDialog(this, "Desea eliminar el saldo del cliente?");
        saldodao.EliminarSaldo(id);
    }

    void limpiartabla() {
        for (int i = 0; i < modelo.getRowCount(); i++) {
            modelo.removeRow(i);
            i = i - 1;
        }
    }

    public void filtro() {
        if(trs==null){trs=Vistas.componentes.FiltroTabla.instalar(tablaclientessaldos,txtfiltro);return;}
        String q=txtfiltro.getText()==null?"":txtfiltro.getText().trim();
        trs.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?i)"+java.util.regex.Pattern.quote(q)));
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btneliminar;
    private javax.swing.JButton btnmodificar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tablaclientessaldos;
    private javax.swing.JTextField txtatraso;
    private javax.swing.JTextField txtdebe;
    private javax.swing.JTextField txtfiltro;
    private javax.swing.JTextField txtid;
    private javax.swing.JTextField txtpagado;
    // End of variables declaration//GEN-END:variables
}
