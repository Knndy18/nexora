package com.nexora.service;

import com.nexora.model.AlertaVencimiento;
import com.nexora.model.EstadoVencimiento;
import com.nexora.model.LoteProducto;
import com.nexora.repository.LoteProductoRepository;
import com.nexora.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AlertaVencimientoService {
    private final VencimientoService vencimientoService = new VencimientoService();
    private final LoteProductoRepository loteRepository = new LoteProductoRepository();

    public List<AlertaVencimiento> listarIncidencias() {
        List<AlertaVencimiento> incidencias = new ArrayList<>();
        String sql = "SELECT l.*, p.codigo, p.nombre, p.precio_venta FROM lote_producto l " +
                "JOIN producto p ON p.id=l.id_producto " +
                "WHERE l.cantidad_disponible>0 AND l.fecha_vencimiento IS NOT NULL " +
                "ORDER BY l.fecha_vencimiento ASC, l.id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDate vencimiento = LocalDate.parse(rs.getString("fecha_vencimiento"));
                LoteProducto lote = loteRepository.mapear(rs);
                VencimientoService.ResultadoVencimiento resultado =
                        vencimientoService.calcular(vencimiento, rs.getDouble("precio_venta"));

                AlertaVencimiento alerta = new AlertaVencimiento();
                alerta.setIdLote(lote.getId());
                alerta.setIdProducto(lote.getIdProducto());
                alerta.setCodigoProducto(rs.getString("codigo"));
                alerta.setNombreProducto(rs.getString("nombre"));
                alerta.setCodigoLote(lote.getCodigoLote());
                alerta.setFechaVencimiento(vencimiento);
                alerta.setCantidadDisponible(lote.getCantidadDisponible());
                alerta.setEstado(resultado.estado());
                alerta.setPrecioOriginal(rs.getDouble("precio_venta"));
                alerta.setPrecioPromocional(resultado.precioFinal());
                alerta.setPorcentajeDescuento(resultado.porcentajeDescuento());
                incidencias.add(alerta);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar alertas de vencimiento: " + e.getMessage(), e);
        }
        return incidencias;
    }

    public int contar(EstadoVencimiento estado) {
        return (int) listarIncidencias().stream().filter(a -> a.getEstado() == estado).count();
    }
}
