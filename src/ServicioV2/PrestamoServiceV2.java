package ServicioV2;
import DaoV2.PrestamoDaoV2;
import DaoV2.PrestamoDaoV2.PlanActivo;
import ModeloV2.PrestamoV2;
import ModeloV2.PrestamoCondicionV2;
import ModeloV2.SolicitudPrestamo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
/** Otorgamiento atomico de efectivo y bienes financiados. */
public final class PrestamoServiceV2 {
    private final PrestamoDaoV2 dao=new PrestamoDaoV2();
    public int registrarPrestamo(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,LocalDate fechaPrimeraCuota) throws SQLException {
        return registrarPrestamo(idCliente,idVersionPlan,capital,fechaInicio,fechaPrimeraCuota,null);
    }
    public int registrarPrestamo(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,LocalDate fechaPrimeraCuota,String justificacion) throws SQLException {
        return registrarPrestamo(idCliente,idVersionPlan,capital,fechaInicio,fechaPrimeraCuota,justificacion,null);
    }
    /** Migración histórica: no genera un desembolso nuevo en caja. */
    public int registrarHistorico(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,
            LocalDate fechaPrimeraCuota,String motivo,java.util.List<AbonoHistoricoV2> abonos) throws SQLException {
        if(fechaInicio==null || fechaInicio.isAfter(LocalDate.now())) throw new IllegalArgumentException("Otorgamiento histórico inválido");
        if(fechaPrimeraCuota==null || fechaPrimeraCuota.isBefore(fechaInicio)) throw new IllegalArgumentException("Primer vencimiento anterior al otorgamiento");
        if(motivo==null || motivo.trim().length()<15) throw new IllegalArgumentException("Motivo de migración: mínimo 15 caracteres");
        return registrarHistorico(idCliente,idVersionPlan,capital,fechaInicio,fechaPrimeraCuota,motivo,abonos,false);
    }
    public int registrarHistorico(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,
            LocalDate fechaPrimeraCuota,String motivo,java.util.List<AbonoHistoricoV2> abonos,boolean reconstruccionAutorizada) throws SQLException {
        if(fechaInicio==null || fechaInicio.isAfter(LocalDate.now()))throw new IllegalArgumentException("Otorgamiento histórico inválido");
        if(fechaPrimeraCuota==null || fechaPrimeraCuota.isBefore(fechaInicio))throw new IllegalArgumentException("Primer vencimiento anterior al otorgamiento");
        if(motivo==null || motivo.trim().length()<15)throw new IllegalArgumentException("Motivo de migración: mínimo 15 caracteres");
        return registrarInterno(idCliente,idVersionPlan,capital,fechaInicio,fechaPrimeraCuota,motivo,null,true,abonos,reconstruccionAutorizada,null,null,null);
    }
    public int registrarPrestamo(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,LocalDate fechaPrimeraCuota,String justificacion,BienFinanciadoV2 bien) throws SQLException {
        return registrarInterno(idCliente,idVersionPlan,capital,fechaInicio,fechaPrimeraCuota,justificacion,bien,false,java.util.Collections.emptyList(),false,null,null,null);
    }
    /** Contrato completo documentado, con importes/fechas reales y clave externa única. */
    public int registrarHistoricoCompleto(int cliente,int version,BigDecimal capital,LocalDate inicio,LocalDate primera,String motivo,List<AbonoHistoricoV2> abonos,boolean reconstruir,BienFinanciadoV2 bien,List<CalculadoraPrestamoV2.CuotaCalculada> cronograma,String fuente,String referencia)throws SQLException{
        if(inicio==null||inicio.isAfter(LocalDate.now())||primera==null||primera.isBefore(inicio))throw new IllegalArgumentException("Fechas históricas inválidas");
        if(motivo==null||motivo.trim().length()<15||motivo.length()>500)throw new IllegalArgumentException("Motivo de migración: 15 a 500 caracteres");
        validarReferencia(fuente,referencia);
        return registrarInterno(cliente,version,capital,inicio,primera,motivo,bien,true,abonos,reconstruir,cronograma,fuente.trim(),referencia.trim());
    }
    public static void validarReferencia(String fuente,String referencia){
        if(fuente==null||fuente.isBlank()||fuente.length()>80||referencia==null||referencia.isBlank()||referencia.length()>120)throw new IllegalArgumentException("Origen (1-80) y referencia externa (1-120) obligatorios");
    }
    public static void validarCronograma(List<CalculadoraPrestamoV2.CuotaCalculada> cuotas,int cantidad,BigDecimal total,LocalDate inicio){
        if(cuotas==null||cuotas.size()!=cantidad)throw new IllegalArgumentException("Cantidad de cuotas no coincide con el contrato");
        BigDecimal suma=BigDecimal.ZERO;LocalDate anterior=inicio;int n=0;
        for(var q:cuotas){if(q.getNumero()!=++n||q.getVencimiento()==null||q.getVencimiento().isBefore(anterior)||q.getImporte()==null||q.getImporte().signum()<=0||q.getImporte().scale()>2)throw new IllegalArgumentException("Cronograma inválido en cuota "+n);
            anterior=q.getVencimiento();suma=suma.add(q.getImporte());}
        if(suma.compareTo(total)!=0)throw new IllegalArgumentException("Cronograma suma "+suma+"; contrato exige "+total);
    }
    private int registrarInterno(int idCliente,int idVersionPlan,BigDecimal capital,LocalDate fechaInicio,LocalDate fechaPrimeraCuota,String justificacion,BienFinanciadoV2 bien,boolean historico,java.util.List<AbonoHistoricoV2> abonos,boolean reconstruccionAutorizada,List<CalculadoraPrestamoV2.CuotaCalculada> cronograma,String fuente,String referencia) throws SQLException {
        SeguridadV2.SesionV2.UsuarioActual usuarioAutorizante=SeguridadV2.SesionV2.exigir();
        if(!usuarioAutorizante.administrador())throw new SecurityException("Solo un administrador puede otorgar préstamos");
        if(idCliente<=0 || idVersionPlan<=0)throw new IllegalArgumentException("Cliente o version invalidos");
        if(capital==null || capital.signum()<=0 || capital.scale()>2)throw new IllegalArgumentException("Capital positivo, maximo 2 decimales");
        if(fechaInicio==null || fechaPrimeraCuota==null || fechaPrimeraCuota.isBefore(fechaInicio))throw new IllegalArgumentException("Fechas invalidas");
        try(Connection c=dao.abrir()){
            c.setAutoCommit(false);
            try{
                dao.validarCliente(c,idCliente);
                if(fuente!=null)try(java.sql.PreparedStatement ck=c.prepareStatement("SELECT id_prestamo FROM prestamo_importacion_ref_v2 WHERE fuente=? AND referencia_externa=?")){
                    ck.setString(1,fuente);ck.setString(2,referencia);try(java.sql.ResultSet r=ck.executeQuery()){if(r.next())throw new SQLException("Referencia ya importada: préstamo #"+r.getInt(1));}
                }
                PreAuditoriaPrestamoV2 auditoria=new PreAuditoriaPrestamoV2();
                PreAuditoriaPrestamoV2.Evaluacion evaluacion=auditoria.consultar(c,idCliente);
                if(evaluacion.requiereJustificacion() && (justificacion==null || justificacion.trim().length()<15))
                    throw new SQLException("El cliente ya tiene deuda o prestamos: se requiere una justificacion de al menos 15 caracteres para aprobar.");
                if(justificacion!=null && justificacion.length()>500)
                    throw new SQLException("La justificacion no puede superar 500 caracteres.");
                boolean planHistoricamenteVigente;
                try(java.sql.PreparedStatement pv=c.prepareStatement("SELECT COUNT(*) FROM plan_financiacion_version WHERE id_version=? AND vigencia_desde<=? AND (vigencia_hasta IS NULL OR vigencia_hasta>=?)")){
                    pv.setInt(1,idVersionPlan);pv.setDate(2,java.sql.Date.valueOf(fechaInicio));pv.setDate(3,java.sql.Date.valueOf(fechaInicio));
                    try(java.sql.ResultSet rr=pv.executeQuery()){rr.next();planHistoricamenteVigente=rr.getInt(1)>0;}
                }
                if(historico && !planHistoricamenteVigente && !reconstruccionAutorizada)
                    throw new SQLException("El plan no existía en esa fecha. Se requiere confirmación expresa de reconstrucción contractual.");
                PlanActivo p=historico?dao.planVersionMigracion(c,idVersionPlan):dao.planVigente(c,idVersionPlan,fechaInicio);
                boolean compatible=("TOTAL_PLAZO".equals(p.periodo)&&"INTERES_SIMPLE_FIJO".equals(p.metodo)) || ("TOTAL".equals(p.periodo)&&"INTERES_FIJO".equals(p.metodo));
                if(!compatible)throw new SQLException("Metodo financiero no soportado: "+p.metodo+" / "+p.periodo);
                boolean esBien="BIEN".equalsIgnoreCase(p.tipo);
                if(esBien){
                    if(bien==null)throw new SQLException("Falta registrar el bien y el anticipo.");
                    bien.validar();
                    if(bien.capitalFinanciado().compareTo(capital)!=0)
                        throw new SQLException("El capital debe coincidir con precio menos anticipo.");
                }else if(bien!=null)throw new SQLException("Un plan de efectivo no admite datos de un bien.");
                String tipo;
                if(esBien)tipo="BIEN";
                else if("NORMAL".equalsIgnoreCase(p.tipo)||"PRESTAMO_PERSONAL".equalsIgnoreCase(p.tipo))tipo="NORMAL";
                else if("DIFERENCIADO".equalsIgnoreCase(p.tipo))tipo="DIFERENCIADO";
                else throw new SQLException("Tipo de plan no implementado: "+p.tipo);
                SolicitudPrestamo solicitud=new SolicitudPrestamo(idCliente,capital,p.tasa,p.cuotas,fechaPrimeraCuota,p.frecuencia);
                BigDecimal total=CalculadoraPrestamoV2.calcularTotal(solicitud);
                List<CalculadoraPrestamoV2.CuotaCalculada> cuotas=CalculadoraPrestamoV2.generarCuotas(solicitud);
                if(historico&&cronograma!=null){validarCronograma(cronograma,p.cuotas,total,fechaInicio);if(!cronograma.get(0).getVencimiento().equals(fechaPrimeraCuota))throw new SQLException("Primer vencimiento no coincide con el cronograma");cuotas=cronograma;}
                if(cuotas.size()!=p.cuotas)throw new SQLException("Numero de cuotas inconsistente");
                BigDecimal suma=BigDecimal.ZERO;for(CalculadoraPrestamoV2.CuotaCalculada q:cuotas)suma=suma.add(q.getImporte());
                if(suma.compareTo(total)!=0)throw new SQLException("Las cuotas no suman el total pactado");
                BigDecimal multiplicador=total.divide(capital,8,RoundingMode.HALF_UP);
                PrestamoV2 nuevo=new PrestamoV2(0,idCliente,fechaInicio,capital,total,multiplicador,p.cuotas,"VIGENTE",p.frecuencia,tipo);
                int id=dao.insertarPrestamo(c,nuevo);
                dao.insertarCondicion(c,new PrestamoCondicionV2(id,p.idVersion,p.cuotas,capital,p.tasa,total,p.periodo,p.metodo));
                dao.insertarCuotas(c,id,cuotas);
                if(esBien)dao.insertarBienFinanciado(c,id,bien);
                else if(!historico) dao.desembolso(c,id,capital);
                if(historico){
                    long ultimo=new ImportacionAbonosV2().registrar(c,id,idCliente,abonos,fechaInicio);
                    if(ultimo>0)new CierreCreditoServiceV2().conciliar(c,id,ultimo);
                    if(fuente!=null)try(java.sql.PreparedStatement ps=c.prepareStatement("INSERT INTO prestamo_importacion_ref_v2(fuente,referencia_externa,id_prestamo,id_usuario) VALUES(?,?,?,?)")){
                        ps.setString(1,fuente);ps.setString(2,referencia);ps.setInt(3,id);ps.setInt(4,usuarioAutorizante.id);ps.executeUpdate();
                    }
                }
                auditoria.registrar(c,idCliente,id,evaluacion,justificacion,usuarioAutorizante.id);
                if(historico){
                    try(java.sql.PreparedStatement aud=c.prepareStatement("INSERT INTO auditoria_operacion(accion,entidad,entidad_id,detalle,id_usuario) VALUES ('IMPORTAR_PRESTAMO_HISTORICO','prestamo',?,?,?)")){
                        aud.setInt(1,id);aud.setString(2,"Origen=HISTORICO; reconstruccion="+(!planHistoricamenteVigente)+"; versionPlan="+idVersionPlan+"; motivo="+justificacion);
                        aud.setInt(3,usuarioAutorizante.id);aud.executeUpdate();
                    }
                }
                dao.auditar(c,id,tipo,usuarioAutorizante.id);
                c.commit();return id;
            }catch(Exception e){try{c.rollback();}catch(SQLException x){e.addSuppressed(x);}if(e instanceof SQLException)throw (SQLException)e;if(e instanceof RuntimeException)throw (RuntimeException)e;throw new SQLException("Fallo otorgamiento",e);}
            finally{c.setAutoCommit(true);}
        }
    }
}
