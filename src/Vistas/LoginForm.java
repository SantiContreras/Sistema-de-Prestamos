package Vistas;

import Modelo.EntidadUsuario;
import ModeloDao.UsuarioDao;
import Vistas.componentes.DialogoModerno;
import Vistas.componentes.TemaPrestamin;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.net.URL;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginForm extends JFrame {
    private final UsuarioDao usuarioDao=new UsuarioDao();
    private final JTextField txtusuario=new JTextField();
    private final JPasswordField txtcontrase=new JPasswordField();
    private final JButton btnIngresar=new JButton("Ingresar");

    public LoginForm(){
        construir();
        setLocationRelativeTo(null);
        URL icon=getClass().getResource("/Iconos/IconoPrestamin-modified.png");
        if(icon!=null) setIconImage(Toolkit.getDefaultToolkit().getImage(icon));
    }
    private void construir(){
        setTitle("Prestamin · Iniciar sesión"); setDefaultCloseOperation(EXIT_ON_CLOSE); setResizable(false);
        JPanel root=new JPanel(new GridLayout(1,2)); root.setPreferredSize(new Dimension(920,520));
        JPanel marca=new JPanel(new GridBagLayout());
        marca.setBackground(new Color(5, 8, 12));
        JPanel brandBox=new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox,BoxLayout.Y_AXIS));
        URL logoUrl=getClass().getResource("/Iconos/SerenaSoftLogo.jpg");
        if(logoUrl!=null){
            Image imagen=new ImageIcon(logoUrl).getImage().getScaledInstance(430,144,Image.SCALE_SMOOTH);
            JLabel logo=new JLabel(new ImageIcon(imagen));
            logo.setAlignmentX(Component.CENTER_ALIGNMENT);
            brandBox.add(logo);
            brandBox.add(Box.createVerticalStrut(36));
        }else{
            JLabel alternativa=new JLabel("SERENA SOFT");
            alternativa.setForeground(Color.WHITE);
            alternativa.setFont(new Font("Segoe UI",Font.BOLD,32));
            alternativa.setAlignmentX(Component.CENTER_ALIGNMENT);
            brandBox.add(alternativa);
            brandBox.add(Box.createVerticalStrut(36));
        }
        JLabel titulo=new JLabel("PRESTAMIN");
        titulo.setForeground(new Color(30, 190, 255));
        titulo.setFont(new Font("Segoe UI",Font.BOLD,30));
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel sub=new JLabel("Gestión profesional de préstamos");
        sub.setForeground(new Color(213,226,242));
        sub.setFont(new Font("Segoe UI",Font.PLAIN,14));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        brandBox.add(titulo);
        brandBox.add(Box.createVerticalStrut(10));
        brandBox.add(sub);
        marca.add(brandBox);
        JPanel lado=new JPanel(new GridBagLayout()); lado.setBackground(Color.WHITE);
        JPanel form=new JPanel(); form.setOpaque(false); form.setPreferredSize(new Dimension(350,330)); form.setLayout(new BoxLayout(form,BoxLayout.Y_AXIS));
        JLabel h=TemaPrestamin.titulo("Bienvenido"); JLabel sh=TemaPrestamin.subtitulo("Ingresá tus credenciales para continuar");
        h.setAlignmentX(Component.LEFT_ALIGNMENT); sh.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(h); form.add(Box.createVerticalStrut(6)); form.add(sh); form.add(Box.createVerticalStrut(32));
        form.add(TemaPrestamin.etiqueta("USUARIO")); form.add(Box.createVerticalStrut(7)); TemaPrestamin.aplicarCampo(txtusuario); txtusuario.setMaximumSize(new Dimension(Integer.MAX_VALUE,40)); form.add(txtusuario);
        form.add(Box.createVerticalStrut(18)); form.add(TemaPrestamin.etiqueta("CONTRASEÑA")); form.add(Box.createVerticalStrut(7)); TemaPrestamin.aplicarCampo(txtcontrase); txtcontrase.setMaximumSize(new Dimension(Integer.MAX_VALUE,40)); form.add(txtcontrase);
        form.add(Box.createVerticalStrut(26)); TemaPrestamin.aplicarBoton(btnIngresar,true); btnIngresar.setMaximumSize(new Dimension(Integer.MAX_VALUE,42)); form.add(btnIngresar);
        JLabel pie=new JLabel("Tus credenciales se validan localmente en Prestamin"); pie.setFont(new Font("Segoe UI",Font.PLAIN,11)); pie.setForeground(TemaPrestamin.TEXTO_SUAVE); pie.setBorder(new EmptyBorder(20,0,0,0)); pie.setAlignmentX(Component.LEFT_ALIGNMENT); form.add(pie);
        lado.add(form, new GridBagConstraints()); root.add(marca); root.add(lado); setContentPane(root); pack();
         getRootPane().setDefaultButton(btnIngresar);
         SwingUtilities.invokeLater(() -> txtusuario.requestFocusInWindow());
        btnIngresar.addActionListener(e->validar());
        KeyAdapter enter=new KeyAdapter(){@Override public void keyPressed(KeyEvent e){if(e.getKeyCode()==KeyEvent.VK_ENTER) validar();}}; txtusuario.addKeyListener(enter); txtcontrase.addKeyListener(enter);
    }
    public void validar(){
        String user=txtusuario.getText().trim(); String pass=new String(txtcontrase.getPassword());
        if(user.isEmpty()||pass.isEmpty()){DialogoModerno.advertencia(this,"Datos incompletos","Ingresá usuario y contraseña."); (user.isEmpty()?txtusuario:txtcontrase).requestFocus(); return;}
        btnIngresar.setEnabled(false);
        try{
            EntidadUsuario usuario=usuarioDao.ValidarUsuario(user,pass);
            if(usuario!=null && (usuario.getNombre()!=null || usuario.getContrase()!=null)){
                String nombre=usuario.getNombre();
                if(nombre==null || nombre.trim().isEmpty()) nombre=user;
                new Principal(nombre).setVisible(true);
                dispose();
            }else{DialogoModerno.error(this,"Acceso denegado","Usuario o contraseña incorrectos."); txtcontrase.setText(""); txtusuario.requestFocus();}
        }catch(Exception ex){DialogoModerno.error(this,"Error de acceso","No se pudo validar el usuario. Verificá la conexión con la base de datos.");}
        finally{btnIngresar.setEnabled(true);}
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->new LoginForm().setVisible(true));}
}
