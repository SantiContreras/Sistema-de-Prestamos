package ServicioV2;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
/** Importa pagos históricos en la MISMA transacción de alta del préstamo. */
final class ImportacionAbonosV2 {
 long registrar(Connection c,int prestamo,int cliente,List<AbonoHistoricoV2> abonos,LocalDate inicio) throws SQLException {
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
  List<AbonoHistoricoV2> orden=new ArrayList<>(abonos);orden.sort(Comparator.comparing((AbonoHistoricoV2 a)->a.fecha).thenComparingInt(a->a.componente.equals("CUOTA")?0:1));
  long ultimo=0;
  for(AbonoHistoricoV2 a:orden){
   if(!ids.containsKey(a.numeroCuota))throw new SQLException("Cuota inexistente: "+a.numeroCuota);
   if(a.fecha.isAfter(LocalDate.now()))throw new SQLException("No se puede importar un pago futuro");
   if(a.fecha.isBefore(inicio))throw new SQLException("Fecha de pago inválida");
   int cuotaId=ids.get(a.numeroCuota);
   boolean ordinario="CUOTA".equals(a.componente), condonar="CONDONACION".equals(a.componente);
   if(!ordinario){
      MoraMixtaServiceV2 motor=new MoraMixtaServiceV2();motor.devengar(c,cuotaId,a.fecha);
      if(motor.consultar(c,cuotaId,a.fecha).moraPendiente.compareTo(a.importe)<0)throw new SQLException("Mora histórica supera el devengo contractual en cuota "+a.numeroCuota+" al "+a.fecha);
   }
   BigDecimal resto=ordinario?pendientes.get(a.numeroCuota).subtract(a.importe):pendientes.get(a.numeroCuota);
   if(resto.signum()<0)throw new SQLException("Abonos superiores a la cuota "+a.numeroCuota);
   pendientes.put(a.numeroCuota,resto);
   long idPago=0;
   if(!condonar)try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago(id_cliente,fecha_pago,importe,estado,referencia_operacion,id_usuario,observaciones,origen) VALUES (?,?,?,'CONFIRMADO',?,?,?,'HISTORICO')",Statement.RETURN_GENERATED_KEYS)){
    ps.setInt(1,cliente);ps.setTimestamp(2,Timestamp.valueOf(a.fecha.atTime(12,0)));ps.setBigDecimal(3,a.importe);
    ps.setString(4,"HIST-"+UUID.randomUUID());ps.setNull(5,Types.INTEGER);ps.setString(6,"Importación de cartera - préstamo #"+prestamo+" cuota "+a.numeroCuota);
    ps.executeUpdate();try(ResultSet keys=ps.getGeneratedKeys()){if(!keys.next())throw new SQLException("Sin ID de pago histórico");idPago=keys.getLong(1);}
   }
   if(idPago>0){ultimo=idPago;AuditoriaOperadorV2.registrar(c,"IMPORTAR_ABONO_HISTORICO","pago",idPago,"Préstamo #"+prestamo+"; "+a.componente);}
   if(!ordinario){
    try(PreparedStatement ps=c.prepareStatement("INSERT INTO mora_movimiento(id_cuota,id_pago,tipo,importe,fecha_valor,referencia,observaciones) VALUES(?,?,?,?,?,?,?)")){
     ps.setInt(1,cuotaId);if(idPago>0)ps.setLong(2,idPago);else ps.setNull(2,Types.BIGINT);ps.setString(3,condonar?"CONDONACION":"COBRO");ps.setBigDecimal(4,a.importe);ps.setDate(5,java.sql.Date.valueOf(a.fecha));ps.setString(6,"HIST-MORA-"+UUID.randomUUID());ps.setString(7,"Migración histórica");ps.executeUpdate();
    }
    continue;
   }
   try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago_aplicacion(id_pago,id_cuota,importe,componente) VALUES (?,?,?,'CUOTA')")){
    ps.setLong(1,idPago);ps.setInt(2,ids.get(a.numeroCuota));ps.setBigDecimal(3,a.importe);ps.executeUpdate();
   }
   try(PreparedStatement ps=c.prepareStatement("UPDATE cuota SET abonado=montocuota-?,saldocuota=?,estado_cuota=CASE WHEN ?=0 THEN 'PAGADA' ELSE 'PARCIAL' END WHERE id_cuota=?")){
    ps.setBigDecimal(1,resto);ps.setBigDecimal(2,resto);ps.setBigDecimal(3,resto);ps.setInt(4,ids.get(a.numeroCuota));ps.executeUpdate();
   }
  }
  return ultimo;
 }
}
