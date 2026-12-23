package ModeloDao;
import Modelo.Conexion;
import java.sql.*;
import java.util.*;
public class CarteraClientesDao {
 public static class Fila {public int prestamo; public String cliente,tipo,frecuencia,estado,estadoCuotas; public double capital,total,abonado,pendiente;}
 public List<Fila> listar() throws SQLException {
  List<Fila> filas=new ArrayList<>();
  String sql="SELECT p.id_prestamo, CONCAT(COALESCE(c.nombre,''),' ',COALESCE(c.apellido,'')) cliente, COALESCE(p.tipo_prestamo,'NORMAL') tipo, COALESCE(p.formapago,'') frecuencia, p.monto, p.totalpagar, p.estado_prestamo, COALESCE(SUM(cu.abonado),0) abonado, SUM(CASE WHEN cu.fechapago<CURRENT_DATE AND COALESCE(cu.abonado,0)<COALESCE(cu.montocuota,0) THEN 1 ELSE 0 END) atrasadas, SUM(CASE WHEN COALESCE(cu.abonado,0)<COALESCE(cu.montocuota,0) THEN 1 ELSE 0 END) pendientes FROM prestamo p JOIN cliente c ON c.id_cliente=p.id_cliente LEFT JOIN cuota cu ON cu.id_prestamo=p.id_prestamo GROUP BY p.id_prestamo,c.nombre,c.apellido,p.tipo_prestamo,p.formapago,p.monto,p.totalpagar,p.estado_prestamo ORDER BY c.apellido,c.nombre,p.id_prestamo DESC";
  try(Connection cn=new Conexion().Conectar()) {if(cn==null)throw new SQLException("Sin conexión a base de datos");try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next()){Fila f=new Fila();f.prestamo=rs.getInt("id_prestamo");f.cliente=rs.getString("cliente");f.tipo=rs.getString("tipo");f.frecuencia=rs.getString("frecuencia");f.capital=rs.getDouble("monto");f.total=rs.getDouble("totalpagar");f.abonado=rs.getDouble("abonado");f.pendiente=Math.max(0,f.total-f.abonado);f.estado=rs.getString("estado_prestamo");f.estadoCuotas=rs.getInt("atrasadas")>0?"CON ATRASO":rs.getInt("pendientes")>0?"PENDIENTE":"AL DÍA";filas.add(f);}}}return filas;
 }
}
