package com.nexora.service;

import com.nexora.model.EstadoVencimiento;
import com.nexora.model.LoteProducto;
import com.nexora.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class VencimientoService {

    public record ResultadoVencimiento(long diasRestantes, EstadoVencimiento estado,
                                       double porcentajeDescuento, double precioFinal,
                                       double importeDescuento, String motivo) {}

    public ResultadoVencimiento calcular(LoteProducto lote, double precioBase) {
        if (lote == null || lote.getFechaVencimiento() == null) {
            return new ResultadoVencimiento(0, EstadoVencimiento.VIGENTE, 0, precioBase, 0,
                    "Sin fecha de vencimiento");
        }
        return calcular(lote.getFechaVencimiento(), precioBase);
    }

    public ResultadoVencimiento calcular(LocalDate vencimiento, double precioBase) {
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), vencimiento);

        if (dias < 0) {
            return new ResultadoVencimiento(dias, EstadoVencimiento.VENCIDO, 0, 0, precioBase,
                    "Lote vencido; no disponible para la venta");
        }

        double porcentaje;
        if (dias == 0) porcentaje = descuentoConfigurado(3);
        else if (dias <= 3) porcentaje = descuentoConfigurado(3);
        else if (dias <= 7) porcentaje = descuentoConfigurado(7);
        else if (dias <= 15) porcentaje = descuentoConfigurado(15);
        else if (dias <= 30) porcentaje = descuentoConfigurado(30);
        else porcentaje = 0;

        EstadoVencimiento estado = dias == 0 ? EstadoVencimiento.VENCE_HOY
                : (dias <= 30 ? EstadoVencimiento.PROXIMO_A_VENCER : EstadoVencimiento.VIGENTE);

        double finalValue = Math.round(precioBase * (1 - porcentaje / 100.0) * 100.0) / 100.0;
        double descuento = Math.round((precioBase - finalValue) * 100.0) / 100.0;
        String motivo = porcentaje > 0
                ? "Promoción por vencimiento: " + dias + " día(s) restante(s), " + (int) porcentaje + "%"
                : "Precio vigente";

        return new ResultadoVencimiento(dias, estado, porcentaje, finalValue, descuento, motivo);
    }

    public double descuentoConfigurado(int diasLimite) {
        String sql = "SELECT porcentaje FROM regla_descuento_vencimiento " +
                "WHERE activa=1 AND dias_restantes=?";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diasLimite);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("porcentaje");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar reglas de vencimiento: " + e.getMessage(), e);
        }

        return switch (diasLimite) {
            case 30 -> 5.0;
            case 15 -> 10.0;
            case 7 -> 20.0;
            case 3 -> 40.0;
            default -> 0.0;
        };
    }
}
