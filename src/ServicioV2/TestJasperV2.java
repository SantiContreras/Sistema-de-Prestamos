
package ServicioV2;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;

public class TestJasperV2 {

    public static void main(String[] args) {

        try {

            String jrxml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <jasperReport
                    xmlns="http://jasperreports.sourceforge.net/jasperreports"
                    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                    xsi:schemaLocation="http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd"
                    name="TestPrestaminV2"
                    pageWidth="595"
                    pageHeight="842"
                    columnWidth="555"
                    leftMargin="20"
                    rightMargin="20"
                    topMargin="20"
                    bottomMargin="20">

                    <title>
                        <band height="60">
                            <staticText>
                                <reportElement x="0" y="10"
                                    width="500" height="40"/>
                                <textElement>
                                    <font size="20" isBold="true"/>
                                </textElement>
                                <text><![CDATA[PRESTAMIN V2]]></text>
                            </staticText>
                        </band>
                    </title>

                </jasperReport>
                """;

            JasperReport reporte =
                    JasperCompileManager.compileReport(
                            new java.io.ByteArrayInputStream(
                                    jrxml.getBytes(
                                            java.nio.charset.StandardCharsets.UTF_8)));

            System.out.println(
                    "JASPER REPORTS FUNCIONA CORRECTAMENTE");
            System.out.println(
                    "Reporte compilado: " + reporte.getName());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
