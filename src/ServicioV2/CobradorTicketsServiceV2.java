package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Entrega de tickets y recepción declarativa. NO modifica cuotas ni pagos. */
public final class CobradorTicketsServiceV2 {
    public static final class Item {
        public final long id; public final String texto; public final BigDecimal saldo;
        public Item(long id,String texto,BigDecimal saldo){this.id=id;this.texto=texto;this.saldo=saldo;}
        @Override public String toString(){return texto;}
    }
    public static final class RecepcionItem {
        public final long idEntregaTicket; public final BigDecimal importe;
        public RecepcionItem(long id,BigDecimal importe){this.idEntregaTicket=id;this.importe=importe;}
    }
    /** Disponibles por fecha de vencimiento, sin asignaciones activas. */
    public List<Item> ticketsDisponibles(java.time.LocalDate inicio, java.time.LocalDate fin) throws SQLException {
        if(inicio==null||fin==null||fin.isBefore(inicio)||java.time.temporal.ChronoUnit.DAYS.between(inicio,fin)>31)
            throw new SQLException("Período de entrega inválido.");
        String sql="SELECT t.id_ticket, CONCAT('Ticket ',t.id_ticket,'  |  ',c.apellido,', ',c.nombre,"+
          "'  |  Cuota ',q.numero_cuota,'  |  Vence ',DATE_FORMAT(q.fechapago,'%d/%m/%Y'),"+
          "'  |  Saldo $',FORMAT(q.saldocuota,2)) etiqueta,q.saldocuota,q.id_cuota " +
          "FROM ticket_v2 t JOIN cuota q ON q.id_cuota=t.id_cuota " +
          "JOIN prestamo p ON p.id_prestamo=q.id_prestamo JOIN cliente c ON c.id_cliente=p.id_cliente " +
          "WHERE q.fechapago>=? AND q.fechapago<? " +
          "AND t.estado='GENERADO' AND p.estado_prestamo='VIGENTE' " +
          "AND NOT EXISTS (SELECT 1 FROM cobrador_ticket_v2 ct WHERE ct.id_ticket=t.id_ticket " +
          "AND ct.estado IN ('ENTREGADO','COBRO_DECLARADO')) " +
          "ORDER BY q.fechapago,c.apellido,t.id_ticket";
        List<Item> out=new ArrayList<>();
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setDate(1,java.sql.Date.valueOf(inicio));ps.setDate(2,java.sql.Date.valueOf(fin.plusDays(1)));
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next()){BigDecimal total=total(cn,rs.getInt(4),rs.getBigDecimal(3));if(total.signum()>0)out.add(new Item(rs.getLong(1),rs.getString(2)+" | Cuota + mora $"+total,total));}
            }
        }
        return out;
    }
    /** Compatibilidad con llamadas anteriores: período semanal actual. */
    public List<Item> ticketsDisponibles() throws SQLException {
        java.time.LocalDate hoy=java.time.LocalDate.now();
        java.time.LocalDate domingo=hoy.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY));
        return ticketsDisponibles(domingo,domingo.plusDays(6));
    }
    private BigDecimal total(Connection c,int cuota,BigDecimal saldo)throws SQLException{
        var m=new MoraMixtaServiceV2().consultar(c,cuota,java.time.LocalDate.now());return saldo.add(m.moraPendiente).add(m.moraPorDevengar);
    }
    public long entregar(int cobrador,List<Long> tickets) throws SQLException {
        if(tickets==null||tickets.isEmpty()||new HashSet<>(tickets).size()!=tickets.size())throw new SQLException("Seleccioná tickets diferentes para entregar.");
        try(Connection cn=ConexionV2.obtenerConexion()){
            cn.setAutoCommit(false);
            try{
                try(PreparedStatement ps=cn.prepareStatement("SELECT id_cobrador FROM cobrador_v2 WHERE id_cobrador=? AND estado='ACTIVO'")){
                    ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Cobrador no activo.");}
                }
                long id;
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_entrega_v2(id_cobrador) VALUES(?)",Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,cobrador);ps.executeUpdate();try(ResultSet rs=ps.getGeneratedKeys()){rs.next();id=rs.getLong(1);}
                }
                for(Long ticket:tickets){
                    try(PreparedStatement lock=cn.prepareStatement("SELECT q.saldocuota,q.id_cuota FROM ticket_v2 t JOIN cuota q ON q.id_cuota=t.id_cuota JOIN prestamo p ON p.id_prestamo=q.id_prestamo WHERE t.id_ticket=? AND t.estado='GENERADO' AND p.estado_prestamo='VIGENTE' FOR UPDATE")){
                        lock.setLong(1,ticket);try(ResultSet rs=lock.executeQuery()){if(!rs.next()||total(cn,rs.getInt(2),rs.getBigDecimal(1)).signum()<=0)throw new SQLException("Ticket no disponible: "+ticket);}
                    }
                    try(PreparedStatement check=cn.prepareStatement("SELECT 1 FROM cobrador_ticket_v2 WHERE id_ticket=? AND estado IN ('ENTREGADO','COBRO_DECLARADO') LIMIT 1")){
                        check.setLong(1,ticket);try(ResultSet rs=check.executeQuery()){if(rs.next())throw new SQLException("Ticket ya entregado: "+ticket);}
                    }
                    try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_ticket_v2(id_entrega,id_ticket) VALUES(?,?)")){
                        ps.setLong(1,id);ps.setLong(2,ticket);ps.executeUpdate();
                    }
                }
                cn.commit();return id;
            }catch(Exception ex){cn.rollback();throw ex instanceof SQLException?(SQLException)ex:new SQLException(ex);}
        }
    }
    public List<Item> ticketsDelCobrador(int cobrador) throws SQLException {
        List<Item> out=new ArrayList<>();
        String sql="SELECT ct.id_entrega_ticket,CONCAT('Ticket ',t.id_ticket,' | ',c.apellido,', ',c.nombre,"+
          "' | Cuota ',q.numero_cuota,' | ',ct.estado,' | Cuota $',FORMAT(q.saldocuota,2)),q.saldocuota,q.id_cuota " +
          "FROM cobrador_ticket_v2 ct JOIN cobrador_entrega_v2 e ON e.id_entrega=ct.id_entrega " +
          "JOIN ticket_v2 t ON t.id_ticket=ct.id_ticket JOIN cuota q ON q.id_cuota=t.id_cuota " +
          "JOIN prestamo p ON p.id_prestamo=q.id_prestamo JOIN cliente c ON c.id_cliente=p.id_cliente " +
          "WHERE e.id_cobrador=? AND ct.estado='ENTREGADO' " +
          "ORDER BY q.fechapago,c.apellido";
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){
                while(rs.next()){BigDecimal total=total(cn,rs.getInt(4),rs.getBigDecimal(3));if(total.signum()>0)out.add(new Item(rs.getLong(1),rs.getString(2)+" | Cuota + mora $"+total,total));}
            }
        }return out;
    }
    /** Una recepción puede contener tickets de varias entregas del mismo cobrador. */
    public long recibir(int cobrador,List<RecepcionItem> cobrados,BigDecimal efectivo) throws SQLException {
        if(cobrados==null||cobrados.isEmpty())throw new SQLException("Seleccioná al menos un ticket cobrado.");
        if(efectivo==null||efectivo.signum()<0||efectivo.scale()>2)throw new SQLException("Efectivo inválido.");
        Set<Long> ids=new HashSet<>();BigDecimal total=BigDecimal.ZERO;
        for(RecepcionItem x:cobrados){
            if(!ids.add(x.idEntregaTicket)||x.importe==null||x.importe.signum()<=0||x.importe.scale()>2)throw new SQLException("Ticket repetido o importe inválido.");
            total=total.add(x.importe);
        }
        try(Connection cn=ConexionV2.obtenerConexion()){
            cn.setAutoCommit(false);
            try{
                long entrega=-1;
                for(RecepcionItem x:cobrados){
                    String sql="SELECT e.id_entrega,q.saldocuota,ct.estado,q.id_cuota FROM cobrador_ticket_v2 ct " +
                        "JOIN cobrador_entrega_v2 e ON e.id_entrega=ct.id_entrega " +
                        "JOIN ticket_v2 t ON t.id_ticket=ct.id_ticket JOIN cuota q ON q.id_cuota=t.id_cuota " +
                        "WHERE ct.id_entrega_ticket=? AND e.id_cobrador=? FOR UPDATE";
                    try(PreparedStatement ps=cn.prepareStatement(sql)){
                        ps.setLong(1,x.idEntregaTicket);ps.setInt(2,cobrador);
                        try(ResultSet rs=ps.executeQuery()){
                            if(!rs.next()||!"ENTREGADO".equals(rs.getString(3)))throw new SQLException("Ticket no disponible para rendir.");
                            if(x.importe.compareTo(total(cn,rs.getInt(4),rs.getBigDecimal(2)))>0)throw new SQLException("Importe mayor al saldo del ticket.");
                            if(entrega==-1)entrega=rs.getLong(1);
                            if(entrega!=rs.getLong(1))throw new SQLException("Seleccioná tickets de una misma entrega por recepción.");
                            int cuota=rs.getInt(4);
                            try(PreparedStatement check=cn.prepareStatement(
                              "SELECT 1 FROM cobrador_recepcion_detalle_v2 rd JOIN cobrador_recepcion_v2 r ON r.id_recepcion=rd.id_recepcion " +
                              "JOIN cobrador_ticket_v2 ct2 ON ct2.id_entrega_ticket=rd.id_entrega_ticket " +
                              "JOIN ticket_v2 t2 ON t2.id_ticket=ct2.id_ticket WHERE t2.id_cuota=? AND r.estado IN ('BORRADOR','PRESENTADA') LIMIT 1")){
                                check.setInt(1,cuota);try(ResultSet rr=check.executeQuery()){if(rr.next())throw new SQLException("Ya hay un cobro declarado para esta cuota.");}
                            }
                        }
                    }
                }
                long id;
                try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_recepcion_v2(id_entrega,efectivo_entregado,total_declarado,estado) VALUES(?,?,?,'PRESENTADA')",Statement.RETURN_GENERATED_KEYS)){
                    ps.setLong(1,entrega);ps.setBigDecimal(2,efectivo);ps.setBigDecimal(3,total);ps.executeUpdate();
                    try(ResultSet rs=ps.getGeneratedKeys()){rs.next();id=rs.getLong(1);}
                }
                for(RecepcionItem x:cobrados){
                    try(PreparedStatement ps=cn.prepareStatement("INSERT INTO cobrador_recepcion_detalle_v2(id_recepcion,id_entrega_ticket,importe_declarado) VALUES(?,?,?)")){
                        ps.setLong(1,id);ps.setLong(2,x.idEntregaTicket);ps.setBigDecimal(3,x.importe);ps.executeUpdate();
                    }
                    try(PreparedStatement ps=cn.prepareStatement("UPDATE cobrador_ticket_v2 SET estado='COBRO_DECLARADO',fecha_devolucion=NOW() WHERE id_entrega_ticket=? AND estado='ENTREGADO'")){
                        ps.setLong(1,x.idEntregaTicket);if(ps.executeUpdate()!=1)throw new SQLException("El ticket cambió de estado.");
                    }
                }
                cn.commit();return id;
            }catch(Exception ex){cn.rollback();throw ex instanceof SQLException?(SQLException)ex:new SQLException(ex);}
        }
    }
    public List<Object[]> historial(int cobrador) throws SQLException {
        List<Object[]> out=new ArrayList<>();
        String sql="SELECT r.id_recepcion,r.fecha_recepcion,r.estado,r.total_declarado,r.efectivo_entregado,"+
           "r.efectivo_entregado-r.total_declarado FROM cobrador_recepcion_v2 r " +
           "JOIN cobrador_entrega_v2 e ON e.id_entrega=r.id_entrega WHERE e.id_cobrador=? ORDER BY r.id_recepcion DESC LIMIT 150";
        try(Connection cn=ConexionV2.obtenerConexion();PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setInt(1,cobrador);try(ResultSet rs=ps.executeQuery()){
                while(rs.next())out.add(new Object[]{rs.getLong(1),rs.getTimestamp(2),rs.getString(3),rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getBigDecimal(6)});
            }
        }return out;
    }
}
