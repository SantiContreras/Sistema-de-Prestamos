package VistaV2;

import ServicioV2.AgendaCuotasV2;
import ServicioV2.AgendaOperativaV2;
import ServicioV2.AgendaOperativaV2.Fila;
import ServicioV2.AgendaOperativaV2.Periodo;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

/** Agenda independiente de caja: una fila por préstamo, sin registrar pagos. */
public final class PanelAgendaCobrosV2 extends JPanel {
    private static final Color ROJO=new Color(164,45,59), AZUL=PremiumUIV2.AZUL, VIOLETA=PremiumUIV2.VIOLETA;
    private static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final BiConsumer<Integer,Integer> abrirCobranza;
    private final JComboBox<Periodo> periodo=new JComboBox<>(Periodo.values());
    private final JTextField buscar=new JTextField();
    private final JButton actualizar=PremiumUIV2.boton("Actualizar",AZUL,"actualizar");
    private final JButton cobrar=PremiumUIV2.boton("Abrir cobranza",VIOLETA,"cobro");
    private final JLabel estado=label("Consultando cartera…",11,PremiumUIV2.SUAVE,false),
            resumen=label(" ",12,AZUL,true), detalle=label("Seleccioná un préstamo",15,AZUL,true),
            desglose=label(" ",12,PremiumUIV2.SUAVE,false), importe=label("—",22,AZUL,true),
            revisar=label(" ",12,ROJO,true), tituloDetalle=label("Primera cuota pendiente del préstamo",11,PremiumUIV2.SUAVE,false);
    private final EnumMap<Periodo,JLabel> numeros=new EnumMap<>(Periodo.class), montos=new EnumMap<>(Periodo.class);
    private List<AgendaCuotasV2.Cuota> cuotas=List.of();
    private LocalDate corte=LocalDate.now();
    private List<Fila> filas=List.of();
    private boolean ocupado, disponible;
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Cliente / préstamo","Primera del período","Cuotas","Situación","Total del período"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
        @Override public Class<?> getColumnClass(int c){return switch(c){case 1->LocalDate.class;case 2->Integer.class;case 4->BigDecimal.class;default->String.class;};}
    };
    private final JTable tabla=new JTable(modelo);
    public PanelAgendaCobrosV2(BiConsumer<Integer,Integer> abrir){this(abrir,true);}
    PanelAgendaCobrosV2(BiConsumer<Integer,Integer> abrir,boolean consultar){
        abrirCobranza=Objects.requireNonNull(abrir);construir();
        if(consultar)cargar();else estado.setText("Vista de prueba · sin conexión a MariaDB");
    }
    private static JLabel label(String t,int s,Color c,boolean negrita){return PremiumUIV2.etiqueta(t,s,negrita?Font.BOLD:Font.PLAIN,c);}
    private void construir(){
        setLayout(new BorderLayout(0,7));setBackground(PremiumUIV2.FONDO);setBorder(new EmptyBorder(4,10,8,10));
        JPanel top=PremiumUIV2.limpio(new BorderLayout(0,6));
        JPanel tarjetas=PremiumUIV2.limpio(new GridLayout(1,3,6,0));
        tarjetas.add(tarjeta(Periodo.VENCIDAS,"Vencidas",ROJO,new Color(255,235,237)));
        tarjetas.add(tarjeta(Periodo.HOY,"Vencen hoy",AZUL,new Color(226,237,255)));
        tarjetas.add(tarjeta(Periodo.PROXIMAS,"Próximos 7 días",VIOLETA,new Color(237,233,255)));
        top.add(tarjetas,BorderLayout.NORTH);
        JPanel filtros=PremiumUIV2.limpio(new BorderLayout(7,0));
        periodo.setPreferredSize(new Dimension(172,34));periodo.setToolTipText("Elegir período. Para cobrar hoy incluye vencidas.");
        buscar.putClientProperty("JTextField.placeholderText","Cliente, DNI o # préstamo");buscar.setToolTipText("Buscar cliente, DNI o número de préstamo");PremiumUIV2.campo(buscar);
        JPanel entrada=PremiumUIV2.limpio(new BorderLayout(5,0));entrada.add(PremiumUIV2.medallon("buscar",30,new Color(232,224,251),VIOLETA),BorderLayout.WEST);entrada.add(buscar);
        filtros.add(periodo,BorderLayout.WEST);filtros.add(entrada,BorderLayout.CENTER);filtros.add(actualizar,BorderLayout.EAST);
        JPanel info=PremiumUIV2.limpio(new BorderLayout(6,0));info.add(resumen);info.add(revisar,BorderLayout.EAST);
        JPanel bar=PremiumUIV2.limpio(new BorderLayout(0,4));bar.add(filtros,BorderLayout.NORTH);bar.add(info,BorderLayout.SOUTH);top.add(bar);
        add(top,BorderLayout.NORTH);

        tabla.setRowHeight(36);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setAutoCreateRowSorter(true);
        tabla.getTableHeader().setReorderingAllowed(false);tabla.putClientProperty("prestamin.agenda.columna",3);
        int[] anchos={270,135,62,115,150};
        for(int i=0;i<anchos.length;i++){var col=tabla.getColumnModel().getColumn(i);col.setPreferredWidth(anchos[i]);}
        tabla.setDefaultRenderer(String.class,new Celda(SwingConstants.LEFT));
        tabla.getColumnModel().getColumn(3).setCellRenderer(new Celda(SwingConstants.CENTER));
        tabla.setDefaultRenderer(LocalDate.class,new Celda(SwingConstants.CENTER){
            @Override protected void setValue(Object v){setText(v instanceof LocalDate f?f.format(FECHA):"—");}
        });
        tabla.setDefaultRenderer(Integer.class,new Celda(SwingConstants.CENTER));
        tabla.setDefaultRenderer(BigDecimal.class,new Celda(SwingConstants.RIGHT){
            @Override protected void setValue(Object v){setText(v instanceof BigDecimal n?moneda.format(n):"Revisar");}
        });
        JScrollPane scroll=new JScrollPane(tabla);scroll.setPreferredSize(new Dimension(600,240));
        add(scroll,BorderLayout.CENTER);

        JPanel recomendacion=PremiumUIV2.tarjeta(new BorderLayout(10,2),new Color(231,240,255),false,7,14);
        JPanel datos=PremiumUIV2.limpio(new GridLayout(0,1,0,2));
        datos.add(tituloDetalle);datos.add(detalle);datos.add(desglose);
        recomendacion.add(datos);
        JPanel der=PremiumUIV2.limpio(new BorderLayout(8,0));
        JPanel valor=PremiumUIV2.limpio(new GridLayout(2,1));
        valor.add(label("Total cuota + mora",11,PremiumUIV2.SUAVE,false));valor.add(importe);der.add(valor,BorderLayout.CENTER);der.add(cobrar,BorderLayout.EAST);
        recomendacion.add(der,BorderLayout.EAST);
        recomendacion.addComponentListener(new ComponentAdapter(){
            private boolean reducido;
            @Override public void componentResized(ComponentEvent e){
                boolean nuevo=recomendacion.getWidth()<800;
                if(nuevo!=reducido){reducido=nuevo;recomendacion.remove(der);recomendacion.add(der,nuevo?BorderLayout.SOUTH:BorderLayout.EAST);recomendacion.revalidate();}
            }
        });
        // En tamaños pequeños se muestran importe y acción debajo del detalle.
        JPanel pie=PremiumUIV2.limpio(new BorderLayout(0,2));pie.add(recomendacion);pie.add(estado,BorderLayout.SOUTH);add(pie,BorderLayout.SOUTH);
        periodo.addActionListener(e->refrescarTabla());
        buscar.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refrescarTabla();}public void removeUpdate(DocumentEvent e){refrescarTabla();}public void changedUpdate(DocumentEvent e){refrescarTabla();}
        });
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())seleccionar();});
        tabla.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&tabla.rowAtPoint(e.getPoint())>=0)ir();}});
        cobrar.addActionListener(e->ir());actualizar.addActionListener(e->cargar());cobrar.setEnabled(false);
    }
    private static class Celda extends DefaultTableCellRenderer {
        Celda(int align){setHorizontalAlignment(align);}
        @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean foco,int row,int col){
            super.getTableCellRendererComponent(t,v,sel,foco,row,col);
            setBorder(new EmptyBorder(0,8,0,8));
            setForeground(PremiumUIV2.TEXTO);setToolTipText(getText());
            return this;
        }
    }
    private JPanel tarjeta(Periodo p,String titulo,Color color,Color fondo){
        JPanel card=PremiumUIV2.tarjeta(new BorderLayout(5,2),fondo,false,7,13);
        JLabel t=label(titulo,12,color,true), n=label("—",22,color,true), m=label("—",12,color,false);
        numeros.put(p,n);montos.put(p,m);
        card.add(t,BorderLayout.NORTH);card.add(n,BorderLayout.CENTER);card.add(m,BorderLayout.SOUTH);
        // El combo conserva la misma operación accesible por teclado.
        MouseAdapter click=new MouseAdapter(){public void mouseClicked(MouseEvent e){periodo.setSelectedItem(p);}};
        for(Component c:new Component[]{card,t,n,m}){c.addMouseListener(click);c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));}
        card.setToolTipText("Mostrar "+titulo.toLowerCase(Locale.ROOT));return card;
    }
    private void cargar(){
        if(ocupado)return;ocupado=true;disponible=false;actualizar.setEnabled(false);cobrar.setEnabled(false);
        estado.setText("Actualizando cartera…");LocalDate hoy=LocalDate.now();
        new SwingWorker<List<AgendaCuotasV2.Cuota>,Void>(){
            protected List<AgendaCuotasV2.Cuota> doInBackground()throws Exception{return new AgendaCuotasV2().consultar(hoy);}
            protected void done(){
                ocupado=false;actualizar.setEnabled(true);
                try{mostrar(get(),hoy);estado.setText("Actualizado al "+corte.format(FECHA)+" · La agenda no registra pagos.");}
                catch(Exception ex){disponible=false;cuotas=List.of();refrescarIndicadores();refrescarTabla();estado.setText("No se pudo consultar la cartera. Actualizá para reintentar.");estado.setToolTipText(ex.getMessage());}
            }
        }.execute();
    }
    void mostrar(List<AgendaCuotasV2.Cuota> datos,LocalDate hoy){
        cuotas=List.copyOf(datos);corte=hoy;disponible=true;refrescarIndicadores();refrescarTabla();
    }
    private void refrescarIndicadores(){
        for(Periodo p:numeros.keySet()){
            var r=AgendaOperativaV2.resumir(AgendaOperativaV2.agrupar(cuotas,p,corte));
            numeros.get(p).setText(disponible?r.cuotas()+" cuotas":"—");
            montos.get(p).setText(disponible?moneda.format(r.conocido())+(r.revisar()>0?" + revisar":""):"—");
            montos.get(p).setToolTipText(r.prestamos()+" préstamos · "+r.revisar()+" cuotas a revisar");
        }
        var r=AgendaOperativaV2.resumir(AgendaOperativaV2.agrupar(cuotas,Periodo.REVISAR,corte));
        revisar.setText(disponible&&r.cuotas()>0?"Revisar: "+r.cuotas()+" cuotas":"");
    }
    private void refrescarTabla(){
        if(ocupado)return;
        Periodo p=(Periodo)periodo.getSelectedItem();
        String texto=TemaPremiumV2.normal(buscar.getText().trim());
        filas=disponible?AgendaOperativaV2.agrupar(cuotas,p,corte).stream().filter(f->{
            var q=f.primeraPeriodo();
            if(texto.isEmpty())return true;
            if(texto.startsWith("#"))return String.valueOf(q.prestamo).equals(texto.substring(1).trim());
            return TemaPremiumV2.normal(q.nombre).contains(texto)||TemaPremiumV2.normal(q.dni).contains(texto)||String.valueOf(q.prestamo).equals(texto);
        }).toList():List.of();
        modelo.setRowCount(0);
        tabla.getRowSorter().setSortKeys(List.of());
        for(Fila f:filas){
            var q=f.primeraPeriodo();
            modelo.addRow(new Object[]{q.nombre+" · #"+q.prestamo,q.vencimiento,f.cantidad(),
                f.revisar()>0?"REVISAR":ServicioV2.AgendaCuotasV2.situacionVisual(q.vencimiento,corte,q.situacion),f.revisar()>0?null:f.importeConocido()});
        }
        var r=AgendaOperativaV2.resumir(filas);
        resumen.setText(disponible?r.prestamos()+" préstamos · "+r.cuotas()+" cuotas | "+(r.revisar()>0?"Total conocido: ":"Total: ")+moneda.format(r.conocido()):"Sin datos confirmados");
        if(tabla.getRowCount()>0)tabla.setRowSelectionInterval(0,0);else tabla.clearSelection();
        seleccionar();
    }
    private Fila seleccion(){int i=tabla.getSelectedRow();return i<0?null:filas.get(tabla.convertRowIndexToModel(i));}
    private void seleccionar(){
        Fila f=seleccion();cobrar.setEnabled(disponible&&!ocupado&&f!=null);
        if(f==null){tituloDetalle.setText("Primera cuota pendiente del préstamo");detalle.setText("Sin préstamo seleccionado");desglose.setText(" ");importe.setText("—");return;}
        var q=f.objetivo();boolean revision=f.necesitaRevision();tituloDetalle.setText(revision?"Cuota a revisar":"Primera cuota pendiente del préstamo");
        detalle.setText("Cuota "+q.numero+" · "+(q.vencimiento==null?"Fecha a revisar":q.vencimiento.format(FECHA))+" · "+(revision?"REVISAR":q.situacion));
        detalle.setForeground(revision?ROJO:AZUL);
        if(revision){desglose.setText("Hay datos que requieren revisión; no se indica un total.");importe.setText("—");}
        else{
            desglose.setText("Saldo "+moneda.format(q.saldo)+" · Mora "+moneda.format(q.mora));
            importe.setText(moneda.format(q.total()));
        }
        cobrar.setText(revision?"Revisar préstamo":"Abrir cobranza");
    }
    private void ir(){
        Fila f=seleccion();if(!disponible||ocupado||f==null)return;
        if(!corte.equals(LocalDate.now())){cargar();return;}
        // Navegación solamente: el motor de caja reconsulta y valida el saldo.
        abrirCobranza.accept(f.prestamo(),f.objetivo().id);
    }
}
