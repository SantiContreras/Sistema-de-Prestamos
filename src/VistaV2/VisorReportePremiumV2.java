package VistaV2;

import java.awt.*;
import javax.swing.*;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JRViewer;
import ServicioV2.ReportesPremiumV2;

/** Conserva el visor Jasper original (guardar, imprimir, zoom, navegación). */
public final class VisorReportePremiumV2 {
    private VisorReportePremiumV2(){}
    public static JPanel contenido(JasperPrint documento){
        JPanel p=new JPanel(new BorderLayout(0,2));p.setBackground(PremiumUIV2.FONDO);
        p.add(TemaPremiumV2.encabezado("Vista previa del documento","Imprimir, guardar o exportar desde la barra del visor"),BorderLayout.NORTH);
        p.add(new JRViewer(ReportesPremiumV2.aplicar(documento)),BorderLayout.CENTER);return p;
    }
    public static void mostrar(JasperPrint documento,boolean salirAlCerrar){
        if(!SwingUtilities.isEventDispatchThread()){SwingUtilities.invokeLater(()->mostrar(documento,salirAlCerrar));return;}
        Window referencia=KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if(referencia instanceof JDialog padre && padre.isModal()){
            JDialog f=new JDialog(padre,"Prestamin V2 · Vista previa",Dialog.ModalityType.DOCUMENT_MODAL);
            f.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            f.setIconImage(PremiumUIV2.imagenMarca(48));f.setContentPane(contenido(documento));
            VentanasAdaptativasV2.ajustar(f,padre,1120,820);f.setVisible(true);
        }else{
            JFrame f=new JFrame("Prestamin V2 · Vista previa");
            f.setDefaultCloseOperation(salirAlCerrar?WindowConstants.EXIT_ON_CLOSE:WindowConstants.DISPOSE_ON_CLOSE);
            f.setIconImage(PremiumUIV2.imagenMarca(48));f.setContentPane(contenido(documento));
            VentanasAdaptativasV2.ajustar(f,referencia,1120,820);f.setVisible(true);
        }
    }
}
