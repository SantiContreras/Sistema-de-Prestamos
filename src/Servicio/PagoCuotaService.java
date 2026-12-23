package Servicio;

import Modelo.Conexion;
import java.sql.*;
import java.time.LocalDate;

/** Registra un cobro como una única transacción de base de datos. */
public class PagoCuotaService {
    private final Conexion conexion = new Conexion();

    public ResultadoPago pagar(int idCuota, double importe) {
        if (importe <= 0) throw new IllegalArgumentException("El importe debe ser mayor que cero.");
        Connection con = null;
        try {
            con = conexion.Conectar();
            if (con == null) throw new SQLException("No hay conexión con la base de datos.");
            con.setAutoCommit(false);
            Datos d = cargar(con, idCuota);
            if (d == null) throw new IllegalArgumentException("La cuota seleccionada ya no existe.");
            if ("PAGADA".equalsIgnoreCase(d.estado)) throw new IllegalArgumentException("La cuota ya se encuentra pagada.");

            double abonadoAnterior = Math.max(0, d.abonado);
            double pendienteAntes = d.saldoCuota > 0 ? d.saldoCuota : Math.max(0, d.montoCuota - abonadoAnterior);
            double aplicadoCuota = Math.min(importe, pendienteAntes);
            double excedente = Math.max(0, importe - aplicadoCuota);
            double nuevoAbonado = abonadoAnterior + aplicadoCuota;
            double nuevoSaldoCuota = Math.max(0, d.montoCuota - nuevoAbonado);
            double nuevoMoroso = Math.max(0, d.moroso - excedente);
            if (LocalDate.now().isAfter(d.vencimiento.toLocalDate()) && nuevoSaldoCuota > 0) nuevoMoroso += nuevoSaldoCuota;
            String nuevoEstado = nuevoSaldoCuota <= 0.009 ? "PAGADA" : (LocalDate.now().isAfter(d.vencimiento.toLocalDate()) ? "ATRASADA" : "PENDIENTE");
            double nuevoAcreedor = d.acreedor + importe;
            double nuevoDeudor = Math.max(0, d.deudor - importe);

            try (PreparedStatement ps = con.prepareStatement("UPDATE cuota SET estado_cuota=?, abonado=?, saldocuota=?, atraso=? WHERE id_cuota=?")) {
                ps.setString(1,nuevoEstado); ps.setDouble(2,nuevoAbonado); ps.setDouble(3,nuevoSaldoCuota); ps.setDouble(4,nuevoMoroso); ps.setInt(5,idCuota); validarUno(ps.executeUpdate(),"cuota");
            }
            try (PreparedStatement ps = con.prepareStatement("UPDATE saldocliente SET montodeudor=?, montoacreedor=?, montomoroso=? WHERE id_cliente=?")) {
                ps.setDouble(1,nuevoDeudor); ps.setDouble(2,nuevoAcreedor); ps.setDouble(3,nuevoMoroso); ps.setInt(4,d.idCliente); validarUno(ps.executeUpdate(),"saldo del cliente");
            }
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO pagos(idcliente,idcuota,abonado,fechapago,nrocuota) VALUES(?,?,?,?,?)")) {
                ps.setInt(1,d.idCliente); ps.setInt(2,idCuota); ps.setDouble(3,importe); ps.setDate(4,Date.valueOf(LocalDate.now())); ps.setInt(5,d.numeroCuota); validarUno(ps.executeUpdate(),"pago");
            }
            con.commit();
            return new ResultadoPago(nuevoEstado,nuevoSaldoCuota,nuevoDeudor,nuevoMoroso);
        } catch (Exception e) {
            if (con != null) try { con.rollback(); } catch (SQLException ignored) {}
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException)e;
            throw new RuntimeException("No se pudo registrar el pago. No se guardó ningún cambio.", e);
        } finally {
            if (con != null) try { con.setAutoCommit(true); con.close(); } catch (SQLException ignored) {}
        }
    }

    private Datos cargar(Connection con,int id) throws SQLException {
        String sql="SELECT cu.id_cuota,cu.montocuota,COALESCE(cu.abonado,0),COALESCE(cu.saldocuota,0),cu.fechapago,cu.estado_cuota,cu.numero_cuota,p.id_cliente,COALESCE(s.montodeudor,0),COALESCE(s.montoacreedor,0),COALESCE(s.montomoroso,0) FROM cuota cu JOIN prestamo p ON p.id_prestamo=cu.id_prestamo JOIN saldocliente s ON s.id_cliente=p.id_cliente WHERE cu.id_cuota=? FOR UPDATE";
        try(PreparedStatement ps=con.prepareStatement(sql)){ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){if(!rs.next())return null; Datos d=new Datos();d.montoCuota=rs.getDouble(2);d.abonado=rs.getDouble(3);d.saldoCuota=rs.getDouble(4);d.vencimiento=rs.getDate(5);d.estado=rs.getString(6);d.numeroCuota=rs.getInt(7);d.idCliente=rs.getInt(8);d.deudor=rs.getDouble(9);d.acreedor=rs.getDouble(10);d.moroso=rs.getDouble(11);return d;}}
    }
    private void validarUno(int n,String que)throws SQLException{if(n!=1)throw new SQLException("No se pudo actualizar "+que);}
    private static class Datos{double montoCuota,abonado,saldoCuota,deudor,acreedor,moroso;Date vencimiento;String estado;int numeroCuota,idCliente;}
    public static class ResultadoPago { public final String estado; public final double saldoCuota,saldoDeudor,morosidad; public ResultadoPago(String e,double sc,double sd,double m){estado=e;saldoCuota=sc;saldoDeudor=sd;morosidad=m;} }
}
