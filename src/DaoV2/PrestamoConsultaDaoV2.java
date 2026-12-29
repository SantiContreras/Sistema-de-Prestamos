package DaoV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/**
 * Consultas de lectura. No registra ni modifica prestamos.
 */
public class PrestamoConsultaDaoV2 {

    public static final class Cliente {

        public final int id;
        public final String nombre;
        public final String dni;

        public Cliente(int id, String nombre) {
            this(id,nombre,"");
        }
        public Cliente(int id,String nombre,String dni){this.id=id;this.nombre=nombre;this.dni=dni==null?"":dni;
        }

        @Override
        public String toString() {
            return nombre + " · DNI "+dni+" (#" + id + ")";
        }
    }

    public static final class Plan {

        public final int idVersion, numeroVersion, cuotas;
        public final String nombre, tipo, frecuencia, periodo, metodo;
        public final BigDecimal tasa,tasaMora,topeMora;
        public final boolean mora,retro;public final int gracia;

        public Plan(ResultSet r) throws SQLException {
            idVersion = r.getInt("id_version");
            numeroVersion = r.getInt("numero_version");
            cuotas = r.getInt("cantidad_cuotas");
            nombre = r.getString("nombre");
            tipo = r.getString("tipo_producto");
            frecuencia = r.getString("frecuencia_pago");
            periodo = r.getString("periodo_tasa");
            metodo = r.getString("metodo_calculo");
            tasa = r.getBigDecimal("tasa_porcentaje");mora=r.getBoolean("mora_habilitada");tasaMora=r.getBigDecimal("mora_tasa_diaria");topeMora=r.getBigDecimal("mora_tope_porcentaje");gracia=r.getInt("mora_dias_gracia");retro="RETROACTIVA".equals(r.getString("mora_inicio"));
        }

        @Override
        public String toString() {
            return nombre + " | v" + numeroVersion + " | " + tasa.stripTrailingZeros().toPlainString() + "% | " + cuotas + " " + frecuencia;
        }
    }

    public static final class PrestamoFila {

        public final int id, clienteId, cuotas;
        public final String cliente, estado, frecuencia, tipo, bien;
        public final BigDecimal capital, total, saldo;

        public PrestamoFila(ResultSet r) throws SQLException {
            id = r.getInt("id_prestamo");
            clienteId = r.getInt("id_cliente");
            cliente = r.getString("cliente");
            estado = r.getString("estado_prestamo");
            frecuencia = r.getString("formapago");
            tipo = r.getString("tipo_prestamo");
            bien = r.getString("descripcion_bien");
            cuotas = r.getInt("cantidad_cuotas");
            capital = r.getBigDecimal("monto");
            total = r.getBigDecimal("totalpagar");
            saldo = r.getBigDecimal("saldo");
        }
    }

    private Connection conectar() throws SQLException {
        Connection c = ConexionV2.obtenerConexion();
        if (c == null) {
            throw new SQLException("No se obtuvo conexion");
        }
        if (!"prestamin_v2".equalsIgnoreCase(c.getCatalog())) {
            c.close();
            throw new SQLException("Base incorrecta: se requiere prestamin_v2");
        }
        return c;
    }

