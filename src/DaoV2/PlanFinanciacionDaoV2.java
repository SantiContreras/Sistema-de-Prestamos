package DaoV2;
import Config.ConexionV2;
import Modelo.v2.*;
import java.sql.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
public class PlanFinanciacionDaoV2 {
 public Connection conectar() throws SQLException {Connection c=ConexionV2.obtenerConexion();if(c==null)throw new SQLException("Conexión nula");if(!"prestamin_v2".equalsIgnoreCase(c.getCatalog())){c.close();throw new SQLException("Base incorrecta: solo prestamin_v2");}return c;}
 private PlanVersionV2 version(ResultSet r)throws SQLException {java.sql.Date d=r.getDate("vigencia_desde"),h=r.getDate("vigencia_hasta");return new PlanVersionV2(r.getInt("id_version"),r.getInt("id_plan"),r.getInt("numero_version"),r.getBigDecimal("tasa_porcentaje"),r.getString("periodo_tasa"),r.getString("metodo_calculo"),r.getString("frecuencia_pago"),r.getInt("cantidad_cuotas"),d==null?null:d.toLocalDate(),h==null?null:h.toLocalDate());}
 public java.util.List<PlanFinanciacionV2> listar()throws SQLException{
 String sql="SELECT p.id_plan,p.nombre,p.descripcion,p.tipo_producto,p.activo,v.id_version,v.numero_version,v.tasa_porcentaje,v.periodo_tasa,v.metodo_calculo,v.frecuencia_pago,v.cantidad_cuotas,v.vigencia_desde,v.vigencia_hasta FROM plan_financiacion p LEFT JOIN plan_financiacion_version v ON v.id_version=(SELECT z.id_version FROM plan_financiacion_version z WHERE z.id_plan=p.id_plan ORDER BY z.numero_version DESC LIMIT 1) ORDER BY p.id_plan";
 java.util.List<PlanFinanciacionV2> lista=new ArrayList<>();try(Connection c=conectar();PreparedStatement ps=c.prepareStatement(sql);ResultSet r=ps.executeQuery()){while(r.next()){PlanVersionV2 v=r.getObject("id_version")==null?null:version(r);lista.add(new PlanFinanciacionV2(r.getInt("id_plan"),r.getString("nombre"),r.getString("descripcion"),r.getString("tipo_producto"),r.getBoolean("activo"),v));}}return lista;
 }
 public java.util.List<PlanVersionV2> historial(int id)throws SQLException{
 java.util.List<PlanVersionV2> lista=new ArrayList<>();try(Connection c=conectar();PreparedStatement ps=c.prepareStatement("SELECT * FROM plan_financiacion_version WHERE id_plan=? ORDER BY numero_version")){ps.setInt(1,id);try(ResultSet r=ps.executeQuery()){while(r.next())lista.add(version(r));}}return lista;
 }
 public int insertarPlan(Connection c,String nombre,String descripcion,String tipo)throws SQLException{try(PreparedStatement ps=c.prepareStatement("INSERT INTO plan_financiacion(nombre,descripcion,tipo_producto,activo) VALUES(?,?,?,1)",Statement.RETURN_GENERATED_KEYS)){ps.setString(1,nombre);ps.setString(2,descripcion);ps.setString(3,tipo);ps.executeUpdate();try(ResultSet r=ps.getGeneratedKeys()){if(!r.next())throw new SQLException("No se obtuvo ID de plan");return r.getInt(1);}}}
 public void insertarVersion(Connection c,int id,int numero,BigDecimal tasa,String metodo,String frecuencia,int cuotas,LocalDate desde)throws SQLException{
 try(PreparedStatement ps=c.prepareStatement("INSERT INTO plan_financiacion_version(id_plan,numero_version,tasa_porcentaje,periodo_tasa,metodo_calculo,frecuencia_pago,cantidad_cuotas,vigencia_desde) VALUES(?,?,?,'TOTAL_PLAZO',?,?,?,?)")){ps.setInt(1,id);ps.setInt(2,numero);ps.setBigDecimal(3,tasa);ps.setString(4,metodo);ps.setString(5,frecuencia);ps.setInt(6,cuotas);ps.setDate(7,java.sql.Date.valueOf(desde));ps.executeUpdate();}
 }
 public PlanVersionV2 ultimaBloqueada(Connection c,int id)throws SQLException{
 try(PreparedStatement ps=c.prepareStatement("SELECT * FROM plan_financiacion_version WHERE id_plan=? ORDER BY numero_version DESC LIMIT 1 FOR UPDATE")){ps.setInt(1,id);try(ResultSet r=ps.executeQuery()){return r.next()?version(r):null;}}
 }
 public boolean bloquearPlan(Connection c,int id)throws SQLException{try(PreparedStatement ps=c.prepareStatement("SELECT id_plan FROM plan_financiacion WHERE id_plan=? FOR UPDATE")){ps.setInt(1,id);try(ResultSet r=ps.executeQuery()){return r.next();}}}
 public void cerrarVersion(Connection c,int idVersion,LocalDate hasta)throws SQLException{try(PreparedStatement ps=c.prepareStatement("UPDATE plan_financiacion_version SET vigencia_hasta=? WHERE id_version=? AND vigencia_hasta IS NULL")){ps.setDate(1,java.sql.Date.valueOf(hasta));ps.setInt(2,idVersion);if(ps.executeUpdate()!=1)throw new SQLException("La versión anterior ya estaba cerrada");}}
 public void cambiarEstado(int id)throws SQLException{try(Connection c=conectar();PreparedStatement ps=c.prepareStatement("UPDATE plan_financiacion SET activo=NOT activo WHERE id_plan=?")){ps.setInt(1,id);if(ps.executeUpdate()!=1)throw new SQLException("Plan inexistente");}}
}
