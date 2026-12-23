package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Auditoría de SOLO LECTURA para pagos mixtos y sus reversos. */
public final class TestAuditoriaMoraMixtaV2 {
    public static void main(String[] args) throws Exception {
        try (Connection con = ConexionV2.obtenerConexion()) {
            con.setReadOnly(true);
            int errores = 0;
            errores += comprobar(con, "Pagos V2 sin distribución completa", """
                SELECT p.id_pago, p.importe,
                  COALESCE((SELECT SUM(a.importe) FROM pago_aplicacion a WHERE a.id_pago=p.id_pago),0)
                  + COALESCE((SELECT SUM(m.importe) FROM mora_movimiento m
                     WHERE m.id_pago=p.id_pago AND m.tipo='COBRO'),0) AS distribuido
                FROM pago p WHERE p.origen='V2' AND p.estado='CONFIRMADO'
                HAVING ABS(importe-distribuido)>0.01
                """);
            errores += comprobar(con, "Pagos anulados con mora sin reversión completa", """
                SELECT p.id_pago,
                  COALESCE(SUM(CASE WHEN m.tipo='COBRO' THEN m.importe ELSE 0 END),0) AS cobrado,
                  COALESCE(SUM(CASE WHEN m.tipo='REVERSO_COBRO' THEN m.importe ELSE 0 END),0) AS revertido
                FROM pago p JOIN mora_movimiento m ON m.id_pago=p.id_pago
                WHERE p.estado='ANULADO' AND m.tipo IN ('COBRO','REVERSO_COBRO')
                GROUP BY p.id_pago HAVING ABS(cobrado-revertido)>0.01
                """);
            errores += comprobar(con, "Cuotas con saldos inconsistentes", """
                SELECT id_cuota,montocuota,abonado FROM cuota
                WHERE ABS(montocuota-abonado-saldocuota)>0.01
                """);
            if (errores>0) throw new IllegalStateException("Auditoría detectó "+errores+" inconsistencias; NO habilitar producción");
            System.out.println("OK: auditoría de integridad sin inconsistencias detectadas");
        } catch (SQLException ex) {
            System.err.println("No se pudo ejecutar la auditoría en MariaDB: "+ex.getMessage());
            throw ex;
        }
    }
    private static int comprobar(Connection con,String titulo,String sql) throws SQLException {
        int errores=0;
        try(PreparedStatement ps=con.prepareStatement(sql);ResultSet rs=ps.executeQuery()) {
            while(rs.next()) {
                errores++;
                System.err.println("ALERTA ["+titulo+"]: registro "+rs.getObject(1));
            }
        }
        System.out.println(titulo+": "+errores+" hallazgos");
        return errores;
    }
}
