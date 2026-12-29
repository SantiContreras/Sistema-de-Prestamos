package ServicioV2;

import Config.ConexionV2;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;

/** Comprobante de otorgamiento. Solo lectura: nunca crea préstamos. */
public final class ReporteOtorgamientoV2 {
    public JasperPrint generarReporte(int idPrestamo) throws SQLException, JRException {
        if (idPrestamo <= 0) throw new IllegalArgumentException("ID de préstamo inválido");
        String jrxml = """
<?xml version="1.0" encoding="UTF-8"?>
<jasperReport xmlns="http://jasperreports.sourceforge.net/jasperreports" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd" name="OtorgamientoPrestaminV2" pageWidth="595" pageHeight="842" columnWidth="515" leftMargin="40" rightMargin="40" topMargin="35" bottomMargin="35">
  <parameter name="ID_PRESTAMO" class="java.lang.Integer"/>
  <queryString><![CDATA[
    SELECT p.id_prestamo, p.fechaInicio AS fecha_inicio,
      CONCAT(COALESCE(cl.apellido,''), ', ', COALESCE(cl.nombre,'')) AS cliente,
      COALESCE(cl.dni,'') AS dni, pf.nombre AS plan,
      pc.tasa_aplicada AS tasa, pc.periodo_tasa AS periodo,
      p.formapago AS frecuencia, p.monto AS capital,
      (p.totalpagar - p.monto) AS interes, p.totalpagar AS total,
      p.tipo_prestamo AS tipo, p.cantidad_cuotas AS cantidad, b.descripcion_bien AS bien, b.precio_bien AS precio, b.anticipo AS anticipo,
      q.numero_cuota AS numero, q.fechapago AS vencimiento,
      q.montocuota AS importe
    FROM prestamo p
    JOIN cliente cl ON cl.id_cliente=p.id_cliente
    JOIN prestamo_condicion pc ON pc.id_prestamo=p.id_prestamo
    JOIN plan_financiacion_version v ON v.id_version=pc.id_version
    JOIN plan_financiacion pf ON pf.id_plan=v.id_plan
    LEFT JOIN prestamo_bien_v2 b ON b.id_prestamo=p.id_prestamo
    JOIN cuota q ON q.id_prestamo=p.id_prestamo
    WHERE p.id_prestamo=$P{ID_PRESTAMO}
    ORDER BY q.numero_cuota
  ]]></queryString>
  <field name="id_prestamo" class="java.lang.Integer"/>
  <field name="fecha_inicio" class="java.sql.Date"/>
  <field name="cliente" class="java.lang.String"/>
  <field name="dni" class="java.lang.String"/>
  <field name="plan" class="java.lang.String"/>
  <field name="tasa" class="java.math.BigDecimal"/>
  <field name="periodo" class="java.lang.String"/>
  <field name="frecuencia" class="java.lang.String"/>
  <field name="capital" class="java.math.BigDecimal"/>
  <field name="interes" class="java.math.BigDecimal"/>
  <field name="total" class="java.math.BigDecimal"/>
  <field name="cantidad" class="java.lang.Integer"/>
  <field name="numero" class="java.lang.Integer"/>
  <field name="vencimiento" class="java.sql.Date"/>
  <field name="importe" class="java.math.BigDecimal"/>
  <field name="tipo" class="java.lang.String"/>
  <field name="bien" class="java.lang.String"/>
  <field name="precio" class="java.math.BigDecimal"/>
  <field name="anticipo" class="java.math.BigDecimal"/>
  <background><band/></background>
  <title><band height="345">
    <rectangle radius="10"><reportElement x="0" y="0" width="515" height="71" backcolor="#153F70" mode="Opaque"/><graphicElement><pen lineWidth="0"/></graphicElement></rectangle>
    <staticText><reportElement x="20" y="12" width="310" height="23" forecolor="#FFFFFF"/><textElement><font fontName="SansSerif" size="18" isBold="true"/></textElement><text><![CDATA[PRESTAMIN  /  V2]]></text></staticText>
    <staticText><reportElement x="20" y="40" width="350" height="17" forecolor="#DCEBFA"/><textElement><font fontName="SansSerif" size="10"/></textElement><text><![CDATA[CONSTANCIA DE OTORGAMIENTO]]></text></staticText>
    <staticText><reportElement x="20" y="88" width="80" height="14" forecolor="#65758A"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[CLIENTE]]></text></staticText>
    <textField><reportElement x="20" y="104" width="310" height="19" forecolor="#1A3554"/><textElement><font size="12" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{cliente}]]></textFieldExpression></textField>
    <textField><reportElement x="20" y="124" width="335" height="28" forecolor="#65758A"/><textElement><font size="9"/></textElement><textFieldExpression><![CDATA["DNI: " + $F{dni} + "  |  Plan: " + $F{plan}]]></textFieldExpression></textField>
    <textField><reportElement x="360" y="92" width="135" height="19" forecolor="#1A3554"/><textElement textAlignment="Right"><font size="11" isBold="true"/></textElement><textFieldExpression><![CDATA["PRÉSTAMO N.º " + $F{id_prestamo}]]></textFieldExpression></textField>
    <textField pattern="dd/MM/yyyy"><reportElement x="380" y="116" width="115" height="17" forecolor="#65758A"/><textElement textAlignment="Right"><font size="9"/></textElement><textFieldExpression><![CDATA[$F{fecha_inicio}]]></textFieldExpression></textField>
    <rectangle radius="8"><reportElement x="0" y="153" width="515" height="63" backcolor="#EEF4FB" mode="Opaque"/><graphicElement><pen lineWidth="0"/></graphicElement></rectangle>
    <staticText><reportElement x="15" y="162" width="135" height="14" forecolor="#61738B"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[CAPITAL]]></text></staticText>
    <staticText><reportElement x="185" y="162" width="135" height="14" forecolor="#61738B"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[INTERESES]]></text></staticText>
    <staticText><reportElement x="350" y="162" width="145" height="14" forecolor="#61738B"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[TOTAL PACTADO]]></text></staticText>
    <textField pattern="#,##0.00"><reportElement x="15" y="179" width="145" height="24" forecolor="#173D6C"/><textElement><font size="15" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{capital}]]></textFieldExpression></textField>
    <textField pattern="#,##0.00"><reportElement x="185" y="179" width="145" height="24" forecolor="#173D6C"/><textElement><font size="15" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{interes}]]></textFieldExpression></textField>
    <textField pattern="#,##0.00"><reportElement x="350" y="179" width="145" height="24" forecolor="#08764D"/><textElement><font size="15" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{total}]]></textFieldExpression></textField>
    <textField><reportElement x="2" y="220" width="510" height="11" forecolor="#65758A"/><textElement><font size="8"/></textElement><textFieldExpression><![CDATA["Tasa: " + $F{tasa} + "% (" + $F{periodo} + ")   |   Frecuencia: " + $F{frecuencia} + "   |   Cuotas: " + $F{cantidad}]]></textFieldExpression></textField>
    <staticText><reportElement x="0" y="237" width="515" height="18" forecolor="#153F70"/><textElement><font size="10" isBold="true"/></textElement><text><![CDATA[CONCEPTO DE LA OPERACIÓN]]></text></staticText>
    <textField isStretchWithOverflow="true"><reportElement x="0" y="256" width="515" height="45"/><textElement><font size="10"/></textElement><textFieldExpression><![CDATA[$F{bien} == null ? ("BIEN".equalsIgnoreCase($F{tipo}) ? "Bien sin descripción registrada" : "Préstamo de dinero (sin bien registrado)") : $F{bien}]]></textFieldExpression></textField>
    <textField><reportElement positionType="Float" x="0" y="305" width="515" height="38" forecolor="#153F70"/><textElement><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{precio} == null ? "" : "Precio contado: $ " + new java.text.DecimalFormat("#,##0.00",new java.text.DecimalFormatSymbols(new java.util.Locale("es","AR"))).format($F{precio}) + "   |   Anticipo: $ " + new java.text.DecimalFormat("#,##0.00",new java.text.DecimalFormatSymbols(new java.util.Locale("es","AR"))).format($F{anticipo}) + "\\nTotal con anticipo: $ " + new java.text.DecimalFormat("#,##0.00",new java.text.DecimalFormatSymbols(new java.util.Locale("es","AR"))).format($F{total}.add($F{anticipo}))]]></textFieldExpression></textField>
  </band></title>
  <columnHeader><band height="30">
    <rectangle><reportElement x="0" y="2" width="515" height="26" backcolor="#E7EDF5" mode="Opaque"/><graphicElement><pen lineWidth="0"/></graphicElement></rectangle>
    <staticText><reportElement x="15" y="8" width="80" height="16" forecolor="#23486F"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[CUOTA]]></text></staticText>
    <staticText><reportElement x="165" y="8" width="150" height="16" forecolor="#23486F"/><textElement><font size="9" isBold="true"/></textElement><text><![CDATA[VENCIMIENTO]]></text></staticText>
    <staticText><reportElement x="355" y="8" width="145" height="16" forecolor="#23486F"/><textElement textAlignment="Right"><font size="9" isBold="true"/></textElement><text><![CDATA[IMPORTE ($)]]></text></staticText>
  </band></columnHeader>
  <detail><band height="21">
    <line><reportElement x="0" y="20" width="515" height="1" forecolor="#E7EDF5"/></line>
    <textField><reportElement x="15" y="2" width="80" height="16" forecolor="#29425E"/><textElement><font size="10"/></textElement><textFieldExpression><![CDATA[$F{numero}]]></textFieldExpression></textField>
    <textField pattern="dd/MM/yyyy"><reportElement x="165" y="2" width="150" height="16" forecolor="#29425E"/><textElement><font size="10"/></textElement><textFieldExpression><![CDATA[$F{vencimiento}]]></textFieldExpression></textField>
    <textField pattern="#,##0.00"><reportElement x="355" y="2" width="145" height="16" forecolor="#29425E"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$F{importe}]]></textFieldExpression></textField>
  </band></detail>
  <pageFooter><band height="27">
    <line><reportElement x="0" y="0" width="515" height="1" forecolor="#D9E2ED"/></line>
    <staticText><reportElement x="0" y="8" width="430" height="14" forecolor="#7A8798"/><textElement><font size="8"/></textElement><text><![CDATA[Prestamin V2  |  Documento generado desde el registro del préstamo]]></text></staticText>
    <textField><reportElement x="445" y="8" width="70" height="14" forecolor="#7A8798"/><textElement textAlignment="Right"><font size="8"/></textElement><textFieldExpression><![CDATA["Pág. " + $V{PAGE_NUMBER}]]></textFieldExpression></textField>
  </band></pageFooter>
  <summary><band height="82" splitType="Prevent">
    <staticText><reportElement x="0" y="5" width="515" height="15" forecolor="#153F70"/><textElement><font size="10" isBold="true"/></textElement><text><![CDATA[CONFORMIDAD DE LAS PARTES]]></text></staticText>
    <line><reportElement x="10" y="52" width="225" height="1"/></line>
    <line><reportElement x="280" y="52" width="225" height="1"/></line>
    <staticText><reportElement x="10" y="56" width="225" height="24"/><textElement textAlignment="Center"><font size="9"/></textElement><text><![CDATA[Firma del solicitante · Aclaración y DNI]]></text></staticText>
    <staticText><reportElement x="280" y="56" width="225" height="24"/><textElement textAlignment="Center"><font size="9"/></textElement><text><![CDATA[Firma del otorgante · Aclaración y cargo]]></text></staticText>
  </band></summary>
</jasperReport>
""";
        try (Connection con = ConexionV2.obtenerConexion()) {
            Map<String, Object> params = new HashMap<>();
            params.put("ID_PRESTAMO", idPrestamo);
            params.put("REPORT_LOCALE", new java.util.Locale("es", "AR"));
            JasperPrint print = JasperFillManager.fillReport(
                JasperCompileManager.compileReport(new ByteArrayInputStream(jrxml.getBytes(StandardCharsets.UTF_8))),
                params, con);
            if (print.getPages().isEmpty()) throw new SQLException("No existe el préstamo o no tiene cuotas: " + idPrestamo);
            return ReportesPremiumV2.aplicar(print);
        }
    }
}
