package ServicioV2;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Cálculo puro de mora: no registra ni modifica pagos. */
public final class CalculadoraMoraV2 {
    private CalculadoraMoraV2() {}

    public static final class Abono {
        public final LocalDate fecha;
        public final BigDecimal importe;
        public Abono(LocalDate fecha, BigDecimal importe) {
            this.fecha = Objects.requireNonNull(fecha);
            this.importe = Objects.requireNonNull(importe);
            if (importe.signum() <= 0) throw new IllegalArgumentException("Abono debe ser positivo");
        }
    }

    public static final class Resultado {
        public final BigDecimal saldoCuota;
        public final BigDecimal moraCalculada;
        public final long diasAtraso;
        public final long diasGravados;
        Resultado(BigDecimal saldoCuota, BigDecimal moraCalculada, long diasAtraso, long diasGravados) {
            this.saldoCuota = saldoCuota; this.moraCalculada = moraCalculada;
            this.diasAtraso = diasAtraso; this.diasGravados = diasGravados;
        }
    }

    /**
     * @param tasaDiariaPorcentaje Ej.: 0.03 significa 0,03% diario.
     * @param topePorcentaje Ej.: 20 significa 20% del importe original de la cuota.
     * @param retroactiva Si true, superada la gracia cobra desde el día siguiente al vencimiento.
     * @param abonos Aplicaciones a CUOTA confirmadas, con fecha efectiva; NO incluir pagos de mora.
     * @param fechaCorte Fecha para consulta (no usar reloj del sistema dentro del cálculo).
     */
    public static Resultado calcular(LocalDate vencimiento, LocalDate fechaCorte,
            BigDecimal importeCuota, BigDecimal tasaDiariaPorcentaje, int diasGracia,
            BigDecimal topePorcentaje, boolean retroactiva, List<Abono> abonos) {
        Objects.requireNonNull(vencimiento); Objects.requireNonNull(fechaCorte);
        Objects.requireNonNull(importeCuota); Objects.requireNonNull(tasaDiariaPorcentaje);
        Objects.requireNonNull(topePorcentaje); Objects.requireNonNull(abonos);
        if (importeCuota.signum() <= 0 || tasaDiariaPorcentaje.signum() < 0 ||
            topePorcentaje.signum() < 0 || diasGracia < 0)
            throw new IllegalArgumentException("Parámetros de mora inválidos");
        List<Abono> ordenados = new ArrayList<>(abonos);
        ordenados.sort(Comparator.comparing(a -> a.fecha));
        BigDecimal saldo = importeCuota;
        BigDecimal mora = BigDecimal.ZERO;
        BigDecimal factor = tasaDiariaPorcentaje.divide(new BigDecimal("100"), 12, RoundingMode.HALF_UP);
        long atraso = Math.max(0, ChronoUnit.DAYS.between(vencimiento, fechaCorte));
        LocalDate inicio = vencimiento.plusDays(retroactiva && atraso > diasGracia ? 1 : (long)diasGracia + 1);
        long diasGravados = 0;
        int indice = 0;
        // Abonos anteriores al inicio de la mora disminuyen la base inicial.
        while (indice < ordenados.size() && ordenados.get(indice).fecha.isBefore(inicio)) {
            Abono a = ordenados.get(indice++);
            if (!a.fecha.isAfter(fechaCorte)) saldo = saldo.subtract(a.importe);
        }
        if (saldo.signum() < 0) throw new IllegalArgumentException("Abonos superan importe de cuota");
        // Se devenga por día sobre saldo al comienzo del día; abonos del día reducen la base del día siguiente.
        for (LocalDate dia = inicio; !dia.isAfter(fechaCorte); dia = dia.plusDays(1)) {
            if (saldo.signum() > 0) {
                mora = mora.add(saldo.multiply(factor));
                diasGravados++;
            }
            while (indice < ordenados.size() && ordenados.get(indice).fecha.equals(dia)) {
                saldo = saldo.subtract(ordenados.get(indice++).importe);
                if (saldo.signum() < 0) throw new IllegalArgumentException("Abonos superan importe de cuota");
            }
        }
        // Abonos de hoy o anteriores cuando aún no comenzó la mora.
        if (fechaCorte.isBefore(inicio)) {
            saldo = importeCuota;
            for (Abono a : ordenados) if (!a.fecha.isAfter(fechaCorte)) saldo = saldo.subtract(a.importe);
        }
        if (saldo.signum() < 0) throw new IllegalArgumentException("Abonos superan importe de cuota");
        BigDecimal tope = importeCuota.multiply(topePorcentaje).divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP);
        return new Resultado(saldo.setScale(2, RoundingMode.HALF_UP),
            mora.min(tope).setScale(2, RoundingMode.HALF_UP), atraso, diasGravados);
    }
}
