
package DaoV2;

import Config.ConexionV2;
import ModeloV2.TicketV2;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import java.util.ArrayList;
import java.util.List;

public class TicketDaoV2 {

    // ==========================================
    // OBTENER DOMINGO DE LA SEMANA
    // ==========================================

    public LocalDate obtenerInicioSemana(
            LocalDate fecha) {

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha no puede ser nula.");
        }

        return fecha.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.SUNDAY));
    }

    // ==========================================
    // OBTENER SABADO DE LA SEMANA
    // ==========================================

    public LocalDate obtenerFinSemana(
            LocalDate fecha) {

        return obtenerInicioSemana(fecha)
                .plusDays(6);
    }

    // ==========================================
    // CUOTAS DE LA SEMANA
    // ==========================================

    public List<TicketV2> listarCuotasSemana(
            LocalDate fechaReferencia)
            throws SQLException {

        LocalDate desde =
                obtenerInicioSemana(fechaReferencia);

        LocalDate hasta =
                obtenerFinSemana(fechaReferencia);

        String sql = """
            SELECT
                q.id_cuota,
                q.id_prestamo,
                q.numero_cuota,
                q.fechapago,
                q.montocuota,
                q.abonado,
                q.saldocuota,

                p.formapago,
                p.tipo_prestamo,

                c.nombre,
                c.apellido,
                c.dni

            FROM cuota q

            INNER JOIN prestamo p
                ON p.id_prestamo = q.id_prestamo

            INNER JOIN cliente c
                ON c.id_cliente = p.id_cliente

            WHERE q.fechapago BETWEEN ? AND ?



              AND p.estado_prestamo = 'VIGENTE'

            ORDER BY
                q.fechapago,
                c.apellido,
                c.nombre,
                q.numero_cuota
            """;

        List<TicketV2> lista = new ArrayList<>();

        try (Connection cn =
                     ConexionV2.obtenerConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    TicketV2 ticket =
                            mapearCuota(rs);

                    var e=new ServicioV2.MoraMixtaServiceV2().consultar(cn,ticket.getIdCuota(),LocalDate.now());
                    ticket.setSaldo(ticket.getSaldo().add(e.moraPendiente).add(e.moraPorDevengar));
                    if(ticket.getSaldo().signum()<=0)continue;
                    ticket.setOrigen("SEMANA");

                    lista.add(ticket);
                }
            }
        }

        return lista;
    }

    // ==========================================
    // CUOTAS VENCIDAS ANTERIORES
    // ==========================================

    public List<TicketV2> listarCuotasVencidas(
            LocalDate fechaReferencia)
            throws SQLException {

        LocalDate inicioSemana =
                obtenerInicioSemana(fechaReferencia);

        String sql = """
            SELECT
                q.id_cuota,
                q.id_prestamo,
                q.numero_cuota,
                q.fechapago,
                q.montocuota,
                q.abonado,
                q.saldocuota,

                p.formapago,
                p.tipo_prestamo,

                c.nombre,
                c.apellido,
                c.dni

            FROM cuota q

            INNER JOIN prestamo p
                ON p.id_prestamo = q.id_prestamo

            INNER JOIN cliente c
                ON c.id_cliente = p.id_cliente

            WHERE q.fechapago < ?



              AND p.estado_prestamo = 'VIGENTE'

            ORDER BY
                q.fechapago,
                c.apellido,
                c.nombre,
                q.numero_cuota
            """;

        List<TicketV2> lista = new ArrayList<>();

        try (Connection cn =
                     ConexionV2.obtenerConexion();

             PreparedStatement ps =
                     cn.prepareStatement(sql)) {

            ps.setDate(
                    1,
                    Date.valueOf(inicioSemana));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    TicketV2 ticket =
                            mapearCuota(rs);

                    var e=new ServicioV2.MoraMixtaServiceV2().consultar(cn,ticket.getIdCuota(),LocalDate.now());
                    ticket.setSaldo(ticket.getSaldo().add(e.moraPendiente).add(e.moraPorDevengar));
                    if(ticket.getSaldo().signum()<=0)continue;
                    ticket.setOrigen("VENCIDA");

                    lista.add(ticket);
                }
            }
        }

        return lista;
    }

    // ==========================================
    // CONVERTIR RESULTSET A MODELO
    // ==========================================

    private TicketV2 mapearCuota(
            ResultSet rs)
            throws SQLException {

        TicketV2 ticket = new TicketV2();

        ticket.setIdCuota(
                rs.getInt("id_cuota"));

        ticket.setIdPrestamo(
                rs.getInt("id_prestamo"));

        ticket.setNumeroCuota(
                rs.getInt("numero_cuota"));

        ticket.setVencimiento(
                rs.getDate("fechapago")
                        .toLocalDate());

        ticket.setImporteCuota(
                rs.getBigDecimal("montocuota"));

        ticket.setAbonado(
                rs.getBigDecimal("abonado"));

        ticket.setSaldo(
                rs.getBigDecimal("saldocuota"));

        String nombre =
                rs.getString("nombre");

        String apellido =
                rs.getString("apellido");

        String nombreCompleto =
                ((apellido == null ? "" : apellido)
                + ", "
                + (nombre == null ? "" : nombre))
                        .trim();

        ticket.setCliente(nombreCompleto);

        ticket.setDni(
                rs.getString("dni"));

        return ticket;
    }
}
