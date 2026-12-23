package ServicioV2;
import DaoV2.PlanFinanciacionDaoV2;
import Modelo.v2.*;
import java.sql.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
public class PlanFinanciacionServiceV2 {
 private final PlanFinanciacionDaoV2 dao=new PlanFinanciacionDaoV2();
 public java.util.List<PlanFinanciacionV2> listar()throws SQLException{return dao.listar();}
 public java.util.List<PlanVersionV2> historial(int id)throws SQLException{return dao.historial(id);}
 public void cambiarEstado(int id)throws SQLException{dao.cambiarEstado(id);}
 private void validar(String nombre,String tipo,BigDecimal tasa,String metodo,String frecuencia,int cuotas){
 if(nombre==null||nombre.trim().isEmpty()||nombre.length()>100)throw new IllegalArgumentException("Nombre obligatorio (máximo 100 caracteres)");
 if(!Arrays.asList("NORMAL","DIFERENCIADO","BIEN").contains(tipo))throw new IllegalArgumentException("Tipo inválido");
 if(tasa==null||tasa.signum()<0||tasa.compareTo(new BigDecimal("10000"))>0||tasa.scale()>6)throw new IllegalArgumentException("Tasa inválida (0 a 10000, máximo 6 decimales)");
 if(!"INTERES_SIMPLE_FIJO".equals(metodo))throw new IllegalArgumentException("Método no admitido");
 if(!Arrays.asList("SEMANAL","MENSUAL").contains(frecuencia))throw new IllegalArgumentException("Frecuencia inválida");
 if(cuotas<1||cuotas>600)throw new IllegalArgumentException("Cuotas fuera de rango");
 }
 public int crear(String nombre,String descripcion,String tipo,BigDecimal tasa,String metodo,String frecuencia,int cuotas)throws SQLException{
 validar(nombre,tipo,tasa,metodo,frecuencia,cuotas);try(Connection c=dao.conectar()){c.setAutoCommit(false);try{int id=dao.insertarPlan(c,nombre.trim(),descripcion==null?"":descripcion.trim(),tipo);dao.insertarVersion(c,id,1,tasa,metodo,frecuencia,cuotas,LocalDate.now());c.commit();return id;}catch(Exception e){c.rollback();if(e instanceof SQLException)throw (SQLException)e;throw e;} }
 }
 public int nuevaVersion(int id,BigDecimal tasa,String metodo,String frecuencia,int cuotas)throws SQLException{
 validar("Plan existente","NORMAL",tasa,metodo,frecuencia,cuotas);
 try(Connection c=dao.conectar()){c.setAutoCommit(false);try{
 if(!dao.bloquearPlan(c,id))throw new SQLException("Plan inexistente");
 PlanVersionV2 anterior=dao.ultimaBloqueada(c,id);if(anterior==null)throw new SQLException("Plan sin versión anterior");
 if(anterior.tasa.compareTo(tasa)==0&&anterior.metodo.equals(metodo)&&anterior.frecuencia.equals(frecuencia)&&anterior.cantidadCuotas==cuotas&&"TOTAL_PLAZO".equals(anterior.periodo))throw new IllegalArgumentException("No hay cambios: la versión anterior tiene las mismas condiciones");
 LocalDate hoy=LocalDate.now();
 if(anterior.desde!=null&&!anterior.desde.isBefore(hoy))throw new IllegalArgumentException("La última versión comenzó hoy o en el futuro. No se puede crear otra con vigencia superpuesta; revisá el historial.");
 if(anterior.hasta!=null)throw new IllegalArgumentException("La última versión ya tiene cierre de vigencia. Revisá el historial antes de continuar.");
 dao.cerrarVersion(c,anterior.idVersion,hoy.minusDays(1));int n=anterior.numeroVersion+1;dao.insertarVersion(c,id,n,tasa,metodo,frecuencia,cuotas,hoy);c.commit();return n;
 }catch(Exception e){c.rollback();if(e instanceof SQLException)throw (SQLException)e;throw e;}}
 }
}
