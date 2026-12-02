package com.nexora.model;

public class DetalleCompra {
    private Integer id;
    private Integer idCompra;
    private Producto producto;
    private int cantidad;
    private double precioUnitario;
    private double subtotal;
    private String codigoLote;
    private java.time.LocalDate fechaIngreso;
    private java.time.LocalDate fechaVencimiento;

    public DetalleCompra() {}

    public DetalleCompra(Integer id, Integer idCompra, Producto producto, int cantidad, double precioUnitario, double subtotal, String codigoLote, java.time.LocalDate fechaIngreso, java.time.LocalDate fechaVencimiento) {
        this.id = id;
        this.idCompra = idCompra;
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
        this.codigoLote = codigoLote;
        this.fechaIngreso = fechaIngreso;
        this.fechaVencimiento = fechaVencimiento;
    }

    public DetalleCompra(Producto producto, int cantidad, double precioUnitario, String codigoLote, java.time.LocalDate fechaIngreso, java.time.LocalDate fechaVencimiento) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = Math.round((precioUnitario * cantidad) * 100.0) / 100.0;
        this.codigoLote = codigoLote;
        this.fechaIngreso = fechaIngreso;
        this.fechaVencimiento = fechaVencimiento;
    }

    public DetalleCompra(Producto producto, int cantidad, double precioUnitario) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = Math.round((precioUnitario * cantidad) * 100.0) / 100.0;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getIdCompra() { return idCompra; }
    public void setIdCompra(Integer idCompra) { this.idCompra = idCompra; }

    public Producto getProducto() { return producto; }
    public void setProducto(Producto producto) { this.producto = producto; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
        this.subtotal = Math.round((this.precioUnitario * cantidad) * 100.0) / 100.0;
    }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) {
        this.precioUnitario = precioUnitario;
        this.subtotal = Math.round((precioUnitario * this.cantidad) * 100.0) / 100.0;
    }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    public String getCodigoLote() { return codigoLote; }
    public void setCodigoLote(String codigoLote) { this.codigoLote = codigoLote; }
    public java.time.LocalDate getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(java.time.LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public java.time.LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(java.time.LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
}
