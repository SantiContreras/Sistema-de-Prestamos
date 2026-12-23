package Modelo;

public class CuotaPrestamoDiferenciado {

    private String numero;
    private String vencimiento;
    private String capital;
    private String interes;
    private String importeCuota;
    private String saldo;

    public CuotaPrestamoDiferenciado() {
    }

    public CuotaPrestamoDiferenciado(
            String numero,
            String vencimiento,
            String capital,
            String interes,
            String importeCuota,
            String saldo) {

        this.numero = numero;
        this.vencimiento = vencimiento;
        this.capital = capital;
        this.interes = interes;
        this.importeCuota = importeCuota;
        this.saldo = saldo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getVencimiento() {
        return vencimiento;
    }

    public void setVencimiento(String vencimiento) {
        this.vencimiento = vencimiento;
    }

    public String getCapital() {
        return capital;
    }

    public void setCapital(String capital) {
        this.capital = capital;
    }

    public String getInteres() {
        return interes;
    }

    public void setInteres(String interes) {
        this.interes = interes;
    }

    public String getImporteCuota() {
        return importeCuota;
    }

    public void setImporteCuota(String importeCuota) {
        this.importeCuota = importeCuota;
    }

    public String getSaldo() {
        return saldo;
    }

    public void setSaldo(String saldo) {
        this.saldo = saldo;
    }
}