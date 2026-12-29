package VistaV2;

import DaoV2.PrestamoConsultaDaoV2;
import DaoV2.PrestamoConsultaDaoV2.Cliente;
import DaoV2.PrestamoConsultaDaoV2.Plan;
import ServicioV2.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

/** Migracion de cartera historica con confirmacion contractual y abonos previos. */
public final class PanelPrestamoHistoricoV2 extends JPanel {
    private static final DateTimeFormatter F=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private static final Color AZUL = PremiumUIV2.AZUL, FONDO = PremiumUIV2.FONDO, BORDE = PremiumUIV2.LINEA;
    private final PrestamoConsultaDaoV2 dao=new PrestamoConsultaDaoV2();
    private final JComboBox<Cliente> clientes=new JComboBox<>();
    private final JTextField clienteElegido=new JTextField("Seleccioná un cliente...");
    private final JButton buscarCliente=boton("⌕  Buscar cliente",new Color(27,84,163));
    private final JButton elegirPlan=boton("⌕  Buscar plan",new Color(27,84,163));
    private final JLabel moraPlan=new JLabel("Mora: seleccioná un plan");
    private final JComboBox<Plan> planes=new JComboBox<>();
    private final JTextField capital=new JTextField();
    private final SelectorFechaHistoricaV2 otorgamiento=new SelectorFechaHistoricaV2(LocalDate.now().minusMonths(1));
    private final SelectorFechaHistoricaV2 vencimiento=new SelectorFechaHistoricaV2(LocalDate.now());
    private final JTextField origen=new JTextField("MANUAL"), referencia=new JTextField();
    private BienFinanciadoV2 bien;
    private final java.util.List<AbonoHistoricoV2> adicionales=new ArrayList<>();
    private final JTextArea motivo=new JTextArea("Migración de cartera anterior a Prestamin V2",2,30);
    private final JCheckBox reconstruir=new JCheckBox("Confirmo que esta versión reproduce las condiciones del contrato original");
    private final JLabel avisoPlan=new JLabel(" ");
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Nº","Vencimiento","Importe cuota","Abonado anteriormente","Fecha del abono","Saldo pendiente"},0){
        @Override public boolean isCellEditable(int r,int c){return c>=1&&c<=4;}
    };
    private final JTable tabla=new JTable(modelo);
    private final JLabel resumen=new JLabel("Simulá el cronograma para ver las cuotas.");
    private final JButton guardar=boton("✓  Registrar préstamo histórico",new Color(21,119,89));
    private boolean simulada=false,actualizando=false;
    private BigDecimal totalSimulado=BigDecimal.ZERO;

    public PanelPrestamoHistoricoV2() { this(true); }
    PanelPrestamoHistoricoV2(boolean consultarDatos) {
        setLayout(new BorderLayout(0,3));setBackground(FONDO);setBorder(BorderFactory.createEmptyBorder(2,6,4,6));
        JPanel superior=new JPanel();superior.setOpaque(false);superior.setLayout(new BoxLayout(superior,BoxLayout.Y_AXIS));
        JPanel datos=tarjeta("01   DATOS DEL PRÉSTAMO");
        JPanel campos=new JPanel(new GridBagLayout());campos.setOpaque(false);
        clienteElegido.setEditable(false);clienteElegido.setBackground(Color.WHITE);
        JPanel selectorCliente=new JPanel(new BorderLayout(8,0));selectorCliente.setOpaque(false);selectorCliente.add(clienteElegido,BorderLayout.CENTER);selectorCliente.add(buscarCliente,BorderLayout.EAST);
        clientes.setVisible(false);
        buscarCliente.addActionListener(e->{java.util.List<Cliente> opciones=new ArrayList<>();for(int i=0;i<clientes.getItemCount();i++)opciones.add(clientes.getItemAt(i));
            Cliente c=SelectorPrestaminV2.buscar(this,"Buscar cliente por nombre o DNI",opciones,x->String.valueOf(x));
            if(c!=null){clientes.setSelectedItem(c);clienteElegido.setText(String.valueOf(c));}});
        agregarCampo(campos,0,0,"CLIENTE",selectorCliente);agregarCampo(campos,0,1,"CAPITAL ORIGINAL",capital);
        agregarCampo(campos,1,0,"FECHA DE OTORGAMIENTO",otorgamiento);agregarCampo(campos,1,1,"PRIMER VENCIMIENTO",vencimiento);
        agregarCampo(campos,2,0,"ORIGEN DE CARTERA",origen);agregarCampo(campos,2,1,"REFERENCIA EXTERNA ÚNICA",referencia);
        datos.add(campos,BorderLayout.CENTER);superior.add(datos);superior.add(Box.createVerticalStrut(5));
        JPanel condiciones=tarjeta("02   CONDICIONES DEL CONTRATO");
        JPanel contenido=new JPanel(new BorderLayout(8,8));contenido.setOpaque(false);
        JPanel planFila=new JPanel(new BorderLayout(10,0));planFila.setOpaque(false);
        JButton buscar=boton("↻  Buscar versiones",new Color(32,94,171));buscar.addActionListener(e->cargarPlanes());
        JTextField planElegido=new JTextField("Seleccioná un plan financiero...");planElegido.setEditable(false);planElegido.setBackground(Color.WHITE);
        JPanel selectorPlan=new JPanel(new BorderLayout(8,0));selectorPlan.setOpaque(false);selectorPlan.add(planElegido,BorderLayout.CENTER);selectorPlan.add(elegirPlan,BorderLayout.EAST);
        planes.setVisible(false);
        elegirPlan.addActionListener(e->{java.util.List<Plan> opciones=new ArrayList<>();for(int i=0;i<planes.getItemCount();i++)opciones.add(planes.getItemAt(i));
            Plan elegido=SelectorPrestaminV2.buscar(this,"Buscar plan financiero",opciones,x->SelectorPrestaminV2.mora(x.idVersion));
            if(elegido!=null){planes.setSelectedItem(elegido);planElegido.setText(String.valueOf(elegido));}});
        planes.addActionListener(e->{Plan p=(Plan)planes.getSelectedItem();planElegido.setText(p==null?"Seleccioná un plan financiero...":String.valueOf(p));moraPlan.setText(p==null?"Mora: seleccioná un plan":SelectorPrestaminV2.mora(p.idVersion));});
        planFila.add(selectorPlan,BorderLayout.CENTER);
        JPanel accionesPlan=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));accionesPlan.setOpaque(false);
        JButton nuevoPlan=boton("+  Plan histórico propio",new Color(21,119,89));
        nuevoPlan.addActionListener(e->{try{
            DialogoPlanHistoricoV2 d=new DialogoPlanHistoricoV2(SwingUtilities.getWindowAncestor(this),otorgamiento.getFecha());
            d.setVisible(true);
            if(d.getVersionCreada()>0){cargarPlanes();for(int i=0;i<planes.getItemCount();i++)if(planes.getItemAt(i).idVersion==d.getVersionCreada()){planes.setSelectedIndex(i);break;}}
        }catch(Exception ex){error(ex);}});
        JButton datosBien=boton("Datos del bien",new Color(27,84,163));
        datosBien.addActionListener(e->pedirBien());accionesPlan.add(datosBien);
        accionesPlan.add(nuevoPlan);accionesPlan.add(buscar);
        planFila.add(accionesPlan,BorderLayout.EAST);
        contenido.add(planFila,BorderLayout.NORTH);
        JPanel detalle=new JPanel();detalle.setOpaque(false);detalle.setLayout(new BoxLayout(detalle,BoxLayout.Y_AXIS));
        avisoPlan.setForeground(new Color(157,83,18));avisoPlan.setFont(new Font("SansSerif",Font.BOLD,12));
        reconstruir.setOpaque(false);reconstruir.setForeground(AZUL);reconstruir.setVisible(false);
        detalle.add(moraPlan);detalle.add(Box.createVerticalStrut(4));detalle.add(avisoPlan);detalle.add(reconstruir);contenido.add(detalle,BorderLayout.CENTER);
        JPanel motivoPanel=new JPanel(new BorderLayout(0,3));motivoPanel.setOpaque(false);
        JLabel motivoLabel=new JLabel("MOTIVO / REFERENCIA DE MIGRACIÓN");motivoLabel.setForeground(AZUL);
        motivo.setLineWrap(true);motivo.setWrapStyleWord(true);motivo.setBorder(BorderFactory.createEmptyBorder(7,8,7,8));
        JScrollPane motScroll=new JScrollPane(motivo);motScroll.setPreferredSize(new Dimension(100,42));
        motivoPanel.add(motivoLabel,BorderLayout.NORTH);motivoPanel.add(motScroll,BorderLayout.CENTER);
        contenido.add(motivoPanel,BorderLayout.SOUTH);condiciones.add(contenido,BorderLayout.CENTER);
        superior.add(condiciones);superior.add(Box.createVerticalStrut(5));
        JPanel acciones=new JPanel(new TemaPremiumV2.Flujo(FlowLayout.RIGHT,9,0));acciones.setOpaque(false);
        JButton simular=boton("▦  Simular cuotas",new Color(27,84,163));simular.addActionListener(e->simular());
        guardar.setEnabled(false);guardar.addActionListener(e->guardar());
        JButton masAbonos=boton("Abonos múltiples / mora",AZUL);masAbonos.addActionListener(e->editarAbonos());
        JButton importarExcel=boton("Importar Excel",AZUL);importarExcel.addActionListener(e->new DialogImportacionCarteraV2(SwingUtilities.getWindowAncestor(this)).setVisible(true));
        acciones.add(importarExcel);acciones.add(masAbonos);acciones.add(simular);acciones.add(guardar);
        JScrollPane desplazamientoFormulario = new JScrollPane(superior,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        desplazamientoFormulario.setBorder(null);
        desplazamientoFormulario.getVerticalScrollBar().setUnitIncrement(18);
        desplazamientoFormulario.setPreferredSize(new Dimension(700, 340));
        JPanel tablaPanel=tarjeta("03   CRONOGRAMA Y ABONOS ANTERIORES");
        tabla.setRowHeight(26);tabla.setSelectionBackground(new Color(219,235,253));tabla.setSelectionForeground(AZUL);
        tabla.setGridColor(new Color(233,239,247));tabla.setShowVerticalLines(false);
        tabla.setFont(new Font("SansSerif",Font.PLAIN,12));
        JTableHeader th=tabla.getTableHeader();th.setBackground(new Color(31,89,161));th.setForeground(Color.WHITE);
        th.setFont(new Font("SansSerif",Font.BOLD,12));th.setPreferredSize(new Dimension(100,28));
        tabla.getColumnModel().getColumn(0).setMaxWidth(50);
        tabla.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(new JTextField()));
        modelo.addTableModelListener(e->{if(!actualizando && e.getType()==javax.swing.event.TableModelEvent.UPDATE && (e.getColumn()>=1&&e.getColumn()<=4))actualizarSaldos();});
        JScrollPane scroll=new JScrollPane(tabla);scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        tablaPanel.add(scroll,BorderLayout.CENTER);
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                desplazamientoFormulario, tablaPanel);
        division.setResizeWeight(0.45);
        division.setContinuousLayout(true);
        division.setOneTouchExpandable(true);
        division.setBorder(null);
        desplazamientoFormulario.setMinimumSize(new Dimension(0,80));
        tablaPanel.setMinimumSize(new Dimension(0,100));
        SwingUtilities.invokeLater(() -> division.setDividerLocation(0.48));
        add(division,BorderLayout.CENTER);
        JPanel pie=new JPanel(new BorderLayout());pie.setOpaque(false);pie.setBorder(BorderFactory.createEmptyBorder(4,4,0,4));
        resumen.setFont(new Font("SansSerif",Font.BOLD,13));resumen.setForeground(AZUL);pie.add(resumen,BorderLayout.CENTER);
        pie.add(acciones,BorderLayout.SOUTH);
        add(pie,BorderLayout.SOUTH);
        DocumentListener inval=new DocumentListener(){public void insertUpdate(DocumentEvent e){invalidar();}public void removeUpdate(DocumentEvent e){invalidar();}public void changedUpdate(DocumentEvent e){invalidar();}};
        capital.getDocument().addDocumentListener(inval);otorgamiento.getCampo().getDocument().addDocumentListener(inval);
        vencimiento.getCampo().getDocument().addDocumentListener(inval);
        otorgamiento.getCampo().getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){SwingUtilities.invokeLater(()->actualizarAviso());}
            public void removeUpdate(DocumentEvent e){SwingUtilities.invokeLater(()->actualizarAviso());}
            public void changedUpdate(DocumentEvent e){SwingUtilities.invokeLater(()->actualizarAviso());}
        });
        planes.addActionListener(e->{invalidar();actualizarAviso();});clientes.addActionListener(e->invalidar());
        if(consultarDatos) try{for(Cliente c:dao.clientes())clientes.addItem(c);clientes.setSelectedIndex(-1);cargarPlanes();}catch(Exception e){error(e);}
    }
    private JPanel tarjeta(String nombre){
        JPanel p=new JPanel(new BorderLayout(5,4));p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),BorderFactory.createEmptyBorder(5,8,5,8)));
        JLabel titulo=new JLabel(nombre.replaceFirst("^\\d+\\s+", ""), PremiumUIV2.icono(TemaPremiumV2.iconoPara(nombre),16,PremiumUIV2.VIOLETA), SwingConstants.LEFT);titulo.setForeground(AZUL);titulo.setFont(new Font("SansSerif",Font.BOLD,13));
        p.add(titulo,BorderLayout.NORTH);return p;
    }
    private void agregarCampo(JPanel panel,int fila,int columna,String titulo,JComponent comp){
        GridBagConstraints g=new GridBagConstraints();g.gridx=columna;g.gridy=fila;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;
        g.insets=new Insets(2,columna==0?0:6,2,columna==0?6:0);
        JPanel celda=new JPanel(new BorderLayout(0,3));celda.setOpaque(false);
        JLabel label=new JLabel(titulo);label.setForeground(AZUL);label.setFont(new Font("SansSerif",Font.BOLD,11));
        comp.setPreferredSize(new Dimension(120,28));celda.add(label,BorderLayout.NORTH);celda.add(comp,BorderLayout.CENTER);
        panel.add(celda,g);
    }
    private JButton boton(String texto,Color fondo){
        JButton b=new JButton(texto);b.setBackground(fondo);b.setForeground(Color.WHITE);b.setOpaque(true);
        b.setFocusPainted(false);b.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        b.setFont(new Font("SansSerif",Font.BOLD,12));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
    private void invalidar(){if(!actualizando){simulada=false;guardar.setEnabled(false);}}
    private BigDecimal dinero(Object o){return new BigDecimal(String.valueOf(o).trim().replace(",","."));}
    private void cargarPlanes(){
        try{
            LocalDate fecha=otorgamiento.getFecha();actualizando=true;planes.removeAllItems();
            for(Plan p:dao.planesParaMigracion(fecha))planes.addItem(p);planes.setSelectedIndex(-1);
            actualizando=false;invalidar();actualizarAviso();
            if(planes.getItemCount()==0)throw new IllegalArgumentException("No hay versiones de planes registradas. Creá un plan antes de migrar.");
        }catch(Exception e){actualizando=false;error(e);}
    }
    private void actualizarAviso(){
        Plan p=(Plan)planes.getSelectedItem();if(p==null)return;
        try{
            boolean vigente=dao.versionVigenteEnFecha(p.idVersion,otorgamiento.getFecha());
            reconstruir.setVisible(!vigente);reconstruir.setSelected(false);
            avisoPlan.setText(vigente?"✓ Esta versión estaba vigente en la fecha indicada.":
                "⚠ La versión elegida NO estaba vigente en la fecha histórica.");
        }catch(Exception e){avisoPlan.setText("No se pudo validar la vigencia del plan: "+e.getMessage());reconstruir.setVisible(true);reconstruir.setSelected(false);}
        revalidate();repaint();
    }
    private void simular(){
        try{
            LocalDate inicio=otorgamiento.getFecha(),primera=vencimiento.getFecha();
            if(inicio.isAfter(LocalDate.now())||primera.isBefore(inicio))throw new IllegalArgumentException("Revisá las fechas: el otorgamiento no puede ser futuro y el primer vencimiento debe ser posterior.");
            Plan p=(Plan)planes.getSelectedItem();Cliente c=(Cliente)clientes.getSelectedItem();
            if(p==null||c==null)throw new IllegalArgumentException("Seleccioná cliente y plan");
            if("BIEN".equalsIgnoreCase(p.tipo)&&bien==null)throw new IllegalArgumentException("Completá primero Datos del bien.");
            if(!dao.versionVigenteEnFecha(p.idVersion,inicio)&&!reconstruir.isSelected())throw new IllegalArgumentException("La versión no estaba vigente en esa fecha. Confirmá que coincide con el contrato original.");
            SimuladorPrestamoServiceV2.Resultado r=new SimuladorPrestamoServiceV2().simular(c.id,p,dinero(capital.getText()),primera);
            actualizando=true;modelo.setRowCount(0);adicionales.clear();int n=0;
            for(CalculadoraPrestamoV2.CuotaCalculada q:r.cuotas){n++;modelo.addRow(new Object[]{n,q.getVencimiento().format(F),q.getImporte(),"0.00","",q.getImporte()});}
            actualizando=false;totalSimulado=r.total;simulada=true;guardar.setEnabled(true);actualizarSaldos();
        }catch(Exception e){actualizando=false;error(e);}
    }
    private void actualizarSaldos(){
        try{
            if(tabla.isEditing())return;
            actualizando=true;BigDecimal abonado=BigDecimal.ZERO;
            for(int i=0;i<modelo.getRowCount();i++){
                BigDecimal cuota=dinero(modelo.getValueAt(i,2)),pagado=dinero(modelo.getValueAt(i,3));
                if(pagado.signum()<0||pagado.compareTo(cuota)>0)throw new IllegalArgumentException("Abono inválido en cuota "+(i+1));
                for(AbonoHistoricoV2 a:adicionales)if(a.numeroCuota==i+1&&"CUOTA".equals(a.componente))pagado=pagado.add(a.importe);
                if(pagado.compareTo(cuota)>0)throw new IllegalArgumentException("Abonos múltiples superan cuota "+(i+1));
                modelo.setValueAt(cuota.subtract(pagado),i,5);abonado=abonado.add(pagado);
            }
            resumen.setText("Pactado: $"+totalSimulado+" | Pagado cuota: $"+abonado+" | Saldo cuota: $"+totalSimulado.subtract(abonado)+" | Movimientos adicionales: "+adicionales.size());
        }catch(Exception ex){resumen.setText("Revisá los abonos: "+ex.getMessage());}
        finally{actualizando=false;}
    }
    private void guardar(){if(!simulada)return;try{
        if(tabla.isEditing())tabla.getCellEditor().stopCellEditing();
        Cliente c=(Cliente)clientes.getSelectedItem();Plan p=(Plan)planes.getSelectedItem();
        LocalDate inicio=otorgamiento.getFecha(),primera=vencimiento.getFecha();
        String just=motivo.getText().trim();if(just.length()<15||just.length()>500)throw new IllegalArgumentException("Motivo entre 15 y 500 caracteres");
        boolean vigente=dao.versionVigenteEnFecha(p.idVersion,inicio);
        if(!vigente&&!reconstruir.isSelected())throw new IllegalArgumentException("Falta autorización de reconstrucción contractual");
        PrestamoServiceV2.validarReferencia(origen.getText(),referencia.getText());
        java.util.List<AbonoHistoricoV2> abonos=new ArrayList<>(adicionales);
        java.util.List<CalculadoraPrestamoV2.CuotaCalculada> cronograma=new ArrayList<>();
        BigDecimal totalPagado=adicionales.stream().filter(a->"CUOTA".equals(a.componente)).map(a->a.importe).reduce(BigDecimal.ZERO,BigDecimal::add);
        for(int i=0;i<modelo.getRowCount();i++){
            BigDecimal importe=dinero(modelo.getValueAt(i,3)),cuota=dinero(modelo.getValueAt(i,2));
            cronograma.add(new CalculadoraPrestamoV2.CuotaCalculada(i+1,LocalDate.parse(String.valueOf(modelo.getValueAt(i,1)),F),cuota));
            if(importe.signum()<0||importe.compareTo(cuota)>0)throw new IllegalArgumentException("Abono inválido en cuota "+(i+1));
            if(importe.signum()>0){
                String f=String.valueOf(modelo.getValueAt(i,4)).trim();
                if(f.isEmpty())throw new IllegalArgumentException("Falta fecha de pago en cuota "+(i+1));
                LocalDate fechaPago=LocalDate.parse(f,F);
                if(fechaPago.isBefore(inicio)||fechaPago.isAfter(LocalDate.now()))throw new IllegalArgumentException("Fecha de abono fuera de rango en cuota "+(i+1));
                abonos.add(new AbonoHistoricoV2(i+1,fechaPago,importe));totalPagado=totalPagado.add(importe);
            }
        }
        PrestamoServiceV2.validarCronograma(cronograma,p.cuotas,totalSimulado,inicio);
        BigDecimal[] validacion=ImportadorCarteraExcelV2.validarAbonos(cronograma,abonos,p,inicio,LocalDate.now());
        String mensaje="Cliente: "+c+"\nPlan: "+p+"\nCapital: $"+capital.getText()+
            "\nAbonos cuota importados: $"+totalPagado+"\nSaldo de cuotas: $"+validacion[0]+"\nMora pendiente hoy: $"+validacion[1]+
            (vigente?"":"\n\nATENCIÓN: Se reconstruye un contrato con una versión de plan posterior.")+
            "\n\n¿Confirmás la importación sin movimientos en caja actual?";
        if(JOptionPane.showConfirmDialog(this,mensaje,"Confirmar migración",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
        guardar.setEnabled(false);
        final BienFinanciadoV2 bienFinal="BIEN".equalsIgnoreCase(p.tipo)?bien:null;
        final boolean reconstruccion=!vigente&&reconstruir.isSelected();
        final BigDecimal monto=dinero(capital.getText());
        final String fuente=origen.getText().trim(), ref=referencia.getText().trim();
        // Deshabilitar edición durante el alta; el identificador externo evita reimportación.
        java.util.List<Component> bloquear=new ArrayList<>();bloquearComponentes(this,bloquear);
        new SwingWorker<Integer,Void>(){
            protected Integer doInBackground()throws Exception{return new PrestamoServiceV2().registrarHistoricoCompleto(c.id,p.idVersion,monto,inicio,primera,just,abonos,reconstruccion,bienFinal,cronograma,fuente,ref);}
            protected void done(){for(Component comp:bloquear)comp.setEnabled(true);
                try{int id=get();JOptionPane.showMessageDialog(PanelPrestamoHistoricoV2.this,"Préstamo histórico #"+id+" registrado. Movimientos: "+abonos.size());
                    simulada=false;modelo.setRowCount(0);adicionales.clear();referencia.setText("");resumen.setText("Préstamo #"+id+" registrado.");
                }catch(Exception e){error(new Exception(e.getCause()==null?e.getMessage():e.getCause().getMessage()));}
                guardar.setEnabled(simulada);
            }
        }.execute();

    }catch(Exception e){guardar.setEnabled(simulada);error(e);}}
    private static void bloquearComponentes(Component c,java.util.List<Component> lista){
        if(c.isEnabled()){lista.add(c);c.setEnabled(false);}
        if(c instanceof Container cont)for(Component hijo:cont.getComponents())bloquearComponentes(hijo,lista);
    }
    private void pedirBien(){
        JTextField descripcion=new JTextField(bien==null?"":bien.descripcion,24),precio=new JTextField(bien==null?"":bien.precio.toPlainString()),anticipo=new JTextField(bien==null?"0":bien.anticipo.toPlainString());
        JPanel p=new JPanel(new GridLayout(0,2,6,6));p.add(new JLabel("Descripción, marca, modelo / serie"));p.add(descripcion);p.add(new JLabel("Precio original"));p.add(precio);p.add(new JLabel("Anticipo original"));p.add(anticipo);
        if(JOptionPane.showConfirmDialog(this,p,"Bien financiado histórico",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)try{
            BienFinanciadoV2 b=new BienFinanciadoV2(descripcion.getText(),dinero(precio.getText()),dinero(anticipo.getText()));b.validar();bien=b;capital.setText(b.capitalFinanciado().toPlainString());invalidar();
        }catch(Exception ex){error(ex);}
    }
    private void editarAbonos(){
        if(!simulada){error(new Exception("Simulá primero las cuotas."));return;}
        DefaultTableModel m=new DefaultTableModel(new String[]{"Nº cuota","Fecha DD/MM/AAAA","Importe","Componente"},0);
        for(AbonoHistoricoV2 a:adicionales)m.addRow(new Object[]{a.numeroCuota,a.fecha.format(F),a.importe,a.componente});
        JTable t=new JTable(m);t.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(new JComboBox<>(new String[]{"CUOTA","MORA","CONDONACION"})));
        JButton agregar=new JButton("Agregar movimiento"),quitar=new JButton("Quitar fila");agregar.addActionListener(e->m.addRow(new Object[]{1,"","", "CUOTA"}));quitar.addActionListener(e->{if(t.getSelectedRow()>=0)m.removeRow(t.getSelectedRow());});
        JPanel p=new JPanel(new BorderLayout());p.add(new JLabel("Movimientos adicionales a los abonos de la tabla principal. Usá fechas reales."),BorderLayout.NORTH);p.add(new JScrollPane(t),BorderLayout.CENTER);JPanel b=new JPanel();b.add(agregar);b.add(quitar);p.add(b,BorderLayout.SOUTH);p.setPreferredSize(new Dimension(680,300));
        if(JOptionPane.showConfirmDialog(this,p,"Historial de abonos y mora",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION)try{
            if(t.isEditing())t.getCellEditor().stopCellEditing();java.util.List<AbonoHistoricoV2> lista=new ArrayList<>();
            for(int i=0;i<m.getRowCount();i++){int n=Integer.parseInt(m.getValueAt(i,0).toString());if(n>modelo.getRowCount())throw new IllegalArgumentException("Cuota inexistente");lista.add(new AbonoHistoricoV2(n,LocalDate.parse(m.getValueAt(i,1).toString(),F),dinero(m.getValueAt(i,2)),m.getValueAt(i,3).toString()));}
            adicionales.clear();adicionales.addAll(lista);actualizarSaldos();
        }catch(Exception ex){error(ex);}
    }
    private void error(Exception e){JOptionPane.showMessageDialog(this,e.getMessage(),"Préstamo histórico",JOptionPane.ERROR_MESSAGE);}
}
