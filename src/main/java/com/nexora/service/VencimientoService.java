package com.nexora.service;

import com.nexora.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class VencimientoService {

    public record ResultadoDescuento(double porcentaje, double precioFinal, String motivo) {}

    public ResultadoDescuento calcular(LocalDate vencimiento, double precioBase) {
        if (vencimiento == null) return new ResultadoDescuento(0, precioBase, "Sin promoción por vencimiento");

        long dias = ChronoUnit.DAYS.between(LocalDate.now(), vencimiento);
        if (dias < 0) return new ResultadoDescuento(0, 0, "Producto vencido; no disponible para venta");

        double porcentaje = 0;
        String sql = "SELECT dias_restantes, porcentaje FROM regla_descuento_vencimiento " +
                "WHERE activa=1 AND dias_restantes>=? ORDER BY dias_restantes ASC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) porcentaje = rs.getDouble("porcentaje");
            }
        } catch (Exception e) {
            throw new RuntimeException("Error al calcular promoción por vencimiento: " + e.getMessage(), e);
        }

        if (porcentaje <= 0) return new ResultadoDescuento(0, precioBase, "Precio vigente");
        double finalValue = Math.round(precioBase * (1 - porcentaje / 100.0) * 100.0) / 100.0;
        return new ResultadoDescuento(porcentaje, finalValue, dias + " días para vencer — descuento del " + (int) porcentaje + "%");
    }
}
