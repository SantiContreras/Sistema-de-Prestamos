
package ServicioV2;

import Config.ConexionV2;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CobroOperacionServiceV2 {

    public static class Operacion {

        private final long idOperacion;
        private final String referencia;
        private final int idCuota;
        private final BigDecimal importe;
        private final String estado;
        private final Long idPago;
        private final String detalle;

        public Operacion(
                long idOperacion,
                String referencia,
                int idCuota,
                BigDecimal importe,
                String estado,
                Long idPago,
                String detalle) {

            this.idOperacion = idOperacion;
            this.referencia = referencia;
            this.idCuota = idCuota;
            this.importe = importe;
            this.estado = estado;
            this.idPago = idPago;
            this.detalle = detalle;
        }

        public long getIdOperacion() {
            return idOperacion;
        }

        public String getReferencia() {
            return referencia;
        }

        public int getIdCuota() {
            return idCuota;
        }

        public BigDecimal getImporte() {
            return importe;
        }

        public String getEstado() {
            return estado;
        }

        public Long getIdPago() {
            return idPago;
        }

        public String getDetalle() {
            return detalle;
        }
    }

    // ==========================================
    // 1. REGISTRAR OPERACIÓN PENDIENTE
    // ==========================================

    public long registrarPendiente(
            int idCuota,
            BigDecimal importe,
            String referencia) throws SQLException {

        if (idCuota <= 0) {
            throw new IllegalArgumentException(
                    "La cuota no es válida.");
        }

        if (importe == null
                || importe.signum() <= 0
                || importe.scale() > 2) {
            throw new IllegalArgumentException(
                    "El importe no es válido.");
        }

        if (referencia == null
                || referencia.isBlank()
                || referencia.length() > 100) {
            throw new IllegalArgumentException(
                    "La referencia no es válida.");
        }

        String sql = """
            INSERT INTO cobro_operacion_v2 (
                referencia_operacion,
                id_cuota,
                importe,
                estado,
                detalle
            )
            VALUES (?, ?, ?, 'PENDIENTE', ?)
            """;

        try (Connection con =
                    ConexionV2.obtenerConexion();
             PreparedStatement ps =
                    con.prepareStatement(
                            sql,
                            Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, referencia);
            ps.setInt(2, idCuota);
            ps.setBigDecimal(3, importe);
            ps.setString(4,
                    "Operación registrada antes del cobro.");

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

            throw new SQLException(
                    "No se obtuvo el ID de la operación.");
        }
    }

    // ==========================================
    // 2. BUSCAR OPERACIÓN POR REFERENCIA
    // ==========================================

    public Operacion buscarPorReferencia(
            String referencia) throws SQLException {

        String sql = """
            SELECT
                id_operacion,
                referencia_operacion,
                id_cuota,
                importe,
                estado,
                id_pago,
                detalle
            FROM cobro_operacion_v2
            WHERE referencia_operacion = ?
            """;

        try (Connection con =
                    ConexionV2.obtenerConexion();
             PreparedStatement ps =
                    con.prepareStatement(sql)) {

            ps.setString(1, referencia);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapearOperacion(rs);
                }
            }
        }

        return null;
    }

    // ==========================================
    // 3. LISTAR OPERACIONES SIN RESOLVER
    // ==========================================

    public List<Operacion> listarSinResolver()
            throws SQLException {

        List<Operacion> lista = new ArrayList<>();

        String sql = """
            SELECT
                id_operacion,
                referencia_operacion,
                id_cuota,
                importe,
                estado,
                id_pago,
                detalle
            FROM cobro_operacion_v2
            WHERE estado IN ('PENDIENTE', 'REVISAR')
            ORDER BY fecha_creacion ASC, id_operacion ASC
            """;

        try (Connection con =
                    ConexionV2.obtenerConexion();
             PreparedStatement ps =
                    con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearOperacion(rs));
            }
        }

        return lista;
    }

    // ==========================================
    // 4. VERIFICAR Y SINCRONIZAR RESULTADO
    // ==========================================

    public Operacion verificarYActualizar(
            String referencia) throws SQLException {

        Operacion operacion =
                buscarPorReferencia(referencia);

        if (operacion == null) {
            throw new SQLException(
                    "No existe una operación con esa referencia.");
        }

        if ("CANCELADO".equals(operacion.getEstado())) {
            throw new SQLException(
                    "La operación está cancelada. "
                    + "Requiere revisión antes de continuar.");
        }

        VerificacionCobroServiceV2 verificador =
                new VerificacionCobroServiceV2();

        VerificacionCobroServiceV2.ResultadoVerificacion
                resultado = verificador.verificar(
                        operacion.getReferencia(),
                        operacion.getIdCuota(),
                        operacion.getImporte());

        String nuevoEstado;
        Long idPago = null;
        String detalle;

        switch (resultado.getEstado()) {

            case CONFIRMADO:
                nuevoEstado = "CONFIRMADO";
                idPago = resultado.getIdPago();
                detalle = "Pago confirmado y verificado.";
                break;

            case ANULADO:
                nuevoEstado = "REVISAR";
                idPago = resultado.getIdPago();
                detalle = "El pago existe, pero fue anulado.";
                break;

            case NO_ENCONTRADO:
                nuevoEstado = "REVISAR";
                detalle = "No se encontró el pago. "
                        + "No volver a cobrar automáticamente.";
                break;

            default:
                nuevoEstado = "REVISAR";
                idPago = resultado.getIdPago() > 0
                        ? resultado.getIdPago()
                        : null;
                detalle = "Inconsistencia detectada. "
                        + resultado.getDetalle();
                break;
        }

        String sql = """
            UPDATE cobro_operacion_v2
            SET estado = ?,
                id_pago = ?,
                detalle = ?
            WHERE id_operacion = ?
              AND estado IN (
                  'PENDIENTE',
                  'REVISAR',
                  'CONFIRMADO'
              )
            """;

        try (Connection con =
                    ConexionV2.obtenerConexion();
             PreparedStatement ps =
                    con.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);

            if (idPago == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, idPago);
            }

            ps.setString(3, detalle);
            ps.setLong(4, operacion.getIdOperacion());

            if (ps.executeUpdate() != 1) {
                throw new SQLException(
                        "La operación cambió de estado "
                        + "durante la verificación.");
            }
        }

        return buscarPorReferencia(referencia);
    }

    /** Liberación explícita sólo si el pago no existe; el motor de cobro bloquea esta misma fila. */
    public void descartarSinPago(String referencia,String motivo)throws SQLException{
        AuditoriaOperadorV2.admin();
        if(referencia==null||motivo==null||motivo.trim().length()<15||motivo.length()>400)throw new IllegalArgumentException("Motivo de 15 a 400 caracteres.");
        try(Connection c=ConexionV2.obtenerConexion()){
            c.setAutoCommit(false);
            try{
                long id;try(PreparedStatement ps=c.prepareStatement("SELECT id_operacion,estado FROM cobro_operacion_v2 WHERE referencia_operacion=? FOR UPDATE")){
                    ps.setString(1,referencia);try(ResultSet r=ps.executeQuery()){if(!r.next()||!("PENDIENTE".equals(r.getString(2))||"REVISAR".equals(r.getString(2))))throw new SQLException("Operación no descartable");id=r.getLong(1);}
                }
                try(PreparedStatement ps=c.prepareStatement("SELECT id_pago FROM pago WHERE referencia_operacion=? FOR UPDATE")){
                    ps.setString(1,referencia);try(ResultSet r=ps.executeQuery()){if(r.next())throw new SQLException("Existe un pago asociado. No se permite descartarlo.");}
                }
                try(PreparedStatement ps=c.prepareStatement("UPDATE cobro_operacion_v2 SET estado='CANCELADO',detalle=? WHERE id_operacion=?")){
                    ps.setString(1,"Sin pago registrado; "+motivo);ps.setLong(2,id);ps.executeUpdate();
                }
                AuditoriaOperadorV2.registrar(c,"DESCARTAR_COBRO_SIN_PAGO","cobro_operacion_v2",id,referencia+"; "+motivo);c.commit();
            }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
        }
    }
    // ==========================================
    // MAPEO
    // ==========================================

    private Operacion mapearOperacion(ResultSet rs)
            throws SQLException {

        long idPagoValor = rs.getLong("id_pago");

        Long idPago = rs.wasNull()
                ? null
                : idPagoValor;

        return new Operacion(
                rs.getLong("id_operacion"),
                rs.getString("referencia_operacion"),
                rs.getInt("id_cuota"),
                rs.getBigDecimal("importe"),
                rs.getString("estado"),
                idPago,
                rs.getString("detalle"));
    }
}
