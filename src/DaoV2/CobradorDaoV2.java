package DaoV2;

import Config.ConexionV2;
import java.sql.*;
import java.math.BigDecimal;
import java.util.*;

/** Acceso a datos del modulo Cobradores. No modifica cuotas ni pagos. */
public final class CobradorDaoV2 {
    public static final class Cobrador {
        public final int id; public final String nombre,apellido,dni,telefono,zona,estado;
        public Cobrador(ResultSet r) throws SQLException {
            id=r.getInt("id_cobrador"); nombre=r.getString("nombre"); apellido=r.getString("apellido");
            dni=r.getString("dni"); telefono=r.getString("telefono"); zona=r.getString("zona"); estado=r.getString("estado");
        }
        public String toString(){return apellido+", "+nombre+" ("+dni+")";}
    }
    public List<Cobrador> listar(String filtro) throws SQLException {
        List<Cobrador> out=new ArrayList<>();
        String sql="SELECT * FROM cobrador_v2 WHERE CONCAT_WS(' ',nombre,apellido,dni,zona) LIKE ? ORDER BY estado,apellido,nombre";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,"%"+(filtro==null?"":filtro.trim())+"%");
            try(ResultSet r=p.executeQuery()){while(r.next())out.add(new Cobrador(r));}
        }
        return out;
    }
    public void guardar(Integer id,String nombre,String apellido,String dni,String telefono,String zona) throws SQLException {
        String sql=id==null?"INSERT INTO cobrador_v2(nombre,apellido,dni,telefono,zona) VALUES(?,?,?,?,?)":
            "UPDATE cobrador_v2 SET nombre=?,apellido=?,dni=?,telefono=?,zona=? WHERE id_cobrador=?";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,nombre);p.setString(2,apellido);p.setString(3,dni);p.setString(4,telefono);p.setString(5,zona);
            if(id!=null)p.setInt(6,id);
            p.executeUpdate();
        }
    }
    public void estado(int id,String estado)throws SQLException {
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement("UPDATE cobrador_v2 SET estado=? WHERE id_cobrador=?")){
            p.setString(1,estado);p.setInt(2,id);p.executeUpdate();
        }
    }
    /** Asignacion exclusiva por prestamo para fechas superpuestas; transaccion con bloqueo del prestamo. */
    public void asignar(int cobrador,int prestamo,java.sql.Date desde)throws SQLException {
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setAutoCommit(false);
            try{
                try(PreparedStatement lock=c.prepareStatement("SELECT id_prestamo FROM prestamo WHERE id_prestamo=? FOR UPDATE")){
                    lock.setInt(1,prestamo);try(ResultSet r=lock.executeQuery()){if(!r.next())throw new SQLException("Préstamo inexistente");}
                }
                try(PreparedStatement valid=c.prepareStatement("SELECT 1 FROM cobrador_v2 WHERE id_cobrador=? AND estado='ACTIVO'")){
                    valid.setInt(1,cobrador);try(ResultSet r=valid.executeQuery()){if(!r.next())throw new SQLException("Cobrador inactivo o inexistente");}
                }
                try(PreparedStatement check=c.prepareStatement("SELECT 1 FROM cobrador_asignacion_v2 WHERE id_prestamo=? AND (fecha_hasta IS NULL OR fecha_hasta>=?) LIMIT 1")){
                    check.setInt(1,prestamo);check.setDate(2,desde);
                    try(ResultSet r=check.executeQuery()){if(r.next())throw new SQLException("El préstamo ya tiene una asignación vigente o superpuesta");}
                }
                try(PreparedStatement p=c.prepareStatement("INSERT INTO cobrador_asignacion_v2(id_cobrador,id_prestamo,fecha_desde) VALUES(?,?,?)")){
                    p.setInt(1,cobrador);p.setInt(2,prestamo);p.setDate(3,desde);p.executeUpdate();
                }
                c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException)throw (SQLException)ex;throw new SQLException(ex);}
        }
    }
    public void finalizarAsignacion(long id,java.sql.Date fin)throws SQLException {
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(
            "UPDATE cobrador_asignacion_v2 SET fecha_hasta=? WHERE id_asignacion=? AND fecha_hasta IS NULL AND fecha_desde<=?")){
            p.setDate(1,fin);p.setLong(2,id);p.setDate(3,fin);
            if(p.executeUpdate()!=1)throw new SQLException("Asignación no vigente o fecha inválida");
        }
    }
    public List<Object[]> cartera(int cobrador)throws SQLException {
        List<Object[]> out=new ArrayList<>();
        String sql="SELECT a.id_asignacion,p.id_prestamo,CONCAT_WS(' ',cl.apellido,cl.nombre) cliente, " +
            "COUNT(q.id_cuota) cuotas,COALESCE(SUM(q.saldocuota),0) saldo " +
            "FROM cobrador_asignacion_v2 a JOIN prestamo p ON p.id_prestamo=a.id_prestamo " +
            "JOIN cliente cl ON cl.id_cliente=p.id_cliente LEFT JOIN cuota q ON q.id_prestamo=p.id_prestamo " +
            "WHERE a.id_cobrador=? AND a.fecha_desde<=CURRENT_DATE AND (a.fecha_hasta IS NULL OR a.fecha_hasta>=CURRENT_DATE) " +
            "GROUP BY a.id_asignacion,p.id_prestamo,cl.apellido,cl.nombre ORDER BY cliente";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,cobrador);try(ResultSet r=p.executeQuery()){
                while(r.next())out.add(new Object[]{r.getLong(1),r.getInt(2),r.getString(3),r.getInt(4),r.getBigDecimal(5)});
            }
        }
        return out;
    }
    public List<Object[]> cuotas(int cobrador)throws SQLException {
        List<Object[]> out=new ArrayList<>();
        String sql="SELECT q.id_cuota,p.id_prestamo,CONCAT_WS(' ',cl.apellido,cl.nombre),q.numero_cuota,q.fechapago,q.saldocuota " +
            "FROM cobrador_asignacion_v2 a JOIN prestamo p ON p.id_prestamo=a.id_prestamo " +
            "JOIN cliente cl ON cl.id_cliente=p.id_cliente JOIN cuota q ON q.id_prestamo=p.id_prestamo " +
            "WHERE a.id_cobrador=? AND a.fecha_desde<=CURRENT_DATE AND (a.fecha_hasta IS NULL OR a.fecha_hasta>=CURRENT_DATE) " +
            "AND q.saldocuota>0 ORDER BY q.fechapago,cl.apellido,q.numero_cuota";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,cobrador);try(ResultSet r=p.executeQuery()){
                while(r.next())out.add(new Object[]{r.getInt(1),r.getInt(2),r.getString(3),r.getInt(4),r.getDate(5),r.getBigDecimal(6)});
            }
        }
        return out;
    }
}
