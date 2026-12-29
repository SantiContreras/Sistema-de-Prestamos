package ServicioV2;

import Config.ConexionV2;
import SeguridadV2.SesionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;

/** Crea una versión contractual exclusiva para migración histórica; no altera planes existentes. */
public final class PlanHistoricoPersonalizadoV2 {
    public int crear(String nombre, BigDecimal tasa, int cuotas, String frecuencia,
                     LocalDate fechaContrato) throws SQLException {
        return crear(nombre,tasa,cuotas,frecuencia,fechaContrato,"NORMAL",false,BigDecimal.ZERO,0,BigDecimal.ZERO,"DESPUES_GRACIA","CUOTA_PRIMERO");
    }
    public int crear(String nombre,BigDecimal tasa,int cuotas,String frecuencia,LocalDate fechaContrato,String tipo,boolean habilitada,BigDecimal tasaMora,int gracia,BigDecimal tope,String inicio,String orden)throws SQLException{
        if(!java.util.Set.of("NORMAL","BIEN","DIFERENCIADO").contains(tipo)||!java.util.Set.of("DESPUES_GRACIA","RETROACTIVA").contains(inicio)||!java.util.Set.of("CUOTA_PRIMERO","MORA_PRIMERO").contains(orden))throw new IllegalArgumentException("Condiciones históricas inválidas");
        if(tasaMora.signum()<0||tope.signum()<0||gracia<0||gracia>365||(habilitada&&(tasaMora.signum()==0||tope.signum()==0)))throw new IllegalArgumentException("Revisá tasa, gracia y tope de mora");
        SesionV2.UsuarioActual usuario=SesionV2.exigir();
        if(!usuario.administrador()) throw new SecurityException("Solo un administrador puede crear planes históricos");
        if(nombre==null || nombre.trim().length()<5 || nombre.length()>100)throw new IllegalArgumentException("Nombre: 5 a 100 caracteres");
        if(tasa==null || tasa.signum()<0 || tasa.compareTo(new BigDecimal("10000"))>0)throw new IllegalArgumentException("Tasa inválida");
        if(cuotas<1 || cuotas>600)throw new IllegalArgumentException("Cantidad de cuotas inválida");
        if(!java.util.Arrays.asList("DIARIA","SEMANAL","QUINCENAL","MENSUAL").contains(frecuencia))throw new IllegalArgumentException("Frecuencia inválida");
        if(fechaContrato==null || fechaContrato.isAfter(LocalDate.now()))throw new IllegalArgumentException("Fecha de contrato inválida");
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setAutoCommit(false);
            try {
                int idPlan;
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO plan_financiacion(nombre,descripcion,tipo_producto,activo) VALUES(?,?,?,0)",Statement.RETURN_GENERATED_KEYS)){
                    ps.setString(1,nombre.trim());ps.setString(2,"Reconstrucción contractual histórica; no disponible para préstamos nuevos");ps.setString(3,tipo);ps.executeUpdate();
                    try(ResultSet r=ps.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID de plan");idPlan=r.getInt(1);}
                }
                int idVersion;
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO plan_financiacion_version(id_plan,numero_version,tasa_porcentaje,periodo_tasa,metodo_calculo,frecuencia_pago,cantidad_cuotas,vigencia_desde,vigencia_hasta,mora_habilitada,mora_tasa_diaria,mora_dias_gracia,mora_tope_porcentaje,mora_inicio,mora_orden_cobro) VALUES(?,1,?,'TOTAL_PLAZO','INTERES_SIMPLE_FIJO',?,?,?,NULL,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,idPlan);ps.setBigDecimal(2,tasa);ps.setString(3,frecuencia);ps.setInt(4,cuotas);ps.setDate(5,Date.valueOf(fechaContrato));ps.setBoolean(6,habilitada);ps.setBigDecimal(7,tasaMora);ps.setInt(8,gracia);ps.setBigDecimal(9,tope);ps.setString(10,inicio);ps.setString(11,orden);ps.executeUpdate();
                    try(ResultSet r=ps.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID de versión");idVersion=r.getInt(1);}
                }
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO auditoria_operacion(accion,entidad,entidad_id,detalle,id_usuario) VALUES('CREAR_PLAN_HISTORICO','plan_financiacion',?,?,?)")){
                    ps.setInt(1,idPlan);ps.setString(2,"Versión="+idVersion+"; interés="+tasa+"%; cuotas="+cuotas+"; frecuencia="+frecuencia+"; mora habilitada="+habilitada+"; tasa="+tasaMora+"; gracia="+gracia+"; tope="+tope);ps.setInt(3,usuario.id);ps.executeUpdate();
                }
                c.commit();return idVersion;
            }catch(Exception e){c.rollback();if(e instanceof SQLException)throw (SQLException)e;if(e instanceof RuntimeException)throw (RuntimeException)e;throw new SQLException(e);}finally{c.setAutoCommit(true);}
        }
    }
}
