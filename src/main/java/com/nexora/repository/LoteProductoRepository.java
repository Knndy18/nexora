package com.nexora.repository;

import com.nexora.model.LoteProducto;
import com.nexora.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoteProductoRepository {

    public LoteProducto guardar(LoteProducto lote, Connection conn) throws SQLException {
        String sql = "INSERT INTO lote_producto(id_producto,codigo_lote,fecha_ingreso,fecha_vencimiento,cantidad_disponible,cantidad_inicial,costo_unitario,estado) VALUES(?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, lote.getIdProducto());
            ps.setString(2, lote.getCodigoLote());
            ps.setString(3, lote.getFechaIngreso().toString());
            ps.setString(4, lote.getFechaVencimiento() != null ? lote.getFechaVencimiento().toString() : null);
            ps.setInt(5, lote.getCantidadDisponible());
            ps.setInt(6, lote.getCantidadInicial() > 0 ? lote.getCantidadInicial() : lote.getCantidadDisponible());
            ps.setDouble(7, lote.getCostoUnitario());
            ps.setString(8, lote.getEstado());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) lote.setId(rs.getInt(1));
            }
        }
        return lote;
    }

    public List<LoteProducto> listarFefo(int idProducto) {
        List<LoteProducto> lista = new ArrayList<>();
        String sql = "SELECT * FROM lote_producto WHERE id_producto=? AND cantidad_disponible>0 ORDER BY fecha_vencimiento ASC, id ASC";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar lotes FEFO: " + e.getMessage(), e);
        }
        return lista;
    }

    public List<LoteProducto> listarPorProducto(int idProducto) {
        List<LoteProducto> lista = new ArrayList<>();
        String sql = "SELECT * FROM lote_producto WHERE id_producto=? ORDER BY fecha_vencimiento ASC, id ASC";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar lotes: " + e.getMessage(), e);
        }
        return lista;
    }

    public void actualizarCantidad(int idLote, int cantidad, Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE lote_producto SET cantidad_disponible=? WHERE id=?")) {
            ps.setInt(1, cantidad); ps.setInt(2, idLote); ps.executeUpdate();
        }
    }

    public LoteProducto listarPorId(int idLote) {
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM lote_producto WHERE id=?")) {
            ps.setInt(1, idLote);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar lote: " + e.getMessage(), e);
        }
        return null;
    }

    public LoteProducto mapear(ResultSet rs) throws SQLException {
        String ingreso = rs.getString("fecha_ingreso");
        String vencimiento = rs.getString("fecha_vencimiento");
        LoteProducto lote = new LoteProducto(rs.getInt("id"), rs.getInt("id_producto"), rs.getString("codigo_lote"),
                ingreso != null ? LocalDate.parse(ingreso) : null,
                vencimiento != null ? LocalDate.parse(vencimiento) : null,
                rs.getInt("cantidad_disponible"), rs.getInt("cantidad_inicial"),
                rs.getDouble("costo_unitario"), rs.getString("estado"));
        return lote;
    }
}
