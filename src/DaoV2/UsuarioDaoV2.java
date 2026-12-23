package DaoV2;

import Config.ConexionV2;
import SeguridadV2.*;
import java.sql.*;
import java.util.Arrays;

public final class UsuarioDaoV2 {

    public SesionV2.UsuarioActual autenticar(String nombre, char[] clave) throws Exception {
        String sql = "SELECT id_usuario,usuario,nombre,apellido,rol,clave_hash,activo FROM usuario_v2 WHERE usuario=?";
        try (Connection c = ConexionV2.obtenerConexion(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, nombre.trim());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) {
                    throw new SecurityException("Usuario o contraseña incorrectos");
                }
                int id = r.getInt(1);
                String u = r.getString(2), nom = r.getString(3), ape = r.getString(4), rol = r.getString(5), hash = r.getString(6);
                boolean activo = r.getBoolean(7);
                if (!ClaveV2.verificar(clave, hash) || !activo) {
                    throw new SecurityException("Usuario o contraseña incorrectos o cuenta deshabilitada");
                }
                try (PreparedStatement a = c.prepareStatement("UPDATE usuario_v2 SET ultimo_acceso=NOW() WHERE id_usuario=?")) {
                    a.setInt(1, id);
                    a.executeUpdate();
                }
                return new SesionV2.UsuarioActual(id, u, (nom + " " + ape).trim(), rol);
            }
        }
    }

    public void crearInicial(String usuario, String nombre, String apellido, char[] clave) throws Exception {
        String hash = ClaveV2.crear(clave);
        try (Connection c = ConexionV2.obtenerConexion()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement l = c.prepareStatement("SELECT id_usuario FROM usuario_v2 FOR UPDATE"); ResultSet r = l.executeQuery()) {
                    if (r.next()) {
                        throw new SecurityException("Ya existen usuarios; el alta inicial está deshabilitada");
                    }
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO usuario_v2(usuario,nombre,apellido,rol,clave_hash,activo) VALUES(?,?,?,'ADMIN',?,1)")) {
                    s.setString(1, usuario.trim());
                    s.setString(2, nombre.trim());
                    s.setString(3, apellido.trim());
                    s.setString(4, hash);
                    s.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public boolean hayUsuarios() throws SQLException {
        try (Connection c = ConexionV2.obtenerConexion(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM usuario_v2")) {
            r.next();
            return r.getInt(1) > 0;
        }
    }

    public void crearOperador(String usuario, String nombre, String apellido, char[] clave, String rol, String avatarTipo) throws Exception {
        if (!SesionV2.exigir().administrador()) {
            throw new SecurityException("Solo ADMIN puede crear usuarios");
        }
        if (!"ADMIN".equals(rol) && !"OPERADOR".equals(rol)) {
            throw new IllegalArgumentException("Rol inválido");
        }
        if (!"HOMBRE".equals(avatarTipo) && !"MUJER".equals(avatarTipo)) throw new IllegalArgumentException("Avatar inválido");
        String hash = ClaveV2.crear(clave);
        try (Connection c = ConexionV2.obtenerConexion(); PreparedStatement s = c.prepareStatement("INSERT INTO usuario_v2(usuario,nombre,apellido,rol,clave_hash,avatar_tipo,activo) VALUES(?,?,?,?,?,?,1)")) {
            s.setString(1, usuario.trim());
            s.setString(2, nombre.trim());
            s.setString(3, apellido.trim());
            s.setString(4, rol);
            s.setString(5, hash);
            s.setString(6, avatarTipo);
            s.executeUpdate();
        }
    }
    /** Avatar de la cuenta autenticada, consultado por login exacto. */
    public String obtenerAvatarPorLogin(String login) throws SQLException {
        try (Connection c = ConexionV2.obtenerConexion();
             PreparedStatement ps = c.prepareStatement("SELECT avatar_tipo FROM usuario_v2 WHERE usuario=? AND activo=1")) {
            ps.setString(1, login.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Usuario no encontrado para avatar");
                String tipo = rs.getString(1);
                return "MUJER".equals(tipo) ? "MUJER" : "HOMBRE";
            }
        }
    }

}
