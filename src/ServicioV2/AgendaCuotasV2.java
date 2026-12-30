package ServicioV2;

import Config.ConexionV2;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
/** Una fotografía de cartera en lectura consistente, sin generar devengos. */
public final class AgendaCuotasV2 {
    public static final String VENCIDA="VENCIDA", HOY="VENCE HOY", SEMANA="ESTA SEMANA", MES="ESTE MES", FUTURA="FUTURA", SALDADA="SALDADA", REVISAR="REVISAR";
    public static LocalDate inicioSemana(LocalDate fecha){return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));}
    public static String situacion(LocalDate vence,LocalDate hoy,BigDecimal saldo,BigDecimal mora){
        if(vence==null||saldo==null||mora==null)return REVISAR;
        if(saldo.signum()==0&&mora.signum()==0)return SALDADA;
        if(vence.isBefore(hoy))return VENCIDA;
        if(vence.equals(hoy))return HOY;
        if(!vence.isAfter(inicioSemana(hoy).plusDays(6)))return SEMANA;
        if(YearMonth.from(vence).equals(YearMonth.from(hoy)))return MES;
        return FUTURA;
    }
    public static String situacionVisual(LocalDate vence,LocalDate hoy,String situacion){
        if(VENCIDA.equals(situacion)&&vence!=null&&!vence.isBefore(inicioSemana(hoy))&&!vence.isAfter(inicioSemana(hoy).plusDays(6)))return "VENCIDA · ESTA SEMANA";
        return situacion;
    }
    public static final class Cuota {
        public int id,prestamo,cliente,numero,gracia;
        public String nombre,dni,bien,estadoPrestamo,estadoCuota,prioridad,situacion,error;
        public LocalDate vencimiento;
        public BigDecimal importe,abonado,saldo,tasa,tope,mora;
        public boolean activa,retro,condiciones;
        public BigDecimal total(){return mora==null?null:saldo.add(mora);}
        public boolean cobrable(){return "VIGENTE".equals(estadoPrestamo)&&total()!=null&&total().signum()>0;}
        public String estadoMora(){return mora==null?REVISAR:!activa?"NO APLICA":mora.signum()>0?"PENDIENTE":"AL DÍA";}
    }
    private static final class Libro{
        BigDecimal dev=BigDecimal.ZERO,cob=BigDecimal.ZERO,cond=BigDecimal.ZERO;
        boolean invalido;
        void agregar(String t,BigDecimal a){
            switch(t){
                case "DEVENGO":dev=dev.add(a);break;
                case "REVERSO_DEVENGO":dev=dev.subtract(a);break;
                case "COBRO":cob=cob.add(a);break;
                case "REVERSO_COBRO":cob=cob.subtract(a);break;
                case "CONDONACION":cond=cond.add(a);break;
                case "REVERSO_CONDONACION":cond=cond.subtract(a);break;
                default:invalido=true;
            }
        }
    }
    public List<Cuota> consultar(LocalDate hoy) throws SQLException {
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            try{List<Cuota> lista=consultar(c,hoy);c.commit();return lista;}
            catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    public List<Cuota> consultar(Connection c,LocalDate hoy) throws SQLException {
        Map<Integer,Cuota> filas=new LinkedHashMap<>();
        String sql="""
          SELECT q.id_cuota,q.id_prestamo,p.id_cliente,q.numero_cuota,q.fechapago,q.montocuota,q.abonado,q.saldocuota,q.estado_cuota,
          CONCAT_WS(' ',cl.nombre,cl.apellido) cliente,cl.dni,p.estado_prestamo,b.descripcion_bien,
          v.id_version,v.mora_habilitada,v.mora_tasa_diaria,v.mora_dias_gracia,v.mora_tope_porcentaje,v.mora_inicio,v.mora_orden_cobro
          FROM cuota q JOIN prestamo p ON p.id_prestamo=q.id_prestamo JOIN cliente cl ON cl.id_cliente=p.id_cliente
          LEFT JOIN prestamo_condicion pc ON pc.id_prestamo=p.id_prestamo LEFT JOIN plan_financiacion_version v ON v.id_version=pc.id_version
          LEFT JOIN prestamo_bien_v2 b ON b.id_prestamo=p.id_prestamo
          ORDER BY q.fechapago,q.numero_cuota,q.id_cuota
          """;
        try(PreparedStatement ps=c.prepareStatement(sql);ResultSet r=ps.executeQuery()){
            while(r.next()){
                Cuota q=new Cuota();q.id=r.getInt(1);q.prestamo=r.getInt(2);q.cliente=r.getInt(3);q.numero=r.getInt(4);
                q.vencimiento=r.getDate(5).toLocalDate();q.importe=r.getBigDecimal(6);q.abonado=r.getBigDecimal(7);q.saldo=r.getBigDecimal(8);
                q.estadoCuota=r.getString(9);q.nombre=r.getString(10);q.dni=r.getString(11);q.estadoPrestamo=r.getString(12);q.bien=r.getString(13);
                q.condiciones=r.getObject(14)!=null;q.activa=r.getBoolean(15);q.tasa=r.getBigDecimal(16);q.gracia=r.getInt(17);q.tope=r.getBigDecimal(18);
                q.retro="RETROACTIVA".equals(r.getString(19));q.prioridad=r.getString(20);filas.put(q.id,q);
            }
        }
        Map<Integer,List<CalculadoraMoraV2.Abono>> pagos=new HashMap<>();
        try(PreparedStatement ps=c.prepareStatement("SELECT a.id_cuota,DATE(p.fecha_pago),a.importe FROM pago_aplicacion a JOIN pago p ON p.id_pago=a.id_pago WHERE a.componente='CUOTA' AND p.estado='CONFIRMADO' AND p.fecha_pago<? ORDER BY p.fecha_pago,a.id_aplicacion")){
            ps.setDate(1,java.sql.Date.valueOf(hoy.plusDays(1)));
            try(ResultSet r=ps.executeQuery()){while(r.next()){
                Cuota q=filas.get(r.getInt(1));if(q!=null&&q.activa)pagos.computeIfAbsent(q.id,k->new ArrayList<>()).add(new CalculadoraMoraV2.Abono(r.getDate(2).toLocalDate(),r.getBigDecimal(3)));
            }}
        }
        Map<Integer,Libro> libros=new HashMap<>();
        try(PreparedStatement ps=c.prepareStatement("SELECT id_cuota,tipo,SUM(importe) FROM mora_movimiento WHERE fecha_valor<=? GROUP BY id_cuota,tipo")){
            ps.setDate(1,java.sql.Date.valueOf(hoy));
            try(ResultSet r=ps.executeQuery()){while(r.next())libros.computeIfAbsent(r.getInt(1),k->new Libro()).agregar(r.getString(2),r.getBigDecimal(3));}
        }
        for(Cuota q:filas.values()){
            try{
                if(!q.condiciones)throw new IllegalStateException("Sin versión contractual");
                Libro l=libros.getOrDefault(q.id,new Libro());
                BigDecimal teorica=BigDecimal.ZERO;
                if(q.activa){
                    var calculo=CalculadoraMoraV2.calcular(q.vencimiento,hoy,q.importe,q.tasa,q.gracia,q.tope,q.retro,pagos.getOrDefault(q.id,List.of()));
                    if(calculo.saldoCuota.compareTo(q.saldo)!=0)throw new IllegalStateException("Saldo de cuota no coincide con aplicaciones confirmadas");
                    teorica=calculo.moraCalculada;
                }
                if(l.invalido||l.dev.subtract(l.cob).subtract(l.cond).signum()<0||teorica.compareTo(l.dev)<0)throw new IllegalStateException("Libro de mora inconsistente");
                q.mora=teorica.subtract(l.cob).subtract(l.cond);
            }catch(RuntimeException ex){q.mora=null;q.error=ex.getMessage();}
            q.situacion=situacion(q.vencimiento,hoy,q.saldo,q.mora);
        }
        return new ArrayList<>(filas.values());
    }
}
