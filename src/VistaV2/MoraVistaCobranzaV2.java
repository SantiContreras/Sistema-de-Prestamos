package VistaV2;

import ServicioV2.ConsultaMoraV2;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;

/** Vista informativa, sin escrituras ni alteración del cobro. */
public final class MoraVistaCobranzaV2 {
    private MoraVistaCobranzaV2() {}
    /** Estado de la cuota ordinaria. Nunca se mezcla con la mora. */
    public static String estadoOperativo(String estado, LocalDate vencimiento, BigDecimal saldo, int idCuota) {
        return estadoVisible(estado, vencimiento, saldo);
    }
    public static String estadoVisible(String estado, LocalDate vencimiento, BigDecimal saldo) {
        if (saldo != null && saldo.signum() == 0) return "PAGADA";
        if ("PARCIAL".equalsIgnoreCase(estado)) return "PARCIAL";
        if (saldo != null && saldo.signum() > 0 && vencimiento != null
                && vencimiento.isBefore(LocalDate.now())) return "VENCIDA";
        return estado == null ? "PENDIENTE" : estado;
    }
    public static BigDecimal moraPendiente(int idCuota) {
        try {
            return new ServicioV2.CobranzaMixtaV2().simularCuota(idCuota, LocalDate.now()).mora;
        } catch (Exception ex) { return BigDecimal.ZERO; }
    }
    public static String estadoMora(int idCuota) {
        try {
            ConsultaMoraV2.Vista v = new ConsultaMoraV2().consultar(idCuota, LocalDate.now());
            if (!v.habilitada) return "NO APLICA";
            return new ServicioV2.CobranzaMixtaV2().simularCuota(idCuota,LocalDate.now()).mora.signum() > 0 ? "PENDIENTE" : "AL DÍA";
        } catch (Exception ex) { return "REVISAR"; }
    }
    public static String etiquetaPendiente(int idCuota) {
        try {
            BigDecimal mora = new ServicioV2.CobranzaMixtaV2().simularCuota(idCuota, LocalDate.now()).mora;
            NumberFormat f = NumberFormat.getCurrencyInstance(new Locale("es", "AR"));
            return f.format(mora);
        } catch (Exception ex) { return "Error consulta"; }
    }
    public static String etiqueta(int idCuota) {
        return etiquetaPendiente(idCuota);
    }
}
