package ModeloV2;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class CuotaV2 {

    public final int idCuota, idPrestamo, numero;
    public final LocalDate vencimiento;
    public final BigDecimal importe, abonado, saldo;
    public final String estado;

    public CuotaV2(int idCuota, int idPrestamo, int numero, LocalDate vencimiento, BigDecimal importe, BigDecimal abonado, BigDecimal saldo, String estado) {
        this.idCuota = idCuota;
        this.idPrestamo = idPrestamo;
        this.numero = numero;
        this.vencimiento = vencimiento;
        this.importe = importe;
        this.abonado = abonado;
        this.saldo = saldo;
        this.estado = estado;
    }
}
