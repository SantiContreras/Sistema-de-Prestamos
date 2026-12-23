package Config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class ConexionV2 {

    private static final String BASE_ESPERADA = "prestamin_v2";

    private ConexionV2() {
    }

    public static Connection obtenerConexion() throws SQLException {
        Path archivo = Paths.get(System.getProperty("user.dir"), "config", "database.properties");
        Properties propiedades = new Properties();
        try (InputStream entrada = Files.newInputStream(archivo)) {
            propiedades.load(entrada);
        } catch (IOException e) {
            throw new SQLException("No se pudo leer la configuración de la base de datos: " + archivo, e);
        }

        String host = requerido(propiedades, "db.host");
        String puerto = requerido(propiedades, "db.port");
        String base = requerido(propiedades, "db.name");
        String usuario = requerido(propiedades, "db.user");
        String clave = requerido(propiedades, "db.password");

        if (!BASE_ESPERADA.equalsIgnoreCase(base)) {
            throw new SQLException("Conexión rechazada: base de datos incorrecta.");
        }
        if (!puerto.matches("[0-9]{1,5}") || Integer.parseInt(puerto) > 65535 || Integer.parseInt(puerto) < 1) {
            throw new SQLException("Puerto de MariaDB inválido.");
        }
        if (!(host.matches("[a-zA-Z0-9.-]+") || host.matches("\\[[0-9a-fA-F:]+\\]"))) {
            throw new SQLException("Host de MariaDB inválido.");
        }

        String url = "jdbc:mysql://" + host + ":" + puerto + "/" + BASE_ESPERADA;
        Connection conexion = DriverManager.getConnection(url, usuario, clave);
        try {
            if (!BASE_ESPERADA.equalsIgnoreCase(conexion.getCatalog())) {
                throw new SQLException("Conexión rechazada: base de datos incorrecta.");
            }
            return conexion;
        } catch (SQLException e) {
            try {
                conexion.close();
            } catch (SQLException cierre) {
                e.addSuppressed(cierre);
            }
            throw e;
        }
    }

 private static String requerido(Properties p, String nombre)
        throws SQLException {

    String valor = p.getProperty(nombre);

    if (valor == null) {
        throw new SQLException(
            "Falta configurar " + nombre
            + " en database.properties"
        );
    }

    // La contraseña puede estar vacía únicamente
    // durante la prueba local de desarrollo.
    if (!"db.password".equals(nombre)
            && valor.trim().isEmpty()) {

        throw new SQLException(
            "La propiedad " + nombre + " está vacía."
        );
    }

    return valor.trim();
}
}
