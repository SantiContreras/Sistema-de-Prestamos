
package ServicioV2;

import Config.ConexionV2;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VerificacionCobroServiceV2 {

    public enum EstadoVerificacion {
        CONFIRMADO,
        ANULADO,
        NO_ENCONTRADO,
        INCONSISTENTE
    }

    public static class ResultadoVerificacion {

        private final EstadoVerificacion estado;
        private final long idPago;
        private final int idCuota;
        private final BigDecimal importe;
        private final String referencia;
        private final String detalle;

        public ResultadoVerificacion(
                EstadoVerificacion estado,
                long idPago,
                int idCuota,
                BigDecimal importe,
                String referencia,
                String detalle) {

            this.estado = estado;
            this.idPago = idPago;
            this.idCuota = idCuota;
            this.importe = importe;
            this.referencia = referencia;
            this.detalle = detalle;
        }

        public EstadoVerificacion getEstado() {
            return estado;
        }

        public long getIdPago() {
            return idPago;
        }

        public int getIdCuota() {
            return idCuota;
        }

        public BigDecimal getImporte() {
            return importe;
        }

        public String getReferencia() {
            return referencia;
        }

        public String getDetalle() {
            return detalle;
        }
    }

    public ResultadoVerificacion verificar(
            String referencia,
            int idCuotaEsperada,
            BigDecimal importeEsperado)
            throws SQLException {

        if (referencia == null
                || referencia.isBlank()) {
            throw new IllegalArgumentException(
                    "La referencia es obligatoria.");
        }

        if (idCuotaEsperada <= 0) {
            throw new IllegalArgumentException(
                    "La cuota no es válida.");
        }

        if (importeEsperado == null
                || importeEsperado.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El importe no es válido.");
        }

        String sql = """
            SELECT p.id_pago,p.estado,p.origen,p.importe AS importe_pago,
              COALESCE((SELECT SUM(a.importe) FROM pago_aplicacion a WHERE a.id_pago=p.id_pago AND a.id_cuota=? AND a.componente='CUOTA'),0) AS cuota_aplicada,
              COALESCE((SELECT SUM(m.importe) FROM mora_movimiento m WHERE m.id_pago=p.id_pago AND m.id_cuota=? AND m.tipo='COBRO'),0) AS mora_aplicada,
              (SELECT COUNT(*) FROM pago_aplicacion a WHERE a.id_pago=p.id_pago AND a.id_cuota<>?) AS cuotas_ajenas,
              (SELECT COUNT(*) FROM mora_movimiento m WHERE m.id_pago=p.id_pago AND m.tipo='COBRO' AND m.id_cuota<>?) AS moras_ajenas,
              (SELECT COUNT(*) FROM movimiento_financiero mf WHERE mf.id_pago=p.id_pago AND mf.tipo IN ('COBRO_CUOTA','COBRO_DISTRIBUIDO')) AS movimientos,
              COALESCE((SELECT SUM(mf.importe) FROM movimiento_financiero mf WHERE mf.id_pago=p.id_pago AND mf.tipo IN ('COBRO_CUOTA','COBRO_DISTRIBUIDO')),0) AS importe_movimientos
            FROM pago p WHERE p.referencia_operacion=?
            """;

        if(referencia.startsWith("V2-RAPIDA-DISTR-")){
            // El ancla conserva el préstamo incluso si la cuota fue pagada antes.
            sql=sql.replace("a.id_cuota=?","a.id_cuota IN (SELECT id_cuota FROM cuota WHERE id_prestamo=(SELECT id_prestamo FROM cuota WHERE id_cuota=?))")
                .replace("m.id_cuota=?","m.id_cuota IN (SELECT id_cuota FROM cuota WHERE id_prestamo=(SELECT id_prestamo FROM cuota WHERE id_cuota=?))")
                .replace("a.id_cuota<>?","a.id_cuota NOT IN (SELECT id_cuota FROM cuota WHERE id_prestamo=(SELECT id_prestamo FROM cuota WHERE id_cuota=?))")
                .replace("m.id_cuota<>?","m.id_cuota NOT IN (SELECT id_cuota FROM cuota WHERE id_prestamo=(SELECT id_prestamo FROM cuota WHERE id_cuota=?))");
        }
        try (Connection con =
                    ConexionV2.obtenerConexion();
             PreparedStatement ps =
                    con.prepareStatement(sql)) {

            ps.setInt(1,idCuotaEsperada);
            ps.setInt(2,idCuotaEsperada);
            ps.setInt(3,idCuotaEsperada);
            ps.setInt(4,idCuotaEsperada);
            ps.setString(5, referencia);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    return new ResultadoVerificacion(
                            EstadoVerificacion.NO_ENCONTRADO,
                            0,
                            idCuotaEsperada,
                            importeEsperado,
                            referencia,
                            "No existe un pago con esta referencia.");
                }

                long idPago = rs.getLong("id_pago");

                String estadoPago =
                        rs.getString("estado");

                String origen =
                        rs.getString("origen");

                BigDecimal importePago =
                        rs.getBigDecimal("importe_pago");

                int idCuota = idCuotaEsperada;
                BigDecimal cuotaAplicada = rs.getBigDecimal("cuota_aplicada");
                BigDecimal moraAplicada = rs.getBigDecimal("mora_aplicada");
                boolean coincide = "V2".equalsIgnoreCase(origen)
                        && importePago != null && importePago.compareTo(importeEsperado)==0
                        && cuotaAplicada.add(moraAplicada).compareTo(importeEsperado)==0
                        && rs.getInt("cuotas_ajenas")==0 && rs.getInt("moras_ajenas")==0
                        && rs.getInt("movimientos")==1
                        && rs.getBigDecimal("importe_movimientos").compareTo(importeEsperado)==0;
                if (!coincide || rs.next()) {
                    return new ResultadoVerificacion(EstadoVerificacion.INCONSISTENTE,
                        idPago,idCuota,importePago,referencia,
                        "La referencia existe pero sus aplicaciones no coinciden con el cobro. Requiere revision.");
                }

                if ("CONFIRMADO".equalsIgnoreCase(
                        estadoPago)) {

                    return new ResultadoVerificacion(
                            EstadoVerificacion.CONFIRMADO,
                            idPago,
                            idCuota,
                            importePago,
                            referencia,
                            "El cobro está confirmado "
                            + "en MariaDB.");
                }

                if ("ANULADO".equalsIgnoreCase(
                        estadoPago)) {

                    return new ResultadoVerificacion(
                            EstadoVerificacion.ANULADO,
                            idPago,
                            idCuota,
                            importePago,
                            referencia,
                            "El pago fue anulado. "
                            + "No debe recuperarse como cobro activo.");
                }

                return new ResultadoVerificacion(
                        EstadoVerificacion.INCONSISTENTE,
                        idPago,
                        idCuota,
                        importePago,
                        referencia,
                        "Estado de pago no reconocido: "
                        + estadoPago);
            }
        }
    }
}
