package ServicioV2;
import java.sql.*;
import SeguridadV2.SesionV2;
/** La tabla pago apunta a usuario LEGACY. Registrar identidad V2 en la FK correcta. */
public final class AuditoriaOperadorV2 {
    private AuditoriaOperadorV2(){}
    public static SesionV2.UsuarioActual admin(){var u=SesionV2.exigir();if(!u.administrador())throw new SecurityException("Operación exclusiva de administrador");return u;}
    public static void registrar(Connection c,String accion,String entidad,long id,String detalle)throws SQLException{
        var u=SesionV2.exigir();
        try(PreparedStatement ps=c.prepareStatement("INSERT INTO auditoria_operacion(accion,entidad,entidad_id,detalle,id_usuario) VALUES(?,?,?,?,?)")){
            ps.setString(1,accion);ps.setString(2,entidad);
            if(id<=Integer.MAX_VALUE&&id>0)ps.setInt(3,(int)id);else ps.setNull(3,Types.INTEGER);
            ps.setString(4,(id>Integer.MAX_VALUE?"ID="+id+"; ":"")+detalle);ps.setInt(5,u.id);ps.executeUpdate();
        }
    }
}
