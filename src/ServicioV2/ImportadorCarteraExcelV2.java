package ServicioV2;

import Config.ConexionV2;
import DaoV2.PrestamoConsultaDaoV2;
import DaoV2.PrestamoConsultaDaoV2.*;
import ModeloV2.SolicitudPrestamo;
import java.io.File;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import static ServicioV2.LectorCarteraExcelV2.*;

/** Previsualización sin escrituras. Importación atómica por crédito, nunca por celdas. */
public final class ImportadorCarteraExcelV2 {
    public record Credito(String fuente,String referencia,int cliente,int version,String nombre,BigDecimal capital,LocalDate inicio,LocalDate primera,
            String motivo,boolean reconstruir,BienFinanciadoV2 bien,List<CalculadoraPrestamoV2.CuotaCalculada> cuotas,List<AbonoHistoricoV2> abonos,BigDecimal pactado,BigDecimal saldo,BigDecimal mora){}
    public record Revision(List<Credito> creditos,List<String> errores){}
    public record Resultado(String referencia,Integer id,String mensaje){}
    private static String clave(String fuente,String referencia){return fuente.trim().toLowerCase(Locale.ROOT)+"\u0001"+referencia.trim().toLowerCase(Locale.ROOT);}
    private static String clave(Fila f){return clave(f.exigir("origen"),f.exigir("referencia"));}
    public Revision revisar(File archivo)throws Exception{
        AuditoriaOperadorV2.admin();
        Map<String,List<Fila>> hojas=new LectorCarteraExcelV2().leer(archivo);
        List<Fila> principal=hojas.get("prestamos");
        if(principal==null||principal.isEmpty())throw new IllegalArgumentException("Hoja Prestamos vacía o ausente.");
        PrestamoConsultaDaoV2 dao=new PrestamoConsultaDaoV2();
        Map<Integer,Cliente> clientes=new HashMap<>();Map<String,List<Cliente>> dni=new HashMap<>();
        for(Cliente c:dao.clientes()){clientes.put(c.id,c);dni.computeIfAbsent(c.dni.trim(),k->new ArrayList<>()).add(c);}
        Map<Integer,Plan> planes=new HashMap<>();for(Plan p:dao.planesParaMigracion(LocalDate.now()))planes.put(p.idVersion,p);
        Set<String> existentes=new HashSet<>();
        try(Connection c=ConexionV2.obtenerConexion();PreparedStatement p=c.prepareStatement("SELECT fuente,referencia_externa FROM prestamo_importacion_ref_v2");ResultSet r=p.executeQuery()){while(r.next())existentes.add(clave(r.getString(1),r.getString(2)));}
        List<String> errores=new ArrayList<>();Map<String,List<Fila>> cr=agrupar(hojas.getOrDefault("cuotas",List.of()),"Cuotas",errores),ab=agrupar(hojas.getOrDefault("abonos",List.of()),"Abonos",errores);
        List<Credito> resultado=new ArrayList<>();Set<String> vistos=new HashSet<>();
        for(Fila f:principal)try{
            String k=clave(f),fuente=f.exigir("origen"),ref=f.exigir("referencia");PrestamoServiceV2.validarReferencia(fuente,ref);
            if(!vistos.add(k))throw new IllegalArgumentException("Referencia duplicada en archivo");
            if(existentes.contains(k))throw new IllegalArgumentException("Referencia ya importada");
            Cliente cli;
            if(!f.get("id_cliente").isEmpty()){cli=clientes.get(Integer.parseInt(f.get("id_cliente")));if(cli!=null&&!f.get("dni").isEmpty()&&!cli.dni.equals(f.get("dni")))throw new IllegalArgumentException("DNI no coincide con ID");}
            else{var lista=dni.getOrDefault(f.exigir("dni"),List.of());cli=lista.size()==1?lista.get(0):null;}
            if(cli==null)throw new IllegalArgumentException("Cliente inexistente o DNI ambiguo. Registralo previamente.");
            Plan plan=planes.get(Integer.parseInt(f.exigir("id_version")));if(plan==null)throw new IllegalArgumentException("Versión de plan inexistente");
            LocalDate inicio=fecha(f.exigir("otorgamiento")),primera=fecha(f.exigir("primer_vencimiento"));
            if(inicio.isAfter(LocalDate.now())||primera.isBefore(inicio))throw new IllegalArgumentException("Fechas del contrato inválidas");
            boolean reconstruir="SI".equalsIgnoreCase(f.get("reconstruir"));
            if(!dao.versionVigenteEnFecha(plan.idVersion,inicio)&&!reconstruir)throw new IllegalArgumentException("Versión fuera de vigencia. Requiere reconstruir=SI documentado");
            String motivo=f.exigir("motivo");if(motivo.length()<15||motivo.length()>500)throw new IllegalArgumentException("Motivo de 15-500 caracteres");
            BigDecimal capital=monto(f.exigir("capital")),pactado=monto(f.exigir("total_pactado"));
            BienFinanciadoV2 bien=null;if("BIEN".equals(plan.tipo)){bien=new BienFinanciadoV2(f.exigir("descripcion_bien"),monto(f.exigir("precio_bien")),monto(f.exigir("anticipo")));bien.validar();if(bien.capitalFinanciado().compareTo(capital)!=0)throw new IllegalArgumentException("Precio menos anticipo no coincide con capital");}
            if(!("TOTAL_PLAZO".equals(plan.periodo)&&"INTERES_SIMPLE_FIJO".equals(plan.metodo)||"TOTAL".equals(plan.periodo)&&"INTERES_FIJO".equals(plan.metodo)))throw new IllegalArgumentException("Método no soportado");
            SolicitudPrestamo solicitud=new SolicitudPrestamo(cli.id,capital,plan.tasa,plan.cuotas,primera,plan.frecuencia);
            if(CalculadoraPrestamoV2.calcularTotal(solicitud).compareTo(pactado)!=0)throw new IllegalArgumentException("Total pactado no coincide con plan");
            List<CalculadoraPrestamoV2.CuotaCalculada> cuotas=new ArrayList<>();
            if(cr.containsKey(k)){for(Fila q:cr.get(k))cuotas.add(new CalculadoraPrestamoV2.CuotaCalculada(Integer.parseInt(q.exigir("numero")),fecha(q.exigir("vencimiento")),monto(q.exigir("importe"))));cuotas.sort(Comparator.comparingInt(CalculadoraPrestamoV2.CuotaCalculada::getNumero));}
            else cuotas.addAll(CalculadoraPrestamoV2.generarCuotas(solicitud));
            PrestamoServiceV2.validarCronograma(cuotas,plan.cuotas,pactado,inicio);
            if(!cuotas.get(0).getVencimiento().equals(primera))throw new IllegalArgumentException("Primer vencimiento distinto del cronograma");
            List<AbonoHistoricoV2> abonos=new ArrayList<>();
            for(Fila a:ab.getOrDefault(k,List.of()))abonos.add(new AbonoHistoricoV2(Integer.parseInt(a.exigir("numero")),fecha(a.exigir("fecha")),monto(a.exigir("importe")),a.exigir("componente").toUpperCase(Locale.ROOT)));
            BigDecimal[] saldos=validarAbonos(cuotas,abonos,plan,inicio,LocalDate.now());
            if(saldos[0].compareTo(monto(f.exigir("saldo_cuotas_esperado")))!=0||saldos[1].compareTo(monto(f.exigir("mora_esperada_hoy")))!=0)throw new IllegalArgumentException("Conciliación no coincide. Calculado cuotas "+saldos[0]+", mora hoy "+saldos[1]);
            resultado.add(new Credito(fuente,ref,cli.id,plan.idVersion,cli.nombre,capital,inicio,primera,motivo,reconstruir,bien,List.copyOf(cuotas),List.copyOf(abonos),pactado,saldos[0],saldos[1]));
        }catch(Exception e){errores.add("Prestamos fila "+f.numero()+": "+e.getMessage());}
        for(String k:cr.keySet())if(!vistos.contains(k))errores.add("Cuotas sin préstamo: "+k.replace('\u0001','/'));
        for(String k:ab.keySet())if(!vistos.contains(k))errores.add("Abonos sin préstamo: "+k.replace('\u0001','/'));
        return new Revision(List.copyOf(resultado),List.copyOf(errores));
    }
    private static Map<String,List<Fila>> agrupar(List<Fila> filas,String hoja,List<String> errores){
        Map<String,List<Fila>> out=new HashMap<>();for(Fila f:filas)try{out.computeIfAbsent(clave(f),k->new ArrayList<>()).add(f);}catch(Exception e){errores.add(hoja+" fila "+f.numero()+": "+e.getMessage());}return out;
    }
    public static BigDecimal[] validarAbonos(List<CalculadoraPrestamoV2.CuotaCalculada> cuotas,List<AbonoHistoricoV2> abonos,Plan p,LocalDate inicio,LocalDate hoy){
        Map<Integer,List<AbonoHistoricoV2>> porCuota=new HashMap<>();
        for(var a:abonos){if(a.numeroCuota>cuotas.size()||a.fecha.isBefore(inicio)||a.fecha.isAfter(hoy))throw new IllegalArgumentException("Abono fuera de contrato: cuota "+a.numeroCuota);porCuota.computeIfAbsent(a.numeroCuota,k->new ArrayList<>()).add(a);}
        BigDecimal saldo=BigDecimal.ZERO,mora=BigDecimal.ZERO;
        for(var q:cuotas){
            var lista=porCuota.getOrDefault(q.getNumero(),List.of());List<CalculadoraMoraV2.Abono> ordinarios=new ArrayList<>();BigDecimal reducido=BigDecimal.ZERO;
            for(var a:lista)if("CUOTA".equals(a.componente))ordinarios.add(new CalculadoraMoraV2.Abono(a.fecha,a.importe));
            List<AbonoHistoricoV2> otros=lista.stream().filter(a->!"CUOTA".equals(a.componente)).sorted(Comparator.comparing(a->a.fecha)).toList();
            for(var a:otros){reducido=reducido.add(a.importe);var r=CalculadoraMoraV2.calcular(q.getVencimiento(),a.fecha,q.getImporte(),p.mora?p.tasaMora:BigDecimal.ZERO,p.gracia,p.mora?p.topeMora:BigDecimal.ZERO,p.retro,ordinarios);
                if(r.moraCalculada.compareTo(reducido)<0)throw new IllegalArgumentException("Mora histórica supera cargo contractual: cuota "+q.getNumero()+" en "+a.fecha);}
            var r=CalculadoraMoraV2.calcular(q.getVencimiento(),hoy,q.getImporte(),p.mora?p.tasaMora:BigDecimal.ZERO,p.gracia,p.mora?p.topeMora:BigDecimal.ZERO,p.retro,ordinarios);
            saldo=saldo.add(r.saldoCuota);mora=mora.add(r.moraCalculada.subtract(reducido));
        }
        return new BigDecimal[]{saldo,mora};
    }
    public List<Resultado> importar(Revision r){
        AuditoriaOperadorV2.admin();
        if(!r.errores.isEmpty()||r.creditos.isEmpty())throw new IllegalArgumentException("Corregí los errores de la revisión primero.");
        List<Resultado> out=new ArrayList<>();
        for(Credito x:r.creditos)try{
            int id=new PrestamoServiceV2().registrarHistoricoCompleto(x.cliente,x.version,x.capital,x.inicio,x.primera,x.motivo,x.abonos,x.reconstruir,x.bien,x.cuotas,x.fuente,x.referencia);
            out.add(new Resultado(x.referencia,id,"REGISTRADO"));
        }catch(Exception e){out.add(new Resultado(x.referencia,null,"NO CONFIRMADO: "+e.getMessage()+"; verificá referencia antes de reintentar"));}
        return out;
    }
}
