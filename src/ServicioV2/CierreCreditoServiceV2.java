package ServicioV2;
import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
/** Conciliacion de cierre. Se llama dentro de la misma transaccion del pago. */
public final class CierreCreditoServiceV2 {
 public enum Resultado { FINALIZADO, REABIERTO, SIN_CAMBIOS, REVISION_MORA }
 public Resultado conciliar(Connection c,int idPrestamo,long idPago) throws SQLException {
  if(c.getAutoCommit())throw new SQLException("Se requiere una transaccion activa");
  String estado;
  try(PreparedStatement p=c.prepareStatement("SELECT estado_prestamo FROM prestamo WHERE id_prestamo=? FOR UPDATE")){
   p.setInt(1,idPrestamo);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Prestamo inexistente");estado=r.getString(1);}}
  if(!"VIGENTE".equals(estado)&&!"FINALIZADO".equals(estado))return Resultado.SIN_CAMBIOS;
  int n;BigDecimal saldo;
  try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*),COALESCE(SUM(saldocuota),0) FROM cuota WHERE id_prestamo=?")){
   p.setInt(1,idPrestamo);try(ResultSet r=p.executeQuery()){r.next();n=r.getInt(1);saldo=r.getBigDecimal(2);}}
  if(n==0||saldo.signum()<0)throw new SQLException("Cuotas ausentes o saldo inconsistente");
  // La mora habilitada NO bloquea el cierre por si sola. Verificar deuda real
  // (devengada y teorica aun no registrada) para cada cuota a fecha de hoy.
  boolean pagado=saldo.signum()==0;
  if(pagado){
   MoraMixtaServiceV2 motor=new MoraMixtaServiceV2();
   try(PreparedStatement p=c.prepareStatement("SELECT id_cuota FROM cuota WHERE id_prestamo=? ORDER BY id_cuota")){
    p.setInt(1,idPrestamo);
    try(ResultSet r=p.executeQuery()){
     while(r.next()){
      MoraMixtaServiceV2.Estado m=motor.consultar(c,r.getInt(1),java.time.LocalDate.now());
      if(m.moraPendiente.add(m.moraPorDevengar).signum()>0){pagado=false;break;}
     }
    }
   }
  }
  // Si solo queda mora, el credito sigue vigente; no reabrir/registrar evento
  // si ya estaba vigente. Si se anula un cobro, se reabre si hay deuda.
  String nuevo=pagado?"FINALIZADO":"VIGENTE";
  if(nuevo.equals(estado))return Resultado.SIN_CAMBIOS;
  try(PreparedStatement p=c.prepareStatement("UPDATE prestamo SET estado_prestamo=? WHERE id_prestamo=?")){p.setString(1,nuevo);p.setInt(2,idPrestamo);if(p.executeUpdate()!=1)throw new SQLException("No se actualizo prestamo");}
  try(PreparedStatement p=c.prepareStatement("INSERT INTO prestamo_cierre_evento(id_prestamo,id_pago,estado_anterior,estado_nuevo,saldo_cuotas) VALUES(?,?,?,?,?)")){
   p.setInt(1,idPrestamo);if(idPago>0)p.setLong(2,idPago);else p.setNull(2,Types.BIGINT);p.setString(3,estado);p.setString(4,nuevo);p.setBigDecimal(5,saldo);p.executeUpdate();}
  return pagado?Resultado.FINALIZADO:Resultado.REABIERTO;
 }
 /** Reparación explícita de un estado preexistente, no altera pagos ni cuotas. */
 public Resultado revisarEstado(int id)throws SQLException{
  AuditoriaOperadorV2.admin();
  try(Connection c=ConexionV2.obtenerConexion()){
   c.setAutoCommit(false);try{Resultado r=conciliar(c,id,0);AuditoriaOperadorV2.registrar(c,"REVISAR_CIERRE","prestamo",id,r.toString());c.commit();return r;}
   catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
  }
 }
 public boolean estaFinalizado(int id) throws SQLException {
  try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement("SELECT estado_prestamo FROM prestamo WHERE id_prestamo=?")){
   p.setInt(1,id);try(ResultSet r=p.executeQuery()){return r.next()&&"FINALIZADO".equals(r.getString(1));}}
 }
 public int prestamoDePago(long idPago) throws SQLException {
  String q="SELECT DISTINCT id_prestamo FROM (SELECT c.id_prestamo FROM pago_aplicacion a JOIN cuota c ON c.id_cuota=a.id_cuota WHERE a.id_pago=? UNION SELECT c.id_prestamo FROM mora_movimiento m JOIN cuota c ON c.id_cuota=m.id_cuota WHERE m.id_pago=? AND m.tipo='COBRO') origen";
  try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(q)){
   p.setLong(1,idPago);p.setLong(2,idPago);try(ResultSet r=p.executeQuery()){if(!r.next())return -1;int id=r.getInt(1);if(r.next())return -1;return id;}}
 }
 public boolean pagoFinalizoPrestamo(long idPago) throws SQLException {
  String q="SELECT COUNT(*) FROM prestamo_cierre_evento WHERE id_pago=? AND estado_nuevo='FINALIZADO'";
  try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement(q)){
   p.setLong(1,idPago);try(ResultSet r=p.executeQuery()){r.next();return r.getInt(1)>0;}}
 }
}
