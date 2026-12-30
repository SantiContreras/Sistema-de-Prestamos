package ServicioV2;

import Config.ConexionV2;
import java.math.*;
import java.sql.*;
import java.time.*;
import java.util.*;
/** Fotografía consistente: caja real, cartera contractual y margen estimado no son sinónimos. */
public final class InformeFinancieroV2 {
    static final BigDecimal Z=BigDecimal.ZERO;
    public record Filtro(LocalDate desde,LocalDate hasta,String tipo,String estado,String busqueda){
        public Filtro{if(desde==null||hasta==null||hasta.isBefore(desde)||hasta.isAfter(LocalDate.now()))throw new IllegalArgumentException("Período inválido (hasta hoy).");}
    }
    public static final class Totales{
        public BigDecimal cuota=Z,mora=Z,interes=Z,desembolso=Z,entrada=Z,anulacion=Z,comision=Z,historico=Z,diferencia=Z;
        public BigDecimal cobrado(){return cuota.add(mora);}
        public BigDecimal capitalRecuperado(){return cuota.subtract(interes);}
        public BigDecimal margenConocido(){return interes.add(mora).subtract(comision);}
        public BigDecimal flujoRegistrado(){return entrada.subtract(anulacion).subtract(desembolso).subtract(comision);}
        void sumar(Totales t){cuota=cuota.add(t.cuota);mora=mora.add(t.mora);interes=interes.add(t.interes);desembolso=desembolso.add(t.desembolso);entrada=entrada.add(t.entrada);anulacion=anulacion.add(t.anulacion);comision=comision.add(t.comision);historico=historico.add(t.historico);diferencia=diferencia.add(t.diferencia);}
    }
    public static final class Prestamo {
        public int id;public String cliente,tipo,estado,origen;
        public BigDecimal capital,total,saldo=Z,moraPendiente=Z,pactado=Z;
        public boolean revisar,moraIncompleta;public int vencidas,cuotas;public String alerta="";
        public final Totales periodo=new Totales();
        BigDecimal interesAcum=Z,cuotaAcum=Z;
    }
    public record Puntualidad(int prestamo,int numero,LocalDate vencimiento,BigDecimal importe,BigDecimal abonado,LocalDate ultimoPago,String estado){}
    public record Foto(Filtro filtro,LocalDate corte,List<Prestamo> prestamos,List<Puntualidad> cuotas,SortedMap<YearMonth,Totales> meses,Totales totales,BigDecimal saldo,BigDecimal mora,int revisar,BigDecimal diferenciaGlobal){}
    public static BigDecimal interesProporcional(BigDecimal pagado,BigDecimal capital,BigDecimal total){
        return total.signum()<=0?Z:pagado.multiply(total.subtract(capital)).divide(total,2,RoundingMode.HALF_UP);
    }
    private static YearMonth mes(java.sql.Date d){return YearMonth.from(d.toLocalDate());}
    private static boolean periodo(LocalDate d,Filtro f){return !d.isBefore(f.desde)&&!d.isAfter(f.hasta);}
    private static String norm(String s){return s==null?"":s.toLowerCase(Locale.ROOT);}
    public Foto consultar(Filtro f)throws SQLException{
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);c.setAutoCommit(false);
            try{Foto foto=consultar(c,f);c.commit();return foto;}
            catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    private static void agregarMes(Map<Integer,Map<YearMonth,Totales>> porPrestamo,int id,YearMonth m,Totales t){
        porPrestamo.computeIfAbsent(id,k->new HashMap<>()).computeIfAbsent(m,k->new Totales()).sumar(t);
    }
    private Foto consultar(Connection c,Filtro f)throws SQLException{
        LocalDate hoy=LocalDate.now();Map<Integer,Prestamo> todos=new LinkedHashMap<>();
        try(PreparedStatement p=c.prepareStatement("""
          SELECT p.id_prestamo,CONCAT_WS(' ',cl.nombre,cl.apellido,cl.dni),p.tipo_prestamo,p.estado_prestamo,p.monto,p.totalpagar,
          EXISTS(SELECT 1 FROM auditoria_operacion au WHERE au.accion='IMPORTAR_PRESTAMO_HISTORICO' AND au.entidad='prestamo' AND au.entidad_id=p.id_prestamo)
          FROM prestamo p JOIN cliente cl ON cl.id_cliente=p.id_cliente ORDER BY p.id_prestamo DESC
          """);ResultSet r=p.executeQuery()){
            while(r.next()){
                Prestamo x=new Prestamo();x.id=r.getInt(1);x.cliente=r.getString(2);x.tipo=r.getString(3);x.estado=r.getString(4);x.capital=r.getBigDecimal(5);x.total=r.getBigDecimal(6);
                x.origen=r.getBoolean(7)?"HISTÓRICO":"SISTEMA";todos.put(x.id,x);
            }
        }
        List<AgendaCuotasV2.Cuota> agenda=new AgendaCuotasV2().consultar(c,hoy);
        for(var q:agenda){Prestamo x=todos.get(q.prestamo);if(x==null)continue;x.cuotas++;x.saldo=x.saldo.add(q.saldo);x.pactado=x.pactado.add(q.importe);
            if(q.mora==null){x.moraIncompleta=true;x.revisar=true;x.alerta="Mora o condición por revisar";}else x.moraPendiente=x.moraPendiente.add(q.mora);
            if(AgendaCuotasV2.VENCIDA.equals(q.situacion)||q.saldo.signum()>0&&q.vencimiento!=null&&q.vencimiento.isBefore(hoy))x.vencidas++;
        }
        for(Prestamo x:todos.values()){
            if(x.cuotas==0||x.pactado.compareTo(x.total)!=0){x.revisar=true;x.alerta="Cuotas no concilian con pactado";}
            else if(!x.revisar&&"VIGENTE".equals(x.estado)&&x.saldo.signum()==0&&x.moraPendiente.signum()==0){x.revisar=true;x.alerta="Vigente sin deuda · revisar cierre";}
            else if("FINALIZADO".equals(x.estado)&&(x.saldo.signum()>0||x.moraPendiente.signum()>0)){x.revisar=true;x.alerta="Finalizado con deuda";}
        }
        Map<Integer,Prestamo> seleccion=new LinkedHashMap<>();
        for(Prestamo x:todos.values()){
            if(!"TODOS".equals(f.tipo)&&!f.tipo.equals(x.tipo))continue;
            String busca=norm(f.busqueda);if(!norm(x.cliente).contains(busca)&&!String.valueOf(x.id).contains(busca))continue;
            boolean estado="TODOS".equals(f.estado)||f.estado.equals(x.estado)||"ATRASADO".equals(f.estado)&&x.vencidas>0
                    ||"AL DIA".equals(f.estado)&&"VIGENTE".equals(x.estado)&&x.vencidas==0
                    ||"REVISAR".equals(f.estado);
            if(estado)seleccion.put(x.id,x);
        }
        SortedMap<YearMonth,Totales> meses=new TreeMap<>();
        for(YearMonth m=YearMonth.from(f.desde);!m.isAfter(YearMonth.from(f.hasta));m=m.plusMonths(1))meses.put(m,new Totales());
        Map<Integer,Map<YearMonth,Totales>> porPrestamoMes=new HashMap<>();
        // Las aplicaciones se agregan por pago y préstamo; nunca unir dos tablas uno-a-muchos directamente.
        String pagos="""
          SELECT a.id_prestamo,p.id_pago,DATE(p.fecha_pago),p.origen,SUM(a.cuota),SUM(a.mora)
          FROM (
            SELECT q.id_prestamo,pa.id_pago,pa.importe cuota,0 mora FROM pago_aplicacion pa JOIN cuota q ON q.id_cuota=pa.id_cuota WHERE pa.componente='CUOTA'
            UNION ALL SELECT q.id_prestamo,m.id_pago,0,m.importe FROM mora_movimiento m JOIN cuota q ON q.id_cuota=m.id_cuota WHERE m.tipo='COBRO'
          ) a JOIN pago p ON p.id_pago=a.id_pago WHERE p.estado='CONFIRMADO' AND p.fecha_pago<?
          GROUP BY a.id_prestamo,p.id_pago,DATE(p.fecha_pago),p.origen ORDER BY a.id_prestamo,DATE(p.fecha_pago),p.id_pago
          """;
        Map<Long,Integer> prestamoPago=new HashMap<>();Map<Long,BigDecimal> aplicado=new HashMap<>();
        
        try(PreparedStatement p=c.prepareStatement(pagos)){
            p.setDate(1,java.sql.Date.valueOf(hoy.plusDays(1)));
            try(ResultSet r=p.executeQuery()){while(r.next()){
                int id=r.getInt(1);long pago=r.getLong(2);LocalDate dia=r.getDate(3).toLocalDate();boolean historico="HISTORICO".equals(r.getString(4));
                BigDecimal cuota=r.getBigDecimal(5),mora=r.getBigDecimal(6);
                Integer previo=prestamoPago.putIfAbsent(pago,id);if(previo!=null&&previo!=id){prestamoPago.put(pago,-1);if(todos.containsKey(previo))todos.get(previo).revisar=true;if(todos.containsKey(id))todos.get(id).revisar=true;}
                aplicado.merge(pago,cuota.add(mora),BigDecimal::add);
                Prestamo x=seleccion.get(id);if(x==null)continue;
                BigDecimal antes=x.interesAcum;x.cuotaAcum=x.cuotaAcum.add(cuota);x.interesAcum=interesProporcional(x.cuotaAcum,x.capital,x.total);
                if(!periodo(dia,f))continue;
                Totales t=new Totales();
                if(historico)t.historico=cuota.add(mora);else{t.cuota=cuota;t.mora=mora;t.interes=x.interesAcum.subtract(antes);}
                x.periodo.sumar(t);agregarMes(porPrestamoMes,x.id,YearMonth.from(dia),t);
            }}
        }
        BigDecimal diferenciaGlobal=Z;
        try(PreparedStatement p=c.prepareStatement("SELECT id_pago,importe,DATE(fecha_pago) FROM pago WHERE estado='CONFIRMADO' AND origen<>'HISTORICO' AND fecha_pago<?")){
            p.setDate(1,java.sql.Date.valueOf(hoy.plusDays(1)));
            try(ResultSet r=p.executeQuery()){while(r.next()){
                long id=r.getLong(1);BigDecimal dif=r.getBigDecimal(2).subtract(aplicado.getOrDefault(id,Z));
                if(dif.signum()==0)continue;boolean enPeriodo=periodo(r.getDate(3).toLocalDate(),f);if(enPeriodo)diferenciaGlobal=diferenciaGlobal.add(dif.abs());
                Prestamo x=seleccion.get(prestamoPago.get(id));if(x!=null){x.revisar=true;if(x.alerta.isBlank())x.alerta="Pago no concilia con aplicaciones";if(enPeriodo)x.periodo.diferencia=x.periodo.diferencia.add(dif);}
            }}
        }
        // Caja: incluye el ingreso original aunque luego se anule; reversión en su fecha real.
        try(PreparedStatement p=c.prepareStatement("SELECT id_prestamo,DATE(fecha),tipo,SUM(importe) FROM movimiento_financiero WHERE fecha>=? AND fecha<? AND tipo IN ('DESEMBOLSO','COBRO_CUOTA','COBRO_DISTRIBUIDO','ANULACION_PAGO') GROUP BY id_prestamo,DATE(fecha),tipo")){
            p.setDate(1,java.sql.Date.valueOf(f.desde));p.setDate(2,java.sql.Date.valueOf(f.hasta.plusDays(1)));
            try(ResultSet r=p.executeQuery()){while(r.next()){
                Prestamo x=seleccion.get(r.getInt(1));if(x==null)continue;
                Totales t=new Totales();BigDecimal a=r.getBigDecimal(4);
                switch(r.getString(3)){case "DESEMBOLSO"->t.desembolso=a;case "ANULACION_PAGO"->t.anulacion=a;default->t.entrada=a;}
                x.periodo.sumar(t);agregarMes(porPrestamoMes,x.id,mes(r.getDate(2)),t);
            }}
        }
        try(PreparedStatement p=c.prepareStatement("""
          SELECT a.id_pago,MIN(a.id_prestamo),COUNT(DISTINCT a.id_prestamo) FROM (
          SELECT pa.id_pago,q.id_prestamo FROM pago_aplicacion pa JOIN cuota q ON q.id_cuota=pa.id_cuota
          UNION ALL SELECT m.id_pago,q.id_prestamo FROM mora_movimiento m JOIN cuota q ON q.id_cuota=m.id_cuota WHERE m.tipo='COBRO'
          ) a JOIN cobrador_comision_v2 co ON co.id_pago=a.id_pago GROUP BY a.id_pago
          """);ResultSet r=p.executeQuery()){while(r.next())if(r.getInt(3)==1)prestamoPago.putIfAbsent(r.getLong(1),r.getInt(2));}
        // Comisión pagada: egreso real, por fecha de liquidación, asignado al préstamo de su pago.
        try(PreparedStatement p=c.prepareStatement("SELECT cm.id_pago,DATE(l.fecha_pago),cm.importe_comision FROM cobrador_liquidacion_v2 l JOIN cobrador_liquidacion_detalle_v2 ld ON ld.id_liquidacion=l.id_liquidacion JOIN cobrador_comision_v2 cm ON cm.id_comision=ld.id_comision WHERE l.estado='PAGADA' AND l.fecha_pago>=? AND l.fecha_pago<?")){
            p.setDate(1,java.sql.Date.valueOf(f.desde));p.setDate(2,java.sql.Date.valueOf(f.hasta.plusDays(1)));
            try(ResultSet r=p.executeQuery()){while(r.next()){
                Prestamo x=seleccion.get(prestamoPago.get(r.getLong(1)));if(x==null)continue;
                Totales t=new Totales();t.comision=r.getBigDecimal(3);x.periodo.sumar(t);agregarMes(porPrestamoMes,x.id,mes(r.getDate(2)),t);
            }}
        }
        if("REVISAR".equals(f.estado))seleccion.values().removeIf(x->!x.revisar);
        if("AL DIA".equals(f.estado))seleccion.values().removeIf(x->x.revisar);
        for(Prestamo x:seleccion.values())porPrestamoMes.getOrDefault(x.id,Map.of()).forEach((m,t)->meses.get(m).sumar(t));
        List<Puntualidad> detalle=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement("""
            SELECT q.id_prestamo,q.numero_cuota,q.fechapago,q.montocuota,q.abonado,
            MAX(CASE WHEN p.estado='CONFIRMADO' AND a.componente='CUOTA' THEN DATE(p.fecha_pago) END)
            FROM cuota q LEFT JOIN pago_aplicacion a ON a.id_cuota=q.id_cuota LEFT JOIN pago p ON p.id_pago=a.id_pago
            GROUP BY q.id_cuota,q.id_prestamo,q.numero_cuota,q.fechapago,q.montocuota,q.abonado ORDER BY q.id_prestamo,q.numero_cuota
            """);ResultSet r=p.executeQuery()){while(r.next()){
                if(!seleccion.containsKey(r.getInt(1)))continue;LocalDate vence=r.getDate(3).toLocalDate();java.sql.Date d=r.getDate(6);LocalDate ultimo=d==null?null:d.toLocalDate();
                BigDecimal importe=r.getBigDecimal(4),abonado=r.getBigDecimal(5);
                String estado=abonado.compareTo(importe)>=0?(ultimo==null?"REVISAR":ultimo.isAfter(vence)?"PAGADA TARDE":"A TIEMPO"):vence.isBefore(hoy)?"VENCIDA":"POR VENCER";
                detalle.add(new Puntualidad(r.getInt(1),r.getInt(2),vence,importe,abonado,ultimo,estado));
            }}
        Totales total=new Totales();BigDecimal saldo=Z,mora=Z;int revisar=0;
        for(Prestamo x:seleccion.values()){total.sumar(x.periodo);saldo=saldo.add(x.saldo);mora=mora.add(x.moraPendiente);if(x.revisar)revisar++;}
        return new Foto(f,hoy,List.copyOf(seleccion.values()),List.copyOf(detalle),Collections.unmodifiableSortedMap(meses),total,saldo,mora,revisar,diferenciaGlobal);
    }
}
