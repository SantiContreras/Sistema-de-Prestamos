package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Cierre de mora por prestamo. Una transaccion por prestamo y bloqueo
 * uniforme prestamo -> cuotas, compatible con las cobranzas V2.
 * No programa ejecucion automatica; debe llamarlo un job controlado.
 */
public final class CierreMoraDiarioV2 {
    private final MoraMixtaServiceV2 mora = new MoraMixtaServiceV2();

    public static final class Resultado {
        public final int idPrestamo, cuotasProcesadas;
        public final BigDecimal moraDevengada;
        Resultado(int idPrestamo, int cuotasProcesadas, BigDecimal moraDevengada) {
            this.idPrestamo=idPrestamo;
            this.cuotasProcesadas=cuotasProcesadas;
            this.moraDevengada=moraDevengada;
        }
    }

    /** Vista previa sin escrituras. */
    public Resultado simularPrestamo(int idPrestamo, LocalDate corte) throws SQLException {
        validar(idPrestamo,corte);
        try (Connection con=ConexionV2.obtenerConexion()) {
            List<Integer> cuotas=cuotas(con,idPrestamo,false);
            BigDecimal total=BigDecimal.ZERO;
            for (int idCuota:cuotas) {
                MoraMixtaServiceV2.Estado e=mora.consultar(con,idCuota,corte);
                total=total.add(e.moraPorDevengar);
            }
            return new Resultado(idPrestamo,cuotas.size(),total);
        }
    }

    /** Registra devengos sin cobrar dinero ni modificar saldos de cuota. */
    public Resultado ejecutarPrestamo(int idPrestamo, LocalDate corte) throws SQLException {
        validar(idPrestamo,corte);
        if (corte.isAfter(LocalDate.now()))
            throw new SQLException("No se permite cierre de mora con fecha futura");
        try (Connection con=ConexionV2.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps=con.prepareStatement(
                        "SELECT id_prestamo FROM prestamo WHERE id_prestamo=? FOR UPDATE")) {
                    ps.setInt(1,idPrestamo);
                    try(ResultSet rs=ps.executeQuery()) {
                        if(!rs.next()) throw new SQLException("Prestamo inexistente: "+idPrestamo);
                    }
                }
                List<Integer> cuotas=cuotas(con,idPrestamo,true);
                BigDecimal total=BigDecimal.ZERO;
                for(int idCuota:cuotas) total=total.add(mora.devengar(con,idCuota,corte));
                con.commit();
                return new Resultado(idPrestamo,cuotas.size(),total);
            } catch(SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private static void validar(int idPrestamo,LocalDate corte) {
        if(idPrestamo<=0 || corte==null) throw new IllegalArgumentException("Prestamo/fecha invalidos");
    }

    private static List<Integer> cuotas(Connection con,int idPrestamo,boolean bloquear)
            throws SQLException {
        // Incluye cuotas pagadas: la mora historica puede seguir pendiente.
        String sql="SELECT c.id_cuota FROM cuota c "
            + "JOIN prestamo_condicion pc ON pc.id_prestamo=c.id_prestamo "
            + "JOIN plan_financiacion_version v ON v.id_version=pc.id_version "
            + "WHERE c.id_prestamo=? AND v.mora_habilitada=1 "
            + "ORDER BY c.id_cuota"+(bloquear?" FOR UPDATE":"");
        List<Integer> ids=new ArrayList<>();
        try(PreparedStatement ps=con.prepareStatement(sql)) {
            ps.setInt(1,idPrestamo);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }
}
