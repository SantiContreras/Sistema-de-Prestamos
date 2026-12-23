
package ServicioV2;

import Config.ConexionV2;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BusquedaClienteServiceV2 {

    public List<ClienteResultado> buscarClientes(String filtro)
            throws SQLException {

        String sql = """
            SELECT
                id_cliente,
                nombre,
                apellido,
                dni,
                estado
            FROM cliente
            WHERE
                UPPER(nombre) LIKE ?
                OR UPPER(apellido) LIKE ?
                OR UPPER(CONCAT(nombre, ' ', apellido)) LIKE ?
                OR UPPER(dni) LIKE ?
            ORDER BY apellido, nombre, id_cliente
            LIMIT 100
            """;

        List<ClienteResultado> resultado = new ArrayList<>();

        String texto = filtro == null
                ? "" : filtro.trim().toUpperCase();

        String patron = "%" + texto + "%";

        try (Connection con = ConexionV2.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 1; i <= 4; i++) {
                ps.setString(i, patron);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    resultado.add(new ClienteResultado(
                            rs.getInt("id_cliente"),
                            rs.getString("nombre"),
                            rs.getString("apellido"),
                            rs.getString("dni"),
                            rs.getString("estado")
                    ));
                }
            }
        }

        return resultado;
    }

    public List<PrestamoResultado> obtenerPrestamos(
            int idCliente) throws SQLException {

        String sql = """
            SELECT
                id_prestamo,
                monto,
                totalpagar,
                estado_prestamo
            FROM prestamo
            WHERE id_cliente = ?
            ORDER BY id_prestamo DESC
            """;

        List<PrestamoResultado> resultado = new ArrayList<>();

        try (Connection con = ConexionV2.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idCliente);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    resultado.add(new PrestamoResultado(
                            rs.getInt("id_prestamo"),
                            rs.getBigDecimal("monto"),
                            rs.getBigDecimal("totalpagar"),
                            rs.getString("estado_prestamo")
                    ));
                }
            }
        }

        return resultado;
    }

    public static class ClienteResultado {

        public final int idCliente;
        public final String nombre;
        public final String apellido;
        public final String dni;
        public final String estado;

        public ClienteResultado(
                int idCliente,
                String nombre,
                String apellido,
                String dni,
                String estado) {

            this.idCliente = idCliente;
            this.nombre = nombre;
            this.apellido = apellido;
            this.dni = dni;
            this.estado = estado;
        }

        public String nombreCompleto() {
            return nombre + " " + apellido;
        }
    }

    public static class PrestamoResultado {

        public final int idPrestamo;
        public final java.math.BigDecimal capital;
        public final java.math.BigDecimal totalPactado;
        public final String estado;

        public PrestamoResultado(
                int idPrestamo,
                java.math.BigDecimal capital,
                java.math.BigDecimal totalPactado,
                String estado) {

            this.idPrestamo = idPrestamo;
            this.capital = capital;
            this.totalPactado = totalPactado;
            this.estado = estado;
        }
    }
}
