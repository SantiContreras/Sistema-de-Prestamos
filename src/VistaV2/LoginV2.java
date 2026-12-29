package VistaV2;

import DaoV2.UsuarioDaoV2;
import SeguridadV2.SesionV2;
import java.awt.*;
import java.net.URL;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Diseño inspirado en LoginForm antiguo; autenticación segura V2 intacta. */
public final class LoginV2 extends JFrame {
    private static final Color AZUL = new Color(14, 45, 79);
    private static final Color CELESTE = new Color(30, 190, 255);
    private final JTextField usuario = new JTextField();
    private final JPasswordField clave = new JPasswordField();
    private final JLabel estado = new JLabel(" ");
    private final JButton ingresar = new JButton("INICIAR SESIÓN");

    public LoginV2() {
        super("Prestamin V2 · Acceso seguro");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        construir();
        pack();
        setLocationRelativeTo(null);
        setIconImages(java.util.List.of(PremiumUIV2.imagenMarca(16), PremiumUIV2.imagenMarca(32), PremiumUIV2.imagenMarca(64)));
        SwingUtilities.invokeLater(() -> {
            usuario.requestFocusInWindow();
            try {
                if (!new UsuarioDaoV2().hayUsuarios()) crearInicial();
            } catch (Exception ex) {
                estado.setText("No se pudo consultar la base de datos.");
            }
        });
    }

    private void construir() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setPreferredSize(new Dimension(920, 520));
        JPanel marca = new JPanel(new GridBagLayout());
        marca.setBackground(new Color(5, 8, 12));
        JPanel bloque = new JPanel();
        bloque.setOpaque(false);
        bloque.setLayout(new BoxLayout(bloque, BoxLayout.Y_AXIS));
        URL logoUrl = getClass().getResource("/Iconos/SerenaSoftLogo.jpg");
        if (logoUrl != null) {
            Image img = new ImageIcon(logoUrl).getImage().getScaledInstance(430, 144, Image.SCALE_SMOOTH);
            JLabel logo = new JLabel(new ImageIcon(img));
            logo.setAlignmentX(Component.CENTER_ALIGNMENT);
            bloque.add(logo);
            bloque.add(Box.createVerticalStrut(36));
        } else {
            JLabel logo = new JLabel("SERENA SOFT");
            logo.setForeground(Color.WHITE);
            logo.setFont(new Font("Segoe UI", Font.BOLD, 32));
            logo.setAlignmentX(Component.CENTER_ALIGNMENT);
            bloque.add(logo);
            bloque.add(Box.createVerticalStrut(36));
        }
        JLabel nombre = new JLabel("PRESTAMIN");
        nombre.setFont(new Font("Segoe UI", Font.BOLD, 30));
        nombre.setForeground(CELESTE);
        nombre.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel descripcion = new JLabel("Gestión profesional de préstamos · V2");
        descripcion.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        descripcion.setForeground(new Color(213, 226, 242));
        descripcion.setAlignmentX(Component.CENTER_ALIGNMENT);
        bloque.add(nombre);
        bloque.add(Box.createVerticalStrut(10));
        bloque.add(descripcion);
        marca.add(bloque);
        root.add(marca);

        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setBackground(Color.WHITE);
        JPanel formulario = new JPanel();
        formulario.setOpaque(false);
        formulario.setPreferredSize(new Dimension(350, 345));
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
        JLabel titulo = new JLabel("Bienvenido");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titulo.setForeground(AZUL);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitulo = new JLabel("Ingresá tus credenciales para continuar");
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitulo.setForeground(new Color(95, 113, 133));
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        formulario.add(titulo);
        formulario.add(Box.createVerticalStrut(7));
        formulario.add(subtitulo);
        formulario.add(Box.createVerticalStrut(30));
        formulario.add(etiqueta("USUARIO"));
        formulario.add(Box.createVerticalStrut(8));
        prepararCampo(usuario);
        formulario.add(usuario);
        formulario.add(Box.createVerticalStrut(18));
        formulario.add(etiqueta("CONTRASEÑA"));
        formulario.add(Box.createVerticalStrut(8));
        prepararCampo(clave);
        formulario.add(clave);
        formulario.add(Box.createVerticalStrut(25));
        ingresar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        ingresar.setForeground(Color.WHITE);
        ingresar.setBackground(new Color(28, 92, 161));
        ingresar.setFocusPainted(false);
        ingresar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ingresar.setAlignmentX(Component.LEFT_ALIGNMENT);
        ingresar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        formulario.add(ingresar);
        formulario.add(Box.createVerticalStrut(13));
        estado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        estado.setForeground(new Color(170, 49, 49));
        estado.setAlignmentX(Component.LEFT_ALIGNMENT);
        formulario.add(estado);
        derecha.add(formulario);
        root.add(derecha);
        setContentPane(root);
        getRootPane().setDefaultButton(ingresar);
        ingresar.addActionListener(e -> entrar());
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(AZUL);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void prepararCampo(JTextField campo) {
        campo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(183, 198, 216)),
                new EmptyBorder(7, 10, 7, 10)));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private void crearInicial() {
        JTextField u = new JTextField("admin"), n = new JTextField(), a = new JTextField();
        JPasswordField p = new JPasswordField(), p2 = new JPasswordField();
        JPanel f = new JPanel(new GridLayout(0, 1, 3, 4));
        for (JComponent c : new JComponent[]{new JLabel("Usuario administrador inicial"), u,
                new JLabel("Nombre"), n, new JLabel("Apellido"), a,
                new JLabel("Contraseña (mínimo 12 caracteres)"), p,
                new JLabel("Repetir contraseña"), p2}) f.add(c);
        if (JOptionPane.showConfirmDialog(this, f, "Configurar primer administrador",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            char[] x = p.getPassword(), y = p2.getPassword();
            try {
                if (!Arrays.equals(x, y)) throw new IllegalArgumentException("Las contraseñas no coinciden");
                new UsuarioDaoV2().crearInicial(u.getText(), n.getText(), a.getText(), x);
                JOptionPane.showMessageDialog(this, "Administrador creado. Iniciá sesión.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                Arrays.fill(x, '\0'); Arrays.fill(y, '\0');
            }
        }
    }

    private void entrar() {
        if (usuario.getText().trim().isEmpty() || clave.getPassword().length == 0) {
            estado.setText("Ingresá usuario y contraseña.");
            return;
        }
        char[] x = clave.getPassword();
        ingresar.setEnabled(false);
        estado.setText("Validando credenciales...");
        new SwingWorker<SesionV2.UsuarioActual, Void>() {
            @Override protected SesionV2.UsuarioActual doInBackground() throws Exception {
                return new UsuarioDaoV2().autenticar(usuario.getText().trim(), x);
            }
            @Override protected void done() {
                Arrays.fill(x, '\0');
                ingresar.setEnabled(true);
                try {
                    SesionV2.UsuarioActual autenticado = get();
                    String avatarTipo = new UsuarioDaoV2().obtenerAvatarPorLogin(usuario.getText().trim());
                    SesionV2.iniciar(autenticado);
                    new PrincipalV2(autenticado.nombre, avatarTipo).setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    estado.setText("Acceso denegado. Revisá las credenciales.");
                    clave.setText("");
                    clave.requestFocusInWindow();
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { TemaPremiumV2.instalar(); new LoginV2().setVisible(true); });
    }
}
