/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Modelo;

/**
 *
 * @author santi
 */
public class ClienteSaldos {
    int idcliente;
    String nombre;
    String apellido;
    double debe;
    double pagado;
    double atraso;

    public ClienteSaldos() {
    }

    public ClienteSaldos(int idcliente ,String nombre, String apellido, double debe, double pagado, double atraso) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.debe = debe;
        this.pagado = pagado;
        this.atraso = atraso;
        this.idcliente = idcliente;
    }

    public int getIdcliente() {
        return idcliente;
    }

    public void setIdcliente(int idcliente) {
        this.idcliente = idcliente;
    }
    

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public double getDebe() {
        return debe;
    }

    public void setDebe(double debe) {
        this.debe = debe;
    }

    public double getPagado() {
        return pagado;
    }

    public void setPagado(double pagado) {
        this.pagado = pagado;
    }

    public double getAtraso() {
        return atraso;
    }

    public void setAtraso(double atraso) {
        this.atraso = atraso;
    }
    
    
}
