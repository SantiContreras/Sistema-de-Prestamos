package ServicioV2;

import Config.ConexionV2;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.Collections;
import javax.swing.JOptionPane;

/** Ejecutar desde NetBeans con sesión ADMIN activa. Solo para una BD de pruebas. */
public final class TestPrestamoMoraV2 {
    private static final int VERSION_MORA = 24; // Respaldo 15/11/2026: 0,03% diario, gracia 3, tope 20%
    private TestPrestamoMoraV2() {}

    public static void main(String[] args) {
        try {
            LocalDate hoy = LocalDate.now();
            LocalDate inicio = hoy.minusDays(45);
            LocalDate primerVencimiento = hoy.minusDays(44);
            System.out.println("ATENCION: el plan 24 tiene vigencia desde 2026-11-10 en el respaldo.");
            System.out.println("Para generar varias cuotas vencidas, esta prueba requiere RECONSTRUCCION HISTORICA autorizada.");
            System.out.println("No ejecutar sobre una base de producción.");
            String idTexto = JOptionPane.showInputDialog(null,
                    "ID de CLIENTE DE PRUEBA existente (no uses un cliente real):", "Test mora", JOptionPane.QUESTION_MESSAGE);
            if (idTexto == null) return;
            int idCliente = Integer.parseInt(idTexto.trim());
            if (idCliente <= 0) throw new IllegalArgumentException("ID inválido");
            String aviso = "Se creará un préstamo HISTÓRICO de prueba de $100.000 con versión 24.\n"
                    + "Inicio: " + inicio + " | Primera cuota: " + primerVencimiento + "\n"
                    + "El plan puede no haber estado vigente en esa fecha.\n"
                    + "Esto RECONSTRUYE condiciones contractuales para pruebas.\n"
                    + "Solo en una COPIA de prestamin_v2. ¿Confirmás?";
            if (JOptionPane.showConfirmDialog(null, aviso, "Confirmación de prueba", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
            // El servicio exige una sesión de administrador ya iniciada.
            int id = new PrestamoServiceV2().registrarHistorico(idCliente, VERSION_MORA,
                    new BigDecimal("100000.00"), inicio, primerVencimiento,
                    "SIMULACION CONTROLADA DE MORA - NO ES CREDITO REAL",
                    Collections.<AbonoHistoricoV2>emptyList(), true);
            System.out.println("\nPRÉSTAMO DE PRUEBA CREADO: #" + id);
            System.out.println("Cuota | Vencimiento | Saldo cuota | Días atraso | Días gravados | Mora teórica | Total teórico");
            ConsultaMoraV2 consulta = new ConsultaMoraV2();
            try (Connection con = ConexionV2.obtenerConexion();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT id_cuota FROM cuota WHERE id_prestamo=? ORDER BY numero_cuota")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ConsultaMoraV2.Vista v = consulta.consultar(con, rs.getInt(1), hoy);
                        System.out.printf("%5d | %s | %11s | %11d | %13d | %12s | %13s%n",
                                v.numeroCuota, v.vencimiento, v.saldoCuota, v.diasAtraso,
                                v.diasGravados, v.moraCalculada,
                                v.saldoCuota.add(v.moraCalculada));
                    }
                }
            }
            JOptionPane.showMessageDialog(null, "Préstamo de prueba #" + id
                    + " creado. Consultá la consola de NetBeans y buscá ese número en Cobranzas.\n"
                    + "Los importes de mora son TEÓRICOS; no se registraron cargos ni pagos.");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null, "No se pudo completar el test: " + ex.getMessage(),
                    "Test mora", JOptionPane.ERROR_MESSAGE);
        }
    }
}
