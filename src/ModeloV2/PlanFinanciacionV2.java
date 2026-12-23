package Modelo.v2;
public class PlanFinanciacionV2 {
 public final int id;public final String nombre,descripcion,tipo;public final boolean activo;public final PlanVersionV2 version;
 public PlanFinanciacionV2(int id,String nombre,String descripcion,String tipo,boolean activo,PlanVersionV2 version){this.id=id;this.nombre=nombre;this.descripcion=descripcion;this.tipo=tipo;this.activo=activo;this.version=version;}
}
