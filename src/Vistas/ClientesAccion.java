package Vistas;

import Modelo.Cliente;
import ModeloDao.ClienteDao;
import Vistas.componentes.*;
import java.awt.*;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class ClientesAccion extends JInternalFrame {
    private final ClienteDao dao = new ClienteDao();
    private final DefaultTableModel modelo = new DefaultTableModel(new Object[]{"ID","Nombre","Apellido","DNI","Teléfono","Email","Dirección","Estado"},0) {
        @Override public boolean isCellEditable(int r,int c){ return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final CampoRedondeado txtId = campo("ID", 90);
    private final CampoRedondeado txtNombre = campo("Nombre", 190);
    private final CampoRedondeado txtApellido = campo("Apellido", 190);
    private final CampoRedondeado txtDni = campo("DNI", 160);
    private final CampoRedondeado txtTelefono = campo("Teléfono", 170);
    private final CampoRedondeado txtEmail = campo("correo@ejemplo.com", 230);
    private final CampoRedondeado txtDireccion = campo("Dirección", 260);
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{"ACTIVO","INACTIVO"});
    private final CampoRedondeado txtBuscar = campo("Buscar por nombre, apellido o DNI...", 330);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(modelo);

    public ClientesAccion() {
        super("Clientes", true, true, true, true);
        construir(); cargarClientes(); nuevo();
    }

    private void construir() {
        setSize(1120, 700); setMinimumSize(new Dimension(960,620));
        JPanel raiz = new JPanel(new BorderLayout(0,18)); raiz.setBackground(TemaPrestamin.FONDO); raiz.setBorder(BorderFactory.createEmptyBorder(22,24,24,24));
        JPanel cab = new JPanel(); cab.setOpaque(false); cab.setLayout(new BoxLayout(cab,BoxLayout.Y_AXIS));
        cab.add(TemaPrestamin.titulo("Gestión de clientes")); cab.add(Box.createVerticalStrut(3)); cab.add(TemaPrestamin.subtitulo("Alta, consulta, modificación y baja lógica de clientes.")); raiz.add(cab,BorderLayout.NORTH);

        PanelRedondeado tarjeta = new PanelRedondeado(new BorderLayout(0,14)); tarjeta.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false); GridBagConstraints g = new GridBagConstraints(); g.insets=new Insets(5,6,5,6); g.fill=GridBagConstraints.HORIZONTAL; g.weightx=1;
        agregar(form,g,0,0,"N.º cliente",txtId); agregar(form,g,1,0,"Nombre *",txtNombre); agregar(form,g,2,0,"Apellido *",txtApellido); agregar(form,g,3,0,"DNI *",txtDni);
        agregar(form,g,0,1,"Teléfono",txtTelefono); agregar(form,g,1,1,"Email",txtEmail); agregar(form,g,2,1,"Dirección",txtDireccion); agregar(form,g,3,1,"Estado",cmbEstado);
        txtId.setEditable(false); cmbEstado.setFont(new Font("Segoe UI",Font.PLAIN,13)); cmbEstado.setPreferredSize(new Dimension(170,38));
        tarjeta.add(form,BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,0)); acciones.setOpaque(false);
        BotonModerno bNuevo=boton("Nuevo","sec"); BotonModerno bGuardar=boton("Guardar","azul"); BotonModerno bActualizar=boton("Actualizar","verde"); BotonModerno bBaja=boton("Dar de baja","rojo");
        bNuevo.addActionListener(e->nuevo()); bGuardar.addActionListener(e->guardar()); bActualizar.addActionListener(e->actualizar()); bBaja.addActionListener(e->baja());
        acciones.add(bNuevo); acciones.add(bGuardar); acciones.add(bActualizar); acciones.add(bBaja); tarjeta.add(acciones,BorderLayout.SOUTH);

        JPanel centro = new JPanel(new BorderLayout(0,14)); centro.setOpaque(false); centro.add(tarjeta,BorderLayout.NORTH);
        PanelRedondeado listado = new PanelRedondeado(new BorderLayout(0,12)); listado.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        JPanel barra = new JPanel(new BorderLayout()); barra.setOpaque(false); barra.add(TemaPrestamin.etiqueta("CLIENTES REGISTRADOS"),BorderLayout.WEST); barra.add(txtBuscar,BorderLayout.EAST); listado.add(barra,BorderLayout.NORTH);
        TemaPrestamin.aplicarTabla(tabla); tabla.setRowSorter(sorter); tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) seleccionar();});
        txtBuscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){filtrar();} public void removeUpdate(javax.swing.event.DocumentEvent e){filtrar();} public void changedUpdate(javax.swing.event.DocumentEvent e){filtrar();}});
        listado.add(TemaPrestamin.scrollTabla(tabla),BorderLayout.CENTER); centro.add(listado,BorderLayout.CENTER); raiz.add(centro,BorderLayout.CENTER); setContentPane(raiz);
    }

    private static CampoRedondeado campo(String p,int ancho){ CampoRedondeado c=new CampoRedondeado(p); c.setPreferredSize(new Dimension(ancho,38)); return c; }
    private static BotonModerno boton(String t,String estilo){ BotonModerno b=new BotonModerno(t); b.setPreferredSize(new Dimension(125,38)); if("azul".equals(estilo))b.estiloAzul(); else if("verde".equals(estilo))b.estiloVerde(); else if("rojo".equals(estilo))b.estiloRojo(); else b.estiloSecundario(); return b; }
    private void agregar(JPanel p,GridBagConstraints g,int x,int y,String et,JComponent c){ JPanel q=new JPanel(new BorderLayout(0,5));q.setOpaque(false);q.add(TemaPrestamin.etiqueta(et),BorderLayout.NORTH);q.add(c,BorderLayout.CENTER);g.gridx=x;g.gridy=y;p.add(q,g); }

    private void cargarClientes(){ modelo.setRowCount(0); try { List<Cliente> l=dao.Listar(); for(Cliente c:l) modelo.addRow(new Object[]{c.getId(),c.getNombre(),c.getApellido(),c.getDni(),c.getTelefono(),c.getEmail(),c.getDireccion(),c.getEstado()}); } catch(Exception e){error(e.getMessage());} }
    private void nuevo(){ limpiar(); try{txtId.setText(String.valueOf(Integer.parseInt(dao.IdCliente())+1));}catch(Exception e){txtId.setText("Auto");} cmbEstado.setSelectedItem("ACTIVO"); txtNombre.requestFocusInWindow(); tabla.clearSelection(); }
    private Cliente leer(){ String n=txtNombre.getText().trim(),a=txtApellido.getText().trim(),d=txtDni.getText().trim(); if(n.isEmpty()||a.isEmpty()||d.isEmpty()) throw new IllegalArgumentException("Nombre, apellido y DNI son obligatorios."); if(!d.matches("[0-9.\\-]{6,15}")) throw new IllegalArgumentException("El DNI tiene un formato inválido."); String em=txtEmail.getText().trim(); if(!em.isEmpty()&&!em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("El email tiene un formato inválido."); Cliente c=new Cliente(); c.setNombre(n);c.setApellido(a);c.setDni(d);c.setTelefono(txtTelefono.getText().trim());c.setEmail(em);c.setDireccion(txtDireccion.getText().trim());c.setEstado((String)cmbEstado.getSelectedItem()); return c; }
    private void guardar(){ try{ Cliente c=leer(); dao.GuardarCliente(c); JOptionPane.showMessageDialog(this,"Cliente guardado correctamente.","Prestamin",JOptionPane.INFORMATION_MESSAGE); cargarClientes(); nuevo(); }catch(Exception e){error(e.getMessage());} }
    private void actualizar(){ try{ if(tabla.getSelectedRow()<0) throw new IllegalArgumentException("Seleccioná un cliente para actualizar."); Cliente c=leer(); c.setId(Integer.parseInt(txtId.getText())); dao.actualizarcliente(c); JOptionPane.showMessageDialog(this,"Cliente actualizado correctamente."); cargarClientes(); nuevo(); }catch(Exception e){error(e.getMessage());} }
    private void baja(){ try{ if(tabla.getSelectedRow()<0) throw new IllegalArgumentException("Seleccioná un cliente."); int id=Integer.parseInt(txtId.getText()); int r=JOptionPane.showConfirmDialog(this,"¿Dar de baja al cliente seleccionado? Sus préstamos e historial se conservarán.","Confirmar baja",JOptionPane.YES_NO_OPTION); if(r==JOptionPane.YES_OPTION){dao.cambiarEstado(id,"INACTIVO");cargarClientes();nuevo();}}catch(Exception e){error(e.getMessage());} }
    private void seleccionar(){ int v=tabla.getSelectedRow(); if(v<0)return; int r=tabla.convertRowIndexToModel(v); txtId.setText(modelo.getValueAt(r,0).toString());txtNombre.setText(s(modelo.getValueAt(r,1)));txtApellido.setText(s(modelo.getValueAt(r,2)));txtDni.setText(s(modelo.getValueAt(r,3)));txtTelefono.setText(s(modelo.getValueAt(r,4)));txtEmail.setText(s(modelo.getValueAt(r,5)));txtDireccion.setText(s(modelo.getValueAt(r,6)));cmbEstado.setSelectedItem(s(modelo.getValueAt(r,7))); }
    private String s(Object o){return o==null?"":o.toString();} private void limpiar(){txtId.setText("");txtNombre.setText("");txtApellido.setText("");txtDni.setText("");txtTelefono.setText("");txtEmail.setText("");txtDireccion.setText("");}
    private void filtrar(){ String q=txtBuscar.getText().trim(); sorter.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?i)"+Pattern.quote(q),1,2,3)); }
    private void error(String m){JOptionPane.showMessageDialog(this,m==null?"Ocurrió un error inesperado.":m,"Prestamin",JOptionPane.ERROR_MESSAGE);}
}
