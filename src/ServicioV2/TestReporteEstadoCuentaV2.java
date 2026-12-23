
package ServicioV2;

public class TestReporteEstadoCuentaV2 {

    public static void main(String[] args) {

        try {

            ReporteEstadoCuentaV2 reporte =
                    new ReporteEstadoCuentaV2();

            reporte.generarReporte(1);

            System.out.println(
                    "REPORTE GENERADO CORRECTAMENTE");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
