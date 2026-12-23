/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package Vistas;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.Toolkit;
import javax.swing.ImageIcon;
import javax.swing.JInternalFrame;

/**
 *
 * @author santi
 */
public class Principal extends javax.swing.JFrame {

    private javax.swing.JButton etiquetaSesion;
    private String usuarioSesion = "Usuario";

    public Principal() {
        initComponents();
        aplicarTemaGlobal();
         instalarMenuNuevoPrestamoV2();
        modernizarMenu();
        personalizarMarcaYModulos();
        instalarMenuConfiguracionFinanciera();
        instalarIndicadorSesion();
        instalarCabeceraProfesional();
        this.setExtendedState(MAXIMIZED_BOTH);
        /*
        };*/
        setIconImage(Toolkit.getDefaultToolkit().getImage(getClass().getResource("/Iconos/IconoPrestamin-modified.png")));
    }

    /**
     * Constructor para recibir el usuario autenticado desde LoginForm.
     */
    public Principal(String usuarioAutenticado) {
        this();
        establecerUsuarioSesion(usuarioAutenticado);
    }

    private void instalarMenuConfiguracionFinanciera() {
        javax.swing.JMenu menu = new javax.swing.JMenu("Configuración financiera");
        menu.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 12));
        menu.setForeground(new java.awt.Color(24, 51, 87));
        menu.setIcon(iconoRecurso("/Iconos/configuracion.png", 30, new IconoEngranaje()));
        menu.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        menu.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
        menu.setIconTextGap(3);
        javax.swing.JMenuItem planes = new javax.swing.JMenuItem("Planes y tasas");
        java.net.URL iconoPlanes
                = getClass().getResource("/Iconos/ganancias2.png");

        if (iconoPlanes != null) {
            java.awt.Image imagen = new javax.swing.ImageIcon(iconoPlanes)
                    .getImage()
                    .getScaledInstance(18, 18, java.awt.Image.SCALE_SMOOTH);

            planes.setIcon(new javax.swing.ImageIcon(imagen));
        }
        planes.addActionListener(e -> CentrarVentana(new PanelConfiguracionFinanciera()));
        menu.add(planes);
        int indice = jMenuBar1.getComponentCount();
        for (int i = 0; i < jMenuBar1.getComponentCount(); i++) {
            if (jMenuBar1.getComponent(i) == jMenu6) {
                indice = i + 1;
                break;
            }
        }
        jMenuBar1.add(menu, indice);
    }

    public final void establecerUsuarioSesion(String usuarioAutenticado) {
        String nombre = usuarioAutenticado == null ? "" : usuarioAutenticado.trim();
        usuarioSesion = nombre.isEmpty() ? "Usuario" : nombre;
        if (etiquetaSesion != null) {
            etiquetaSesion.setText("  " + usuarioSesion + "  ▾  ");
            etiquetaSesion.setToolTipText("Sesión iniciada: " + usuarioSesion);
        }
    }

    private void instalarIndicadorSesion() {
        jMenuBar1.add(javax.swing.Box.createHorizontalGlue());
        etiquetaSesion = new javax.swing.JButton();
        etiquetaSesion.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 12));
        etiquetaSesion.setForeground(new java.awt.Color(24, 67, 112));
        etiquetaSesion.setOpaque(true);
        etiquetaSesion.setBackground(new java.awt.Color(219, 234, 254));
        etiquetaSesion.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(new java.awt.Color(191, 219, 254)),
                javax.swing.BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        etiquetaSesion.setIcon(new IconoUsuario());
        etiquetaSesion.setText("Usuario  ▾");
        etiquetaSesion.setFocusPainted(false);
        etiquetaSesion.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        etiquetaSesion.addActionListener(e -> mostrarMenuUsuario());
        etiquetaSesion.setIconTextGap(8);
        jMenuBar1.add(etiquetaSesion);
        establecerUsuarioSesion(usuarioSesion);
    }

    /**
     * Ícono de usuario vectorial, sin dependencias de imágenes externas.
     */
    private static final class IconoUsuario implements javax.swing.Icon {

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }

        @Override
        public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new java.awt.Color(37, 99, 235));
                g2.fillOval(x + 7, y + 2, 8, 8);
                g2.fillRoundRect(x + 3, y + 12, 16, 9, 9, 9);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Recursos gráficos de /Iconos; si falta uno, se usa un vector sin
     * librerías.
     */
    private javax.swing.Icon iconoRecurso(String ruta, int lado, javax.swing.Icon alternativa) {
        java.net.URL recurso = getClass().getResource(ruta);
        if (recurso == null) {
            return alternativa;
        }
        java.awt.Image img = new javax.swing.ImageIcon(recurso).getImage()
                .getScaledInstance(lado, lado, java.awt.Image.SCALE_SMOOTH);
        return new javax.swing.ImageIcon(img);
    }

    private static final class IconoEngranaje implements javax.swing.Icon {

        @Override
        public int getIconWidth() {
            return 30;
        }

        @Override
        public int getIconHeight() {
            return 30;
        }

        @Override
        public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x + 15, y + 15);
                g2.setColor(new java.awt.Color(34, 91, 180));
                for (int i = 0; i < 8; i++) {
                    g2.rotate(Math.PI / 4);
                    g2.fillRoundRect(-3, -14, 6, 9, 2, 2);
                }
                g2.fillOval(-10, -10, 20, 20);
                g2.setColor(new java.awt.Color(239, 246, 255));
                g2.fillOval(-5, -5, 10, 10);
            } finally {
                g2.dispose();
            }
        }
    }

    private void mostrarMenuUsuario() {
        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        menu.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(new java.awt.Color(205, 219, 239)),
                javax.swing.BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        javax.swing.JLabel titulo = new javax.swing.JLabel("  Cuenta: " + usuarioSesion + "  ");
        titulo.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        titulo.setForeground(new java.awt.Color(24, 67, 112));
        titulo.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 6, 9, 6));
        menu.add(titulo);
        menu.addSeparator();
        javax.swing.JMenuItem datos = new javax.swing.JMenuItem("Mis datos");
        datos.addActionListener(e -> javax.swing.JOptionPane.showMessageDialog(this,
                "Usuario autenticado: " + usuarioSesion + "\nLos demás datos de perfil se integrarán con la base de datos.",
                "Mis datos", javax.swing.JOptionPane.INFORMATION_MESSAGE));
        menu.add(datos);
        javax.swing.JMenuItem preferencias = new javax.swing.JMenuItem("Configuración de cuenta");
        preferencias.addActionListener(e -> javax.swing.JOptionPane.showMessageDialog(this,
                "La configuración de cuenta se habilitará en una próxima etapa.",
                "Configuración", javax.swing.JOptionPane.INFORMATION_MESSAGE));
        menu.add(preferencias);
        javax.swing.JMenuItem contrasena = new javax.swing.JMenuItem("Cambiar contraseña");
        contrasena.addActionListener(e -> javax.swing.JOptionPane.showMessageDialog(this,
                "El cambio seguro de contraseña se integrará en la siguiente etapa.",
                "Cambiar contraseña", javax.swing.JOptionPane.INFORMATION_MESSAGE));
        menu.add(contrasena);
        menu.addSeparator();
        javax.swing.JMenuItem salir = new javax.swing.JMenuItem("Cerrar sesión");
        salir.setForeground(new java.awt.Color(177, 44, 54));
        salir.addActionListener(e -> {
            int respuesta = javax.swing.JOptionPane.showConfirmDialog(this,
                    "¿Querés cerrar la sesión actual?", "Cerrar sesión",
                    javax.swing.JOptionPane.YES_NO_OPTION);
            if (respuesta == javax.swing.JOptionPane.YES_OPTION) {
                new LoginForm().setVisible(true);
                dispose();
            }
        });
        menu.add(salir);
        menu.show(etiquetaSesion, 0, etiquetaSesion.getHeight());
    }
    
    private void instalarMenuNuevoPrestamoV2() {

    // Nueva opción dentro del menú Préstamo
    javax.swing.JMenuItem nuevoPrestamoV2 =
            new javax.swing.JMenuItem("Nuevo préstamo V2 (Pruebas)");

    // Estilo visual
    nuevoPrestamoV2.setFont(
            new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13)
    );

    nuevoPrestamoV2.setForeground(
            new java.awt.Color(24, 51, 87)
    );

    nuevoPrestamoV2.setBackground(
            new java.awt.Color(239, 246, 255)
    );

    nuevoPrestamoV2.setBorder(
            javax.swing.BorderFactory.createEmptyBorder(9, 12, 9, 12)
    );

    // Ícono existente en la carpeta Iconos
    java.net.URL urlIcono =
            getClass().getResource("/Iconos/add4.png");

    if (urlIcono != null) {

        java.awt.Image imagen =
                new javax.swing.ImageIcon(urlIcono)
                        .getImage()
                        .getScaledInstance(
                                20,
                                20,
                                java.awt.Image.SCALE_SMOOTH
                        );

        nuevoPrestamoV2.setIcon(
                new javax.swing.ImageIcon(imagen)
        );
    }

    nuevoPrestamoV2.setIconTextGap(10);

    // Abrir el nuevo formulario
    nuevoPrestamoV2.addActionListener(e -> {

        NuevoPrestamoV2 ventana = new NuevoPrestamoV2();

        CentrarVentana(ventana);

    });

    // Agregar al menú Préstamo existente
    NuevoPrestamo.add(nuevoPrestamoV2);
}

    private void modernizarMenu() {
        jMenuBar1.setBackground(new java.awt.Color(235, 243, 255));
        jMenuBar1.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 12, 6, 12));
        for (java.awt.Component item : jMenuBar1.getComponents()) {
            if (item instanceof javax.swing.JMenu) {
                javax.swing.JMenu menu = (javax.swing.JMenu) item;
                menu.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 12));
                menu.setForeground(new java.awt.Color(24, 51, 87));
                menu.setOpaque(true);
                menu.setBackground(new java.awt.Color(235, 243, 255));
                menu.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 9, 5, 9));
                menu.setIconTextGap(6);
                for (java.awt.Component child : menu.getMenuComponents()) {
                    if (child instanceof javax.swing.JMenuItem) {
                        javax.swing.JMenuItem it = (javax.swing.JMenuItem) child;
                        it.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
                        it.setBorder(javax.swing.BorderFactory.createEmptyBorder(7, 10, 7, 10));
                    }
                }
            }
        }
    }

    /**
     * Personalización no invasiva: se conservan las acciones de los demás
     * módulos.
     */
    private void personalizarMarcaYModulos() {
        // Solo ocultamos las opciones que ya no se utilizan.
        jMenu2.remove(jMenuItem1);
        jMenuBar1.remove(jMenu1);

        // La marca se presenta en una cabecera independiente, no como un elemento del menú.
        jMenuBar1.revalidate();
    }

    /**
     * Cabecera compacta: marca izquierda, módulos centrados y sesión derecha.
     */
    private void instalarCabeceraProfesional() {
        java.awt.Color fondo = new java.awt.Color(239, 246, 255);
        java.awt.Color azul = new java.awt.Color(16, 45, 83);

        javax.swing.JPanel barra = new javax.swing.JPanel(new java.awt.BorderLayout(20, 0));
        barra.setBackground(fondo);
        barra.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(206, 221, 241)),
                javax.swing.BorderFactory.createEmptyBorder(4, 18, 4, 18)));

        javax.swing.JPanel marca = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 9, 7));
        marca.setOpaque(false);
        javax.swing.JLabel logo = new javax.swing.JLabel();
        java.net.URL imagen = getClass().getResource("/Iconos/SerenaSoftIsotipo.jpg");
        if (imagen != null) {
            logo.setIcon(new IconoMarcaCircular(new javax.swing.ImageIcon(imagen).getImage(), 40));
        } else {
            logo.setText("●");
            logo.setForeground(new java.awt.Color(0, 174, 239));
        }
        marca.add(logo);

        javax.swing.JPanel textos = new javax.swing.JPanel();
        textos.setOpaque(false);
        textos.setLayout(new javax.swing.BoxLayout(textos, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JLabel nombre = new javax.swing.JLabel("PRESTAMIN");
        nombre.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 16));
        nombre.setForeground(azul);
        javax.swing.JLabel descripcion = new javax.swing.JLabel("Gestión de préstamos");
        descripcion.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 10));
        descripcion.setForeground(new java.awt.Color(100, 116, 139));
        textos.add(nombre);
        textos.add(descripcion);
        marca.add(textos);
        barra.add(marca, java.awt.BorderLayout.WEST);

        // Se conserva el JMenuBar original, con todos sus listeners y submenús.
        jMenuBar1.remove(etiquetaSesion);
        for (java.awt.Component comp : jMenuBar1.getComponents()) {
            if (comp instanceof javax.swing.Box.Filler) {
                jMenuBar1.remove(comp);
            }
        }
        jMenuBar1.setOpaque(false);
        jMenuBar1.setBackground(fondo);
        jMenuBar1.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        for (java.awt.Component comp : jMenuBar1.getComponents()) {
            if (comp instanceof javax.swing.JMenu) {
                javax.swing.JMenu menu = (javax.swing.JMenu) comp;
                menu.setBackground(fondo);
                menu.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 8, 3, 8));
            }
        }

        // Dos espacios flexibles mantienen los módulos centrados en el espacio disponible.
        jMenuBar1.add(javax.swing.Box.createHorizontalGlue(), 0);
        jMenuBar1.add(javax.swing.Box.createHorizontalGlue());
        barra.add(jMenuBar1, java.awt.BorderLayout.CENTER);

        javax.swing.JPanel sesion = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));
        sesion.setOpaque(false);
        sesion.add(etiquetaSesion);
        barra.add(sesion, java.awt.BorderLayout.EAST);

        setJMenuBar(null);
        javax.swing.JPanel contenido = new javax.swing.JPanel(new java.awt.BorderLayout());
        contenido.add(barra, java.awt.BorderLayout.NORTH);
        contenido.add(VentanaPrincipal, java.awt.BorderLayout.CENTER);
        setContentPane(contenido);
        revalidate();
    }

    /**
     * Recorta visualmente el isotipo dentro de un círculo, sin modificar el
     * archivo original.
     */
    private static final class IconoMarcaCircular implements javax.swing.Icon {

        private final java.awt.Image imagen;
        private final int lado;

        IconoMarcaCircular(java.awt.Image imagen, int lado) {
            this.imagen = imagen;
            this.lado = lado;
        }

        @Override
        public int getIconWidth() {
            return lado;
        }

        @Override
        public int getIconHeight() {
            return lado;
        }

        @Override
        public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setClip(new java.awt.geom.Ellipse2D.Double(x, y, lado, lado));
                g2.drawImage(imagen, x, y, lado, lado, c);
                g2.setClip(null);
                g2.setColor(new java.awt.Color(0, 174, 239));
                g2.setStroke(new java.awt.BasicStroke(1.5f));
                g2.drawOval(x + 1, y + 1, lado - 2, lado - 2);
            } finally {
                g2.dispose();
            }
        }
    }

    private void aplicarTemaGlobal() {
        java.awt.Font fuente = new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13);
        javax.swing.UIManager.put("Label.font", fuente);
        javax.swing.UIManager.put("Button.font", fuente);
        javax.swing.UIManager.put("Menu.font", fuente);
        javax.swing.UIManager.put("MenuItem.font", fuente);
        javax.swing.UIManager.put("TextField.font", fuente);
        javax.swing.UIManager.put("ComboBox.font", fuente);
        javax.swing.UIManager.put("OptionPane.messageFont", fuente);
        VentanaPrincipal.setBackground(new java.awt.Color(244, 247, 251));
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">                          
    private void initComponents() {

        ImageIcon icon = new ImageIcon(getClass().getResource("/Iconos/FondoPrestaminV10.jpg"));
        Image image = icon.getImage();
        VentanaPrincipal = new javax.swing.JDesktopPane() {

            public void paintComponent(Graphics g) {
                super.paintComponent(g);
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                double scale = Math.max(getWidth() / (double) image.getWidth(this), getHeight() / (double) image.getHeight(this));
                int w = (int) Math.ceil(image.getWidth(this) * scale), h = (int) Math.ceil(image.getHeight(this) * scale);
                g2.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
                g2.dispose();
            }

        };
        jMenuBar1 = new javax.swing.JMenuBar();
        NuevoPrestamo = new javax.swing.JMenu();
        NewPrestamo = new javax.swing.JMenuItem();
        jMenu2 = new javax.swing.JMenu();
        RegistrarCobro2 = new javax.swing.JMenuItem();
        jMenuItem1 = new javax.swing.JMenuItem();
        EstadoGanancia = new javax.swing.JMenu();
        Ganancia = new javax.swing.JMenuItem();
        jMenu4 = new javax.swing.JMenu();
        jMenuItem3 = new javax.swing.JMenuItem();
        saldos = new javax.swing.JMenuItem();
        jMenu5 = new javax.swing.JMenu();
        tickects = new javax.swing.JMenuItem();
        HistoriaPago = new javax.swing.JMenu();
        HistorialDePago = new javax.swing.JMenuItem();
        jMenu1 = new javax.swing.JMenu();
        CargarPrestamo = new javax.swing.JMenuItem();
        PAGOS = new javax.swing.JMenuItem();
        jMenu3 = new javax.swing.JMenu();
        SueldoCobrador = new javax.swing.JMenuItem();
        jMenu6 = new javax.swing.JMenu();
        jMenuItem2 = new javax.swing.JMenuItem();
        jMenuItem5 = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        VentanaPrincipal.setBackground(new java.awt.Color(255, 255, 255));

        javax.swing.GroupLayout VentanaPrincipalLayout = new javax.swing.GroupLayout(VentanaPrincipal);
        VentanaPrincipal.setLayout(VentanaPrincipalLayout);
        VentanaPrincipalLayout.setHorizontalGroup(
                VentanaPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGap(0, 1486, Short.MAX_VALUE)
        );
        VentanaPrincipalLayout.setVerticalGroup(
                VentanaPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGap(0, 717, Short.MAX_VALUE)
        );

        jMenuBar1.setBackground(new java.awt.Color(204, 204, 255));
        jMenuBar1.setForeground(new java.awt.Color(255, 255, 255));

        NuevoPrestamo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/RegistroCobro1.png"))); // NOI18N
        NuevoPrestamo.setText("Prestamo");
        NuevoPrestamo.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        NuevoPrestamo.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        NuevoPrestamo.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
        NuevoPrestamo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NuevoPrestamoActionPerformed(evt);
            }
        });

        NewPrestamo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/add4.png"))); // NOI18N
        NewPrestamo.setText("Nuevo Prestamo");
        NewPrestamo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                NewPrestamoActionPerformed(evt);
            }
        });
        NuevoPrestamo.add(NewPrestamo);

        jMenuBar1.add(NuevoPrestamo);

        jMenu2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/Pago3.png"))); // NOI18N
        jMenu2.setText("Cobros Semanales");
        jMenu2.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        jMenu2.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu2.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
        jMenu2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenu2ActionPerformed(evt);
            }
        });

        RegistrarCobro2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/registro5.png"))); // NOI18N
        RegistrarCobro2.setText("Registrar Pago semanal");
        RegistrarCobro2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RegistrarCobro2ActionPerformed(evt);
            }
        });
        jMenu2.add(RegistrarCobro2);

        jMenuItem1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/Pagos1.png"))); // NOI18N
        jMenuItem1.setText("Registrar Pago semanal 2");
        jMenuItem1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem1ActionPerformed(evt);
            }
        });
        jMenu2.add(jMenuItem1);

        jMenuBar1.add(jMenu2);

        EstadoGanancia.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/Ganancia1.png"))); // NOI18N
        EstadoGanancia.setText("Estado Ganacias");
        EstadoGanancia.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        EstadoGanancia.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        EstadoGanancia.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        Ganancia.setFont(new java.awt.Font("Leelawadee UI", 0, 12)); // NOI18N
        Ganancia.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/ganancias2.png"))); // NOI18N
        Ganancia.setText("Resumen General");
        Ganancia.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                GananciaActionPerformed(evt);
            }
        });
        EstadoGanancia.add(Ganancia);

        jMenuBar1.add(EstadoGanancia);

        jMenu4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/clientes2.png"))); // NOI18N
        jMenu4.setText("Clientes");
        jMenu4.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        jMenu4.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu4.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        jMenuItem3.setText("ver clientes");
        jMenuItem3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem3ActionPerformed(evt);
            }
        });
        jMenu4.add(jMenuItem3);

        saldos.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/balance-scale-of-justice_icon-icons.com_70554.png"))); // NOI18N
        saldos.setText("ver saldos");
        saldos.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                saldosActionPerformed(evt);
            }
        });
        jMenu4.add(saldos);

        jMenuBar1.add(jMenu4);

        jMenu5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/ticket2.png"))); // NOI18N
        jMenu5.setText("Tickets");
        jMenu5.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        jMenu5.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu5.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        tickects.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/ticket3.png"))); // NOI18N
        tickects.setText("Generar tickets");
        tickects.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                tickectsActionPerformed(evt);
            }
        });
        jMenu5.add(tickects);

        jMenuBar1.add(jMenu5);

        HistoriaPago.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/historial1.png"))); // NOI18N
        HistoriaPago.setText("Historial de prestamos");
        HistoriaPago.setFont(new java.awt.Font("Leelawadee UI", 0, 14)); // NOI18N
        HistoriaPago.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        HistoriaPago.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
        HistoriaPago.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                HistoriaPagoActionPerformed(evt);
            }
        });

        HistorialDePago.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/historialPago1.png"))); // NOI18N
        HistorialDePago.setText("HistorialDePago");
        HistorialDePago.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                HistorialDePagoActionPerformed(evt);
            }
        });
        HistoriaPago.add(HistorialDePago);

        jMenuBar1.add(HistoriaPago);

        jMenu1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/ClientesMensuales1.png"))); // NOI18N
        jMenu1.setText("Clientres Mensuales");
        jMenu1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jMenu1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jMenu1.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu1.setVerticalAlignment(javax.swing.SwingConstants.BOTTOM);
        jMenu1.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        CargarPrestamo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/add_77928.png"))); // NOI18N
        CargarPrestamo.setText("Cargar Prestamo");
        CargarPrestamo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                CargarPrestamoActionPerformed(evt);
            }
        });
        jMenu1.add(CargarPrestamo);

        PAGOS.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/usd-crypto-cryptocurrency-cryptocurrencies-cash-money-bank-payment_95707.png"))); // NOI18N
        PAGOS.setText("Pagos mensuales");
        PAGOS.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                PAGOSActionPerformed(evt);
            }
        });
        jMenu1.add(PAGOS);

        jMenuBar1.add(jMenu1);

        jMenu3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/3615749-delivery-mail-mailman-occupation-postman-profession-service_107923.png"))); // NOI18N
        jMenu3.setText("Cobrador");
        jMenu3.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jMenu3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jMenu3.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu3.setVerticalAlignment(javax.swing.SwingConstants.BOTTOM);
        jMenu3.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        SueldoCobrador.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/salary_dollar_cost_money_occupation_worker_builder_contractor_construction_icon_219087.png"))); // NOI18N
        SueldoCobrador.setText("Sueldo Cobrador");
        SueldoCobrador.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SueldoCobradorActionPerformed(evt);
            }
        });
        jMenu3.add(SueldoCobrador);

        jMenuBar1.add(jMenu3);

        jMenu6.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/cash6.png"))); // NOI18N
        jMenu6.setText("Prestamos Diferenciados");
        jMenu6.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        jMenu6.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        jMenu6.setVerticalAlignment(javax.swing.SwingConstants.BOTTOM);
        jMenu6.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);

        jMenuItem2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/Iconos/usd-crypto-cryptocurrency-cryptocurrencies-cash-money-bank-payment_95707.png"))); // NOI18N
        jMenuItem2.setText("Nuevo Prestamo");
        jMenuItem2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem2ActionPerformed(evt);
            }
        });
        jMenu6.add(jMenuItem2);
        jMenu6.add(jMenuItem5);

        jMenuBar1.add(jMenu6);

        setJMenuBar(jMenuBar1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(VentanaPrincipal, javax.swing.GroupLayout.DEFAULT_SIZE, 1366, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(VentanaPrincipal, javax.swing.GroupLayout.DEFAULT_SIZE, 690, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>                        

    private void NuevoPrestamoActionPerformed(java.awt.event.ActionEvent evt) {
        NuevoPrestamo np = new NuevoPrestamo();
        CentrarVentana(np);
    }

    private void NewPrestamoActionPerformed(java.awt.event.ActionEvent evt) {
        NuevoPrestamo np = new NuevoPrestamo();
        CentrarVentana(np);
    }

    private void HistoriaPagoActionPerformed(java.awt.event.ActionEvent evt) {

    }

    private void HistorialDePagoActionPerformed(java.awt.event.ActionEvent evt) {
        HistorialDePrestamo2 historial = new HistorialDePrestamo2();
        CentrarVentana(historial);
    }

    private void GananciaActionPerformed(java.awt.event.ActionEvent evt) {
        ResumenGanancia ganancia = new ResumenGanancia();
        CentrarVentana(ganancia);
    }

    private void jMenu2ActionPerformed(java.awt.event.ActionEvent evt) {
        // TODO add your handling code here:
    }

    private void RegistrarCobro2ActionPerformed(java.awt.event.ActionEvent evt) {
        PagoCuotaModerno cobro2 = new PagoCuotaModerno();
        CentrarVentana(cobro2);
    }

    private void tickectsActionPerformed(java.awt.event.ActionEvent evt) {
        GenerarTicket tickect = new GenerarTicket();
        CentrarVentana(tickect);
    }

    private void jMenuItem3ActionPerformed(java.awt.event.ActionEvent evt) {
        ClientesAccion cliaccion = new ClientesAccion();
        CentrarVentana(cliaccion);
    }

    private void CargarPrestamoActionPerformed(java.awt.event.ActionEvent evt) {
        CargarClientesMensuales climen = new CargarClientesMensuales();
        CentrarVentana(climen);
    }

    private void PAGOSActionPerformed(java.awt.event.ActionEvent evt) {
        PAGOSMENSUALES pm = new PAGOSMENSUALES();
        CentrarVentana(pm);
    }

    private void SueldoCobradorActionPerformed(java.awt.event.ActionEvent evt) {
        SueldoCobrador sueldo = new SueldoCobrador();
        CentrarVentana(sueldo);
    }

    private void saldosActionPerformed(java.awt.event.ActionEvent evt) {
        SaldoClientes sc = new SaldoClientes();
        CentrarVentana(sc);
    }

    private void jMenuItem1ActionPerformed(java.awt.event.ActionEvent evt) {
        RegistroCobro3 rc2 = new RegistroCobro3();
        CentrarVentana(rc2);
    }

    private void jMenuItem2ActionPerformed(java.awt.event.ActionEvent evt) {
        PrestamoDiferenciado pd = new PrestamoDiferenciado();
        CentrarVentana(pd);
    }

    void CentrarVentana(JInternalFrame frame) {
        VentanaPrincipal.add(frame);
        Dimension dimension = VentanaPrincipal.getSize();
        Dimension Dframe = frame.getSize();
        frame.setLocation(Math.max(0, (dimension.width - Dframe.width) / 2), Math.max(0, (dimension.height - Dframe.height) / 2));
        frame.show();

    }

    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(Principal.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(Principal.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(Principal.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(Principal.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new Principal().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify                     
    private javax.swing.JMenuItem CargarPrestamo;
    private javax.swing.JMenu EstadoGanancia;
    private javax.swing.JMenuItem Ganancia;
    private javax.swing.JMenu HistoriaPago;
    private javax.swing.JMenuItem HistorialDePago;
    private javax.swing.JMenuItem NewPrestamo;
    private javax.swing.JMenu NuevoPrestamo;
    private javax.swing.JMenuItem PAGOS;
    private javax.swing.JMenuItem RegistrarCobro2;
    private javax.swing.JMenuItem SueldoCobrador;
    private javax.swing.JDesktopPane VentanaPrincipal;
    private javax.swing.JMenu jMenu1;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenu jMenu3;
    private javax.swing.JMenu jMenu4;
    private javax.swing.JMenu jMenu5;
    private javax.swing.JMenu jMenu6;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JMenuItem jMenuItem1;
    private javax.swing.JMenuItem jMenuItem2;
    private javax.swing.JMenuItem jMenuItem3;
    private javax.swing.JMenuItem jMenuItem5;
    private javax.swing.JMenuItem saldos;
    private javax.swing.JMenuItem tickects;
    // End of variables declaration                   
}
