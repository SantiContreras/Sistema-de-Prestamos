package VistaV2;

import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

/** Selector de fecha sin librerias externas, compatible con Java 21. */
public final class SelectorFechaHistoricaV2 extends JPanel {
    private static final DateTimeFormatter F=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JTextField texto=new JTextField();
    private final JButton calendario=new JButton("▦");
    public SelectorFechaHistoricaV2(LocalDate inicial){
        super(new BorderLayout(0,0));setOpaque(false);
        texto.setText(inicial.format(F));texto.setFont(new Font("SansSerif",Font.PLAIN,13));
        texto.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(202,214,229)),BorderFactory.createEmptyBorder(8,10,8,10)));
        calendario.setFont(new Font("SansSerif",Font.BOLD,19));calendario.setToolTipText("Abrir calendario");
        calendario.setBackground(new Color(232,241,252));calendario.setForeground(new Color(18,74,139));
        calendario.setFocusable(false);calendario.addActionListener(e->abrirCalendario());
        add(texto,BorderLayout.CENTER);add(calendario,BorderLayout.EAST);
    }
    public LocalDate getFecha(){return LocalDate.parse(texto.getText().trim(),F);}
    public void setFecha(LocalDate f){texto.setText(f.format(F));}
    public JTextField getCampo(){return texto;}
    private void abrirCalendario(){
        LocalDate actual;
        try{actual=getFecha();}catch(Exception e){actual=LocalDate.now();}
        final YearMonth[] mes={YearMonth.from(actual)};
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(this),"Seleccionar fecha",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(8,8));dialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        JPanel nav=new JPanel(new BorderLayout());JButton ant=new JButton("◀");JButton sig=new JButton("▶");
        JLabel encabezado=new JLabel("",SwingConstants.CENTER);encabezado.setFont(new Font("SansSerif",Font.BOLD,15));
        nav.add(ant,BorderLayout.WEST);nav.add(encabezado,BorderLayout.CENTER);nav.add(sig,BorderLayout.EAST);
        JPanel dias=new JPanel(new GridLayout(0,7,3,3));
        Runnable pintar=()->{
            dias.removeAll();encabezado.setText(mes[0].getMonth().getDisplayName(java.time.format.TextStyle.FULL,new java.util.Locale("es","AR"))+" "+mes[0].getYear());
            for(String d:new String[]{"Lu","Ma","Mi","Ju","Vi","Sa","Do"}){JLabel l=new JLabel(d,SwingConstants.CENTER);l.setForeground(new Color(22,80,145));dias.add(l);}
            int offset=mes[0].atDay(1).getDayOfWeek().getValue()-1;
            for(int i=0;i<offset;i++)dias.add(new JLabel(""));
            for(int d=1;d<=mes[0].lengthOfMonth();d++){
                final int dia=d;JButton b=new JButton(String.valueOf(d));b.setMargin(new Insets(5,2,5,2));
                b.setBackground(Color.WHITE);b.setFocusPainted(false);
                b.addActionListener(e->{setFecha(mes[0].atDay(dia));dialog.dispose();});dias.add(b);
            }
            dias.revalidate();dias.repaint();dialog.pack();
        };
        ant.addActionListener(e->{mes[0]=mes[0].minusMonths(1);pintar.run();});
        sig.addActionListener(e->{mes[0]=mes[0].plusMonths(1);pintar.run();});
        dialog.add(nav,BorderLayout.NORTH);dialog.add(dias,BorderLayout.CENTER);
        pintar.run();dialog.setMinimumSize(new Dimension(330,285));dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
}
