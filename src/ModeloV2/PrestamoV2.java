package ModeloV2;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Registro financiero persistido, distinto de una solicitud de simulacion.
 */
public final class PrestamoV2 {

    public final int idPrestamo, idCliente, cantidadCuotas;
    public final LocalDate fechaInicio;
    public final BigDecimal capital, totalPagar, multiplicador;
    public final String estado, frecuencia, tipo;

    public PrestamoV2(int idPrestamo, int idCliente, LocalDate fechaInicio, BigDecimal capital, BigDecimal totalPagar, BigDecimal multiplicador, int cantidadCuotas, String estado, String frecuencia, String tipo) {
        this.idPrestamo = idPrestamo;
        this.idCliente = idCliente;
        this.fechaInicio = fechaInicio;
        this.capital = capital;
        this.totalPagar = totalPagar;
        this.multiplicador = multiplicador;
        this.cantidadCuotas = cantidadCuotas;
        this.estado = estado;
        this.frecuencia = frecuencia;
        this.tipo = tipo;
    }
}
