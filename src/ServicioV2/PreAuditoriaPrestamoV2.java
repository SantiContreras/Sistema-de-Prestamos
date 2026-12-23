package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;

/** Consulta informativa y registro transaccional de la preauditoria. */
public final class PreAuditoriaPrestamoV2 {
    public static final class Evaluacion {
        public final int prestamosActivos, cuotasVencidas;
        public final BigDecimal deudaActual;
        public Evaluacion(int prestamosActivos,int cuotasVencidas,BigDecimal deudaActual){
            this.prestamosActivos=prestamosActivos;this.cuotasVencidas=cuotasVencidas;this.deudaActual=deudaActual;
        }
        public boolean requiereJustificacion(){return prestamosActivos>0 || deudaActual.signum()>0 || cuotasVencidas>0;}
    }
    public Evaluacion consultar(int idCliente) throws SQLException {
        try(Connection cn=ConexionV2.obtenerConexion()){return consultar(cn,idCliente);}
    }
    public Evaluacion consultar(Connection cn,int idCliente) throws SQLException {
        String sql="SELECT COUNT(DISTINCT CASE WHEN p.estado_prestamo='VIGENTE' OR EXISTS (SELECT 1 FROM cuota cx WHERE cx.id_prestamo=p.id_prestamo AND cx.saldocuota>0) THEN p.id_prestamo END) activos, "
            +"COALESCE(SUM(CASE WHEN q.saldocuota>0 THEN q.saldocuota ELSE 0 END),0) deuda, "
            +"COALESCE(SUM(CASE WHEN q.saldocuota>0 AND q.fechapago<CURRENT_DATE() THEN 1 ELSE 0 END),0) vencidas "
            +"FROM prestamo p LEFT JOIN cuota q ON q.id_prestamo=p.id_prestamo WHERE p.id_cliente=?";
        try(PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setInt(1,idCliente);
            try(ResultSet rs=ps.executeQuery()){
                rs.next();return new Evaluacion(rs.getInt("activos"),rs.getInt("vencidas"),rs.getBigDecimal("deuda"));
            }
        }
    }
    public void registrar(Connection cn,int idCliente,int idPrestamo,Evaluacion e,String justificacion,int idUsuario) throws SQLException {
        String sql="INSERT INTO prestamo_pre_auditoria(id_cliente,id_prestamo,prestamos_activos_previos,deuda_previa,cuotas_vencidas_previas,decision,justificacion,id_usuario) VALUES(?,?,?,?,?,'APROBADO',?,?)";
        try(PreparedStatement ps=cn.prepareStatement(sql)){
            ps.setInt(1,idCliente);ps.setInt(2,idPrestamo);ps.setInt(3,e.prestamosActivos);
            ps.setBigDecimal(4,e.deudaActual);ps.setInt(5,e.cuotasVencidas);
            ps.setString(6,justificacion==null?"Sin deuda previa":justificacion.trim());ps.setInt(7,idUsuario);
            if(ps.executeUpdate()!=1)throw new SQLException("No se registro la preauditoria");
        }
    }
}