    public List<Cliente> clientes() throws SQLException {
        String sql = "SELECT id_cliente,nombre,apellido,dni FROM cliente WHERE UPPER(COALESCE(estado,'ACTIVO')) NOT IN ('INACTIVO','BAJA') ORDER BY apellido,nombre";
        List<Cliente> lista = new ArrayList<>();
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(sql); ResultSet r = ps.executeQuery()) {
            while (r.next()) {
                lista.add(new Cliente(r.getInt(1), (r.getString(3) == null ? "" : r.getString(3) + " ") + (r.getString(2) == null ? "" : r.getString(2)),r.getString(4)));
            }
        }
        return lista;
    }

    public List<Plan> planesVigentes(java.time.LocalDate fecha) throws SQLException {
        String sql = "SELECT p.nombre,p.tipo_producto,v.* FROM plan_financiacion p JOIN plan_financiacion_version v ON v.id_plan=p.id_plan "
                + "WHERE p.activo=1 AND v.vigencia_desde<=? AND (v.vigencia_hasta IS NULL OR v.vigencia_hasta>=?) "
                + "AND v.numero_version=(SELECT MAX(v2.numero_version) FROM plan_financiacion_version v2 WHERE v2.id_plan=p.id_plan AND v2.vigencia_desde<=? AND (v2.vigencia_hasta IS NULL OR v2.vigencia_hasta>=?)) ORDER BY p.nombre";
        List<Plan> lista = new ArrayList<>();
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                ps.setDate(i, java.sql.Date.valueOf(fecha));
            }
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    lista.add(new Plan(r));
                }
            }
        }
        return lista;
    }

    /** Lista versiones para migracion: primero las vigentes a la fecha, luego otras versiones
     * que pueden usarse UNICAMENTE si el administrador acredita el contrato original. */
    public List<Plan> planesParaMigracion(java.time.LocalDate fecha) throws SQLException {
        String sql = "SELECT p.nombre,p.tipo_producto,v.* FROM plan_financiacion p "
            + "JOIN plan_financiacion_version v ON v.id_plan=p.id_plan "
            + "ORDER BY CASE WHEN v.vigencia_desde<=? "
            + "AND (v.vigencia_hasta IS NULL OR v.vigencia_hasta>=?) THEN 0 ELSE 1 END, "
            + "p.nombre,v.numero_version DESC";
        List<Plan> lista = new ArrayList<>();
        try(Connection c=conectar(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setDate(1,java.sql.Date.valueOf(fecha));
            ps.setDate(2,java.sql.Date.valueOf(fecha));
            try(ResultSet rs=ps.executeQuery()) {while(rs.next())lista.add(new Plan(rs));}
        }
        return lista;
    }

    /** Consulta si la version elegida estaba efectivamente vigente en la fecha del contrato. */
    public boolean versionVigenteEnFecha(int idVersion,java.time.LocalDate fecha) throws SQLException {
        String sql="SELECT COUNT(*) FROM plan_financiacion_version WHERE id_version=? "
            + "AND vigencia_desde<=? AND (vigencia_hasta IS NULL OR vigencia_hasta>=?)";
        try(Connection c=conectar();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,idVersion);ps.setDate(2,java.sql.Date.valueOf(fecha));
            ps.setDate(3,java.sql.Date.valueOf(fecha));
            try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1)>0;}
        }
    }

    public List<PrestamoFila> listar(String filtro) throws SQLException {return listar(filtro,"Todos");}
    public List<PrestamoFila> listar(String filtro,String estado) throws SQLException {
        String sql = "SELECT p.id_prestamo,p.id_cliente,CONCAT(COALESCE(c.apellido,''),' ',COALESCE(c.nombre,'')) cliente,"
                + "p.estado_prestamo,p.formapago,p.cantidad_cuotas,p.monto,p.totalpagar,p.tipo_prestamo,b.descripcion_bien,COALESCE((SELECT SUM(v.pendiente) FROM vw_saldo_cuota v WHERE v.id_prestamo=p.id_prestamo),0) saldo "
                + "FROM prestamo p JOIN cliente c ON c.id_cliente=p.id_cliente LEFT JOIN prestamo_bien_v2 b ON b.id_prestamo=p.id_prestamo "
                + "WHERE (CAST(p.id_prestamo AS CHAR) LIKE ? OR CONCAT(COALESCE(c.apellido,''),' ',COALESCE(c.nombre,'')) LIKE ? OR COALESCE(b.descripcion_bien,'') LIKE ? OR p.tipo_prestamo LIKE ? OR COALESCE(c.dni,'') LIKE ?) AND (?='Todos' OR p.estado_prestamo=?) ORDER BY p.id_prestamo DESC LIMIT 500";
        List<PrestamoFila> lista = new ArrayList<>();
        String q = "%" + (filtro == null ? "" : filtro.trim()) + "%";
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, q);
            ps.setString(3, q);
            ps.setString(4, q);ps.setString(5,q);ps.setString(6,estado);ps.setString(7,"Vigentes".equals(estado)?"VIGENTE":"FINALIZADO");
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    lista.add(new PrestamoFila(r));
                }
            }
        }
        return lista;
    }
}
