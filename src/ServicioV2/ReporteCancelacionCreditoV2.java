package ServicioV2;
import Config.ConexionV2;
import java.sql.*;
import java.math.BigDecimal;
import java.util.*;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
/** Constancia imprimible de cancelacion: se valida el estado al emitir. */
public final class ReporteCancelacionCreditoV2 {
 public JasperPrint generar(int id) throws Exception {
  String cliente;BigDecimal monto,total,saldo;Timestamp fecha;
  try(Connection c=ConexionV2.obtenerConexion()){
   try(PreparedStatement p=c.prepareStatement("SELECT CONCAT(COALESCE(cl.apellido,''),' ',COALESCE(cl.nombre,'')) cliente,p.monto,p.totalpagar,p.estado_prestamo FROM prestamo p JOIN cliente cl ON cl.id_cliente=p.id_cliente WHERE p.id_prestamo=?")){
    p.setInt(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Préstamo inexistente");if(!"FINALIZADO".equals(r.getString(4)))throw new SQLException("El crédito no está FINALIZADO");cliente=r.getString(1);monto=r.getBigDecimal(2);total=r.getBigDecimal(3);}}
   try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*),COALESCE(SUM(saldocuota),0) FROM cuota WHERE id_prestamo=?")){
    p.setInt(1,id);try(ResultSet r=p.executeQuery()){r.next();if(r.getInt(1)==0||r.getBigDecimal(2).signum()!=0)throw new SQLException("El saldo de cuotas no está cancelado");}}
   try(PreparedStatement p=c.prepareStatement("SELECT MAX(fecha_evento) FROM prestamo_cierre_evento WHERE id_prestamo=? AND estado_nuevo='FINALIZADO'")){
    p.setInt(1,id);try(ResultSet r=p.executeQuery()){r.next();fecha=r.getTimestamp(1);}}
   if(fecha==null)throw new SQLException("No hay evento de cierre auditado; conciliar el crédito antes de imprimir");
  }
  String jrxml="<?xml version=\"1.0\" encoding=\"UTF-8\"?>"+
   "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:schemaLocation=\"http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd\" name=\"cancelacion\" pageWidth=\"595\" pageHeight=\"842\" columnWidth=\"515\" leftMargin=\"40\" rightMargin=\"40\" topMargin=\"40\" bottomMargin=\"40\">"+
   "<parameter name=\"texto\" class=\"java.lang.String\"/><detail><band height=\"300\"><textField><reportElement x=\"0\" y=\"20\" width=\"515\" height=\"270\"/><textElement><font size=\"13\"/></textElement><textFieldExpression><![CDATA[$P{texto}]]></textFieldExpression></textField></band></detail></jasperReport>";
  String txt="PRESTAMIN V2 - CONSTANCIA DE CANCELACIÓN\n\n"+
   "Crédito N.º "+id+"\nCliente: "+cliente+"\n"+
   "Capital otorgado: $ "+monto+"\nTotal pactado: $ "+total+"\n"+
   "Fecha de cancelación: "+fecha+"\nSaldo de cuotas: $ 0,00\n"+
   "Estado: FINALIZADO\n\nConstancia emitida desde el registro de cierre auditado.";
  JasperReport j=JasperCompileManager.compileReport(new java.io.ByteArrayInputStream(jrxml.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  Map<String,Object> params=new HashMap<>();params.put("texto",txt);
  return JasperFillManager.fillReport(j,params,new JREmptyDataSource(1));
 }
}
