package com.nexora.repository;

import com.nexora.model.DetalleVenta;
import com.nexora.model.LoteAsignadoVenta;
import com.nexora.model.Producto;
import com.nexora.model.Venta;
import com.nexora.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VentaRepository implements Repositorio<Venta, Integer> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ProductoRepository productoRepository = new ProductoRepository();

    @Override
    public Venta guardar(Venta venta) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return guardarVentaConDetalles(venta, conn);
        } catch (SQLException e) {
            throw new RuntimeException("Error al guardar venta: " + e.getMessage(), e);
        }
    }

    /**
     * Guarda la venta y sus líneas de detalle utilizando la conexión de la transacción activa.
     */
    public Venta guardarVentaConDetalles(Venta venta, Connection conn) throws SQLException {
        String sqlVenta = "INSERT INTO venta (fecha, subtotal, descuento, total, id_usuario, estado) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlVenta, Statement.RETURN_GENERATED_KEYS)) {
            String fechaStr = venta.getFecha() != null ? venta.getFecha().format(FORMATTER) : LocalDateTime.now().format(FORMATTER);
            ps.setString(1, fechaStr);
            ps.setDouble(2, venta.getSubtotal());
            ps.setDouble(3, venta.getDescuento());
            ps.setDouble(4, venta.getTotal());
            if (venta.getIdUsuario() != null) ps.setInt(5, venta.getIdUsuario()); else ps.setNull(5, java.sql.Types.INTEGER);
            ps.setString(6, venta.getEstado());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    venta.setId(rs.getInt(1));
                }
            }
        }

        String sqlDetalle = "INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario, subtotal, id_lote) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlDetalle, Statement.RETURN_GENERATED_KEYS)) {
            for (DetalleVenta d : venta.getDetalles()) {
                ps.setInt(1, venta.getId());
                ps.setInt(2, d.getProducto().getId());
                ps.setInt(3, d.getCantidad());
                ps.setDouble(4, d.getPrecioUnitario());
                ps.setDouble(5, d.getSubtotal());
                if (d.getIdLote() != null) ps.setInt(6, d.getIdLote()); else ps.setNull(6, java.sql.Types.INTEGER);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        d.setId(rs.getInt(1));
                        d.setIdVenta(venta.getId());
                        guardarAsignacionesLote(d, conn);
                    }
                }
            }
        }

        return venta;
    }

    @Override
    public Optional<Venta> buscarPorId(Integer id) {
        String sql = "SELECT id, fecha, subtotal, descuento, total, id_usuario, COALESCE(estado, 'COMPLETADA') AS estado, motivo_anulacion FROM venta WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Venta venta = mapVenta(rs);
                    cargarDetalles(venta, conn);
                    return Optional.of(venta);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al buscar venta: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Venta> listarTodos() {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT id, fecha, subtotal, descuento, total, id_usuario, COALESCE(estado, 'COMPLETADA') AS estado, motivo_anulacion FROM venta ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(mapVenta(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar ventas: " + e.getMessage(), e);
        }
        return lista;
    }

    public List<Venta> listarRecientesConDetalles(int limite) {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT id, fecha, subtotal, descuento, total, id_usuario, COALESCE(estado, 'COMPLETADA') AS estado, motivo_anulacion " +
                "FROM venta ORDER BY id DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Venta v = mapVenta(rs);
                    cargarDetalles(v, conn);
                    lista.add(v);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar ventas recientes: " + e.getMessage(), e);
        }
        return lista;
    }

    public List<Venta> listarPorRangoFechas(String fechaInicio, String fechaFin) {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT id, fecha, subtotal, descuento, total, id_usuario, COALESCE(estado, 'COMPLETADA') AS estado, motivo_anulacion " +
                "FROM venta WHERE fecha >= ? AND fecha <= ? ORDER BY fecha DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fechaInicio);
            ps.setString(2, fechaFin);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapVenta(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al filtrar ventas por fechas: " + e.getMessage(), e);
        }
        return lista;
    }

    public void cargarDetalles(Venta venta, Connection conn) throws SQLException {
        String sql = "SELECT dv.id, dv.id_venta, dv.id_producto, dv.cantidad, dv.precio_unitario, dv.subtotal, dv.id_lote " +
                "FROM detalle_venta dv WHERE dv.id_venta = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venta.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idProducto = rs.getInt("id_producto");
                    Producto prod = productoRepository.buscarPorId(idProducto).orElse(null);
                    DetalleVenta det = new DetalleVenta(
                            rs.getInt("id"),
                            rs.getInt("id_venta"),
                            prod,
                            rs.getInt("cantidad"),
                            rs.getDouble("precio_unitario"),
                            rs.getDouble("subtotal"),
                            rs.getObject("id_lote") != null ? rs.getInt("id_lote") : null
                    );
                    cargarAsignacionesLote(det, conn);
                    venta.agregarDetalle(det);
                }
            }
        }
    }

    public void marcarAnulada(int idVenta, String motivo, Connection conn) throws SQLException {
        String sql = "UPDATE venta SET estado = 'ANULADA', motivo_anulacion = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, motivo);
            ps.setInt(2, idVenta);
            ps.executeUpdate();
        }
    }

    @Override
    public void actualizar(Venta entidad) {
        throw new UnsupportedOperationException("Las ventas confirmadas no deben ser modificadas directamente.");
    }

    @Override
    public void eliminar(Integer id) {
        String sql = "DELETE FROM venta WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar venta: " + e.getMessage(), e);
        }
    }

    private Venta mapVenta(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String fechaStr = rs.getString("fecha");
        LocalDateTime fecha = LocalDateTime.parse(fechaStr, FORMATTER);
        double subtotal = rs.getDouble("subtotal");
        double descuento = rs.getDouble("descuento");
        double total = rs.getDouble("total");
        Venta venta = new Venta(id, fecha, subtotal, descuento, total);
        Object idUsr = rs.getObject("id_usuario");
        if (idUsr != null) venta.setIdUsuario(rs.getInt("id_usuario"));
        venta.setEstado(rs.getString("estado"));
        venta.setMotivoAnulacion(rs.getString("motivo_anulacion"));
        return venta;
    }

    private void cargarAsignacionesLote(DetalleVenta detalle, Connection conn) throws SQLException {
        String sql = "SELECT id_lote, cantidad, precio_unitario, porcentaje_descuento, subtotal " +
                "FROM detalle_venta_lote WHERE id_detalle_venta = ?";
        List<LoteAsignadoVenta> asignaciones = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, detalle.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    asignaciones.add(new LoteAsignadoVenta(
                            rs.getInt("id_lote"),
                            "",
                            rs.getInt("cantidad"),
                            rs.getDouble("precio_unitario"),
                            rs.getDouble("porcentaje_descuento"),
                            rs.getDouble("subtotal")
                    ));
                }
            }
        }
        detalle.setLotesAsignados(asignaciones);
    }

    private void guardarAsignacionesLote(DetalleVenta detalle, Connection conn) throws SQLException {
        if (detalle.getLotesAsignados() == null || detalle.getLotesAsignados().isEmpty()) return;
        String sql = "INSERT INTO detalle_venta_lote(id_detalle_venta,id_lote,cantidad,precio_unitario,porcentaje_descuento,subtotal) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (LoteAsignadoVenta asignacion : detalle.getLotesAsignados()) {
                ps.setInt(1, detalle.getId()); ps.setInt(2, asignacion.idLote()); ps.setInt(3, asignacion.cantidad());
                ps.setDouble(4, asignacion.precioUnitario()); ps.setDouble(5, asignacion.porcentajeDescuento());
                ps.setDouble(6, asignacion.subtotal()); ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
