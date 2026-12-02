package com.nexora.model;

public record LoteAsignadoVenta(int idLote, String codigoLote, int cantidad,
                                double precioUnitario, double porcentajeDescuento,
                                double subtotal) {}
