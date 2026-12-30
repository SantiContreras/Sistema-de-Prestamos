package ServicioV2;
import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
/** API nueva, opt-in. No altera las cobranzas legacy ni ejecuta cierres. */
public final class CobranzaMixtaV2 {
 private final MoraMixtaServiceV2 mora=new MoraMixtaServiceV2();
 public static final class Vista {
  public final int idPrestamo;public final BigDecimal cuota,mora,total;
  Vista(int id,BigDecimal c,BigDecimal m){idPrestamo=id;cuota=c;mora=m;total=c.add(m);}
 }
 private static final class Fila {
  int id,numero;LocalDate vencimiento;BigDecimal saldo;String prioridad;
  Fila(int id,BigDecimal saldo,String prioridad,int numero,LocalDate vencimiento){this.id=id;this.saldo=saldo;this.prioridad=prioridad;this.numero=numero;this.vencimiento=vencimiento;}
 }
 public Vista simular(int prestamo,LocalDate fecha) throws SQLException {
  validar(prestamo,fecha);
  try(Connection c=ConexionV2.obtenerConexion()){
   BigDecimal sc=BigDecimal.ZERO,sm=BigDecimal.ZERO;
   for(Fila f:cuotas(c,prestamo,false)){
    var e=mora.consultar(c,f.id,fecha);sc=sc.add(f.saldo);sm=sm.add(e.moraPendiente).add(e.moraPorDevengar);
   }
   return new Vista(prestamo,sc,sm);
  }
 }
 /** Previsualización sin escrituras, con desglose exacto por cuota. */
 public record AplicacionVista(int idCuota,int numero,LocalDate vencimiento,BigDecimal cuota,BigDecimal mora){
  public BigDecimal total(){return cuota.add(mora);}
 }
 public record VistaPrevia(int prestamo,int cuotaElegida,BigDecimal importe,LocalDate fecha,List<AplicacionVista> aplicaciones){
  public VistaPrevia { aplicaciones=List.copyOf(aplicaciones); }
 }
 public static final class VistaDesactualizada extends SQLException{
  public VistaDesactualizada(){super("La deuda o distribución cambió. Actualizá y generá otra vista previa.");}
 }
 public VistaPrevia vistaPrevia(int prestamo,int elegida,BigDecimal importe,LocalDate fecha)throws SQLException{
  validar(prestamo,fecha);SeguridadV2.SesionV2.exigir();
  if(!LocalDate.now().equals(fecha))throw new VistaDesactualizada();
  try(Connection c=ConexionV2.obtenerConexion()){
   c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setAutoCommit(false);
   try{
    try(PreparedStatement ps=c.prepareStatement("SELECT estado_prestamo FROM prestamo WHERE id_prestamo=?")){
     ps.setInt(1,prestamo);try(ResultSet rs=ps.executeQuery()){if(!rs.next()||!"VIGENTE".equals(rs.getString(1)))throw new SQLException("El préstamo no está vigente");}
    }
    List<Fila> filas=cuotas(c,prestamo,false);List<DistribuidorPagoMoraV2.Cuota> saldos=new ArrayList<>();
    for(Fila f:filas){
     if(elegida>0&&elegida!=f.id)continue;
     var e=mora.consultar(c,f.id,fecha);BigDecimal m=e.moraPendiente.add(e.moraPorDevengar);
     if(f.saldo.signum()>0||m.signum()>0)saldos.add(new DistribuidorPagoMoraV2.Cuota(f.id,f.saldo,m,f.prioridad));
    }
    var aplicaciones=DistribuidorPagoMoraV2.distribuir(saldos,importe);
    List<AplicacionVista> detalle=new ArrayList<>();
    for(var a:aplicaciones){Fila f=filas.stream().filter(x->x.id==a.idCuota).findFirst().orElseThrow();detalle.add(new AplicacionVista(f.id,f.numero,f.vencimiento,a.cuota,a.mora));}
    return new VistaPrevia(prestamo,elegida,importe,fecha,detalle);
   }finally{c.rollback();}
  }
 }
 public long cobrarConVistaPrevia(VistaPrevia vista,String referencia)throws SQLException{
  if(!LocalDate.now().equals(vista.fecha()))throw new VistaDesactualizada();
  try(Connection c=ConexionV2.obtenerConexion()){
   c.setAutoCommit(false);
   try{long pago=cobrarEnTransaccion(c,vista.prestamo(),vista.cuotaElegida(),vista.importe(),referencia,vista.fecha(),vista);c.commit();return pago;}
   catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
  }
 }
 static boolean coincide(VistaPrevia vista,List<DistribuidorPagoMoraV2.Aplicacion> reales){
  if(vista.aplicaciones().size()!=reales.size())return false;
  for(int i=0;i<reales.size();i++){
   AplicacionVista v=vista.aplicaciones().get(i);var r=reales.get(i);
   if(v.idCuota()!=r.idCuota||v.cuota().compareTo(r.cuota)!=0||v.mora().compareTo(r.mora)!=0)return false;
  }
  return true;
 }
 public String previsualizar(int prestamo,int idCuota,BigDecimal importe,LocalDate fecha)throws SQLException{
  try(Connection c=ConexionV2.obtenerConexion()){
   List<DistribuidorPagoMoraV2.Cuota> lista=new ArrayList<>();
   for(Fila f:cuotas(c,prestamo,false)){
    if(idCuota>0&&idCuota!=f.id)continue;
    var e=mora.consultar(c,f.id,fecha);BigDecimal m=e.moraPendiente.add(e.moraPorDevengar);
    if(f.saldo.signum()>0||m.signum()>0)lista.add(new DistribuidorPagoMoraV2.Cuota(f.id,f.saldo,m,f.prioridad));
   }
   var aplicaciones=DistribuidorPagoMoraV2.distribuir(lista,importe);
   BigDecimal sc=BigDecimal.ZERO,sm=BigDecimal.ZERO;
   for(var a:aplicaciones){sc=sc.add(a.cuota);sm=sm.add(a.mora);}
   return "Aplicación estimada: cuotas $"+sc+" · mora $"+sm+" ("+aplicaciones.size()+" cuotas afectadas).";
  }
 }
 public long cobrar(int prestamo,BigDecimal importe,String referencia,LocalDate fecha) throws SQLException {
  return cobrarInterno(prestamo,0,importe,referencia,fecha);
 }
 /** Cobro exclusivamente de la cuota elegida, incluyendo su mora pendiente. */
 public long cobrarCuota(int idCuota,BigDecimal importe,String referencia,LocalDate fecha) throws SQLException {
  if(idCuota<=0)throw new IllegalArgumentException("Cuota invalida");
  try(Connection c=ConexionV2.obtenerConexion();PreparedStatement ps=c.prepareStatement("SELECT id_prestamo FROM cuota WHERE id_cuota=?")){
   ps.setInt(1,idCuota);try(ResultSet rs=ps.executeQuery()){
    if(!rs.next())throw new SQLException("Cuota inexistente");
    return cobrarInterno(rs.getInt(1),idCuota,importe,referencia,fecha);
   }
  }
 }
 public Vista simularCuota(int idCuota,LocalDate fecha) throws SQLException {
  if(idCuota<=0||fecha==null)throw new IllegalArgumentException("Cuota o fecha invalida");
  try(Connection c=ConexionV2.obtenerConexion();PreparedStatement ps=c.prepareStatement("SELECT id_prestamo,saldocuota FROM cuota WHERE id_cuota=?")){
   ps.setInt(1,idCuota);try(ResultSet rs=ps.executeQuery()){
    if(!rs.next())throw new SQLException("Cuota inexistente");
    int prestamo=rs.getInt(1);BigDecimal saldo=rs.getBigDecimal(2);
    var e=mora.consultar(c,idCuota,fecha);
    return new Vista(prestamo,saldo,e.moraPendiente.add(e.moraPorDevengar));
   }
  }
 }
 private long cobrarInterno(int prestamo,int cuotaElegida,BigDecimal importe,String referencia,LocalDate fecha) throws SQLException {
  try(Connection c=ConexionV2.obtenerConexion()){
   c.setAutoCommit(false);
   try{long pago=cobrarEnTransaccion(c,prestamo,cuotaElegida,importe,referencia,fecha);c.commit();return pago;}
   catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
  }
 }
 /** Sesión autenticada; el llamador confirma o revierte toda la transacción. */
 public long cobrarEnTransaccion(Connection c,int prestamo,int cuotaElegida,BigDecimal importe,String referencia,LocalDate fecha)throws SQLException{
  return cobrarEnTransaccion(c,prestamo,cuotaElegida,importe,referencia,fecha,null);
 }
 private long cobrarEnTransaccion(Connection c,int prestamo,int cuotaElegida,BigDecimal importe,String referencia,LocalDate fecha,VistaPrevia vista)throws SQLException{
  if(c.getAutoCommit())throw new SQLException("Se requiere transacción activa");
  SeguridadV2.SesionV2.exigir();
  validar(prestamo,fecha);
  if(!LocalDate.now().equals(fecha))throw new SQLException("Cobro mixto solo admite fecha de hoy; evitar fechas retroactivas/futuras");
  if(importe==null||importe.signum()<=0||importe.scale()>2)throw new IllegalArgumentException("Importe invalido");
  if(referencia==null||referencia.isBlank()||referencia.length()>100)throw new IllegalArgumentException("Referencia invalida");
    int cliente;String estadoPrestamo;
    try(PreparedStatement ps=c.prepareStatement("SELECT id_cliente,estado_prestamo FROM prestamo WHERE id_prestamo=? FOR UPDATE")){
     ps.setInt(1,prestamo);try(ResultSet rs=ps.executeQuery()){
      if(!rs.next())throw new SQLException("Prestamo inexistente");
      estadoPrestamo=rs.getString(2);
      cliente=rs.getInt(1);
     }
    }
    try(PreparedStatement ps=c.prepareStatement("SELECT id_pago,id_cliente,importe,estado FROM pago WHERE referencia_operacion=?")){
     ps.setString(1,referencia);try(ResultSet rs=ps.executeQuery()){
      if(rs.next()){
       if(rs.getInt("id_cliente")!=cliente||rs.getBigDecimal("importe").compareTo(importe)!=0||!"CONFIRMADO".equals(rs.getString("estado"))||!pagoDelPrestamo(c,rs.getLong("id_pago"),prestamo)
          ||(cuotaElegida>0 && !pagoSoloCuota(c,rs.getLong("id_pago"),cuotaElegida)))throw new SQLException("Referencia usada para otra operacion");
       return rs.getLong("id_pago");
      }
     }
    }
    if(referencia.startsWith("V2-RAPIDA-")){
      try(PreparedStatement ps=c.prepareStatement("SELECT o.estado,o.importe,q.id_prestamo,o.id_cuota FROM cobro_operacion_v2 o JOIN cuota q ON q.id_cuota=o.id_cuota WHERE o.referencia_operacion=? FOR UPDATE")){
       ps.setString(1,referencia);try(ResultSet r=ps.executeQuery()){
        if(!r.next()||!"PENDIENTE".equals(r.getString(1))||r.getBigDecimal(2).compareTo(importe)!=0||r.getInt(3)!=prestamo||(cuotaElegida>0&&r.getInt(4)!=cuotaElegida))throw new SQLException("Operación sin autorización pendiente válida");
       }
      }
    }
    if(!"VIGENTE".equalsIgnoreCase(estadoPrestamo))throw new SQLException("El prestamo no esta vigente");
    List<Fila> filas=cuotas(c,prestamo,true);List<DistribuidorPagoMoraV2.Cuota> saldos=new ArrayList<>();
    for(Fila f:filas){
     if(cuotaElegida>0 && f.id!=cuotaElegida)continue;
     mora.devengar(c,f.id,fecha);
     var e=mora.consultar(c,f.id,fecha);
     if(f.saldo.signum()>0||e.moraPendiente.signum()>0)saldos.add(new DistribuidorPagoMoraV2.Cuota(f.id,f.saldo,e.moraPendiente,f.prioridad));
    }
    if(saldos.isEmpty())throw new SQLException("No hay deuda exigible para cobrar");
    List<DistribuidorPagoMoraV2.Aplicacion> aplicaciones;
    try{aplicaciones=DistribuidorPagoMoraV2.distribuir(saldos,importe);}catch(IllegalArgumentException ex){throw new SQLException(ex.getMessage(),ex);}
    if(vista!=null){
     if(!coincide(vista,aplicaciones))throw new VistaDesactualizada();
     for(AplicacionVista a:vista.aplicaciones()){
      Fila f=filas.stream().filter(x->x.id==a.idCuota()).findFirst().orElseThrow(VistaDesactualizada::new);
      if(f.numero!=a.numero()||!Objects.equals(f.vencimiento,a.vencimiento()))throw new VistaDesactualizada();
     }
    }
    long pago;
    try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago(id_cliente,importe,estado,referencia_operacion,observaciones,origen) VALUES (?,?,'CONFIRMADO',?,'Cobro mixto cuota y mora','V2')",Statement.RETURN_GENERATED_KEYS)){
     ps.setInt(1,cliente);ps.setBigDecimal(2,importe);ps.setString(3,referencia);ps.executeUpdate();
     try(ResultSet rs=ps.getGeneratedKeys()){if(!rs.next())throw new SQLException("Pago sin ID");pago=rs.getLong(1);}
    }
    for(var a:aplicaciones){
     if(a.cuota.signum()>0){
      try(PreparedStatement ps=c.prepareStatement("INSERT INTO pago_aplicacion(id_pago,id_cuota,importe,componente) VALUES (?,?,?,'CUOTA')")){
       ps.setLong(1,pago);ps.setInt(2,a.idCuota);ps.setBigDecimal(3,a.cuota);ps.executeUpdate();
      }
      try(PreparedStatement ps=c.prepareStatement("UPDATE cuota SET abonado=abonado+?,saldocuota=saldocuota-?,estado_cuota=CASE WHEN saldocuota <= 0 THEN 'PAGADA' ELSE 'PARCIAL' END WHERE id_cuota=? AND saldocuota>=?")){
       ps.setBigDecimal(1,a.cuota);ps.setBigDecimal(2,a.cuota);ps.setInt(3,a.idCuota);ps.setBigDecimal(4,a.cuota);
       if(ps.executeUpdate()!=1)throw new SQLException("No se pudo actualizar cuota "+a.idCuota);
      }
     }
     if(a.mora.signum()>0){
      try(PreparedStatement ps=c.prepareStatement("INSERT INTO mora_movimiento(id_cuota,id_pago,tipo,importe,fecha_valor,referencia,observaciones) VALUES (?,?,'COBRO',?,?,?,'Cobro mixto V2')")){
       ps.setInt(1,a.idCuota);ps.setLong(2,pago);ps.setBigDecimal(3,a.mora);ps.setDate(4,java.sql.Date.valueOf(fecha));ps.setString(5,"MORA-COB-"+pago+"-"+a.idCuota);ps.executeUpdate();
      }
     }
    }
    try(PreparedStatement ps=c.prepareStatement("INSERT INTO movimiento_financiero(id_prestamo,id_pago,tipo,importe,detalle) VALUES (?,?,'COBRO_DISTRIBUIDO',?,'Cobro mixto con mora')")){
     ps.setInt(1,prestamo);ps.setLong(2,pago);ps.setBigDecimal(3,importe);ps.executeUpdate();
    }
    new CierreCreditoServiceV2().conciliar(c,prestamo,pago);
    AuditoriaOperadorV2.registrar(c,"COBRAR_PAGO","pago",pago,"Préstamo #"+prestamo+"; referencia="+referencia);
    return pago;
 }
 private static boolean pagoSoloCuota(Connection c,long pago,int cuota) throws SQLException {
  String sql="SELECT COUNT(*) total, SUM(CASE WHEN id_cuota=? THEN 1 ELSE 0 END) propios FROM (SELECT id_cuota FROM pago_aplicacion WHERE id_pago=? UNION SELECT id_cuota FROM mora_movimiento WHERE id_pago=? AND tipo='COBRO') t";
  try(PreparedStatement ps=c.prepareStatement(sql)){
   ps.setInt(1,cuota);ps.setLong(2,pago);ps.setLong(3,pago);
   try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1)==1&&rs.getInt(2)==1;}
  }
 }
 private static boolean pagoDelPrestamo(Connection c,long pago,int prestamo) throws SQLException {
  String q="SELECT COUNT(*) total, SUM(CASE WHEN id_prestamo=? THEN 1 ELSE 0 END) propios FROM (SELECT DISTINCT c.id_prestamo FROM pago_aplicacion a JOIN cuota c ON c.id_cuota=a.id_cuota WHERE a.id_pago=? UNION SELECT DISTINCT c.id_prestamo FROM mora_movimiento m JOIN cuota c ON c.id_cuota=m.id_cuota WHERE m.id_pago=?) t";
  try(PreparedStatement ps=c.prepareStatement(q)){
   ps.setInt(1,prestamo);ps.setLong(2,pago);ps.setLong(3,pago);
   try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1)==1&&rs.getInt(2)==1;}
  }
 }
 private static void validar(int p,LocalDate f){if(p<=0||f==null)throw new IllegalArgumentException("Prestamo o fecha invalida");}
 private static List<Fila> cuotas(Connection c,int prestamo,boolean bloquear) throws SQLException {
  String sql="SELECT c.id_cuota,c.saldocuota,v.mora_orden_cobro,c.numero_cuota,c.fechapago FROM cuota c JOIN prestamo_condicion pc ON pc.id_prestamo=c.id_prestamo JOIN plan_financiacion_version v ON v.id_version=pc.id_version WHERE c.id_prestamo=? ORDER BY c.fechapago,c.numero_cuota,c.id_cuota"+(bloquear?" FOR UPDATE":"");
  List<Fila> out=new ArrayList<>();try(PreparedStatement ps=c.prepareStatement(sql)){
   ps.setInt(1,prestamo);try(ResultSet rs=ps.executeQuery()){
    while(rs.next())out.add(new Fila(rs.getInt(1),rs.getBigDecimal(2),rs.getString(3),rs.getInt(4),rs.getDate(5).toLocalDate()));
   }
  }
  if(out.isEmpty())throw new SQLException("Prestamo sin cuotas o sin condicion contractual V2");return out;
 }
}
