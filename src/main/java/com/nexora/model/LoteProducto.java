package com.nexora.model;

import java.time.LocalDate;

public class LoteProducto {
    private Integer id;
    private Integer idProducto;
    private String codigoLote;
    private LocalDate fechaIngreso;
    private LocalDate fechaVencimiento;
    private int cantidadDisponible;
    private int cantidadInicial;
    private double costoUnitario;
    private String estado;

    public LoteProducto() {}

    public LoteProducto(Integer id, Integer idProducto, String codigoLote,
                        LocalDate fechaIngreso, LocalDate fechaVencimiento,
                        int cantidadDisponible, int cantidadInicial, double costoUnitario, String estado) {
        this.id = id;
        this.idProducto = idProducto;
        this.codigoLote = codigoLote;
        this.fechaIngreso = fechaIngreso;
        this.fechaVencimiento = fechaVencimiento;
        this.cantidadDisponible = cantidadDisponible;
        this.cantidadInicial = cantidadInicial;
        this.costoUnitario = costoUnitario;
        this.estado = estado;
    }

    public LoteProducto(Integer id, Integer idProducto, String codigoLote,
                        LocalDate fechaIngreso, LocalDate fechaVencimiento,
                        int cantidadDisponible, String estado) {
        this(id, idProducto, codigoLote, fechaIngreso, fechaVencimiento,
                cantidadDisponible, cantidadDisponible, 0.0, estado);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }
    public String getCodigoLote() { return codigoLote; }
    public void setCodigoLote(String codigoLote) { this.codigoLote = codigoLote; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public int getCantidadDisponible() { return cantidadDisponible; }
    public void setCantidadDisponible(int cantidadDisponible) { this.cantidadDisponible = Math.max(0, cantidadDisponible); }
    public int getCantidadInicial() { return cantidadInicial; }
    public void setCantidadInicial(int cantidadInicial) { this.cantidadInicial = Math.max(0, cantidadInicial); }
    public double getCostoUnitario() { return costoUnitario; }
    public void setCostoUnitario(double costoUnitario) { this.costoUnitario = Math.max(0.0, costoUnitario); }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public void actualizarEstado() {
        if (fechaVencimiento == null) {
            estado = "VIGENTE";
            return;
        }
        long dias = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), fechaVencimiento);
        estado = dias < 0 ? "VENCIDO" : (dias <= 30 ? "PROXIMO_A_VENCER" : "VIGENTE");
    }
}
