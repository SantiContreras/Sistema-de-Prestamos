
package ModeloV2;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SolicitudPrestamo {

    private final int idCliente;
    private final BigDecimal capital;
    private final BigDecimal tasaPorcentaje;
    private final int cantidadCuotas;                                                                                                                                                                           
    private final LocalDate fechaPrimeraCuota;
    private final String frecuenciaPago;

    public SolicitudPrestamo(
            int idCliente,                                                                                                                                                                      
            BigDecimal capital,
            BigDecimal tasaPorcentaje,
            int cantidadCuotas,
            LocalDate fechaPrimeraCuota,
            String frecuenciaPago) {

        this.idCliente = idCliente;
        this.capital = capital;
        this.tasaPorcentaje = tasaPorcentaje;
        this.cantidadCuotas = cantidadCuotas;
        this.fechaPrimeraCuota = fechaPrimeraCuota;
        this.frecuenciaPago = frecuenciaPago;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public BigDecimal getCapital() {
        return capital;
    }

    public BigDecimal getTasaPorcentaje() {
        return tasaPorcentaje;
    }

    public int getCantidadCuotas() {
        return cantidadCuotas;
    }

    public LocalDate getFechaPrimeraCuota() {
        return fechaPrimeraCuota;
    }

    public String getFrecuenciaPago() {
        return frecuenciaPago;
    }
}
