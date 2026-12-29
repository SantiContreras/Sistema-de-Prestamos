package ServicioV2;

import Config.ConexionV2;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

/**
 * Vista previa masiva de tickets GENERADOS de una semana.
 * Solo lectura: no registra pagos, impresiones ni cambia estados.
 */
public class TicketReporteServiceV2 {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale LOCALE_AR = new Locale("es", "AR");

    public JasperPrint prepararSemana(LocalDate fechaReferencia,
                                      String nombreFinanciera)
            throws SQLException, JRException {
        if (fechaReferencia == null) {
            throw new IllegalArgumentException("Debe seleccionar una fecha.");
        }
        LocalDate desde = fechaReferencia.with(
                java.time.temporal.TemporalAdjusters.previousOrSame(
                        java.time.DayOfWeek.SUNDAY));
        LocalDate hasta = desde.plusDays(6);

        // Se imprimen exclusivamente tickets SEMANA con vencimiento dentro del período.
        // Las cuotas vencidas de otros lotes NO se mezclan automáticamente.
        return prepararFiltrado(desde, hasta, nombreFinanciera, null);
    }

    public JasperPrint prepararTicket(int idCuota, String nombreFinanciera)
            throws SQLException, JRException {
        if (idCuota <= 0) throw new IllegalArgumentException("Cuota inválida");
        return prepararFiltrado(null, null, nombreFinanciera, idCuota);
    }

