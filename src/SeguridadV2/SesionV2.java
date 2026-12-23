package SeguridadV2;
public final class SesionV2 {
 private static UsuarioActual actual;
 public static final class UsuarioActual {
  public final int id; public final String usuario,nombre,rol;
  public UsuarioActual(int id,String usuario,String nombre,String rol){this.id=id;this.usuario=usuario;this.nombre=nombre;this.rol=rol;}
  public boolean administrador(){return "ADMIN".equals(rol);}
 }
 public static synchronized void iniciar(UsuarioActual u){actual=u;}
 public static synchronized UsuarioActual obtener(){return actual;}
 public static synchronized UsuarioActual exigir(){if(actual==null)throw new SecurityException("Iniciá sesión para continuar");return actual;}
 public static synchronized void cerrar(){actual=null;}
 private SesionV2(){}
}
