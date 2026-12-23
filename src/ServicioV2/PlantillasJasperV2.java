package ServicioV2;

import java.io.InputStream;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.engine.JasperReport;

/** Carga plantillas precompiladas desde el JAR, sin compilar en el EXE. */
public final class PlantillasJasperV2 {
    private PlantillasJasperV2() { }

    public static JasperReport cargar(String nombre) throws JRException {
        // Priorizar el JRXML actualizado para evitar plantillas .jasper obsoletas.
        String fuente = "/ReporteV2/" + nombre + ".jrxml";
        try (InputStream jrxml = PlantillasJasperV2.class.getResourceAsStream(fuente)) {
            if (jrxml != null) {
                return JasperCompileManager.compileReport(jrxml);
            }
        } catch (java.io.IOException ex) {
            throw new JRException("No se pudo leer " + fuente, ex);
        }
        String recurso = "/ReporteV2/" + nombre + ".jasper";
        try (InputStream in = PlantillasJasperV2.class.getResourceAsStream(recurso)) {
            if (in == null) {
                throw new JRException("No se encontró " + recurso + " dentro del JAR. "
                        + "Ejecutá Clean and Build en NetBeans y verificá los recursos.");
            }
            Object obj = JRLoader.loadObject(in);
            if (!(obj instanceof JasperReport)) {
                throw new JRException("El recurso no es un reporte Jasper válido: " + recurso);
            }
            return (JasperReport) obj;
        } catch (java.io.IOException ex) {
            throw new JRException("No se pudo leer " + recurso, ex);
        }
    }
}