    /** Genera un solo JasperPrint para varias cuotas con ticket activo. */
    public JasperPrint prepararCuotas(List<Integer> idsCuota, String nombreFinanciera)
            throws SQLException, JRException {
        if (idsCuota == null || idsCuota.isEmpty()) {
            throw new IllegalArgumentException("Seleccioná al menos una cuota.");
        }
        java.util.LinkedHashSet<Integer> unicos = new java.util.LinkedHashSet<>(idsCuota);
        for (Integer id : unicos) {
            if (id == null || id <= 0) throw new IllegalArgumentException("ID de cuota inválido.");
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(unicos.size(), "?"));
        String sql = "SELECT t.id_ticket, t.id_cuota, q.id_prestamo, q.numero_cuota, "
                + "q.fechapago, q.montocuota, q.saldocuota, p.cantidad_cuotas, p.formapago, "
                + "c.nombre, c.apellido, c.dni, c.direccion, c.telefono, "
                + "(SELECT COALESCE(SUM(q2.saldocuota),0) FROM cuota q2 "
                + "WHERE q2.id_prestamo=q.id_prestamo) AS saldo_prestamo "
                + "FROM ticket_v2 t JOIN cuota q ON q.id_cuota=t.id_cuota "
                + "JOIN prestamo p ON p.id_prestamo=q.id_prestamo "
                + "JOIN cliente c ON c.id_cliente=p.id_cliente "
                + "WHERE t.estado <> 'CANCELADO' AND t.id_cuota IN (" + placeholders + ") "
                + "ORDER BY q.fechapago, c.apellido, c.nombre, q.numero_cuota";
        List<Map<String, ?>> filas = new ArrayList<>();
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : unicos) ps.setInt(i++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> f = new HashMap<>();
                    f.put("idTicket", rs.getString("id_ticket"));
                    f.put("idPrestamo", rs.getString("id_prestamo"));
                    f.put("numeroCuota", rs.getString("numero_cuota"));
                    f.put("totalCuotas", rs.getString("cantidad_cuotas"));
                    f.put("cliente", (limpio(rs.getString("apellido")) + ", "
                            + limpio(rs.getString("nombre"))).trim());
                    f.put("dni", limpio(rs.getString("dni")));
                    f.put("domicilio", limpio(rs.getString("direccion")));
                    f.put("telefono", limpio(rs.getString("telefono")));
                    f.put("vencimiento", rs.getDate("fechapago").toLocalDate().format(FECHA));
                    f.put("formaPago", limpio(rs.getString("formapago")));
                    f.put("importeCuota", dinero(rs.getBigDecimal("montocuota")));
                    var me=new MoraMixtaServiceV2().consultar(cn,rs.getInt("id_cuota"),LocalDate.now());
                    BigDecimal deuda=rs.getBigDecimal("saldocuota").add(me.moraPendiente).add(me.moraPorDevengar);
                    if(deuda.signum()==0)continue;
                    f.put("saldoCuota", dinero(deuda));
                    f.put("saldoPrestamo", dinero(rs.getBigDecimal("saldo_prestamo")));
                    filas.add(f);
                }
            }
        }
        if (filas.isEmpty()) throw new IllegalStateException("No se encontraron tickets activos.");
        try (InputStream plantilla = TicketReporteServiceV2.class
                .getResourceAsStream("/ReporteV2/TicketsSemanalesV2.jrxml")) {
            if (plantilla == null) throw new IllegalStateException("Falta ReporteV2/TicketsSemanalesV2.jrxml");
            JasperReport reporte = PlantillasJasperV2.cargar("TicketsSemanalesV2");
            Map<String, Object> parametros = new HashMap<>();
            parametros.put("NOMBRE_FINANCIERA", nombreFinanciera.trim());
            parametros.put("PERIODO", "VENCIDAS SELECCIONADAS");
            return ReportesPremiumV2.aplicar(JasperFillManager.fillReport(reporte, parametros, new JRMapCollectionDataSource(filas)));
        } catch (java.io.IOException ex) {
            throw new JRException("Error al cerrar plantilla Jasper", ex);
        }
    }

    private JasperPrint prepararFiltrado(LocalDate desde, LocalDate hasta,
                                         String nombreFinanciera, Integer idCuota)
            throws SQLException, JRException {
        String sql = """
            SELECT t.id_ticket, t.id_cuota, t.saldo_al_generar,
                   q.id_prestamo, q.numero_cuota, q.fechapago,
                   q.montocuota, q.saldocuota,
                   p.cantidad_cuotas, p.formapago,
                   c.nombre, c.apellido, c.dni, c.direccion, c.telefono,
                   (SELECT COALESCE(SUM(q2.saldocuota), 0)
                      FROM cuota q2
                     WHERE q2.id_prestamo = q.id_prestamo) AS saldo_prestamo
              FROM ticket_lote_v2 l
              JOIN ticket_v2 t ON t.id_lote = l.id_lote
              JOIN cuota q ON q.id_cuota = t.id_cuota
              JOIN prestamo p ON p.id_prestamo = q.id_prestamo
              JOIN cliente c ON c.id_cliente = p.id_cliente
             WHERE t.estado <> 'CANCELADO'
            """ + (idCuota == null
                ? " AND l.fecha_desde = ? AND l.fecha_hasta = ? AND t.origen = 'SEMANA' "
                  + " AND q.fechapago BETWEEN ? AND ? "
                : " AND t.id_cuota = ? ")
                + (idCuota == null
                    ? " ORDER BY q.fechapago, c.apellido, c.nombre, q.numero_cuota "
                    : " ORDER BY t.fecha_generacion DESC, t.id_ticket DESC ");

        List<Map<String, ?>> filas = new ArrayList<>();
        try (Connection cn = ConexionV2.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            if (idCuota == null) {
                ps.setDate(1, Date.valueOf(desde));
                ps.setDate(2, Date.valueOf(hasta));
                ps.setDate(3, Date.valueOf(desde));
                ps.setDate(4, Date.valueOf(hasta));
            } else {
                ps.setInt(1, idCuota);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> f = new HashMap<>();
                    f.put("idTicket", rs.getString("id_ticket"));
                    f.put("idPrestamo", rs.getString("id_prestamo"));
                    f.put("numeroCuota", rs.getString("numero_cuota"));
                    f.put("totalCuotas", rs.getString("cantidad_cuotas"));
                    f.put("cliente", (limpio(rs.getString("apellido")) + ", "
                            + limpio(rs.getString("nombre"))).trim());
                    f.put("dni", limpio(rs.getString("dni")));
                    f.put("domicilio", limpio(rs.getString("direccion")));
                    f.put("telefono", limpio(rs.getString("telefono")));
                    f.put("vencimiento", rs.getDate("fechapago").toLocalDate().format(FECHA));
                    f.put("formaPago", limpio(rs.getString("formapago")));
                    f.put("importeCuota", dinero(rs.getBigDecimal("montocuota")));
                    // Saldo ACTUAL, no el histórico del momento de generación.
                    var me=new MoraMixtaServiceV2().consultar(cn,rs.getInt("id_cuota"),LocalDate.now());
                    BigDecimal deuda=rs.getBigDecimal("saldocuota").add(me.moraPendiente).add(me.moraPorDevengar);
                    if(deuda.signum()==0)continue;
                    f.put("saldoCuota", dinero(deuda));
                    f.put("saldoPrestamo", dinero(rs.getBigDecimal("saldo_prestamo")));
                    filas.add(f);
                    if (idCuota != null) break;
                }
            }
        }
        if (filas.isEmpty()) {
            throw new IllegalStateException(
                    idCuota == null ? "No hay tickets pendientes generados para esa semana."
                    : "No se encontró un ticket activo para la cuota " + idCuota);
        }

        try (InputStream plantilla = TicketReporteServiceV2.class
                .getResourceAsStream("/ReporteV2/TicketsSemanalesV2.jrxml")) {
            if (plantilla == null) {
                throw new IllegalStateException(
                        "No se encontró /ReporteV2/TicketsSemanalesV2.jrxml "
                        + "en el classpath. Ubicalo dentro de src/ReporteV2/.");
            }
            JasperReport reporte = PlantillasJasperV2.cargar("TicketsSemanalesV2");
            Map<String, Object> parametros = new HashMap<>();
            parametros.put("NOMBRE_FINANCIERA",
                    nombreFinanciera == null || nombreFinanciera.trim().isEmpty()
                            ? "FINANCIERA" : nombreFinanciera.trim());
            parametros.put("PERIODO", desde == null ? "TICKET INDIVIDUAL"
                    : desde.format(FECHA) + " - " + hasta.format(FECHA));
            return ReportesPremiumV2.aplicar(JasperFillManager.fillReport(reporte, parametros,
                    new JRMapCollectionDataSource(filas)));
        } catch (java.io.IOException ex) {
            throw new JRException("Error al cerrar la plantilla Jasper", ex);
        }
    }

    public void mostrarVistaPreviaSemana(LocalDate fecha, String financiera)
            throws SQLException, JRException {
        JasperPrint documento = prepararSemana(fecha, financiera);
        VistaV2.VisorReportePremiumV2.mostrar(documento, false);
    }

    private static String limpio(String valor) {
        return valor == null || valor.trim().isEmpty() ? "No informado" : valor.trim();
    }

    private static String dinero(BigDecimal valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(LOCALE_AR);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return formato.format(valor == null ? BigDecimal.ZERO : valor);
    }
}
