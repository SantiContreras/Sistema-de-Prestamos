package ModeloV2;

import java.math.BigDecimal;

public final class PrestamoCondicionV2 {

    public final int idPrestamo, idVersion, cantidadCuotas;
    public final BigDecimal capital, tasa, total;
    public final String periodo, metodo;

    public PrestamoCondicionV2(int idPrestamo, int idVersion, int cantidadCuotas, BigDecimal capital, BigDecimal tasa, BigDecimal total, String periodo, String metodo) {
        this.idPrestamo = idPrestamo;
        this.idVersion = idVersion;
        this.cantidadCuotas = cantidadCuotas;
        this.capital = capital;
        this.tasa = tasa;
        this.total = total;
        this.periodo = periodo;
        this.metodo = metodo;
    }
}
