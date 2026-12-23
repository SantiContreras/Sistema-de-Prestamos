package ServicioV2;

import Config.ConexionV2;
import java.sql.*;
import java.math.BigDecimal;
import java.util.*;

/** Rendiciones declarativas: NO impacta pago, cuota, caja ni ganancias. */
public final class RendicionCobradorServiceV2 {
    public long abrir(int cobrador,java.sql.Date fecha,String observacion)throws SQLException{
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(
            "INSERT INTO rendicion_cobrador_v2(id_cobrador,fecha_recorrido,observaciones) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            p.setInt(1,cobrador);p.setDate(2,fecha);p.setString(3,observacion);p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys()){if(r.next())return r.getLong(1);throw new SQLException("No se generó ID de rendición");}
        }
    }
    public void declarar(long rendicion,int cuota,BigDecimal importe)throws SQLException{
        if(importe==null||importe.signum()<=0||importe.scale()>2)throw new IllegalArgumentException("Importe inválido");
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setAutoCommit(false);
            try{
                int cobrador;
                try(PreparedStatement p=c.prepareStatement("SELECT id_cobrador FROM rendicion_cobrador_v2 WHERE id_rendicion=? AND estado='BORRADOR' FOR UPDATE")){
                    p.setLong(1,rendicion);try(ResultSet r=p.executeQuery()){
                        if(!r.next())throw new SQLException("Rendición no editable");cobrador=r.getInt(1);
                    }
                }
                BigDecimal saldo;
                try(PreparedStatement p=c.prepareStatement(
                    "SELECT q.saldocuota FROM cuota q JOIN cobrador_asignacion_v2 a ON a.id_prestamo=q.id_prestamo " +
                    "WHERE q.id_cuota=? AND a.id_cobrador=? AND a.fecha_desde <= (SELECT fecha_recorrido FROM rendicion_cobrador_v2 WHERE id_rendicion=?) " +
                    "AND (a.fecha_hasta IS NULL OR a.fecha_hasta >= (SELECT fecha_recorrido FROM rendicion_cobrador_v2 WHERE id_rendicion=?)) FOR UPDATE")){
                    p.setInt(1,cuota);p.setInt(2,cobrador);p.setLong(3,rendicion);p.setLong(4,rendicion);
                    try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Cuota no asignada a ese cobrador");saldo=r.getBigDecimal(1);}
                }
                if(importe.compareTo(saldo)>0)throw new SQLException("Importe superior al saldo actual");
                try(PreparedStatement p=c.prepareStatement("INSERT INTO rendicion_detalle_v2(id_rendicion,id_cuota,importe_declarado) VALUES(?,?,?)")){
                    p.setLong(1,rendicion);p.setInt(2,cuota);p.setBigDecimal(3,importe);p.executeUpdate();
                }
                c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException)throw (SQLException)ex;throw new SQLException(ex);}
        }
    }
    public void presentar(long rendicion,BigDecimal efectivo)throws SQLException{
        if(efectivo==null||efectivo.signum()<0||efectivo.scale()>2)throw new IllegalArgumentException("Efectivo inválido");
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setAutoCommit(false);
            try{
                try(PreparedStatement p=c.prepareStatement("SELECT estado FROM rendicion_cobrador_v2 WHERE id_rendicion=? FOR UPDATE")){
                    p.setLong(1,rendicion);try(ResultSet r=p.executeQuery()){
                        if(!r.next()||!"BORRADOR".equals(r.getString(1)))throw new SQLException("Rendición no editable");
                    }
                }
                try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM rendicion_detalle_v2 WHERE id_rendicion=?")){
                    p.setLong(1,rendicion);try(ResultSet r=p.executeQuery()){r.next();if(r.getInt(1)==0)throw new SQLException("Agregá al menos una cuota");}
                }
                try(PreparedStatement p=c.prepareStatement("UPDATE rendicion_cobrador_v2 SET estado='PRESENTADA',efectivo_entregado=?,fecha_cierre=NOW() WHERE id_rendicion=?")){
                    p.setBigDecimal(1,efectivo);p.setLong(2,rendicion);p.executeUpdate();
                }
                c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException)throw (SQLException)ex;throw new SQLException(ex);}
        }
    }
    public List<Object[]> listar(int cobrador)throws SQLException{
        List<Object[]> out=new ArrayList<>();
        String sql="SELECT r.id_rendicion,r.fecha_recorrido,r.estado,COALESCE(SUM(d.importe_declarado),0) declarado,"+
            "r.efectivo_entregado,CASE WHEN r.efectivo_entregado IS NULL THEN NULL ELSE r.efectivo_entregado-COALESCE(SUM(d.importe_declarado),0) END diferencia "+
            "FROM rendicion_cobrador_v2 r LEFT JOIN rendicion_detalle_v2 d ON d.id_rendicion=r.id_rendicion "+
            "WHERE r.id_cobrador=? GROUP BY r.id_rendicion ORDER BY r.id_rendicion DESC LIMIT 200";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,cobrador);try(ResultSet r=p.executeQuery()){
                while(r.next())out.add(new Object[]{r.getLong(1),r.getDate(2),r.getString(3),r.getBigDecimal(4),r.getBigDecimal(5),r.getBigDecimal(6)});
            }
        }
        return out;
    }
    public List<Object[]> detalle(long rendicion)throws SQLException{
        List<Object[]> out=new ArrayList<>();
        String sql="SELECT d.id_detalle,d.id_cuota,CONCAT_WS(' ',cl.apellido,cl.nombre),q.numero_cuota,d.importe_declarado,d.estado " +
            "FROM rendicion_detalle_v2 d JOIN cuota q ON q.id_cuota=d.id_cuota JOIN prestamo p ON p.id_prestamo=q.id_prestamo " +
            "JOIN cliente cl ON cl.id_cliente=p.id_cliente WHERE d.id_rendicion=? ORDER BY d.id_detalle";
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(sql)){
            p.setLong(1,rendicion);try(ResultSet r=p.executeQuery()){
                while(r.next())out.add(new Object[]{r.getLong(1),r.getInt(2),r.getString(3),r.getInt(4),r.getBigDecimal(5),r.getString(6)});
            }
        }
        return out;
    }
}
