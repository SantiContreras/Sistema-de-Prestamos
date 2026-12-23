package VistaV2;

import ServicioV2.PlanHistoricoPersonalizadoV2;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import javax.swing.*;

/** Diálogo para crear un plan histórico propio sin modificar la configuración comercial vigente. */
public final class DialogoPlanHistoricoV2 extends JDialog {
    private int versionCreada=0;
    public int getVersionCreada(){return versionCreada;}
    public DialogoPlanHistoricoV2(Window owner,LocalDate fecha){
        super(owner,"Nuevo plan histórico personalizado",ModalityType.APPLICATION_MODAL);
        JPanel p=new JPanel(new GridLayout(0,2,12,10));p.setBorder(BorderFactory.createEmptyBorder(20,20,12,20));p.setBackground(Color.WHITE);
        JTextField nombre=new JTextField("Contrato histórico - 24 cuotas 50%");
        JTextField tasa=new JTextField("50");JSpinner cuotas=new JSpinner(new SpinnerNumberModel(24,1,600,1));
        JComboBox<String> frecuencia=new JComboBox<>(new String[]{"MENSUAL","QUINCENAL","SEMANAL","DIARIA"});
        p.add(new JLabel("Nombre del contrato"));p.add(nombre);p.add(new JLabel("Interés total (%)"));p.add(tasa);
        p.add(new JLabel("Cantidad de cuotas"));p.add(cuotas);p.add(new JLabel("Frecuencia"));p.add(frecuencia);
        JLabel nota=new JLabel("Mora deshabilitada hasta confirmar las condiciones originales.");nota.setForeground(new Color(150,86,20));
        JPanel botones=new JPanel(new FlowLayout(FlowLayout.RIGHT));JButton cancelar=new JButton("Cancelar"),guardar=new JButton("Crear plan histórico");
        guardar.setBackground(new Color(25,92,166));guardar.setForeground(Color.WHITE);guardar.setFocusPainted(false);
        cancelar.addActionListener(e->dispose());guardar.addActionListener(e->{try{
            versionCreada=new PlanHistoricoPersonalizadoV2().crear(nombre.getText(),new BigDecimal(tasa.getText().trim().replace(",",".")),(Integer)cuotas.getValue(),(String)frecuencia.getSelectedItem(),fecha);
            JOptionPane.showMessageDialog(this,"Plan histórico creado. Versión #"+versionCreada+". Seleccionalo en el listado.");dispose();
        }catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se pudo crear el plan",JOptionPane.ERROR_MESSAGE);}});
        botones.add(cancelar);botones.add(guardar);
        JPanel centro=new JPanel(new BorderLayout());centro.add(p,BorderLayout.CENTER);centro.add(nota,BorderLayout.SOUTH);
        setLayout(new BorderLayout());add(centro,BorderLayout.CENTER);add(botones,BorderLayout.SOUTH);
        setSize(560,310);setLocationRelativeTo(owner);
    }
}
