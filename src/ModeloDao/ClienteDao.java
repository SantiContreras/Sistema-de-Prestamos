package ModeloDao;

import Modelo.CRUD;
import Modelo.Cliente;
import Modelo.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteDao implements CRUD {
    private final Conexion acceso = new Conexion();

    public Cliente BuscarCliente(String dni) { return buscarUno("SELECT * FROM cliente WHERE dni=?", dni, null); }
    public Cliente BuscarClientePorId(int id) { return buscarUno("SELECT * FROM cliente WHERE id_cliente=?", null, id); }

    private Cliente buscarUno(String sql, String dni, Integer id) {
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (id != null) ps.setInt(1, id); else ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapear(rs) : null; }
        } catch (SQLException e) { throw new RuntimeException("No se pudo buscar el cliente", e); }
    }

    public boolean existeDni(String dni, Integer excluirId) {
        String sql = "SELECT 1 FROM cliente WHERE dni=?" + (excluirId != null ? " AND id_cliente<>?" : "") + " LIMIT 1";
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, dni);
            if (excluirId != null) ps.setInt(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { throw new RuntimeException("No se pudo validar el DNI", e); }
    }

    public String IdCliente() {
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement("SELECT COALESCE(MAX(id_cliente),0) FROM cliente"); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? String.valueOf(rs.getInt(1)) : "0";
        } catch (SQLException e) { throw new RuntimeException("No se pudo obtener el último cliente", e); }
    }

    public int GuardarCliente(Cliente c) {
        if (existeDni(c.getDni(), null)) throw new IllegalArgumentException("Ya existe un cliente con ese DNI.");
        String sql = "INSERT INTO cliente(nombre,apellido,direccion,dni,email,telefono,estado) VALUES(?,?,?,?,?,?,?)";
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            cargar(ps, c, false); return ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("No se pudo guardar el cliente", e); }
    }

    @Override public List Listar() { return listar("SELECT * FROM cliente ORDER BY apellido,nombre"); }

    public List ListarClientesMensuales() {
        return listar("SELECT DISTINCT c.* FROM cliente c JOIN prestamo p ON p.id_cliente=c.id_cliente WHERE LOWER(p.formapago)='mensual' ORDER BY c.apellido,c.nombre");
    }
    public List ListarClientesSemanales() {
        return listar("SELECT DISTINCT c.* FROM cliente c JOIN prestamo p ON p.id_cliente=c.id_cliente WHERE LOWER(p.formapago)='semanal' ORDER BY c.apellido,c.nombre");
    }

    private List<Cliente> listar(String sql) {
        List<Cliente> lista = new ArrayList<>();
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { throw new RuntimeException("No se pudo listar clientes", e); }
        return lista;
    }

    public int actualizarcliente(Cliente c) {
        if (existeDni(c.getDni(), c.getId())) throw new IllegalArgumentException("Ya existe otro cliente con ese DNI.");
        String sql = "UPDATE cliente SET nombre=?,apellido=?,direccion=?,dni=?,email=?,telefono=?,estado=? WHERE id_cliente=?";
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            cargar(ps, c, true); return ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("No se pudo actualizar el cliente", e); }
    }

    public int cambiarEstado(int id, String estado) {
        try (Connection con = acceso.Conectar(); PreparedStatement ps = con.prepareStatement("UPDATE cliente SET estado=? WHERE id_cliente=?")) {
            ps.setString(1, estado); ps.setInt(2, id); return ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("No se pudo cambiar el estado del cliente", e); }
    }

    private void cargar(PreparedStatement ps, Cliente c, boolean conId) throws SQLException {
        ps.setString(1, c.getNombre()); ps.setString(2, c.getApellido()); ps.setString(3, c.getDireccion());
        ps.setString(4, c.getDni()); ps.setString(5, c.getEmail()); ps.setString(6, c.getTelefono()); ps.setString(7, c.getEstado());
        if (conId) ps.setInt(8, c.getId());
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente();
        c.setId(rs.getInt("id_cliente")); c.setNombre(rs.getString("nombre")); c.setApellido(rs.getString("apellido"));
        c.setDireccion(rs.getString("direccion")); c.setDni(rs.getString("dni")); c.setEmail(rs.getString("email"));
        c.setTelefono(rs.getString("telefono")); c.setEstado(rs.getString("estado")); return c;
    }
}
