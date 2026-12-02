package com.nexora.model;

import java.time.LocalDate;

public class AlertaVencimiento {
    private Integer idLote;
    private Integer idProducto;
    private String codigoProducto;
    private String nombreProducto;
    private String codigoLote;
    private LocalDate fechaVencimiento;
    private int cantidadDisponible;
    private EstadoVencimiento estado;
    private double precioOriginal;
    private double precioPromocional;
    private double porcentajeDescuento;

    public Integer getIdLote() { return idLote; }
    public void setIdLote(Integer idLote) { this.idLote = idLote; }
    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }
    public String getCodigoProducto() { return codigoProducto; }
    public void setCodigoProducto(String codigoProducto) { this.codigoProducto = codigoProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public void setNombreProducto(String nombreProducto) { this.nombreProducto = nombreProducto; }
    public String getCodigoLote() { return codigoLote; }
    public void setCodigoLote(String codigoLote) { this.codigoLote = codigoLote; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public int getCantidadDisponible() { return cantidadDisponible; }
    public void setCantidadDisponible(int cantidadDisponible) { this.cantidadDisponible = cantidadDisponible; }
    public EstadoVencimiento getEstado() { return estado; }
    public void setEstado(EstadoVencimiento estado) { this.estado = estado; }
    public double getPrecioOriginal() { return precioOriginal; }
    public void setPrecioOriginal(double precioOriginal) { this.precioOriginal = precioOriginal; }
    public double getPrecioPromocional() { return precioPromocional; }
    public void setPrecioPromocional(double precioPromocional) { this.precioPromocional = precioPromocional; }
    public double getPorcentajeDescuento() { return porcentajeDescuento; }
    public void setPorcentajeDescuento(double porcentajeDescuento) { this.porcentajeDescuento = porcentajeDescuento; }

    public long getDiasRestantes() {
        if (fechaVencimiento == null) return 0;
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), fechaVencimiento);
    }
}
