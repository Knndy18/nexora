package com.nexora.service;

import com.nexora.auth.SesionActual;
import com.nexora.model.LoteProducto;
import com.nexora.model.TipoMovimiento;
import com.nexora.model.MovimientoStock;
import com.nexora.model.Producto;
import com.nexora.repository.LoteProductoRepository;
import com.nexora.repository.MovimientoStockRepository;
import com.nexora.repository.ProductoRepository;
import com.nexora.util.DatabaseConnection;
import com.nexora.util.ValidationException;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

public class MermaService {
    private final LoteProductoRepository loteRepository = new LoteProductoRepository();
    private final ProductoRepository productoRepository = new ProductoRepository();
    private final MovimientoStockRepository movimientoRepository = new MovimientoStockRepository();

    public void registrarRetiro(int idLote, int cantidad, String motivo) {
        if (!SesionActual.esAdministrador()) {
            throw new SecurityException("Solo un administrador puede registrar retiros o mermas.");
        }
        if (cantidad <= 0) throw new ValidationException("La cantidad retirada debe ser mayor que cero.");
        if (motivo == null || motivo.isBlank()) throw new ValidationException("Debe indicar el motivo del retiro.");

        LoteProducto lote = loteRepository.listarPorId(idLote);
        if (lote == null) throw new ValidationException("El lote no existe.");
        if (lote.getFechaVencimiento() != null
                && !lote.getFechaVencimiento().isBefore(LocalDate.now())) {
            throw new ValidationException("Solo pueden retirarse lotes vencidos.");
        }
        if (cantidad > lote.getCantidadDisponible()) {
            throw new ValidationException("No puede retirar más unidades que las disponibles en el lote.");
        }

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            loteRepository.actualizarCantidad(idLote, lote.getCantidadDisponible() - cantidad, conn);

            Producto producto = productoRepository.buscarPorId(lote.getIdProducto())
                    .orElseThrow(() -> new ValidationException("Producto no encontrado."));
            int nuevoStock = Math.max(0, producto.getStock() - cantidad);
            productoRepository.actualizarStock(producto.getId(), nuevoStock, conn);

            MovimientoStock movimiento = new MovimientoStock(producto, TipoMovimiento.AJUSTE, cantidad,
                    "Merma/Retiro de lote vencido " + lote.getCodigoLote() + ". Motivo: " + motivo);
            movimiento.setIdUsuario(SesionActual.getUsuarioId());
            movimientoRepository.guardarMovimiento(movimiento, conn);

            new AuditoriaService().registrar("RETIRAR_LOTE_VENCIDO", "lote_producto", idLote,
                    "Cantidad retirada: " + cantidad + ". Motivo: " + motivo);

            conn.commit();
        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            if (e instanceof RuntimeException runtime) throw runtime;
            throw new RuntimeException("Error al registrar la merma: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        }
    }
}
