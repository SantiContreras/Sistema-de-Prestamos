
package ServicioV2;

import Config.ConexionV2;
import DaoV2.TicketDaoV2;
import ModeloV2.TicketV2;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.time.LocalDate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TicketServiceV2 {

    private final TicketDaoV2 dao = new TicketDaoV2();

    public long generarTickets(
            LocalDate fechaReferencia,
            List<TicketV2> seleccionados)
            throws SQLException {

        if (fechaReferencia == null) {
            throw new IllegalArgumentException(
                    "Debe indicar una fecha.");
        }

        if (seleccionados == null
                || seleccionados.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe seleccionar al menos una cuota.");
        }

        LocalDate desde =
                dao.obtenerInicioSemana(fechaReferencia);

        LocalDate hasta =
                dao.obtenerFinSemana(fechaReferencia);

        Set<Integer> ids = new HashSet<>();

        for (TicketV2 ticket : seleccionados) {

            if (ticket == null
                    || ticket.getIdCuota() <= 0) {
                throw new IllegalArgumentException(
                        "Existe una cuota inválida.");
            }

            if (!ids.add(ticket.getIdCuota())) {
                throw new IllegalArgumentException(
                        "Hay cuotas repetidas en la selección.");
            }
        }

        try (Connection cn =
                     ConexionV2.obtenerConexion()) {

            cn.setAutoCommit(false);

            try {

                long idLote = obtenerOCrearLote(
                        cn, desde, hasta);

                for (TicketV2 ticket : seleccionados) {

                    guardarTicket(
                            cn,
                            idLote,
                            ticket.getIdCuota(),
                            desde,
                            hasta);
                }

                cn.commit();

                return idLote;

            } catch (SQLException | RuntimeException e) {

                try {
                    cn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }

                throw e;
            }
        }
    }

    private long obtenerOCrearLote(
            Connection cn,
            LocalDate desde,
            LocalDate hasta)
            throws SQLException {

        String insertar = """
            INSERT INTO ticket_lote_v2
                (fecha_desde, fecha_hasta, observacion)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE
                id_lote = LAST_INSERT_ID(id_lote)
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(
                             insertar,
                             Statement.RETURN_GENERATED_KEYS)) {

            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            ps.setString(
                    3,
                    "Generación semanal Prestamin V2");

            ps.executeUpdate();
        }

        try (Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT LAST_INSERT_ID()")) {

            if (rs.next()) {
                return rs.getLong(1);
            }
        }

        throw new SQLException(
                "No se pudo obtener el lote.");
    }

    private void guardarTicket(
            Connection cn,
            long idLote,
            int idCuota,
            LocalDate desde,
            LocalDate hasta)
            throws SQLException {

        String consultar = """
            SELECT
                q.fechapago,
                q.saldocuota,
                p.estado_prestamo
            FROM cuota q
            INNER JOIN prestamo p
                ON p.id_prestamo = q.id_prestamo
            WHERE q.id_cuota = ?
            FOR UPDATE
            """;

        LocalDate vencimiento;
        BigDecimal saldo;
        String estadoPrestamo;

        try (PreparedStatement ps =
                     cn.prepareStatement(consultar)) {

            ps.setInt(1, idCuota);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "No existe la cuota " + idCuota);
                }

                vencimiento =
                        rs.getDate("fechapago")
                                .toLocalDate();

                saldo =
                        rs.getBigDecimal("saldocuota");

                estadoPrestamo =
                        rs.getString("estado_prestamo");
            }
        }

        if (!"VIGENTE".equalsIgnoreCase(
                estadoPrestamo)) {

            throw new SQLException(
                    "El préstamo de la cuota "
                    + idCuota + " no está vigente.");
        }

        var mora=new MoraMixtaServiceV2().consultar(cn,idCuota,LocalDate.now());
        saldo=saldo.add(mora.moraPendiente).add(mora.moraPorDevengar);
        if (saldo == null
                || saldo.compareTo(BigDecimal.ZERO) <= 0) {

            throw new SQLException(
                    "La cuota " + idCuota
                    + " ya no tiene saldo pendiente.");
        }

        String origen;

        if (!vencimiento.isBefore(desde)
                && !vencimiento.isAfter(hasta)) {

            origen = "SEMANA";

        } else if (vencimiento.isBefore(desde)) {

            origen = "VENCIDA";

        } else {

            throw new SQLException(
                    "La cuota " + idCuota
                    + " vence después de la semana seleccionada.");
        }

        String insertar = """
            INSERT INTO ticket_v2
                (
                    id_lote,
                    id_cuota,
                    origen,
                    estado,
                    saldo_al_generar
                )
            VALUES (?, ?, ?, 'GENERADO', ?)
            ON DUPLICATE KEY UPDATE
                id_ticket = id_ticket
            """;

        try (PreparedStatement ps =
                     cn.prepareStatement(insertar)) {

            ps.setLong(1, idLote);
            ps.setInt(2, idCuota);
            ps.setString(3, origen);
            ps.setBigDecimal(4, saldo);

            ps.executeUpdate();
        }
    }
}
