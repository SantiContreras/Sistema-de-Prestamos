package ServicioV2;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/** Agrupa una fotografía de cartera, sin crear devengos ni cambiar pagos. */
public final class AgendaOperativaV2 {
    private AgendaOperativaV2(){}
    public enum Periodo {
        PARA_COBRAR("Para cobrar hoy"), VENCIDAS("Vencidas"), HOY("Vencen hoy"),
        PROXIMAS("Próximos 7 días"), MES("Resto del mes"), TODAS("Todas pendientes"), REVISAR("Revisar");
        final String texto; Periodo(String texto){this.texto=texto;}
        @Override public String toString(){return texto;}
    }
    public record Fila(AgendaCuotasV2.Cuota primeraPeriodo, AgendaCuotasV2.Cuota primeraPendiente,
            int cantidad, BigDecimal importeConocido, int revisar, AgendaCuotasV2.Cuota primeraRevision) {
        public boolean necesitaRevision(){return revisar>0 || primeraPendiente==null || problema(primeraPendiente);}
        public int prestamo(){return primeraPeriodo.prestamo;}
        public AgendaCuotasV2.Cuota objetivo(){
            if(primeraPendiente!=null&&problema(primeraPendiente))return primeraPendiente;
            return primeraRevision!=null?primeraRevision:primeraPendiente;
        }
    }
    public record Resumen(int prestamos,int cuotas,BigDecimal conocido,int revisar){}
    private static final Comparator<AgendaCuotasV2.Cuota> ORDEN = Comparator
        .comparing((AgendaCuotasV2.Cuota q)->q.vencimiento,Comparator.nullsFirst(Comparator.naturalOrder()))
        .thenComparingInt(q->q.numero).thenComparingInt(q->q.id);
    static boolean problema(AgendaCuotasV2.Cuota q){
        return q.mora==null || q.saldo==null || q.saldo.signum()<0 || q.mora.signum()<0 ||
                (!"VIGENTE".equals(q.estadoPrestamo) && q.total()!=null && q.total().signum()>0
                 && "FINALIZADO".equals(q.estadoPrestamo));
    }
    private static boolean pendiente(AgendaCuotasV2.Cuota q){
        return ("VIGENTE".equals(q.estadoPrestamo) && (problema(q)||q.cobrable()))
            || ("FINALIZADO".equals(q.estadoPrestamo)&&problema(q));
    }
    private static boolean incluye(AgendaCuotasV2.Cuota q,Periodo p,LocalDate hoy){
        if(p==Periodo.REVISAR)return problema(q);
        if(!"VIGENTE".equals(q.estadoPrestamo)||q.vencimiento==null)return false;
        LocalDate v=q.vencimiento;
        return switch(p){
            case PARA_COBRAR -> !v.isAfter(hoy);
            case VENCIDAS -> v.isBefore(hoy);
            case HOY -> v.equals(hoy);
            case PROXIMAS -> v.isAfter(hoy)&&!v.isAfter(hoy.plusDays(7));
            case MES -> v.isAfter(hoy)&&YearMonth.from(v).equals(YearMonth.from(hoy));
            case TODAS -> true;
            default -> false;
        };
    }
    public static List<Fila> agrupar(List<AgendaCuotasV2.Cuota> cuotas,Periodo periodo,LocalDate hoy){
        Map<Integer,List<AgendaCuotasV2.Cuota>> grupos=cuotas.stream().filter(AgendaOperativaV2::pendiente)
                .collect(Collectors.groupingBy(q->q.prestamo));
        List<Fila> filas=new ArrayList<>();
        for(var grupo:grupos.values()){
            grupo.sort(ORDEN);
            List<AgendaCuotasV2.Cuota> coincidencias=grupo.stream().filter(q->incluye(q,periodo,hoy)).toList();
            if(coincidencias.isEmpty())continue;
            BigDecimal suma=BigDecimal.ZERO;int revisar=0;
            for(var q:coincidencias){
                if(problema(q))revisar++;
                else suma=suma.add(q.total());
            }
            filas.add(new Fila(coincidencias.getFirst(),grupo.getFirst(),coincidencias.size(),suma,revisar,coincidencias.stream().filter(AgendaOperativaV2::problema).findFirst().orElse(null)));
        }
        filas.sort(Comparator.comparing(Fila::primeraPeriodo,ORDEN).thenComparingInt(Fila::prestamo));
        return filas;
    }
    public static Resumen resumir(List<Fila> filas){
        BigDecimal suma=BigDecimal.ZERO;int cuotas=0,revisar=0;
        for(Fila f:filas){suma=suma.add(f.importeConocido());cuotas+=f.cantidad();revisar+=f.revisar();}
        return new Resumen(filas.size(),cuotas,suma,revisar);
    }
}
