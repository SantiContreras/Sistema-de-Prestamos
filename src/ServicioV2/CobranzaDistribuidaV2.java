package ServicioV2;

import Config.ConexionV2;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CobranzaDistribuidaV2 {

    public long cobrar(int idPrestamo, BigDecimal importe, String referencia) throws SQLException {

        if (idPrestamo <= 0) {
            throw new IllegalArgumentException(
                    "Préstamo inválido");
        }

        if (importe == null
                || importe.signum() <= 0
                || importe.scale() > 2) {
            throw new IllegalArgumentException(
                    "Importe inválido");
        }

        if (referencia == null
                || referencia.isBlank()
                || referencia.length() > 100) {
            throw new IllegalArgumentException(
                    "Referencia inválida");
        }

        try (Connection con
                = ConexionV2.obtenerConexion()) {

            con.setAutoCommit(false);

            try {
                // Bloquear el préstamo para coordinar
                // cobranzas distribuidas concurrentes.
                int idCliente
                        = bloquearPrestamo(con, idPrestamo);

                // Comprobar una referencia ya utilizada.
                Long anterior = buscarReferencia(
                        con, referencia,
                        idCliente, idPrestamo, importe);

                if (anterior != null) {
                    con.rollback();
                    return anterior;
                }

                List<CuotaPendiente> cuotas
                        = obtenerCuotas(con, idPrestamo);

                BigDecimal deuda = BigDecimal.ZERO;

                for (CuotaPendiente c : cuotas) {
                    deuda = deuda.add(c.saldo);
                }

                if (importe.compareTo(deuda) > 0) {
                    throw new SQLException(
                            "El cobro supera la deuda. "
                            + "Deuda: $" + deuda);
                }

                // Preparar distribución sin modificar
                // todavía ningún registro.
                List<Aplicacion> aplicaciones
                        = new ArrayList<>();

                BigDecimal restante = importe;

                for (CuotaPendiente cuota : cuotas) {

                    if (restante.signum() == 0) {
                        break;
                    }

                    BigDecimal aplicar
                            = restante.min(cuota.saldo);

                    aplicaciones.add(new Aplicacion(
                            cuota.idCuota,
                            aplicar,
                            cuota.saldo));

                    restante = restante.subtract(aplicar);
                }

                if (restante.signum() != 0) {
                    throw new SQLException(
                            "No se pudo distribuir el cobro");
                }

                long idPago = insertarPago(
                        con, idCliente,
                        importe, referencia);

                for (Aplicacion a : aplicaciones) {
                    insertarAplicacion(con, idPago, a);
                    actualizarCuota(con, a);
                }

                insertarMovimiento(
                        con, idPrestamo, idPago, importe);

                new CierreCreditoServiceV2().conciliar(con, idPrestamo, idPago);
                con.commit();

                return idPago;

            } catch (SQLException e) {

                con.rollback();

                // Si dos procesos intentaron registrar
                // la misma referencia, recuperar el
                // pago confirmado cuando coincidan
                // cliente e importe.
                if (e.getErrorCode() == 1062) {
                    try (Connection consulta
                            = ConexionV2.obtenerConexion()) {

                        int cliente
                                = consultarCliente(
                                        consulta, idPrestamo);

                        Long anterior = buscarReferencia(
                                consulta, referencia,
                                cliente, idPrestamo, importe);

                        if (anterior != null) {
                            return anterior;
                        }
                    }
                }

                throw e;

            } catch (RuntimeException e) {
                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private int bloquearPrestamo(Connection con, int idPrestamo) throws SQLException {

        String sql = """
            SELECT id_cliente, estado_prestamo
            FROM prestamo
            WHERE id_prestamo = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Préstamo inexistente");
                }

                if (!"VIGENTE".equalsIgnoreCase(
                        rs.getString("estado_prestamo"))) {
                    throw new SQLException(
                            "El préstamo no está vigente");
                }

                return rs.getInt("id_cliente");
            }
        }
    }

    private int consultarCliente(
            Connection con, int idPrestamo)
            throws SQLException {

        String sql = """
            SELECT id_cliente
            FROM prestamo
            WHERE id_prestamo = ?
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "Préstamo inexistente");
                }
                return rs.getInt(1);
            }
        }
    }

    private Long buscarReferencia(
            Connection con,
            String referencia,
            int idCliente,
            int idPrestamo,
            BigDecimal importe) throws SQLException {

        String sql = """
            SELECT
                p.id_pago,
                p.id_cliente,
                p.importe,
                p.estado,
                p.origen,
                COUNT(DISTINCT m.id_movimiento)
                    AS movimientos
            FROM pago p
            LEFT JOIN movimiento_financiero m
                ON m.id_pago = p.id_pago
                AND m.tipo = 'COBRO_DISTRIBUIDO'
                AND m.id_prestamo = ?
            WHERE p.referencia_operacion = ?
            GROUP BY
                p.id_pago,
                p.id_cliente,
                p.importe,
                p.estado,
                p.origen
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);
            ps.setString(2, referencia);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                boolean coincide
                        = rs.getInt("id_cliente") == idCliente
                        && rs.getBigDecimal("importe")
                                .compareTo(importe) == 0
                        && "CONFIRMADO".equals(
                                rs.getString("estado"))
                        && "V2".equals(
                                rs.getString("origen"))
                        && rs.getInt("movimientos") == 1;

                if (!coincide) {
                    throw new SQLException(
                            "Referencia ya utilizada "
                            + "por otra operación");
                }

                return rs.getLong("id_pago");
            }
        }
    }

    private List<CuotaPendiente> obtenerCuotas(
            Connection con, int idPrestamo)
            throws SQLException {

        List<CuotaPendiente> cuotas
                = new ArrayList<>();

        String sql = """
            SELECT id_cuota, saldocuota
            FROM cuota
            WHERE id_prestamo = ?
            ORDER BY numero_cuota
            FOR UPDATE
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    BigDecimal saldo
                            = rs.getBigDecimal("saldocuota");

                    if (saldo.signum() > 0) {
                        cuotas.add(new CuotaPendiente(
                                rs.getInt("id_cuota"),
                                saldo));
                    }
                }
            }
        }

        return cuotas;
    }

    private long insertarPago(
            Connection con,
            int idCliente,
            BigDecimal importe,
            String referencia) throws SQLException {

        String sql = """
            INSERT INTO pago (
                id_cliente, importe, estado,
                referencia_operacion,
                observaciones, origen
            )
            VALUES (
                ?, ?, 'CONFIRMADO', ?,
                'Cobranza distribuida Prestamin V2',
                'V2'
            )
            """;

        try (PreparedStatement ps
                = con.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, idCliente);
            ps.setBigDecimal(2, importe);
            ps.setString(3, referencia);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }

        throw new SQLException(
                "No se obtuvo el ID del pago");
    }

    private void insertarAplicacion(
            Connection con,
            long idPago,
            Aplicacion a) throws SQLException {

        String sql = """
            INSERT INTO pago_aplicacion (
                id_pago, id_cuota,
                importe, componente
            )
            VALUES (?, ?, ?, 'CUOTA')
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setLong(1, idPago);
            ps.setInt(2, a.idCuota);
            ps.setBigDecimal(3, a.importe);
            ps.executeUpdate();
        }
    }

    private void actualizarCuota(
            Connection con, Aplicacion a)
            throws SQLException {

        BigDecimal nuevoSaldo
                = a.saldoAnterior.subtract(a.importe);

        String estado = nuevoSaldo.signum() == 0
                ? "PAGADA" : "PARCIAL";

        String sql = """
            UPDATE cuota
            SET abonado = abonado + ?,
                saldocuota = saldocuota - ?,
                estado_cuota = ?
            WHERE id_cuota = ?
              AND saldocuota = ?
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setBigDecimal(1, a.importe);
            ps.setBigDecimal(2, a.importe);
            ps.setString(3, estado);
            ps.setInt(4, a.idCuota);
            ps.setBigDecimal(5, a.saldoAnterior);

            if (ps.executeUpdate() != 1) {
                throw new SQLException(
                        "No se pudo actualizar cuota "
                        + a.idCuota);
            }
        }
    }

    private void insertarMovimiento(
            Connection con,
            int idPrestamo,
            long idPago,
            BigDecimal importe) throws SQLException {

        String sql = """
            INSERT INTO movimiento_financiero (
                id_prestamo, id_pago,
                tipo, importe, detalle
            )
            VALUES (
                ?, ?, 'COBRO_DISTRIBUIDO',
                ?, 'Cobro aplicado a varias cuotas'
            )
            """;

        try (PreparedStatement ps
                = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);
            ps.setLong(2, idPago);
            ps.setBigDecimal(3, importe);
            ps.executeUpdate();
        }
    }

    private static class CuotaPendiente {

        int idCuota;
        BigDecimal saldo;

        CuotaPendiente(int idCuota, BigDecimal saldo) {
            this.idCuota = idCuota;
            this.saldo = saldo;
        }
    }

    private static class Aplicacion {

        int idCuota;
        BigDecimal importe;
        BigDecimal saldoAnterior;

        Aplicacion(
                int idCuota,
                BigDecimal importe,
                BigDecimal saldoAnterior) {

            this.idCuota = idCuota;
            this.importe = importe;
            this.saldoAnterior = saldoAnterior;
        }
    }
}
