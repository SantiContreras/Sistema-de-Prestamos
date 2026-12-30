package DaoV2;

import Config.ConexionV2;
import java.sql.*;
import java.util.*;

public final class ClienteDaoV2 {
    public record Cliente(int id, String nombre, String apellido, String dni,
                          String telefono, String email, String direccion, String estado,
                          int prestamos, java.math.BigDecimal saldo,int vigentes,int finalizados,java.math.BigDecimal mora) {
        public Cliente(int id,String nombre,String apellido,String dni,String telefono,String email,String direccion,String estado,int prestamos,java.math.BigDecimal saldo){
            this(id,nombre,apellido,dni,telefono,email,direccion,estado,prestamos,saldo,0,0,null);
        }
        public String nombreCompleto() { return nombre + " " + apellido; }
    }
    public List<Cliente> buscar(String texto, String estado) throws SQLException {
        return buscar(texto,estado,false);
    }
    /** Solo la pantalla de cartera necesita la mora; los buscadores simples no la recalculan. */
    public List<Cliente> buscarCartera(String texto,String estado)throws SQLException{return buscar(texto,estado,true);}
    private List<Cliente> buscar(String texto,String estado,boolean cartera)throws SQLException{
        String sql = """
            SELECT c.id_cliente,c.nombre,c.apellido,c.dni,c.telefono,c.email,c.direccion,c.estado,
                   COUNT(DISTINCT p.id_prestamo) AS prestamos,
                   COUNT(DISTINCT CASE WHEN p.estado_prestamo='VIGENTE' THEN p.id_prestamo END) AS vigentes,
                   COUNT(DISTINCT CASE WHEN p.estado_prestamo='FINALIZADO' THEN p.id_prestamo END) AS finalizados,
                   COALESCE(SUM(q.saldocuota),0) AS saldo
            FROM cliente c
            LEFT JOIN prestamo p ON p.id_cliente=c.id_cliente
            LEFT JOIN cuota q ON q.id_prestamo=p.id_prestamo
            WHERE (LOWER(CONCAT_WS(' ',c.nombre,c.apellido)) LIKE ?
               OR LOWER(COALESCE(c.dni,'')) LIKE ?
               OR LOWER(COALESCE(c.telefono,'')) LIKE ?
               OR CAST(c.id_cliente AS CHAR) LIKE ?)
              AND (?='TODOS' OR UPPER(COALESCE(c.estado,'ACTIVO'))=?)
            GROUP BY c.id_cliente,c.nombre,c.apellido,c.dni,c.telefono,c.email,c.direccion,c.estado
            ORDER BY c.apellido,c.nombre,c.id_cliente LIMIT 300
            """;
        List<Cliente> lista = new ArrayList<>();
        try(Connection con=ConexionV2.obtenerConexion(); PreparedStatement ps=con.prepareStatement(sql)) {
            if(cartera){con.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);con.setAutoCommit(false);}
            String patron="%"+(texto==null?"":texto.trim().toLowerCase(Locale.ROOT))+"%";
            for(int i=1;i<=4;i++) ps.setString(i,patron);
            ps.setString(5,estado); ps.setString(6,estado);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) lista.add(new Cliente(rs.getInt("id_cliente"),n(rs,"nombre"),n(rs,"apellido"),n(rs,"dni"),n(rs,"telefono"),n(rs,"email"),n(rs,"direccion"),n(rs,"estado"),rs.getInt("prestamos"),rs.getBigDecimal("saldo"),rs.getInt("vigentes"),rs.getInt("finalizados"),null));
            }
            if(cartera){
                Map<Integer,java.math.BigDecimal> moras=new HashMap<>();Set<Integer> desconocidas=new HashSet<>(),ids=new HashSet<>();
                for(Cliente c:lista)ids.add(c.id());
                if(!ids.isEmpty())for(var q:new ServicioV2.AgendaCuotasV2().consultar(con,java.time.LocalDate.now()))if(ids.contains(q.cliente)){
                    if(q.mora==null)desconocidas.add(q.cliente);else moras.merge(q.cliente,q.mora,java.math.BigDecimal::add);
                }
                lista.replaceAll(c->new Cliente(c.id(),c.nombre(),c.apellido(),c.dni(),c.telefono(),c.email(),c.direccion(),c.estado(),c.prestamos(),c.saldo(),c.vigentes(),c.finalizados(),desconocidas.contains(c.id())?null:moras.getOrDefault(c.id(),java.math.BigDecimal.ZERO)));
                con.commit();
            }
        }
        return lista;
    }
    private static String n(ResultSet r,String key)throws SQLException {String s=r.getString(key);return s==null?"":s;}
    public void guardar(Integer id,String nombre,String apellido,String dni,String telefono,String email,String direccion) throws SQLException {
        String sql=id==null?
           "INSERT INTO cliente(nombre,apellido,dni,telefono,email,direccion,estado) VALUES(?,?,?,?,?,?,'ACTIVO')":
           "UPDATE cliente SET nombre=?,apellido=?,dni=?,telefono=?,email=?,direccion=? WHERE id_cliente=?";
        try(Connection con=ConexionV2.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                // Evita duplicar el DNI sin exigir una migración de la tabla histórica.
                if(!dni.isBlank()) {
                    try(PreparedStatement chk=con.prepareStatement("SELECT id_cliente FROM cliente WHERE dni=? AND (? IS NULL OR id_cliente<>?) LIMIT 1")) {
                        chk.setString(1,dni);if(id==null){chk.setNull(2,Types.INTEGER);chk.setNull(3,Types.INTEGER);}else{chk.setInt(2,id);chk.setInt(3,id);}
                        try(ResultSet rs=chk.executeQuery()){if(rs.next())throw new SQLException("Ya existe otro cliente con ese DNI (ID "+rs.getInt(1)+").");}
                    }
                }
                try(PreparedStatement ps=con.prepareStatement(sql)) {
                    ps.setString(1,nombre);ps.setString(2,apellido);ps.setString(3,dni);ps.setString(4,telefono);ps.setString(5,email);ps.setString(6,direccion);
                    if(id!=null)ps.setInt(7,id);
                    if(ps.executeUpdate()!=1)throw new SQLException("No se pudo guardar el cliente.");
                }
                con.commit();
            }catch(SQLException ex){con.rollback();throw ex;}finally{con.setAutoCommit(true);}
        }
    }
    public void cambiarEstado(int id,String estado)throws SQLException {
        if(!estado.equals("ACTIVO")&&!estado.equals("INACTIVO"))throw new IllegalArgumentException("Estado inválido");
        try(Connection con=ConexionV2.obtenerConexion();PreparedStatement ps=con.prepareStatement("UPDATE cliente SET estado=? WHERE id_cliente=?")){
            ps.setString(1,estado);ps.setInt(2,id);if(ps.executeUpdate()!=1)throw new SQLException("Cliente no encontrado");
        }
    }
}
