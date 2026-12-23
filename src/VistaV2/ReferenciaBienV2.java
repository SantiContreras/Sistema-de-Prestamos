package VistaV2;
import Config.ConexionV2;
import java.sql.*;
/** Consulta de solo lectura para identificar el objeto de un préstamo. */
public final class ReferenciaBienV2 {
    private ReferenciaBienV2() {}
    public static String obtener(int idPrestamo) {
        if (idPrestamo <= 0) return "";
        try (Connection c = ConexionV2.obtenerConexion()) {
            if (c == null || !"prestamin_v2".equalsIgnoreCase(c.getCatalog())) return "";
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT descripcion_bien FROM prestamo_bien_v2 WHERE id_prestamo=?")) {
                ps.setInt(1, idPrestamo);
                try (ResultSet r = ps.executeQuery()) {
                    return r.next() && r.getString(1) != null ? r.getString(1).trim() : "";
                }
            }
        } catch (SQLException ex) { return ""; }
    }
}
