package ModeloDao;

import Modelo.Conexion;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GananciaDashboardDao {
    private final Conexion acceso = new Conexion();

    public static class Resumen {
        public double prestadoMes, esperadoMes, cobradoMes, pendienteMes, carteraActiva, gananciaEstimada;
        public int clientesActivos, prestamosActivos;
    }
    public static class Fila {
        public int prestamo, clienteId;
        public String cliente, estado, estadoMes, proximaCuota;
        public double capital, totalDevolver, esperadoMes, cobradoMes, pendienteMes, interesEstimado;
    }

    private LocalDate inicio(int mes, int anio){ return LocalDate.of(anio, mes, 1); }
    private LocalDate fin(int mes, int anio){ return inicio(mes,anio).plusMonths(1); }

    public Resumen obtenerResumen(int mes, int anio) throws SQLException {
        Resumen r = new Resumen();
        LocalDate ini=inicio(mes,anio), fin=fin(mes,anio);
        try(Connection c=acceso.Conectar()){
            if(c==null) throw new SQLException("No se pudo conectar a la base de datos");
            try(PreparedStatement ps=c.prepareStatement("SELECT COALESCE(SUM(monto),0) FROM prestamo WHERE fechaInicio>=? AND fechaInicio<?")){
                ps.setDate(1,Date.valueOf(ini)); ps.setDate(2,Date.valueOf(fin)); try(ResultSet rs=ps.executeQuery()){if(rs.next()) r.prestadoMes=rs.getDouble(1);}
            }
            try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(DISTINCT id_cliente),COUNT(*),COALESCE(SUM(totalpagar),0),COALESCE(SUM(totalpagar-monto),0) FROM prestamo WHERE LOWER(estado_prestamo)='vigente'")){
                try(ResultSet rs=ps.executeQuery()){if(rs.next()){r.clientesActivos=rs.getInt(1);r.prestamosActivos=rs.getInt(2);r.carteraActiva=rs.getDouble(3);r.gananciaEstimada=rs.getDouble(4);}}
            }
            String q="SELECT COALESCE(SUM(cu.montocuota),0),COALESCE(SUM(cu.abonado),0) FROM cuota cu JOIN prestamo p ON p.id_prestamo=cu.id_prestamo WHERE LOWER(p.estado_prestamo)='vigente' AND cu.fechapago>=? AND cu.fechapago<?";
            try(PreparedStatement ps=c.prepareStatement(q)){
                ps.setDate(1,Date.valueOf(ini));ps.setDate(2,Date.valueOf(fin));try(ResultSet rs=ps.executeQuery()){if(rs.next()){r.esperadoMes=rs.getDouble(1);r.cobradoMes=rs.getDouble(2);r.pendienteMes=Math.max(0,r.esperadoMes-r.cobradoMes);}}
            }
        }
        return r;
    }

    public List<Fila> obtenerDetalle(int mes,int anio) throws SQLException {
        List<Fila> out=new ArrayList<>(); LocalDate ini=inicio(mes,anio), fin=fin(mes,anio);
        String sql="SELECT p.id_prestamo,c.id_cliente,CONCAT(COALESCE(c.nombre,''),' ',COALESCE(c.apellido,'')) cliente,p.monto,p.totalpagar,p.estado_prestamo,"+
                "COALESCE(SUM(CASE WHEN cu.fechapago>=? AND cu.fechapago<? THEN cu.montocuota ELSE 0 END),0) esperado,"+
                "COALESCE(SUM(CASE WHEN cu.fechapago>=? AND cu.fechapago<? THEN cu.abonado ELSE 0 END),0) cobrado,"+
                "MIN(CASE WHEN cu.fechapago>=CURRENT_DATE AND LOWER(cu.estado_cuota)<>'pagada' THEN cu.fechapago END) proxima "+
                "FROM prestamo p JOIN cliente c ON c.id_cliente=p.id_cliente LEFT JOIN cuota cu ON cu.id_prestamo=p.id_prestamo "+
                "WHERE LOWER(p.estado_prestamo)='vigente' GROUP BY p.id_prestamo,c.id_cliente,c.nombre,c.apellido,p.monto,p.totalpagar,p.estado_prestamo ORDER BY cliente";
        try(Connection c=acceso.Conectar(); PreparedStatement ps=c.prepareStatement(sql)){
            ps.setDate(1,Date.valueOf(ini));ps.setDate(2,Date.valueOf(fin));ps.setDate(3,Date.valueOf(ini));ps.setDate(4,Date.valueOf(fin));
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){Fila f=new Fila();f.prestamo=rs.getInt("id_prestamo");f.clienteId=rs.getInt("id_cliente");f.cliente=rs.getString("cliente");f.capital=rs.getDouble("monto");f.totalDevolver=rs.getDouble("totalpagar");f.estado=rs.getString("estado_prestamo");f.esperadoMes=rs.getDouble("esperado");f.cobradoMes=rs.getDouble("cobrado");f.pendienteMes=Math.max(0,f.esperadoMes-f.cobradoMes);f.estadoMes=f.esperadoMes<=0?"SIN VENCIMIENTO":(f.pendienteMes<=0.01?"AL DÍA":"PENDIENTE");f.interesEstimado=Math.max(0,f.totalDevolver-f.capital);Date d=rs.getDate("proxima");f.proximaCuota=d==null?"—":new java.text.SimpleDateFormat("dd/MM/yyyy").format(d);out.add(f);}}
        }
        return out;
    }
}
