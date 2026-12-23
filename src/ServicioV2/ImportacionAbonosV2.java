package ServicioV2;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
/** Importa pagos históricos en la MISMA transacción de alta del préstamo. */
final class ImportacionAbonosV2 {
 void registrar(Connection c,int prestamo,int cliente,List<AbonoHistoricoV2> abonos,int usuario) throws SQLException {
  if(abonos==null)throw new SQLException("Abonos no informados");
  Map<Integer,BigDecimal> pendientes=new HashMap<>();
  Map<Integer,Integer> ids=new HashMap<>();
  Map<Integer,LocalDate> vencimientos=new HashMap<>();
  try(PreparedStatement ps=c.prepareStatement("SELECT id_cuota,numero_cuota,montocuota,fechapago FROM cuota WHERE id_prestamo=? FOR UPDATE")){
   ps.setInt(1,prestamo);
   try(ResultSet rs=ps.executeQuery()){while(rs.next()){
    int n=rs.getInt(2);ids.put(n,rs.getInt(1));pendientes.put(n,rs.getBigDecimal(3));vencimientos.put(n,rs.getDate(4).toLocalDate());
   }}
  }
  for(AbonoHistoricoV2 a:abonos){
   if(!ids.containsKey(a.numeroCuota))throw new SQLException("Cuota inexistente: "+a.numeroCuota);
   if(a.fecha.isAfter(LocalDate.now()))throw new SQLException("No se puede importar un pago futuro");
   if(a.fecha.isBefore(vencimientos.get(a.numeroCuota).minusYears(100)))throw new SQLException("Fecha de pago inválida");
   BigDecimal resto=pendientes.get(a.numeroCuota).subtract(a.importe);
   if(resto.signum()<0)throw new SQLException("Abonos superiores a la cuota "+a.numeroCuota);
   pendientes.put(a.numeroCuota,resto);
   long idPago;
   try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago(id_cliente,fecha_pago,importe,estado,referencia_operacion,id_usuario,observaciones,origen) VALUES (?,?,?,'CONFIRMADO',?,?,?,'HISTORICO')",Statement.RETURN_GENERATED_KEYS)){
    ps.setInt(1,cliente);ps.setTimestamp(2,Timestamp.valueOf(a.fecha.atTime(12,0)));ps.setBigDecimal(3,a.importe);
    ps.setString(4,"HIST-"+UUID.randomUUID());ps.setInt(5,usuario);ps.setString(6,"Importación de cartera - préstamo #"+prestamo+" cuota "+a.numeroCuota);
    ps.executeUpdate();try(ResultSet keys=ps.getGeneratedKeys()){if(!keys.next())throw new SQLException("Sin ID de pago histórico");idPago=keys.getLong(1);}
   }
   try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago_aplicacion(id_pago,id_cuota,importe,componente) VALUES (?,?,?,'CUOTA')")){
    ps.setLong(1,idPago);ps.setInt(2,ids.get(a.numeroCuota));ps.setBigDecimal(3,a.importe);ps.executeUpdate();
   }
   try(PreparedStatement ps=c.prepareStatement("UPDATE cuota SET abonado=montocuota-?,saldocuota=?,estado_cuota=CASE WHEN ?=0 THEN 'PAGADA' ELSE 'PARCIAL' END WHERE id_cuota=?")){
    ps.setBigDecimal(1,resto);ps.setBigDecimal(2,resto);ps.setBigDecimal(3,resto);ps.setInt(4,ids.get(a.numeroCuota));ps.executeUpdate();
   }
  }
 }
}
