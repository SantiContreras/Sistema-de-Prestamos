
package ServicioV2;

import ModeloV2.SolicitudPrestamo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CalculadoraPrestamoV2 {

    private CalculadoraPrestamoV2() {
    }

    public static class CuotaCalculada {

        private final int numero;
        private final LocalDate vencimiento;
        private final BigDecimal importe;

        public CuotaCalculada(
                int numero,
                LocalDate vencimiento,
                BigDecimal importe) {

            this.numero = numero;
            this.vencimiento = vencimiento;
            this.importe = importe;
        }

        public int getNumero() {
            return numero;
        }

        public LocalDate getVencimiento() {
            return vencimiento;
        }

        public BigDecimal getImporte() {
            return importe;
        }
    }

    public static BigDecimal calcularTotal(
            SolicitudPrestamo solicitud) {

        validar(solicitud);

        BigDecimal interes = solicitud.getCapital()
                .multiply(solicitud.getTasaPorcentaje())
                .divide(
                        new BigDecimal("100"),
                        8,
                        RoundingMode.HALF_UP
                );

        return solicitud.getCapital()
                .add(interes)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static List<CuotaCalculada> generarCuotas(
            SolicitudPrestamo solicitud) {

        BigDecimal total = calcularTotal(solicitud);
        int cantidad = solicitud.getCantidadCuotas();

        BigDecimal cuotaBase = total.divide(
                BigDecimal.valueOf(cantidad),
                2,
                RoundingMode.DOWN
        );

        List<CuotaCalculada> cuotas = new ArrayList<>();

        BigDecimal acumulado = BigDecimal.ZERO;
        LocalDate fecha = solicitud.getFechaPrimeraCuota();

        for (int i = 1; i <= cantidad; i++) {

            BigDecimal importe;

            if (i == cantidad) {
                importe = total.subtract(acumulado);
            } else {
                importe = cuotaBase;
            }

            cuotas.add(new CuotaCalculada(
                    i, fecha, importe
            ));

            acumulado = acumulado.add(importe);

            switch (solicitud.getFrecuenciaPago()) {
                case "DIARIA":
                case "DIARIO":
                    fecha = fecha.plusDays(1);
                    break;
                case "SEMANAL":
                    fecha = fecha.plusWeeks(1);
                    break;
                case "QUINCENAL":
                    fecha = fecha.plusDays(15);
                    break;
                case "MENSUAL":
                    fecha = solicitud.getFechaPrimeraCuota()
                            .plusMonths(i);
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Frecuencia no admitida"
                    );
            }
        }

        return cuotas;
    }

    private static void validar(
            SolicitudPrestamo solicitud) {

        if (solicitud == null) {
            throw new IllegalArgumentException(
                    "La solicitud es obligatoria"
            );
        }

        if (solicitud.getIdCliente() <= 0) {
            throw new IllegalArgumentException(
                    "Cliente inválido"
            );
        }

        if (solicitud.getCapital() == null
                || solicitud.getCapital().signum() <= 0) {
            throw new IllegalArgumentException(
                    "El capital debe ser positivo"
            );
        }

        if (solicitud.getCapital().scale() > 2) {
            throw new IllegalArgumentException(
                    "El capital admite hasta 2 decimales"
            );
        }

        if (solicitud.getTasaPorcentaje() == null
                || solicitud.getTasaPorcentaje().signum() < 0) {
            throw new IllegalArgumentException(
                    "La tasa no puede ser negativa"
            );
        }

        if (solicitud.getCantidadCuotas() <= 0) {
            throw new IllegalArgumentException(
                    "Cantidad de cuotas inválida"
            );
        }

        if (solicitud.getFechaPrimeraCuota() == null) {
            throw new IllegalArgumentException(
                    "La fecha es obligatoria"
            );
        }

        String frecuencia = solicitud.getFrecuenciaPago();

        if (!"DIARIA".equals(frecuencia) && !"DIARIO".equals(frecuencia)
                && !"SEMANAL".equals(frecuencia)
                && !"QUINCENAL".equals(frecuencia)
                && !"MENSUAL".equals(frecuencia)) {
            throw new IllegalArgumentException(
                    "Frecuencia no admitida"
            );
        }

        BigDecimal total = solicitud.getCapital()
                .multiply(
                        BigDecimal.ONE.add(
                                solicitud.getTasaPorcentaje()
                                        .divide(
                                                new BigDecimal("100"),
                                                8,
                                                RoundingMode.HALF_UP
                                        )
                        )
                );

        if (total.setScale(2, RoundingMode.HALF_UP)
                .compareTo(BigDecimal.valueOf(
                        solicitud.getCantidadCuotas()
                ).multiply(new BigDecimal("0.01"))) < 0) {
            throw new IllegalArgumentException(
                    "El total es insuficiente para generar "
                    + "cuotas positivas"
            );
        }
    }
}
