package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Consulta informativa de mora. NO modifica datos, NO cobra ni genera cargos.
 * Usa la version contractual asociada al prestamo, no la ultima del plan.
 */
public final class ConsultaMoraV2 {
    public static final class Vista {
        public final int idCuota, numeroCuota, idPrestamo;
        public final LocalDate vencimiento, fechaCorte;
        public final boolean habilitada;
        public final BigDecimal saldoCuota, moraCalculada;
        public final long diasAtraso, diasGravados;
        private Vista(int idCuota,int numeroCuota,int idPrestamo,LocalDate vencimiento,
                LocalDate fechaCorte,boolean habilitada,BigDecimal saldoCuota,
                BigDecimal moraCalculada,long diasAtraso,long diasGravados){
            this.idCuota=idCuota;this.numeroCuota=numeroCuota;this.idPrestamo=idPrestamo;
            this.vencimiento=vencimiento;this.fechaCorte=fechaCorte;this.habilitada=habilitada;
            this.saldoCuota=saldoCuota;this.moraCalculada=moraCalculada;
            this.diasAtraso=diasAtraso;this.diasGravados=diasGravados;
        }
    }
    public Vista consultar(int idCuota, LocalDate fechaCorte) throws SQLException {
        if(idCuota<=0 || fechaCorte==null) throw new IllegalArgumentException("Cuota/fecha inválida");
        try (Connection con = ConexionV2.obtenerConexion()) {
            return consultar(con, idCuota, fechaCorte);
        }
    }

    /** Consulta dentro de la transacción de cobranza o cierre diario. */
    public Vista consultar(Connection con, int idCuota, LocalDate fechaCorte) throws SQLException {
        if(con==null || idCuota<=0 || fechaCorte==null)
            throw new IllegalArgumentException("Conexión/cuota/fecha inválida");
        String sql="SELECT c.id_prestamo,c.numero_cuota,c.fechapago,c.montocuota,"+
                "v.mora_habilitada,v.mora_tasa_diaria,v.mora_dias_gracia,"+
                "v.mora_tope_porcentaje,v.mora_inicio "+
                "FROM cuota c JOIN prestamo_condicion pc ON pc.id_prestamo=c.id_prestamo "+
                "JOIN plan_financiacion_version v ON v.id_version=pc.id_version "+
                "WHERE c.id_cuota=?";
        String pagos="SELECT DATE(p.fecha_pago) AS fecha,pa.importe "+
                "FROM pago_aplicacion pa JOIN pago p ON p.id_pago=pa.id_pago "+
                "WHERE pa.id_cuota=? AND pa.componente='CUOTA' "+
                "AND p.estado='CONFIRMADO' AND DATE(p.fecha_pago)<=? "+
                "ORDER BY p.fecha_pago,pa.id_aplicacion";
        {
            int prestamo,numero,gracia;LocalDate vence;
            BigDecimal importe,tasa,tope;boolean activa,retro;
            try(PreparedStatement ps=con.prepareStatement(sql)){
                ps.setInt(1,idCuota);
                try(ResultSet rs=ps.executeQuery()){
                    if(!rs.next())throw new SQLException("Cuota sin condiciones de préstamo: "+idCuota);
                    prestamo=rs.getInt(1);numero=rs.getInt(2);vence=rs.getDate(3).toLocalDate();
                    importe=rs.getBigDecimal(4);activa=rs.getBoolean(5);
                    tasa=rs.getBigDecimal(6);gracia=rs.getInt(7);
                    tope=rs.getBigDecimal(8);retro="RETROACTIVA".equals(rs.getString(9));
                }
            }
            List<CalculadoraMoraV2.Abono> abonos=new ArrayList<>();
            try(PreparedStatement ps=con.prepareStatement(pagos)){
                ps.setInt(1,idCuota);ps.setDate(2,Date.valueOf(fechaCorte));
                try(ResultSet rs=ps.executeQuery()){
                    while(rs.next())abonos.add(new CalculadoraMoraV2.Abono(
                        rs.getDate(1).toLocalDate(),rs.getBigDecimal(2)));
                }
            }
            CalculadoraMoraV2.Resultado r=CalculadoraMoraV2.calcular(
                vence,fechaCorte,importe,activa?tasa:BigDecimal.ZERO,gracia,
                activa?tope:BigDecimal.ZERO,retro,abonos);
            return new Vista(idCuota,numero,prestamo,vence,fechaCorte,activa,
                r.saldoCuota,r.moraCalculada,r.diasAtraso,r.diasGravados);
        }
    }
}
