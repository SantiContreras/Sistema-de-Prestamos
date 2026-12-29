package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Motor mixto: vista sin escrituras y devengo incremental transaccional.
 * No registra cobros, no modifica cuota ni sustituye CobranzaServiceV2.
 */
public final class MoraMixtaServiceV2 {
    private final ConsultaMoraV2 consulta = new ConsultaMoraV2();

    public static final class Estado {
        public final int idCuota;
        public final boolean habilitada;
        public final BigDecimal saldoCuota, moraTeorica, moraGenerada,
                moraCobrada, moraCondonada, moraPendiente, moraPorDevengar;
        private Estado(int idCuota, boolean habilitada, BigDecimal saldoCuota,
                BigDecimal moraTeorica, BigDecimal moraGenerada,
                BigDecimal moraCobrada, BigDecimal moraCondonada,
                BigDecimal moraPendiente, BigDecimal moraPorDevengar) {
            this.idCuota = idCuota;
            this.habilitada = habilitada;
            this.saldoCuota = saldoCuota;
            this.moraTeorica = moraTeorica;
            this.moraGenerada = moraGenerada;
            this.moraCobrada = moraCobrada;
            this.moraCondonada = moraCondonada;
            this.moraPendiente = moraPendiente;
            this.moraPorDevengar = moraPorDevengar;
        }
    }

    /** Vista informativa: no modifica nada. */
    public Estado consultar(int idCuota, LocalDate fechaCorte) throws SQLException {
        try (Connection con = ConexionV2.obtenerConexion()) {
            return consultar(con, idCuota, fechaCorte);
        }
    }

    /** Usa una conexión externa; no hace commit/rollback. */
    public Estado consultar(Connection con, int idCuota, LocalDate fechaCorte)
            throws SQLException {
        if (con == null || idCuota <= 0 || fechaCorte == null)
            throw new IllegalArgumentException("Conexión, cuota o fecha inválida");
        ConsultaMoraV2.Vista v = consulta.consultar(con, idCuota, fechaCorte);
        BigDecimal generada = BigDecimal.ZERO;
        BigDecimal cobrada = BigDecimal.ZERO;
        BigDecimal condonada = BigDecimal.ZERO;
        // El historial es acumulativo. No usar la vista global para reconstruir cortes históricos.
        // Libro mayor: COBRO y REVERSO_COBRO se compensan explícitamente.
        // No filtrar por estado del pago: hacerlo borraría el cobro del cálculo
        // y luego restaría también el reverso (doble reversión).
        String sql = "SELECT m.tipo, m.importe FROM mora_movimiento m "
                + "WHERE m.id_cuota=? AND m.fecha_valor<=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCuota);
            ps.setDate(2, Date.valueOf(fechaCorte));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal monto = rs.getBigDecimal("importe");
                    switch (rs.getString("tipo")) {
                        case "DEVENGO": generada = generada.add(monto); break;
                        case "REVERSO_DEVENGO": generada = generada.subtract(monto); break;
                        case "COBRO": cobrada = cobrada.add(monto); break;
                        case "REVERSO_COBRO": cobrada = cobrada.subtract(monto); break;
                        case "CONDONACION": condonada = condonada.add(monto); break;
                        case "REVERSO_CONDONACION": condonada = condonada.subtract(monto); break;
                        default: throw new SQLException("Tipo de mora desconocido");
                    }
                }
            }
        }
        BigDecimal teorica = v.habilitada ? v.moraCalculada : BigDecimal.ZERO;
        BigDecimal pendiente = generada.subtract(cobrada).subtract(condonada);
        BigDecimal porDevengar = teorica.subtract(generada);
        if (pendiente.signum() < 0 || porDevengar.signum() < 0) {
            throw new SQLException("Historial de mora inconsistente en cuota " + idCuota
                    + ": revisar devengos, cobros y reversos antes de continuar");
        }
        return new Estado(idCuota, v.habilitada, v.saldoCuota,
                teorica, generada, cobrada, condonada, pendiente, porDevengar);
    }

    /**
     * Devenga la diferencia hasta fechaCorte. Debe invocarse con préstamo y cuota
     * bloqueados FOR UPDATE en la misma transacción. No hace commit ni rollback.
     * Referencia determinística: idempotencia ante reintentos de cierre.
     */
    public BigDecimal devengar(Connection con, int idCuota, LocalDate fechaCorte)
            throws SQLException {
        if (con == null || con.getAutoCommit())
            throw new SQLException("Devengo requiere transacción explícita (autoCommit=false)");
        // Bloqueo de cuota, evita dos devengos concurrentes sobre la misma cuota.
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id_cuota FROM cuota WHERE id_cuota=? FOR UPDATE")) {
            ps.setInt(1, idCuota);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Cuota inexistente: " + idCuota);
            }
        }
        // No registrar devengos retroactivos después de movimientos posteriores.
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM mora_movimiento WHERE id_cuota=? AND fecha_valor>?")) {
            ps.setInt(1, idCuota);
            ps.setDate(2, Date.valueOf(fechaCorte));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0)
                    throw new SQLException("Existen movimientos de mora posteriores al corte");
            }
        }
        Estado e = consultar(con, idCuota, fechaCorte);
        if (!e.habilitada || e.moraPorDevengar.signum() == 0)
            return BigDecimal.ZERO.setScale(2);
        BigDecimal delta = e.moraPorDevengar.setScale(2, RoundingMode.HALF_UP);
        String referencia = "MORA-DEV-" + idCuota + "-" + fechaCorte;
        // Si una anulación aumenta el devengo el mismo día, no colisionar con el asiento anterior.
        try(PreparedStatement existe=con.prepareStatement("SELECT COUNT(*) FROM mora_movimiento WHERE referencia=?")){
            existe.setString(1,referencia);try(ResultSet r=existe.executeQuery()){r.next();if(r.getInt(1)>0)referencia+="-"+e.moraGenerada.toPlainString()+"-"+e.moraTeorica.toPlainString();}
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO mora_movimiento (id_cuota,tipo,importe,fecha_valor,referencia,observaciones) "
                + "VALUES (?,'DEVENGO',?,?,?,'Devengo incremental Prestamin V2')")) {
            ps.setInt(1, idCuota);
            ps.setBigDecimal(2, delta);
            ps.setDate(3, Date.valueOf(fechaCorte));
            ps.setString(4, referencia);
            ps.executeUpdate();
        }
        return delta;
    }
}
