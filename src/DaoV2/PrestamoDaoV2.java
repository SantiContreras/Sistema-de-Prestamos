package DaoV2;
import Config.ConexionV2;
import ModeloV2.PrestamoCondicionV2;
import ModeloV2.PrestamoV2;
import ServicioV2.CalculadoraPrestamoV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;
/** SQL de otorgamiento. Todos los metodos de escritura reciben la MISMA conexion/transaccion. */
public final class PrestamoDaoV2 {
    public static final class PlanActivo {
        public final int idVersion,cuotas; public final BigDecimal tasa;
        public final String tipo,periodo,metodo,frecuencia;
        public PlanActivo(int idVersion,int cuotas,BigDecimal tasa,String tipo,String periodo,String metodo,String frecuencia){
            this.idVersion=idVersion;this.cuotas=cuotas;this.tasa=tasa;this.tipo=tipo;this.periodo=periodo;this.metodo=metodo;this.frecuencia=frecuencia;
        }
    }
    public Connection abrir() throws SQLException {
        Connection c=ConexionV2.obtenerConexion();
        if(c==null)throw new SQLException("No se obtuvo conexion");
        String catalogo=c.getCatalog();
        if(!"prestamin_v2".equalsIgnoreCase(catalogo)){c.close();throw new SQLException("Base incorrecta: "+catalogo+". Solo prestamin_v2");}
        return c;
    }
    public void validarCliente(Connection c,int id) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("SELECT estado FROM cliente WHERE id_cliente=? FOR UPDATE")){
            p.setInt(1,id);try(ResultSet r=p.executeQuery()){
                if(!r.next())throw new SQLException("El cliente no existe");
                if(!"ACTIVO".equalsIgnoreCase(r.getString(1)))throw new SQLException("El cliente no esta ACTIVO");
            }
        }
    }
    public PlanActivo planVigente(Connection c,int version,LocalDate fecha) throws SQLException {
        String sql="SELECT p.tipo_producto,v.id_version,v.tasa_porcentaje,v.periodo_tasa,v.metodo_calculo,v.frecuencia_pago,v.cantidad_cuotas FROM plan_financiacion p JOIN plan_financiacion_version v ON v.id_plan=p.id_plan WHERE v.id_version=? AND p.activo=1 AND v.vigencia_desde<=? AND (v.vigencia_hasta IS NULL OR v.vigencia_hasta>=?) AND v.numero_version=(SELECT MAX(x.numero_version) FROM plan_financiacion_version x WHERE x.id_plan=p.id_plan AND x.vigencia_desde<=? AND (x.vigencia_hasta IS NULL OR x.vigencia_hasta>=?)) FOR UPDATE";
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,version);for(int i=2;i<=5;i++)p.setDate(i,java.sql.Date.valueOf(fecha));
            try(ResultSet r=p.executeQuery()){
                if(!r.next())throw new SQLException("El plan no esta vigente o no es la ultima version vigente. Actualiza la seleccion.");
                return new PlanActivo(r.getInt("id_version"),r.getInt("cantidad_cuotas"),r.getBigDecimal("tasa_porcentaje"),r.getString("tipo_producto"),r.getString("periodo_tasa"),r.getString("metodo_calculo"),r.getString("frecuencia_pago"));
            }
        }
    }
    /** Solo migracion auditada. No presupone que la version existia en la fecha historica. */
    public PlanActivo planVersionMigracion(Connection c,int version) throws SQLException {
        String sql="SELECT p.tipo_producto,v.id_version,v.tasa_porcentaje,v.periodo_tasa,"+
          "v.metodo_calculo,v.frecuencia_pago,v.cantidad_cuotas FROM plan_financiacion p "+
          "JOIN plan_financiacion_version v ON v.id_plan=p.id_plan WHERE v.id_version=? FOR UPDATE";
        try(PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,version);
            try(ResultSet r=ps.executeQuery()){
                if(!r.next())throw new SQLException("No existe la version de plan seleccionada");
                return new PlanActivo(r.getInt("id_version"),r.getInt("cantidad_cuotas"),
                    r.getBigDecimal("tasa_porcentaje"),r.getString("tipo_producto"),
                    r.getString("periodo_tasa"),r.getString("metodo_calculo"),r.getString("frecuencia_pago"));
            }
        }
    }

    public int insertarPrestamo(Connection c,PrestamoV2 p) throws SQLException {
        String sql="INSERT INTO prestamo(id_cliente,fechaInicio,monto,totalpagar,intereses,cantidad_cuotas,estado_prestamo,formapago,tipo_prestamo) VALUES(?,?,?,?,?,?,?,?,?)";
        try(PreparedStatement s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            s.setInt(1,p.idCliente);s.setDate(2,java.sql.Date.valueOf(p.fechaInicio));s.setBigDecimal(3,p.capital);s.setBigDecimal(4,p.totalPagar);s.setBigDecimal(5,p.multiplicador);s.setInt(6,p.cantidadCuotas);s.setString(7,p.estado);s.setString(8,p.frecuencia);s.setString(9,p.tipo);
            if(s.executeUpdate()!=1)throw new SQLException("No se inserto el prestamo");
            try(ResultSet r=s.getGeneratedKeys()){if(r.next())return r.getInt(1);}
        }
        throw new SQLException("No se obtuvo ID del prestamo");
    }
    public void insertarCondicion(Connection c,PrestamoCondicionV2 x) throws SQLException {
        String sql="INSERT INTO prestamo_condicion(id_prestamo,id_version,capital_original,tasa_aplicada,periodo_tasa,metodo_calculo,cantidad_cuotas,total_pactado) VALUES(?,?,?,?,?,?,?,?)";
        try(PreparedStatement s=c.prepareStatement(sql)){
            s.setInt(1,x.idPrestamo);s.setInt(2,x.idVersion);s.setBigDecimal(3,x.capital);s.setBigDecimal(4,x.tasa);s.setString(5,x.periodo);s.setString(6,x.metodo);s.setInt(7,x.cantidadCuotas);s.setBigDecimal(8,x.total);
            if(s.executeUpdate()!=1)throw new SQLException("No se guardaron las condiciones");
        }
    }
    public void insertarCuotas(Connection c,int id,List<CalculadoraPrestamoV2.CuotaCalculada> cuotas) throws SQLException {
        String sql="INSERT INTO cuota(id_prestamo,numero_cuota,fechapago,montocuota,abonado,saldocuota,estado_cuota,atraso) VALUES(?,?,?,?,0,?,'PENDIENTE',0)";
        try(PreparedStatement s=c.prepareStatement(sql)){
            for(CalculadoraPrestamoV2.CuotaCalculada q:cuotas){s.setInt(1,id);s.setInt(2,q.getNumero());s.setDate(3,java.sql.Date.valueOf(q.getVencimiento()));s.setBigDecimal(4,q.getImporte());s.setBigDecimal(5,q.getImporte());s.addBatch();}
            int[] resultados=s.executeBatch();if(resultados.length!=cuotas.size())throw new SQLException("Cantidad de cuotas insertadas incorrecta");
            for(int n:resultados)if(n==Statement.EXECUTE_FAILED || n==0)throw new SQLException("Fallo la insercion de cuotas");
        }
    }
    public void insertarBienFinanciado(Connection c,int idPrestamo,ServicioV2.BienFinanciadoV2 bien) throws SQLException {
        String sql="INSERT INTO prestamo_bien_v2(id_prestamo,descripcion_bien,precio_bien,anticipo,capital_financiado) VALUES(?,?,?,?,?)";
        try(PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,idPrestamo);ps.setString(2,bien.descripcion);
            ps.setBigDecimal(3,bien.precio);ps.setBigDecimal(4,bien.anticipo);
            ps.setBigDecimal(5,bien.capitalFinanciado());
            if(ps.executeUpdate()!=1)throw new SQLException("No se guardo el bien financiado");
        }
    }
    public void desembolso(Connection c,int id,BigDecimal capital) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO movimiento_financiero(id_prestamo,tipo,importe,detalle) VALUES(?,'DESEMBOLSO',?,'Capital otorgado al cliente')")){
            s.setInt(1,id);s.setBigDecimal(2,capital);if(s.executeUpdate()!=1)throw new SQLException("No se registro desembolso");
        }
    }
    public void auditar(Connection c,int id,String tipo,int idUsuario) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO auditoria_operacion(accion,entidad,entidad_id,detalle,id_usuario) VALUES('OTORGAR_PRESTAMO','prestamo',?,?,?)")){
            s.setInt(1,id);s.setString(2,"Otorgamiento "+tipo+" desde Prestamin V2; usuario autenticado #"+idUsuario);s.setInt(3,idUsuario);
            if(s.executeUpdate()!=1)throw new SQLException("No se registro auditoria");
        }
    }
}
