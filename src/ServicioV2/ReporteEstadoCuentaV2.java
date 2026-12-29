package ServicioV2;

import Config.ConexionV2;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import net.sf.jasperreports.engine.util.JRLoader;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

/** Reporte de consulta; no altera préstamos, cuotas ni pagos. */
public class ReporteEstadoCuentaV2 {

    public JasperPrint generarReporte(int idPrestamo) throws SQLException, JRException {
        if (idPrestamo <= 0) {
            throw new IllegalArgumentException("El número de préstamo debe ser positivo.");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("ID_PRESTAMO", idPrestamo);
        try (Connection con = ConexionV2.obtenerConexion()) {
            con.setReadOnly(true);
            con.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            con.setAutoCommit(false);
            LocalDate corte = LocalDate.now();
            Map<Integer, BigDecimal> porCuota = new HashMap<>();
            BigDecimal pendiente = BigDecimal.ZERO, adicional = BigDecimal.ZERO;
            BigDecimal cobrada = BigDecimal.ZERO, generada = BigDecimal.ZERO, condonada = BigDecimal.ZERO;
            BigDecimal vencido = BigDecimal.ZERO, hoy = BigDecimal.ZERO, futuro = BigDecimal.ZERO;
            MoraMixtaServiceV2 motor = new MoraMixtaServiceV2();
            try (PreparedStatement ps = con.prepareStatement("SELECT id_cuota, fechapago, saldocuota FROM cuota WHERE id_prestamo=?")) {
                ps.setInt(1, idPrestamo);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt(1);
                        MoraMixtaServiceV2.Estado e = motor.consultar(con, id, corte);
                        porCuota.put(id, e.moraPendiente.add(e.moraPorDevengar));
                        pendiente = pendiente.add(e.moraPendiente);
                        adicional = adicional.add(e.moraPorDevengar);
                        cobrada = cobrada.add(e.moraCobrada);
                        generada = generada.add(e.moraGenerada);
                        condonada = condonada.add(e.moraCondonada);
                        LocalDate fecha = rs.getDate(2).toLocalDate();
                        BigDecimal saldo = rs.getBigDecimal(3);
                        if (fecha.isBefore(corte)) vencido = vencido.add(saldo);
                        else if (fecha.equals(corte)) hoy = hoy.add(saldo);
                        else futuro = futuro.add(saldo);
                    }
                }
            }
            params.put("CORTE", java.sql.Date.valueOf(corte));
            params.put("MORA_CUOTA", porCuota);
            params.put("MORA_PENDIENTE", pendiente);
            params.put("MORA_ADICIONAL", adicional);
            params.put("MORA_COBRADA", cobrada);
            params.put("MORA_GENERADA", generada);
            params.put("MORA_CONDONADA", condonada);
            params.put("VENCIDO", vencido);
            params.put("HOY", hoy);
            params.put("FUTURO", futuro);
            JasperPrint principal = generar("/ReporteV2/EstadoCuentaPrestaminV2.jrxml", params, con);
            if (principal.getPages().isEmpty()) {
                throw new SQLException("No se encontraron cuotas para el préstamo #" + idPrestamo);
            }
            JasperPrint historial = generar("/ReporteV2/HistorialPagosEstadoCuentaV2.jrxml", params, con);
            // Una segunda página sólo si existen pagos (confirmados o anulados).
            for (net.sf.jasperreports.engine.JRPrintPage pagina : historial.getPages()) {
                principal.addPage(pagina);
            }
            con.rollback();
            return principal;
        }
    }

    private JasperPrint generar(String recurso, Map<String, Object> params, Connection con)
            throws JRException {
        String nombre = recurso.substring(recurso.lastIndexOf('/') + 1).replace(".jrxml", "");
        JasperReport plantilla;
        try (InputStream in = getClass().getResourceAsStream("/ReporteV2/" + nombre + ".jasper")) {
            if (in == null) throw new JRException("Plantilla faltante: " + nombre);
            plantilla = (JasperReport) JRLoader.loadObject(in);
        } catch (java.io.IOException ex) { throw new JRException(ex); }
        return ReportesPremiumV2.aplicar(JasperFillManager.fillReport(plantilla, params, con));
    }
}
