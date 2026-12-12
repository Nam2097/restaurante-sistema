package modelo.entidades;

import java.time.LocalDateTime;
import java.util.ArrayList;
public class Factura{
    private int numeroMesa;
    private double totalPagado;
    private ArrayList<Pedido> orden;
    private String mesero;
    private LocalDateTime fechaHora;
    private boolean revertida;
    
    public Factura(){
        this.numeroMesa=0;
        this.totalPagado=0;
        this.orden=null;
        this.mesero="";
        this.fechaHora=LocalDateTime.now();
        this.revertida=false;
    }
    
    public void setNumeroMesa(int NumeroMesa){
        numeroMesa=NumeroMesa;
    }
    
    public void setTotalPagado(double TotalPagado){
        totalPagado=TotalPagado;
    }
    
    public void setOrden(ArrayList<Pedido> Orden){
        orden=Orden;
    }
    
    public int getNumeroMesa(){
        return numeroMesa;
    }
    
    public double getTotalPagado(){
        return totalPagado;
    }
    
    public ArrayList<Pedido> getOrden(){
        return orden;
    }

    public void setMesero(String Mesero){
        mesero=Mesero;
    }

    public String getMesero(){
        return mesero;
    }

    public void setFechaHora(LocalDateTime FechaHora){
        fechaHora=FechaHora;
    }

    public LocalDateTime getFechaHora(){
        return fechaHora;
    }

    public void setRevertida(boolean Revertida){
        revertida=Revertida;
    }

    public boolean isRevertida(){
        return revertida;
    }
}
