
package ServicioV2;

import Config.ConexionV2;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class CobranzaServiceV2 {


public long cobrarCuota(
        int idCuota,
        BigDecimal importe,
        String referencia) throws SQLException {

    // 1. Validaciones iniciales
    if (idCuota <= 0) {
        throw new IllegalArgumentException(
                "La cuota es inválida");
    }

    if (importe == null
            || importe.signum() <= 0
            || importe.scale() > 2) {
        throw new IllegalArgumentException(
                "El importe debe ser positivo "
                + "y tener máximo dos decimales");
    }

    if (referencia == null
            || referencia.isBlank()
            || referencia.length() > 100) {
        throw new IllegalArgumentException(
                "La referencia es obligatoria "
                + "y admite hasta 100 caracteres");
    }

    // 2. Abrir conexión y transacción
    try (Connection con =
            ConexionV2.obtenerConexion()) {

        con.setAutoCommit(false);

        try {

            // 3. Verificar primero si este pago
            // ya fue registrado anteriormente.
            Long pagoExistente = buscarPagoExistente(
                    con, referencia, idCuota, importe);

            if (pagoExistente != null) {
                con.rollback();
                return pagoExistente;
            }

            // Bloqueo uniforme: primero préstamo, después cuota.
            // Evita invertir el orden frente a cobranza distribuida/anulación.
            int idPrestamo = consultarPrestamoDeCuota(con, idCuota);
            bloquearPrestamo(con, idPrestamo);
            DatosCuota cuota = obtenerCuotaBloqueada(con, idCuota);

            // 5. Verificar el saldo disponible
            if (importe.compareTo(cuota.saldo) > 0) {
                throw new SQLException(
                        "El importe supera el saldo "
                        + "pendiente de la cuota");
            }

            // 6. Registrar el pago
            long idPago = insertarPago(
                    con,
                    cuota.idCliente,
                    importe,
                    referencia);

            // 7. Asociar el pago a la cuota
            insertarAplicacion(
                    con, idPago, idCuota, importe);

            // 8. Actualizar abonado, saldo y estado
            actualizarCuota(
                    con,
                    idCuota,
                    importe,
                    cuota.saldo);

            // 9. Registrar movimiento financiero
            insertarMovimiento(
                    con,
                    cuota.idPrestamo,
                    idPago,
                    importe);

            new CierreCreditoServiceV2().conciliar(con, idPrestamo, idPago);

            // 10. Confirmar toda la operación
            con.commit();

            return idPago;

        } catch (SQLException e) {

            con.rollback();

            // Si otro proceso registró esta misma
            // referencia, recuperamos el pago
            // existente usando otra conexión.
            if (e.getErrorCode() == 1062) {

                try (Connection consulta =
                        ConexionV2.obtenerConexion()) {

                    Long pagoAnterior =
                            buscarPagoExistente(
                                    consulta,
                                    referencia,
                                    idCuota,
                                    importe);

                    if (pagoAnterior != null) {
                        return pagoAnterior;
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


    private int consultarPrestamoDeCuota(Connection con, int idCuota) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id_prestamo FROM cuota WHERE id_cuota = ?")) {
            ps.setInt(1, idCuota);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("La cuota no existe");
                return rs.getInt(1);
            }
        }
    }

    private void bloquearPrestamo(Connection con, int idPrestamo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT estado_prestamo FROM prestamo WHERE id_prestamo = ? FOR UPDATE")) {
            ps.setInt(1, idPrestamo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Préstamo inexistente");
                if (!"VIGENTE".equalsIgnoreCase(rs.getString(1)))
                    throw new SQLException("El préstamo no está vigente");
            }
        }
    }

    private DatosCuota obtenerCuotaBloqueada(
            Connection con, int idCuota)
            throws SQLException {

        String sql = """
            SELECT
                c.id_cuota,
                c.saldocuota,
                c.estado_cuota,
                p.id_prestamo,
                p.id_cliente,
                p.estado_prestamo
            FROM cuota c
            JOIN prestamo p
                ON p.id_prestamo = c.id_prestamo
            WHERE c.id_cuota = ?
            FOR UPDATE
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setInt(1, idCuota);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "La cuota no existe");
                }

                if (!"VIGENTE".equalsIgnoreCase(
                        rs.getString("estado_prestamo"))) {
                    throw new SQLException(
                            "El préstamo no está vigente");
                }

                if ("PAGADA".equalsIgnoreCase(
                        rs.getString("estado_cuota"))) {
                    throw new SQLException(
                            "La cuota ya está pagada");
                }

                DatosCuota cuota = new DatosCuota();

                cuota.idPrestamo =
                        rs.getInt("id_prestamo");
                cuota.idCliente =
                        rs.getInt("id_cliente");
                cuota.saldo =
                        rs.getBigDecimal("saldocuota");

                if (cuota.saldo.signum() <= 0) {
                    throw new SQLException(
                            "La cuota no tiene saldo");
                }

                return cuota;
            }
        }
    }

    private long insertarPago(
            Connection con,
            int idCliente,
            BigDecimal importe,
            String referencia) throws SQLException {

        String sql = """
            INSERT INTO pago (
                id_cliente,
                importe,
                estado,
                referencia_operacion,
                observaciones,
                origen
            )
            VALUES (?, ?, 'CONFIRMADO', ?, ?, 'V2')
            """;

        try (PreparedStatement ps =
                con.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, idCliente);
            ps.setBigDecimal(2, importe);
            ps.setString(3, referencia);
            ps.setString(4,
                    "Cobranza registrada desde Prestamin V2");

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }

        throw new SQLException(
                "No se pudo obtener el ID del pago");
    }

    private void insertarAplicacion(
            Connection con,
            long idPago,
            int idCuota,
            BigDecimal importe) throws SQLException {

        String sql = """
            INSERT INTO pago_aplicacion (
                id_pago,
                id_cuota,
                importe,
                componente
            )
            VALUES (?, ?, ?, 'CUOTA')
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setLong(1, idPago);
            ps.setInt(2, idCuota);
            ps.setBigDecimal(3, importe);

            ps.executeUpdate();
        }
    }

    private void actualizarCuota(
            Connection con,
            int idCuota,
            BigDecimal importe,
            BigDecimal saldoAnterior)
            throws SQLException {

        BigDecimal nuevoSaldo =
                saldoAnterior.subtract(importe);

        String nuevoEstado =
                nuevoSaldo.signum() == 0
                        ? "PAGADA"
                        : "PARCIAL";

        String sql = """
            UPDATE cuota
            SET abonado = abonado + ?,
                saldocuota = saldocuota - ?,
                estado_cuota = ?
            WHERE id_cuota = ?
              AND saldocuota >= ?
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setBigDecimal(1, importe);
            ps.setBigDecimal(2, importe);
            ps.setString(3, nuevoEstado);
            ps.setInt(4, idCuota);
            ps.setBigDecimal(5, importe);

            if (ps.executeUpdate() != 1) {
                throw new SQLException(
                        "No se pudo actualizar la cuota");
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
                id_prestamo,
                id_pago,
                tipo,
                importe,
                detalle
            )
            VALUES (?, ?, 'COBRO_CUOTA', ?, ?)
            """;

        try (PreparedStatement ps =
                con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);
            ps.setLong(2, idPago);
            ps.setBigDecimal(3, importe);
            ps.setString(4,
                    "Cobranza de cuota Prestamin V2");

            ps.executeUpdate();
        }
    }

    private Long buscarPagoExistente(Connection con, String referencia,
            int idCuota, BigDecimal importe) throws SQLException {
        // Una referencia existente nunca debe aceptarse para otra operación,
        // incluso si coincide el importe pero no la cuota o el tipo de movimiento.
        String sql = """
            SELECT p.id_pago, p.importe, p.estado, p.origen,
                   (SELECT COUNT(*) FROM pago_aplicacion a
                    WHERE a.id_pago = p.id_pago) AS aplicaciones,
                   (SELECT COUNT(*) FROM pago_aplicacion a
                    WHERE a.id_pago = p.id_pago AND a.id_cuota = ?
                      AND a.importe = ? AND a.componente = 'CUOTA') AS coincidentes,
                   (SELECT COUNT(*) FROM movimiento_financiero m
                    WHERE m.id_pago = p.id_pago AND m.tipo = 'COBRO_CUOTA'
                      AND m.importe = ?) AS movimientos
            FROM pago p WHERE p.referencia_operacion = ?
            """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCuota);
            ps.setBigDecimal(2, importe);
            ps.setBigDecimal(3, importe);
            ps.setString(4, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                if ("CONFIRMADO".equals(rs.getString("estado"))
                        && "V2".equals(rs.getString("origen"))
                        && rs.getBigDecimal("importe").compareTo(importe) == 0
                        && rs.getInt("aplicaciones") == 1
                        && rs.getInt("coincidentes") == 1
                        && rs.getInt("movimientos") == 1) {
                    return rs.getLong("id_pago");
                }
                throw new SQLException("Referencia ya utilizada por otra operación o pago anulado");
            }
        }
    }

    private static class DatosCuota {
        int idPrestamo;
        int idCliente;
        BigDecimal saldo;
    }
}
