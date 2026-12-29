package ServicioV2;

import Config.ConexionV2;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

/** Solo consulta pagos confirmados; no crea ni modifica operaciones financieras. */
public class ComprobantePagoServiceV2 {
    private static final Locale AR = new Locale("es", "AR");
    private static String dinero(BigDecimal v) {
        return NumberFormat.getCurrencyInstance(AR).format(v == null ? BigDecimal.ZERO : v);
    }
    private static String fecha(Object valor) {
        if (valor == null) return "—";
        if (valor instanceof java.util.Date) return new SimpleDateFormat("dd/MM/yyyy").format((java.util.Date)valor);
        return String.valueOf(valor);
    }
    private static String hora(Object valor) {
        if (valor instanceof java.util.Date) return new SimpleDateFormat("HH:mm").format((java.util.Date)valor);
        return "—";
    }
    private static Set<String> columnas(Connection con, String tabla) throws SQLException {
        Set<String> cols = new HashSet<>();
        try (ResultSet rs = con.getMetaData().getColumns(con.getCatalog(), null, tabla, null)) {
            while (rs.next()) cols.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
        }
        return cols;
    }
    private static String primera(Set<String> cols, String... opciones) {
        for (String c : opciones) if (cols.contains(c.toLowerCase(Locale.ROOT))) return c;
        return null;
    }
    private static String consultaEscalar(Connection con, String sql, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1,id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Object v=rs.getObject(1);
                return v==null ? null : String.valueOf(v);
            }
        }
    }
    public JasperPrint preparar(long idPago) throws SQLException, JRException {
        if (idPago<=0) throw new IllegalArgumentException("ID de pago inválido");
        List<Map<String, ?>> filas = new ArrayList<>();
        Map<String,Object> params = new HashMap<>();
        BigDecimal aplicadoTotal=BigDecimal.ZERO, totalPago=null;
        Set<Long> prestamos = new LinkedHashSet<>();
        try (Connection con=ConexionV2.obtenerConexion()) {
            Set<String> cp=columnas(con,"pago"), cq=columnas(con,"cuota");
            String fechaPago=primera(cp,"fecha_pago","fecha_cobro","fecha","fecha_registro","created_at","fecha_creacion");
            String venc=primera(cq,"fecha_vencimiento","fechavencimiento","vencimiento","fecha_vence","fechavence","fechapago");
            String sql="SELECT p.id_pago,p.importe AS total_pago,p.referencia_operacion,"
                +"c.nombre,c.apellido,c.dni,q.id_prestamo,q.numero_cuota,q.montocuota,q.saldocuota,"
                +"a.importe AS aplicado,"
                +(fechaPago==null?"NULL":"p."+fechaPago)+" AS fecha_pago,"
                +(venc==null?"NULL":"q."+venc)+" AS vencimiento "
                +"FROM pago p JOIN cliente c ON c.id_cliente=p.id_cliente "
                +"JOIN pago_aplicacion a ON a.id_pago=p.id_pago "
                +"JOIN cuota q ON q.id_cuota=a.id_cuota "
                +"WHERE p.id_pago=? AND p.estado='CONFIRMADO' "
                +"ORDER BY q.id_prestamo,q.numero_cuota";
            try (PreparedStatement ps=con.prepareStatement(sql)) {
                ps.setLong(1,idPago);
                try (ResultSet rs=ps.executeQuery()) {
                    while (rs.next()) {
                        long idPrestamo=rs.getLong("id_prestamo");
                        prestamos.add(idPrestamo);
                        BigDecimal aplicado=rs.getBigDecimal("aplicado");
                        aplicadoTotal=aplicadoTotal.add(aplicado);
                        totalPago=rs.getBigDecimal("total_pago");
                        params.put("CLIENTE",rs.getString("nombre")+" "+rs.getString("apellido"));
                        params.put("DNI",rs.getString("dni"));
                        params.put("REFERENCIA",rs.getString("referencia_operacion"));
                        Object fecha=rs.getObject("fecha_pago");
                        params.put("FECHA_PAGO",fecha(fecha));
                        params.put("HORA_PAGO",hora(fecha));
                        Map<String,Object> fila=new HashMap<>();
                        fila.put("prestamo","#"+idPrestamo);
                        fila.put("cuota","#"+rs.getInt("numero_cuota"));
                        fila.put("importeCuota",dinero(rs.getBigDecimal("montocuota")));
                        fila.put("aplicado",dinero(aplicado));
                        fila.put("saldoCuota",dinero(rs.getBigDecimal("saldocuota")));
                        fila.put("saldoPrestamo","");
                        fila.put("concepto", "CUOTA APLICADA");
                        fila.put("vencimiento",fecha(rs.getObject("vencimiento")));
                        filas.add(fila);
                    }
                }
            }
            // Mora cobrada: se registra en mora_movimiento, NO en pago_aplicacion.
            // Mantener una fila independiente por cuota y concepto, sin JOIN multiplicador.
            String sqlMora = "SELECT m.id_cuota,m.importe,q.id_prestamo,q.numero_cuota,"
                    + "q.montocuota,q.saldocuota,"
                    + (venc==null ? "NULL" : "q."+venc) + " AS vencimiento FROM mora_movimiento m "
                    + "JOIN cuota q ON q.id_cuota=m.id_cuota "
                    + "WHERE m.id_pago=? AND m.tipo='COBRO' "
                    + "ORDER BY q.id_prestamo,q.numero_cuota";
            try (PreparedStatement ps=con.prepareStatement(sqlMora)) {
                ps.setLong(1,idPago);
                try (ResultSet rs=ps.executeQuery()) {
                    while (rs.next()) {
                        long prestamo=rs.getLong("id_prestamo");
                        prestamos.add(prestamo);
                        BigDecimal importe=rs.getBigDecimal("importe");
                        aplicadoTotal=aplicadoTotal.add(importe);
                        Map<String,Object> fila=new HashMap<>();
                        fila.put("prestamo","#"+prestamo);
                        fila.put("cuota","#"+rs.getInt("numero_cuota")+" MORA");
                        fila.put("importeCuota","Recargo");
                        fila.put("aplicado",dinero(importe));
                        fila.put("saldoCuota","—");
                        fila.put("saldoPrestamo","");
                        fila.put("vencimiento",fecha(rs.getObject("vencimiento")));
                        fila.put("concepto", "MORA COBRADA");
                        filas.add(fila);
                    }
                }
            }
            // Los pagos exclusivamente de mora no producen filas en pago_aplicacion.
            if (totalPago==null) {
                String sqlCabecera="SELECT p.importe,p.referencia_operacion,p.fecha_pago,"
                        + "c.nombre,c.apellido,c.dni FROM pago p "
                        + "JOIN cliente c ON c.id_cliente=p.id_cliente "
                        + "WHERE p.id_pago=? AND p.estado='CONFIRMADO'";
                try (PreparedStatement ps=con.prepareStatement(sqlCabecera)) {
                    ps.setLong(1,idPago);
                    try (ResultSet rs=ps.executeQuery()) {
                        if(rs.next()) {
                            totalPago=rs.getBigDecimal("importe");
                            params.put("CLIENTE",rs.getString("nombre")+" "+rs.getString("apellido"));
                            params.put("DNI",rs.getString("dni"));
                            params.put("REFERENCIA",rs.getString("referencia_operacion"));
                            Object f=rs.getObject("fecha_pago");
                            params.put("FECHA_PAGO",fecha(f));
                            params.put("HORA_PAGO",hora(f));
                        }
                    }
                }
            }
            if (filas.isEmpty()) throw new SQLException("Pago inexistente, anulado o sin aplicaciones: "+idPago);
            if (totalPago==null || totalPago.compareTo(aplicadoTotal)!=0)
                throw new SQLException("El total del pago no coincide con cuotas más mora; no se generó el comprobante.");
            String bienFinanciado = "Préstamo de dinero (sin bien asociado)";
            if (prestamos.size() == 1) {
                String descripcion = consultaEscalar(con,
                    "SELECT descripcion_bien FROM prestamo_bien_v2 WHERE id_prestamo=?",
                    prestamos.iterator().next());
                if (descripcion != null && !descripcion.trim().isEmpty())
                    bienFinanciado = descripcion.trim();
            } else if (prestamos.size() > 1) {
                bienFinanciado = "Pago aplicado a varios préstamos; consultar detalle";
            }
            params.put("BIEN_FINANCIADO", bienFinanciado);
            params.put("ID_PAGO",String.valueOf(idPago));
            params.put("TOTAL",dinero(totalPago));
            params.put("PRESTAMO_ID",prestamos.size()==1?"#"+prestamos.iterator().next():"Varios");
            params.put("CAPITAL_ORIGINAL","—");
            params.put("CUOTAS_TOTALES","—");
            params.put("CUOTAS_PAGADAS","—");
            params.put("SALDO_TOTAL","—");
            params.put("PROXIMO_VENCIMIENTO","—");
            params.put("PROXIMA_CUOTA","—");
            params.put("IMPORTE_PROXIMA_CUOTA","—");
            params.put("PORCENTAJE_PAGADO","—");
            params.put("OPERADOR","");
            String origenPago=consultaEscalar(con,"SELECT origen FROM pago WHERE id_pago=? AND estado='CONFIRMADO'",idPago);
            if(origenPago==null)throw new SQLException("El pago no está confirmado.");
            String operador=consultaEscalar(con,"SELECT CONCAT_WS(' ',u.nombre,u.apellido) FROM auditoria_operacion a JOIN usuario_v2 u ON u.id_usuario=a.id_usuario WHERE a.entidad='pago' AND a.entidad_id=? AND a.accion IN ('COBRAR_PAGO','IMPORTAR_ABONO_HISTORICO') ORDER BY a.id_auditoria LIMIT 1",idPago);
            if(operador!=null)params.put("OPERADOR",operador);
            if("HISTORICO".equals(origenPago)){params.put("REFERENCIA",String.valueOf(params.get("REFERENCIA"))+" · HISTÓRICO (sin caja actual)");}

            if (prestamos.size()==1) {
                long id=prestamos.iterator().next();
                String sqlResumen="SELECT COUNT(*) AS cantidad,"
                    +"SUM(CASE WHEN saldocuota=0 THEN 1 ELSE 0 END) AS pagadas,"
                    +"COALESCE(SUM(montocuota),0) AS total,"
                    +"COALESCE(SUM(saldocuota),0) AS saldo "
                    +"FROM cuota WHERE id_prestamo=?";
                BigDecimal total=BigDecimal.ZERO,saldo=BigDecimal.ZERO;
                try (PreparedStatement ps=con.prepareStatement(sqlResumen)) {
                    ps.setLong(1,id);
                    try (ResultSet rs=ps.executeQuery()) { if (rs.next()) {
                        total=rs.getBigDecimal("total");saldo=rs.getBigDecimal("saldo");
                        params.put("CUOTAS_TOTALES",String.valueOf(rs.getInt("cantidad")));
                        params.put("CUOTAS_PAGADAS",String.valueOf(rs.getInt("pagadas")));
                        params.put("SALDO_TOTAL",dinero(saldo));
                        if (total.signum()>0) {
                            BigDecimal porcentaje=total.subtract(saldo).multiply(new BigDecimal("100"))
                                .divide(total,2,RoundingMode.HALF_UP);
                            params.put("PORCENTAJE_PAGADO",porcentaje.toPlainString().replace('.',',')+" %");
                        }
                    } }
                }
                // El capital original se lee solo si existe una columna identificable en prestamo.
                Set<String> cprestamo=columnas(con,"prestamo");
                String cap=primera(cprestamo,"capital","monto_prestado","monto","importe_prestado","montoprestamo");
                if (cap!=null) {
                    String capital=consultaEscalar(con,"SELECT "+cap+" FROM prestamo WHERE id_prestamo=?",id);
                    if (capital!=null) try { params.put("CAPITAL_ORIGINAL",dinero(new BigDecimal(capital))); }
                    catch(NumberFormatException ignore) { /* conservar guion */ }
                }
                String orden=venc==null?"numero_cuota":venc+",numero_cuota";
                String sqlProxima="SELECT id_cuota,numero_cuota,saldocuota,"+(venc==null?"NULL":venc)+" AS vence FROM cuota WHERE id_prestamo=? ORDER BY "+orden;
                BigDecimal moraTotal=BigDecimal.ZERO;boolean primeraDeuda=true,errorMora=false;
                try(PreparedStatement ps=con.prepareStatement(sqlProxima)){
                    ps.setLong(1,id);try(ResultSet rs=ps.executeQuery()){while(rs.next()){
                        BigDecimal m;try{var e=new MoraMixtaServiceV2().consultar(con,rs.getInt(1),java.time.LocalDate.now());m=e.moraPendiente.add(e.moraPorDevengar);}catch(SQLException|RuntimeException ex){errorMora=true;continue;}
                        moraTotal=moraTotal.add(m);BigDecimal deuda=rs.getBigDecimal("saldocuota").add(m);
                        if(primeraDeuda&&deuda.signum()>0){primeraDeuda=false;params.put("PROXIMA_CUOTA","#"+rs.getInt("numero_cuota"));params.put("PROXIMO_VENCIMIENTO","#"+rs.getInt("numero_cuota")+" · "+fecha(rs.getObject("vence")));params.put("IMPORTE_PROXIMA_CUOTA",dinero(deuda));}
                    }}
                }
                if(errorMora){params.put("SALDO_TOTAL","REVISAR MORA");params.put("IMPORTE_PROXIMA_CUOTA","REVISAR");params.put("PROXIMO_VENCIMIENTO","REVISAR");}
                else params.put("SALDO_TOTAL",dinero(saldo.add(moraTotal))); 

            }
        }
        try (InputStream in=getClass().getResourceAsStream("/ReporteV2/ComprobantePagoV2.jrxml")) {
            if(in==null) throw new JRException("Falta src/ReporteV2/ComprobantePagoV2.jrxml");
            JasperReport reporte=PlantillasJasperV2.cargar("ComprobantePagoV2");
            return ReportesPremiumV2.aplicar(JasperFillManager.fillReport(reporte,params,new JRMapCollectionDataSource(filas)));
        } catch(java.io.IOException ex) {throw new JRException("Error al cerrar plantilla",ex);}
    }
    public void mostrarVistaPrevia(long idPago) throws SQLException,JRException {
        VistaV2.VisorReportePremiumV2.mostrar(preparar(idPago),false);
    }
}
