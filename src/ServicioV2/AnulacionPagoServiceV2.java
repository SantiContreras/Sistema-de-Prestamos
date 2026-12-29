
package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AnulacionPagoServiceV2 {

    public void anularPago(long idPago, String motivo)
            throws SQLException {

        AuditoriaOperadorV2.admin();
        if (idPago <= 0) {
            throw new IllegalArgumentException(
                    "ID de pago inválido");
        }

        if (motivo == null || motivo.isBlank()
                || motivo.length() > 400) {
            throw new IllegalArgumentException(
                    "Debe indicar un motivo válido");
        }

        try (Connection con =
                ConexionV2.obtenerConexion()) {

            con.setAutoCommit(false);

            try {

                // 1. Identificar el préstamo del pago.
                int idPrestamo =
                        obtenerIdPrestamoDelPago(con, idPago);

                // 2. Bloquear primero el préstamo.
                bloquearPrestamo(con, idPrestamo);

                // 3. Bloquear y consultar el pago.
                DatosPago pago = obtenerPago(con, idPago);

                if ("ANULADO".equalsIgnoreCase(pago.estado)) {
                    throw new SQLException(
                            "El pago ya fue anulado");
                }

                if (!"CONFIRMADO".equalsIgnoreCase(
                        pago.estado)) {
                    throw new SQLException(
                            "El pago no está confirmado");
                }

                boolean historico="HISTORICO".equalsIgnoreCase(pago.origen);
                if (!"V2".equalsIgnoreCase(pago.origen)&&!historico) {
                    throw new SQLException(
                            "Origen de pago no admitido");
                }

                // No alterar liquidaciones emitidas: exigir una rectificación administrativa.
                try(PreparedStatement ps=con.prepareStatement("SELECT c.id_comision,c.estado,ld.id_liquidacion FROM cobrador_comision_v2 c LEFT JOIN cobrador_liquidacion_detalle_v2 ld ON ld.id_comision=c.id_comision WHERE c.id_pago=? FOR UPDATE")){
                    ps.setLong(1,idPago);try(ResultSet r=ps.executeQuery()){while(r.next())if("PAGADA".equals(r.getString(2))||r.getObject(3)!=null)throw new SQLException("El pago pertenece a una comisión liquidada. Requiere rectificar la liquidación antes de anular; no se modificó nada.");}
                }
                // 4. Obtener las aplicaciones del pago.
                List<Aplicacion> aplicaciones =
                        obtenerAplicaciones(con, idPago);

                List<MovimientoMora> cobrosMora = obtenerCobrosMora(con, idPago);
                if (aplicaciones.isEmpty() && cobrosMora.isEmpty()) {
                    throw new SQLException("El pago no tiene aplicaciones de cuota ni mora");
                }

                // 5. Verificar importes y préstamo.
                BigDecimal totalAplicado = BigDecimal.ZERO;

                for (Aplicacion a : aplicaciones) {

                    if (a.idPrestamo != idPrestamo) {
                        throw new SQLException(
                                "El pago contiene cuotas "
                                + "de otro préstamo");
                    }

                    totalAplicado =
                            totalAplicado.add(a.importe);
                }

                for (MovimientoMora m : cobrosMora) {
                    if (m.idPrestamo != idPrestamo) {
                        throw new SQLException("El pago contiene mora de otro préstamo");
                    }
                    totalAplicado = totalAplicado.add(m.importe);
                }
                if (totalAplicado.compareTo(pago.importe) != 0) {
                    throw new SQLException(
                            "El importe aplicado no coincide "
                            + "con el importe del pago");
                }

                // 6. Revertir cada cuota.
                for (Aplicacion a : aplicaciones) {
                    revertirCuota(con, a);
                }

                // 6b. Registrar reversos de cobros de mora (sin borrar historial).
                for (MovimientoMora m : cobrosMora) {
                    revertirCobroMora(con, idPago, m, motivo);
                }

                // 7. Cambiar el estado del pago.
                String sql = """
                    UPDATE pago
                    SET estado = 'ANULADO',
                        observaciones = ?
                    WHERE id_pago = ?
                      AND estado = 'CONFIRMADO'
                    """;

                try (PreparedStatement ps =
                        con.prepareStatement(sql)) {

                    ps.setString(1, "ANULADO: " + motivo);
                    ps.setLong(2, idPago);

                    if (ps.executeUpdate() != 1) {
                        throw new SQLException(
                                "No se pudo actualizar "
                                + "el estado del pago");
                    }
                }

                // 8. Registrar movimiento de reversión.
                if(!historico)registrarReversion(
                        con,
                        idPrestamo,
                        idPago,
                        pago.importe,
                        motivo);

                // Invalidar la confirmación de la cobranza rápida asociada.
                // CANCELADO es un estado permitido por el esquema V2.
                try (PreparedStatement ps = con.prepareStatement("""
                        UPDATE cobro_operacion_v2
                        SET estado = 'CANCELADO',
                            detalle = 'Pago anulado; consultar movimiento de anulación'
                        WHERE (id_pago = ? OR referencia_operacion = (SELECT referencia_operacion FROM pago WHERE id_pago = ?))
                          AND estado IN ('CONFIRMADO','PENDIENTE','REVISAR')
                        """)) {
                    ps.setLong(1, idPago);
                    ps.setLong(2, idPago);
                    ps.executeUpdate();
                }

                // 9. Recalcular estado tras la anulacion, dentro de la misma transaccion.
                // Una cuota o mora restaurada reabre el credito FINALIZADO.
                new CierreCreditoServiceV2().conciliar(con, idPrestamo, idPago);

                try(PreparedStatement ps=con.prepareStatement("UPDATE cobrador_comision_v2 SET estado='ANULADA' WHERE id_pago=? AND estado='PENDIENTE'")){
                    ps.setLong(1,idPago);ps.executeUpdate();
                }
                AuditoriaOperadorV2.registrar(con,historico?"RECTIFICAR_ABONO_HISTORICO":"ANULAR_PAGO","pago",idPago,motivo);
                // 10. Confirmar todos los cambios.
                con.commit();

                System.out.println(
                        "PAGO ANULADO CORRECTAMENTE");
                System.out.println(
                        "ID PAGO: " + idPago);
                System.out.println(
                        "IMPORTE REVERTIDO: $" + pago.importe);

            } catch (SQLException | RuntimeException e) {

                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // --------------------------------------------------
    // IDENTIFICAR EL PRÉSTAMO DEL PAGO
    // --------------------------------------------------

    private int obtenerIdPrestamoDelPago(
            Connection con, long idPago)
            throws SQLException {

        String sql = """
            SELECT DISTINCT id_prestamo FROM (
                SELECT c.id_prestamo
                FROM pago_aplicacion a JOIN cuota c ON c.id_cuota=a.id_cuota
                WHERE a.id_pago=?
                UNION
                SELECT c.id_prestamo
                FROM mora_movimiento m JOIN cuota c ON c.id_cuota=m.id_cuota
                WHERE m.id_pago=? AND m.tipo='COBRO'
            ) origen
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setLong(1, idPago);
            ps.setLong(2, idPago);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "El pago no tiene cuotas ni mora asociadas");
                }

                int idPrestamo = rs.getInt(1);

                if (rs.next()) {
                    throw new SQLException(
                            "El pago pertenece a varios préstamos");
                }

                return idPrestamo;
            }
        }
    }

    // --------------------------------------------------
    // BLOQUEAR PRÉSTAMO
    // --------------------------------------------------

    private void bloquearPrestamo(
            Connection con, int idPrestamo)
            throws SQLException {

        String sql = """
            SELECT id_prestamo
            FROM prestamo
            WHERE id_prestamo = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Préstamo inexistente");
                }
            }
        }
    }

    // --------------------------------------------------
    // OBTENER PAGO BLOQUEADO
    // --------------------------------------------------

    private DatosPago obtenerPago(
            Connection con, long idPago)
            throws SQLException {

        String sql = """
            SELECT importe, estado, origen
            FROM pago
            WHERE id_pago = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setLong(1, idPago);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Pago inexistente");
                }

                return new DatosPago(
                        rs.getBigDecimal("importe"),
                        rs.getString("estado"),
                        rs.getString("origen"));
            }
        }
    }

    // --------------------------------------------------
    // OBTENER APLICACIONES DEL PAGO
    // --------------------------------------------------

    private List<Aplicacion> obtenerAplicaciones(
            Connection con, long idPago)
            throws SQLException {

        List<Aplicacion> lista = new ArrayList<>();

        String sql = """
            SELECT
                a.id_cuota,
                a.importe,
                c.id_prestamo,
                c.abonado
            FROM pago_aplicacion a
            JOIN cuota c
                ON c.id_cuota = a.id_cuota
            WHERE a.id_pago = ?
            ORDER BY c.id_cuota
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setLong(1, idPago);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    lista.add(new Aplicacion(
                            rs.getInt("id_cuota"),
                            rs.getInt("id_prestamo"),
                            rs.getBigDecimal("importe"),
                            rs.getBigDecimal("abonado")));
                }
            }
        }

        return lista;
    }

    private static final class MovimientoMora {
        final long idMovimiento;
        final int idCuota, idPrestamo;
        final BigDecimal importe;
        MovimientoMora(long idMovimiento, int idCuota, int idPrestamo, BigDecimal importe) {
            this.idMovimiento=idMovimiento; this.idCuota=idCuota;
            this.idPrestamo=idPrestamo; this.importe=importe;
        }
    }

    private List<MovimientoMora> obtenerCobrosMora(Connection con, long idPago)
            throws SQLException {
        List<MovimientoMora> lista=new ArrayList<>();
        String sql="SELECT m.id_movimiento,m.id_cuota,c.id_prestamo,m.importe "
                + "FROM mora_movimiento m JOIN cuota c ON c.id_cuota=m.id_cuota "
                + "WHERE m.id_pago=? AND m.tipo='COBRO' ORDER BY m.id_movimiento FOR UPDATE";
        try (PreparedStatement ps=con.prepareStatement(sql)) {
            ps.setLong(1,idPago);
            try (ResultSet rs=ps.executeQuery()) {
                while(rs.next()) lista.add(new MovimientoMora(rs.getLong(1),
                        rs.getInt(2),rs.getInt(3),rs.getBigDecimal(4)));
            }
        }
        return lista;
    }

    private void revertirCobroMora(Connection con, long idPago,
            MovimientoMora m, String motivo) throws SQLException {
        String sql="INSERT INTO mora_movimiento "
                + "(id_cuota,id_pago,id_movimiento_origen,tipo,importe,fecha_valor,referencia,observaciones) "
                + "VALUES (?,?,?,'REVERSO_COBRO',?,CURRENT_DATE(),?,?)";
        try(PreparedStatement ps=con.prepareStatement(sql)) {
            ps.setInt(1,m.idCuota);
            ps.setLong(2,idPago);
            ps.setLong(3,m.idMovimiento);
            ps.setBigDecimal(4,m.importe);
            ps.setString(5,"MORA-REV-"+m.idMovimiento);
            ps.setString(6,"Anulación de pago: "+motivo);
            ps.executeUpdate();
        }
    }

    // --------------------------------------------------
    // REVERTIR UNA CUOTA
    // --------------------------------------------------

    private void revertirCuota(
            Connection con, Aplicacion a)
            throws SQLException {

        if (a.abonado.compareTo(a.importe) < 0) {
            throw new SQLException(
                    "La cuota " + a.idCuota
                    + " no tiene saldo abonado suficiente");
        }

        BigDecimal nuevoAbonado =
                a.abonado.subtract(a.importe);

        String nuevoEstado =
                nuevoAbonado.signum() == 0
                        ? "PENDIENTE"
                        : "PARCIAL";

        String sql = """
            UPDATE cuota
            SET abonado = abonado - ?,
                saldocuota = saldocuota + ?,
                estado_cuota = ?
            WHERE id_cuota = ?
              AND abonado >= ?
              AND saldocuota + ? <= montocuota
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setBigDecimal(1, a.importe);
            ps.setBigDecimal(2, a.importe);
            ps.setString(3, nuevoEstado);
            ps.setInt(4, a.idCuota);
            ps.setBigDecimal(5, a.importe);
            ps.setBigDecimal(6, a.importe);

            if (ps.executeUpdate() != 1) {
                throw new SQLException(
                        "No se pudo revertir la cuota "
                        + a.idCuota);
            }
        }
    }

    // --------------------------------------------------
    // REGISTRAR MOVIMIENTO FINANCIERO
    // --------------------------------------------------

    private void registrarReversion(
            Connection con,
            int idPrestamo,
            long idPago,
            BigDecimal importe,
            String motivo) throws SQLException {

        String sql = """
            INSERT INTO movimiento_financiero (
                id_prestamo,
                id_pago,
                tipo,
                importe,
                detalle
            )
            VALUES (
                ?, ?, 'ANULACION_PAGO', ?, ?
            )
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);
            ps.setLong(2, idPago);
            ps.setBigDecimal(3, importe);
            ps.setString(4, "Anulación: " + motivo);

            ps.executeUpdate();
        }
    }

    // --------------------------------------------------
    // CLASES INTERNAS
    // --------------------------------------------------

    private static class DatosPago {

        BigDecimal importe;
        String estado;
        String origen;

        DatosPago(
                BigDecimal importe,
                String estado,
                String origen) {

            this.importe = importe;
            this.estado = estado;
            this.origen = origen;
        }
    }

    private static class Aplicacion {

        int idCuota;
        int idPrestamo;
        BigDecimal importe;
        BigDecimal abonado;

        Aplicacion(
                int idCuota,
                int idPrestamo,
                BigDecimal importe,
                BigDecimal abonado) {

            this.idCuota = idCuota;
            this.idPrestamo = idPrestamo;
            this.importe = importe;
            this.abonado = abonado;
        }
    }
}
