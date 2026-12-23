package Vistas.componentes;

import java.awt.*;
import javax.swing.*;

public final class DialogoModerno {
    private DialogoModerno(){}
    public static void info(Component parent,String titulo,String mensaje){ mostrar(parent,titulo,mensaje,JOptionPane.INFORMATION_MESSAGE); }
    public static void error(Component parent,String titulo,String mensaje){ mostrar(parent,titulo,mensaje,JOptionPane.ERROR_MESSAGE); }
    public static void advertencia(Component parent,String titulo,String mensaje){ mostrar(parent,titulo,mensaje,JOptionPane.WARNING_MESSAGE); }
    public static boolean confirmar(Component parent,String titulo,String mensaje){
        UIManager.put("OptionPane.messageFont",new Font("Segoe UI",Font.PLAIN,13));
        UIManager.put("OptionPane.buttonFont",new Font("Segoe UI",Font.BOLD,12));
        Object[] opciones={"Confirmar","Cancelar"};
        return JOptionPane.showOptionDialog(parent,mensaje,titulo,JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE,null,opciones,opciones[1])==0;
    }
    private static void mostrar(Component p,String t,String m,int tipo){
        UIManager.put("OptionPane.messageFont",new Font("Segoe UI",Font.PLAIN,13));
        UIManager.put("OptionPane.buttonFont",new Font("Segoe UI",Font.BOLD,12));
        JOptionPane.showMessageDialog(p,m,t,tipo);
    }
}
