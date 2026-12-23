package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HistorialFinancieroServiceV2 {

    public ResumenPrestamo obtenerResumen(int idPrestamo)
            throws SQLException {

        String sql = """
            SELECT
                p.id_prestamo,
                CONCAT(c.nombre, ' ', c.apellido) AS cliente,
                p.monto AS capital,
                p.totalpagar AS total_pactado,
                COALESCE(SUM(q.abonado), 0) AS cobrado,
                COALESCE(SUM(q.saldocuota), 0) AS pendiente,
                SUM(CASE WHEN q.estado_cuota = 'PAGADA'
                    THEN 1 ELSE 0 END) AS pagadas,
                SUM(CASE WHEN q.estado_cuota = 'PARCIAL'
                    THEN 1 ELSE 0 END) AS parciales
            FROM prestamo p
            JOIN cliente c ON c.id_cliente = p.id_cliente
            JOIN cuota q ON q.id_prestamo = p.id_prestamo
            WHERE p.id_prestamo = ?
            GROUP BY
                p.id_prestamo, c.nombre, c.apellido,
                p.monto, p.totalpagar
            """;

        try (Connection con = ConexionV2.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "No se encontró el resumen del préstamo "
                            + idPrestamo);
                }

                return new ResumenPrestamo(
                        rs.getInt("id_prestamo"),
                        rs.getString("cliente"),
                        rs.getBigDecimal("capital"),
                        rs.getBigDecimal("total_pactado"),
                        rs.getBigDecimal("cobrado"),
                        rs.getBigDecimal("pendiente"),
                        rs.getInt("pagadas"),
                        rs.getInt("parciales"));
            }
        }
    }

    public List<Movimiento> obtenerMovimientos(int idPrestamo)
            throws SQLException {

        String sql = """
            SELECT
                m.id_movimiento,
                m.fecha,
                m.tipo,
                m.id_pago,
                p.estado AS estado_pago,
                m.importe,
                CASE
                    WHEN m.tipo = 'DESEMBOLSO'
                        THEN -m.importe
                    WHEN m.tipo IN (
                        'COBRO_CUOTA', 'COBRO_DISTRIBUIDO')
                        THEN m.importe
                    WHEN m.tipo = 'ANULACION_PAGO'
                        THEN -m.importe
                    ELSE 0
                END AS flujo_caja
            FROM movimiento_financiero m
            LEFT JOIN pago p ON p.id_pago = m.id_pago
            WHERE m.id_prestamo = ?
            ORDER BY m.fecha, m.id_movimiento
            """;

        List<Movimiento> movimientos = new ArrayList<>();

        try (Connection con = ConexionV2.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Timestamp fecha = rs.getTimestamp("fecha");

                    long valorIdPago = rs.getLong("id_pago");
                    Long idPago = rs.wasNull() ? null : valorIdPago;
                    movimientos.add(new Movimiento(
                            rs.getLong("id_movimiento"),
                            fecha == null
                                    ? null : fecha.toLocalDateTime(),
                            rs.getString("tipo"),
                           idPago,
                            rs.getString("estado_pago"),
                            rs.getBigDecimal("importe"),
                            rs.getBigDecimal("flujo_caja")));
                }
            }
        }

        return movimientos;
    }

    public static class ResumenPrestamo {

        public final int idPrestamo;
        public final String cliente;
        public final BigDecimal capital;
        public final BigDecimal totalPactado;
        public final BigDecimal totalCobrado;
        public final BigDecimal saldoPendiente;
        public final int cuotasPagadas;
        public final int cuotasParciales;

        public ResumenPrestamo(
                int idPrestamo,
                String cliente,
                BigDecimal capital,
                BigDecimal totalPactado,
                BigDecimal totalCobrado,
                BigDecimal saldoPendiente,
                int cuotasPagadas,
                int cuotasParciales) {

            this.idPrestamo = idPrestamo;
            this.cliente = cliente;
            this.capital = capital;
            this.totalPactado = totalPactado;
            this.totalCobrado = totalCobrado;
            this.saldoPendiente = saldoPendiente;
            this.cuotasPagadas = cuotasPagadas;
            this.cuotasParciales = cuotasParciales;
        }
    }

    public static class Movimiento {

        public final long idMovimiento;
        public final LocalDateTime fecha;
        public final String tipo;
        public final Long idPago;
        public final String estadoPago;
        public final BigDecimal importe;
        public final BigDecimal flujoCaja;

        public Movimiento(
                long idMovimiento,
                LocalDateTime fecha,
                String tipo,
                Long idPago,
                String estadoPago,
                BigDecimal importe,
                BigDecimal flujoCaja) {

            this.idMovimiento = idMovimiento;
            this.fecha = fecha;
            this.tipo = tipo;
            this.idPago = idPago;
            this.estadoPago = estadoPago;
            this.importe = importe;
            this.flujoCaja = flujoCaja;
        }
    }
}
