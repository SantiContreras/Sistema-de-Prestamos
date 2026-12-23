
package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ConsultaCuotasV2 {

    public List<CuotaDetalle> obtenerCuotas(int idPrestamo)
            throws SQLException {

        if (idPrestamo <= 0) {
            throw new IllegalArgumentException(
                    "El número de préstamo debe ser positivo.");
        }

        String sql = """
            SELECT
                id_cuota,
                numero_cuota,
                fechapago,
                montocuota,
                abonado,
                saldocuota,
                estado_cuota
            FROM cuota
            WHERE id_prestamo = ?
            ORDER BY numero_cuota
            """;

        List<CuotaDetalle> resultado = new ArrayList<>();

        try (Connection con = ConexionV2.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idPrestamo);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    Date fecha = rs.getDate("fechapago");

                    resultado.add(new CuotaDetalle(
                            rs.getInt("id_cuota"),
                            rs.getInt("numero_cuota"),
                            fecha == null
                                    ? null
                                    : fecha.toLocalDate(),
                            rs.getBigDecimal("montocuota"),
                            rs.getBigDecimal("abonado"),
                            rs.getBigDecimal("saldocuota"),
                            rs.getString("estado_cuota")
                    ));
                }
            }
        }

        return resultado;
    }

    public static class CuotaDetalle {

        public final int idCuota;
        public final int numero;
        public final LocalDate vencimiento;
        public final BigDecimal importe;
        public final BigDecimal abonado;
        public final BigDecimal saldo;
        public final String estado;

        public CuotaDetalle(
                int idCuota,
                int numero,
                LocalDate vencimiento,
                BigDecimal importe,
                BigDecimal abonado,
                BigDecimal saldo,
                String estado) {

            this.idCuota = idCuota;
            this.numero = numero;
            this.vencimiento = vencimiento;
            this.importe = importe;
            this.abonado = abonado;
            this.saldo = saldo;
            this.estado = estado;
        }
    }
}
