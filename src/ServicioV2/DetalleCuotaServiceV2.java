
package ServicioV2;

import Config.ConexionV2;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DetalleCuotaServiceV2 {

    public DetalleCuota obtenerDetalle(int idCuota)
            throws SQLException {

        if (idCuota <= 0) {
            throw new IllegalArgumentException(
                    "El ID de cuota debe ser positivo.");
        }

        String sqlCuota = """
            SELECT
                c.id_cuota,
                c.id_prestamo,
                c.numero_cuota,
                c.fechapago,
                c.montocuota,
                c.abonado,
                c.saldocuota,
                c.estado_cuota
            FROM cuota c
            WHERE c.id_cuota = ?
            """;

        String sqlPagos = """
            SELECT p.id_pago, p.fecha_pago, p.referencia_operacion,
                   p.estado, p.importe AS importe_pago,
                   t.importe AS importe_aplicado, t.componente
            FROM (
                SELECT a.id_pago, a.id_cuota, a.importe, 'CUOTA' AS componente
                FROM pago_aplicacion a
                UNION ALL
                SELECT m.id_pago, m.id_cuota, m.importe, 'MORA' AS componente
                FROM mora_movimiento m
                WHERE m.tipo='COBRO' AND m.id_pago IS NOT NULL
            ) t
            JOIN pago p ON p.id_pago=t.id_pago
            WHERE t.id_cuota=?
            ORDER BY p.fecha_pago, p.id_pago, t.componente
            """;

        try (Connection con = ConexionV2.obtenerConexion()) {

            // Una misma instantánea para cuota y aplicaciones.
            con.setReadOnly(true);
            con.setAutoCommit(false);

            try {

                DetalleCuota detalle;

                try (PreparedStatement ps =
                        con.prepareStatement(sqlCuota)) {

                    ps.setInt(1, idCuota);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "No existe la cuota ID "
                                    + idCuota);
                        }

                        Date fecha = rs.getDate("fechapago");

                        detalle = new DetalleCuota(
                                rs.getInt("id_cuota"),
                                rs.getInt("id_prestamo"),
                                rs.getInt("numero_cuota"),
                                fecha == null
                                    ? null : fecha.toLocalDate(),
                                rs.getBigDecimal("montocuota"),
                                rs.getBigDecimal("abonado"),
                                rs.getBigDecimal("saldocuota"),
                                rs.getString("estado_cuota")
                        );
                    }
                }

                try (PreparedStatement ps =
                        con.prepareStatement(sqlPagos)) {

                    ps.setInt(1, idCuota);

                    try (ResultSet rs = ps.executeQuery()) {

                        while (rs.next()) {

                            Timestamp fecha =
                                    rs.getTimestamp("fecha_pago");

                            detalle.pagos.add(
                                    new PagoAplicado(
                                            rs.getLong("id_pago"),
                                            fecha == null
                                                ? null
                                                : fecha.toLocalDateTime(),
                                            rs.getString(
                                                    "referencia_operacion"),
                                            rs.getString("estado"),
                                            rs.getBigDecimal(
                                                    "importe_pago"),
                                            rs.getBigDecimal(
                                                    "importe_aplicado"),
                                            rs.getString("componente")
                                    )
                            );
                        }
                    }
                }

                con.commit();
                return detalle;

            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public static class DetalleCuota {

        public final int idCuota;
        public final int idPrestamo;
        public final int numero;
        public final LocalDate vencimiento;
        public final BigDecimal importe;
        public final BigDecimal abonado;
        public final BigDecimal saldo;
        public final String estado;

        public final List<PagoAplicado> pagos =
                new ArrayList<>();

        public DetalleCuota(
                int idCuota,
                int idPrestamo,
                int numero,
                LocalDate vencimiento,
                BigDecimal importe,
                BigDecimal abonado,
                BigDecimal saldo,
                String estado) {

            this.idCuota = idCuota;
            this.idPrestamo = idPrestamo;
            this.numero = numero;
            this.vencimiento = vencimiento;
            this.importe = importe;
            this.abonado = abonado;
            this.saldo = saldo;
            this.estado = estado;
        }

        public BigDecimal totalPagosConfirmados() {

            BigDecimal total = BigDecimal.ZERO;

            for (PagoAplicado pago : pagos) {

                if ("CONFIRMADO".equalsIgnoreCase(
                        pago.estado)) {

                    total = total.add(pago.importeAplicado);
                }
            }

            return total;
        }
    }

    public static class PagoAplicado {

        public final long idPago;
        public final LocalDateTime fecha;
        public final String referencia;
        public final String estado;
        public final BigDecimal importePago;
        public final BigDecimal importeAplicado;
        public final String componente;

        public PagoAplicado(
                long idPago,
                LocalDateTime fecha,
                String referencia,
                String estado,
                BigDecimal importePago,
                BigDecimal importeAplicado,
                String componente) {

            this.idPago = idPago;
            this.fecha = fecha;
            this.referencia = referencia;
            this.estado = estado;
            this.importePago = importePago;
            this.importeAplicado = importeAplicado;
            this.componente = componente;
        }
    }
}
