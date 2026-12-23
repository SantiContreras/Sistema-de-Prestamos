/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ModeloDao;

import Modelo.Cliente;
import Modelo.Conexion;
import Modelo.Cuota;
import Modelo.Pagos;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 *
 * @author santi
 */
public class PagosDao {

    PreparedStatement ps;
    ResultSet rs;
    Cliente cli = new Cliente();
    Cuota cuota = new Cuota();
    Conexion acceso = new Conexion();
    Connection con;
    int r = 0;

    public int GuardarCuota(int idcliente, int idcuota, double abonado, String fecha, int nrocuota) {
        String sql = "insert into pagos(idcliente,idcuota,abonado,fechapago,nrocuota) values(?,?,?,?,?)";
        try {
            con = acceso.Conectar();
            ps = con.prepareStatement(sql);

            ps.setInt(1, idcliente);
            ps.setInt(2, idcuota);
            ps.setDouble(3, abonado);
            ps.setString(4, fecha);
            ps.setInt(5, nrocuota);
            r = ps.executeUpdate();

        } catch (Exception e) {
            System.err.println("Error al Guardar la cuota:" + e);
        }

        return r;
    }

    public List BuscarCuotasPorRangos(String desde, String hasta) {
        List<Pagos> lista = new ArrayList<>();
        String sql = "SELECT DISTINCT * FROM pagos WHERE fechapago>=? and fechapago <=?";
        try {
            con = acceso.Conectar();
            ps = con.prepareStatement(sql);
            ps.setString(1, desde);
            ps.setString(2, hasta);

            rs = ps.executeQuery();
            while (rs.next()) {
                Pagos pago = new Pagos();
                pago.setIdcliente(rs.getInt(1));
                pago.setIdcuota(rs.getInt(2));
                pago.setAbonado(rs.getDouble(3));
                pago.setFecha(rs.getString(4));
                pago.setNrocuota(rs.getInt(5));
                lista.add(pago);

            }
        } catch (Exception e) {
        }

        return lista;
    }

    public void EliminarPagos(int idcuota) {

        String sql = "DELETE from pagos WHERE idcuota=?";
        try {
            con = acceso.Conectar();
            ps = con.prepareStatement(sql);
            ps.setInt(1, idcuota);

            ps.executeUpdate();

        } catch (Exception e) {
        }

    }

}
