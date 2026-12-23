package ServicioV2;

import Config.ConexionV2;
import java.math.*;
import java.sql.*;
import java.util.*;

/** Conciliación y liquidación transaccional. No contabiliza la entrega como pago. */
public final class ConciliacionCobradorServiceV2 {
    public static final class Fila {
        public final long idDetalle; public final String cliente; public final BigDecimal importe;
        public Fila(long id,String cliente,BigDecimal importe){this.idDetalle=id;this.cliente=cliente;this.importe=importe;}
    }
    public List<Fila> pendientes(int cobrador) throws SQLException {
        String sql="SELECT d.id_detalle,CONCAT(cl.apellido,', ',cl.nombre,' · Ticket #',t.id_ticket),d.importe_declarado " +
            "FROM cobrador_recepcion_detalle_v2 d JOIN cobrador_recepcion_v2 r ON r.id_recepcion=d.id_recepcion " +
            "JOIN cobrador_entrega_v2 e ON e.id_entrega=r.id_entrega " +
            "JOIN cobrador_ticket_v2 ct ON ct.id_entrega_ticket=d.id_entrega_ticket " +
            "JOIN ticket_v2 t ON t.id_ticket=ct.id_ticket JOIN cuota q ON q.id_cuota=t.id_cuota " +
            "JOIN prestamo p ON p.id_prestamo=q.id_prestamo JOIN cliente cl ON cl.id_cliente=p.id_cliente " +
            "WHERE e.id_cobrador=? AND r.estado='PRESENTADA' AND d.id_pago IS NULL AND d.estado='DECLARADO' ORDER BY d.id_detalle";
        List<Fila> out=new ArrayList<>();
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){while(rs.next())out.add(new Fila(rs.getLong(1),rs.getString(2),rs.getBigDecimal(3)));}
        }return out;
    }
    public long conciliar(int cobrador,long idDetalle) throws SQLException {
        try(Connection cn=ConexionV2.obtenerConexion()){
            cn.setAutoCommit(false);
            try {
                // Lock the receipt detail to serialize attempts to reconcile the same ticket.
                long idPagoPrevio; long idRecepcion; int idCuota; int idCliente; int idPrestamo;
                BigDecimal importe;
                try(PreparedStatement ps=cn.prepareStatement(
                    "SELECT d.id_pago,d.id_recepcion,t.id_cuota,p.id_cliente,p.id_prestamo,d.importe_declarado " +
                    "FROM cobrador_recepcion_detalle_v2 d JOIN cobrador_recepcion_v2 r ON r.id_recepcion=d.id_recepcion " +
                    "JOIN cobrador_entrega_v2 e ON e.id_entrega=r.id_entrega " +
                    "JOIN cobrador_ticket_v2 ct ON ct.id_entrega_ticket=d.id_entrega_ticket " +
                    "JOIN ticket_v2 t ON t.id_ticket=ct.id_ticket JOIN cuota q ON q.id_cuota=t.id_cuota " +
                    "JOIN prestamo p ON p.id_prestamo=q.id_prestamo " +
                    "WHERE d.id_detalle=? AND e.id_cobrador=? AND r.estado='PRESENTADA' AND d.estado='DECLARADO' FOR UPDATE")){
                    ps.setLong(1,idDetalle);ps.setInt(2,cobrador);
                    try(ResultSet rs=ps.executeQuery()){
                        if(!rs.next())throw new SQLException("Detalle no disponible para conciliar.");
                        idPagoPrevio=rs.getLong(1);if(!rs.wasNull())throw new SQLException("Este cobro ya tiene un pago asociado.");
                        idRecepcion=rs.getLong(2);idCuota=rs.getInt(3);idCliente=rs.getInt(4);idPrestamo=rs.getInt(5);importe=rs.getBigDecimal(6);
                    }
                }
                if(importe.signum()<=0)throw new SQLException("Importe inválido.");
                try(PreparedStatement ps=cn.prepareStatement("SELECT estado_prestamo FROM prestamo WHERE id_prestamo=? FOR UPDATE")){
                    ps.setInt(1,idPrestamo);try(ResultSet rs=ps.executeQuery()){if(!rs.next()||!"VIGENTE".equals(rs.getString(1)))throw new SQLException("Préstamo no vigente.");}
                }
                BigDecimal saldo;
                try(PreparedStatement ps=cn.prepareStatement("SELECT saldocuota FROM cuota WHERE id_cuota=? FOR UPDATE")){
                    ps.setInt(1,idCuota);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Cuota inexistente.");saldo=rs.getBigDecimal(1);}
                }
                if(importe.compareTo(saldo)>0)throw new SQLException("El importe declarado supera el saldo actual. Revisá la rendición.");
                String ref="COBRADOR-DETALLE-"+idDetalle;
                long idPago;
                try(PreparedStatement ps=cn.prepareStatement(
                    "INSERT INTO pago(id_cliente,importe,estado,referencia_operacion,observaciones,origen) VALUES(?,?,'CONFIRMADO',?,'Conciliación cobrador','V2')",Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,idCliente);ps.setBigDecimal(2,importe);ps.setString(3,ref);ps.executeUpdate();
                    try(ResultSet rs=ps.getGeneratedKeys()){if(!rs.next())throw new SQLException("No se generó el pago.");idPago=rs.getLong(1);}
                }
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO pago_aplicacion(id_pago,id_cuota,importe,componente) VALUES(?,?,?,'CUOTA')")){
                    ps.setLong(1,idPago);ps.setInt(2,idCuota);ps.setBigDecimal(3,importe);ps.executeUpdate();
                }
                try(PreparedStatement ps=cn.prepareStatement("UPDATE cuota SET abonado=abonado+?,saldocuota=saldocuota-?,estado_cuota=? WHERE id_cuota=? AND saldocuota>=?")){
                    ps.setBigDecimal(1,importe);ps.setBigDecimal(2,importe);ps.setString(3,importe.compareTo(saldo)==0?"PAGADA":"PARCIAL");ps.setInt(4,idCuota);ps.setBigDecimal(5,importe);
                    if(ps.executeUpdate()!=1)throw new SQLException("No se actualizó la cuota.");
                }
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO movimiento_financiero(id_prestamo,id_pago,tipo,importe,detalle) VALUES(?,?,'COBRO_CUOTA',?,'Cobro conciliado de cobrador')")){
                    ps.setInt(1,idPrestamo);ps.setLong(2,idPago);ps.setBigDecimal(3,importe);ps.executeUpdate();
                }
                try(PreparedStatement ps=cn.prepareStatement("UPDATE cobrador_recepcion_detalle_v2 SET id_pago=?,estado='CONCILIADO' WHERE id_detalle=? AND id_pago IS NULL")){
                    ps.setLong(1,idPago);ps.setLong(2,idDetalle);if(ps.executeUpdate()!=1)throw new SQLException("Detalle ya conciliado.");
                }
                BigDecimal porcentaje;
                try(PreparedStatement ps=cn.prepareStatement("SELECT porcentaje FROM cobrador_comision_config_v2 WHERE id_cobrador=? FOR UPDATE")){
                    ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Configurá la comisión del cobrador.");porcentaje=rs.getBigDecimal(1);}
                }
                BigDecimal comision=importe.multiply(porcentaje).divide(new BigDecimal("100"),2,RoundingMode.HALF_UP);
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_comision_v2(id_cobrador,id_recepcion_detalle,id_pago,base_calculo,porcentaje_aplicado,importe_comision) VALUES(?,?,?,?,?,?)")){
                    ps.setInt(1,cobrador);ps.setLong(2,idDetalle);ps.setLong(3,idPago);ps.setBigDecimal(4,importe);ps.setBigDecimal(5,porcentaje);ps.setBigDecimal(6,comision);ps.executeUpdate();
                }
                // A reception is complete only when every declared detail is reconciled.
                try(PreparedStatement ps=cn.prepareStatement("UPDATE cobrador_recepcion_v2 SET estado='CONCILIADA' WHERE id_recepcion=? AND NOT EXISTS (SELECT 1 FROM cobrador_recepcion_detalle_v2 WHERE id_recepcion=? AND id_pago IS NULL)")){
                    ps.setLong(1,idRecepcion);ps.setLong(2,idRecepcion);ps.executeUpdate();
                }
                cn.commit();return idPago;
            }catch(Exception ex){cn.rollback();throw ex instanceof SQLException?(SQLException)ex:new SQLException(ex);}
        }
    }
    public BigDecimal porcentaje(int cobrador) throws SQLException {
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement("SELECT porcentaje FROM cobrador_comision_config_v2 WHERE id_cobrador=?")){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("No existe configuración de comisión.");return rs.getBigDecimal(1);}
        }
    }
    public void configurar(int cobrador,BigDecimal porcentaje) throws SQLException {
        if(porcentaje==null||porcentaje.signum()<0||porcentaje.compareTo(new BigDecimal("100"))>0)throw new SQLException("Porcentaje entre 0 y 100.");
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_comision_config_v2(id_cobrador,porcentaje) VALUES(?,?) ON DUPLICATE KEY UPDATE porcentaje=VALUES(porcentaje)")){
            ps.setInt(1,cobrador);ps.setBigDecimal(2,porcentaje);ps.executeUpdate();
        }
    }
    public BigDecimal pendiente(int cobrador) throws SQLException {
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement("SELECT COALESCE(SUM(c.importe_comision),0) FROM cobrador_comision_v2 c WHERE c.id_cobrador=? AND c.estado='PENDIENTE' AND NOT EXISTS (SELECT 1 FROM cobrador_liquidacion_detalle_v2 ld WHERE ld.id_comision=c.id_comision)")){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getBigDecimal(1);}
        }
    }
    public long liquidar(int cobrador) throws SQLException {
        try(Connection cn=ConexionV2.obtenerConexion()){
            cn.setAutoCommit(false);
            try {
                // Lock the cobrador row: concurrent liquidations for this cobrador serialize here.
                try(PreparedStatement ps=cn.prepareStatement("SELECT id_cobrador FROM cobrador_v2 WHERE id_cobrador=? FOR UPDATE")){
                    ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Cobrador inexistente.");}
                }
                List<Long> ids=new ArrayList<>();BigDecimal total=BigDecimal.ZERO;
                try(PreparedStatement ps=cn.prepareStatement("SELECT id_comision,importe_comision FROM cobrador_comision_v2 WHERE id_cobrador=? AND estado='PENDIENTE' AND NOT EXISTS (SELECT 1 FROM cobrador_liquidacion_detalle_v2 ld WHERE ld.id_comision=cobrador_comision_v2.id_comision) ORDER BY id_comision FOR UPDATE")){
                    ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){while(rs.next()){ids.add(rs.getLong(1));total=total.add(rs.getBigDecimal(2));}}
                }
                if(ids.isEmpty())throw new SQLException("No hay comisiones pendientes.");
                long id;
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_liquidacion_v2(id_cobrador,total) VALUES(?,?)",Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,cobrador);ps.setBigDecimal(2,total);ps.executeUpdate();try(ResultSet rs=ps.getGeneratedKeys()){rs.next();id=rs.getLong(1);}
                }
                for(long item:ids){
                    try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_liquidacion_detalle_v2(id_liquidacion,id_comision) VALUES(?,?)")){
                        ps.setLong(1,id);ps.setLong(2,item);ps.executeUpdate();
                    }
                }
                cn.commit();return id;
            }catch(Exception ex){cn.rollback();throw ex instanceof SQLException?(SQLException)ex:new SQLException(ex);}
        }
    }
    public List<Object[]> liquidacionesPendientes(int cobrador) throws SQLException {
        List<Object[]> out=new ArrayList<>();
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement(
            "SELECT id_liquidacion,fecha,total FROM cobrador_liquidacion_v2 WHERE id_cobrador=? AND estado='PENDIENTE' ORDER BY id_liquidacion DESC")){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){
                while(rs.next())out.add(new Object[]{rs.getLong(1),rs.getTimestamp(2),rs.getBigDecimal(3)});
            }
        }return out;
    }
    public void registrarPagoLiquidacion(long id,String referencia) throws SQLException {
        if(referencia==null||referencia.trim().isEmpty()||referencia.length()>100)throw new SQLException("Referencia de pago obligatoria.");
        try(Connection cn=ConexionV2.obtenerConexion()){
            cn.setAutoCommit(false);
            try {
                try(PreparedStatement ps=cn.prepareStatement("SELECT id_cobrador,total,estado FROM cobrador_liquidacion_v2 WHERE id_liquidacion=? FOR UPDATE")){
                    ps.setLong(1,id);try(ResultSet rs=ps.executeQuery()){
                        if(!rs.next()||!"PENDIENTE".equals(rs.getString(3)))throw new SQLException("Liquidación inexistente o ya pagada.");
                        
                    }
                }
                try(PreparedStatement ps=cn.prepareStatement("UPDATE cobrador_liquidacion_v2 SET estado='PAGADA',fecha_pago=NOW(),referencia_pago=? WHERE id_liquidacion=? AND estado='PENDIENTE'")){
                    ps.setString(1,referencia.trim());ps.setLong(2,id);if(ps.executeUpdate()!=1)throw new SQLException("Liquidación ya procesada.");
                }
                try(PreparedStatement ps=cn.prepareStatement("UPDATE cobrador_comision_v2 c JOIN cobrador_liquidacion_detalle_v2 d ON d.id_comision=c.id_comision SET c.estado='PAGADA' WHERE d.id_liquidacion=? AND c.estado='PENDIENTE'")){
                    ps.setLong(1,id);ps.executeUpdate();
                }
                // No se inserta movimiento_financiero aquí: esa tabla exige id_prestamo/id_pago.
                // Integrar con el módulo de egresos contables antes de usarlo en producción.
                cn.commit();
            }catch(Exception ex){cn.rollback();throw ex instanceof SQLException?(SQLException)ex:new SQLException(ex);}
        }
    }
}
