package com.nexora.service;

import com.nexora.model.*;
import com.nexora.observer.AlertaStockBajo;
import com.nexora.repository.LoteProductoRepository;
import com.nexora.repository.MovimientoStockRepository;
import com.nexora.repository.ProductoRepository;
import com.nexora.repository.VentaRepository;
import com.nexora.strategy.DescuentoStrategy;
import com.nexora.strategy.SinDescuento;
import com.nexora.util.DatabaseConnection;
import com.nexora.util.StockInsuficienteException;
import com.nexora.util.ValidationException;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Servicio de Ventas y Punto de Venta (POS).
 * Gestiona el carrito, la estrategia dinámica de descuentos (patrón Strategy),
 * y la persistencia transaccional atómica (ACID) mediante JDBC.
 */
public class VentaService {

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoStockRepository movimientoRepository;
    private DescuentoStrategy estrategiaDescuento;

    public VentaService() {
        this(new VentaRepository(), new ProductoRepository(), new MovimientoStockRepository());
    }

    public VentaService(VentaRepository ventaRepo, ProductoRepository prodRepo, MovimientoStockRepository movRepo) {
        this.ventaRepository = ventaRepo;
        this.productoRepository = prodRepo;
        this.movimientoRepository = movRepo;
        this.estrategiaDescuento = new SinDescuento(); // Estrategia por defecto
    }

    /**
     * Patrón Strategy: Permite cambiar en caliente la regla de cálculo de descuentos.
     */
    public void setEstrategiaDescuento(DescuentoStrategy estrategia) {
        if (estrategia != null) {
            this.estrategiaDescuento = estrategia;
        }
    }

    public DescuentoStrategy getEstrategiaDescuento() {
        return estrategiaDescuento;
    }

    /**
     * Calcula los importes de una venta aplicando la estrategia de descuento configurada.
     */
    public void calcularTotales(Venta venta) {
        double subtotal = venta.calcularSubtotal();
        double descuento = estrategiaDescuento.calcularDescuento(subtotal, venta.getDetalles());
        double total = Math.max(0.0, Math.round((subtotal - descuento) * 100.0) / 100.0);

        venta.setSubtotal(subtotal);
        venta.setDescuento(descuento);
        venta.setTotal(total);
    }

    /**
     * Procesa y registra la venta como una transacción ACID indivisible.
     * Si ocurre cualquier excepción (stock insuficiente, error de BD),
     * se efectúa rollback automático y ningún cambio persiste.
     */
    public Venta procesarVenta(Venta venta) {
        if (venta == null || venta.getDetalles().isEmpty()) {
            throw new ValidationException("No se puede registrar una venta sin productos en el carrito.");
        }

        if (!com.nexora.auth.SesionActual.estaAutenticado()) {
            throw new SecurityException("Debe iniciar sesión para registrar ventas.");
        }

        // Validación previa de stock
        for (DetalleVenta det : venta.getDetalles()) {
            Producto prodActual = productoRepository.buscarPorId(det.getProducto().getId())
                    .orElseThrow(() -> new ValidationException("Producto no encontrado: " + det.getProducto().getNombre()));

            if (!prodActual.isActivo()) {
                throw new ValidationException("El producto '" + prodActual.getNombre() + "' está desactivado y no puede ser vendido.");
            }

            if (prodActual instanceof com.nexora.model.ProductoPerecible perecible
                    && perecible.getFechaVencimiento() != null
                    && perecible.getFechaVencimiento().isBefore(java.time.LocalDate.now())) {
                throw new ValidationException("El producto '" + prodActual.getNombre()
                        + "' está vencido y no puede ser vendido.");
            }

            if (det.getCantidad() > prodActual.getStock()) {
                throw new StockInsuficienteException(prodActual.getCodigo(), prodActual.getStock(), det.getCantidad());
            }
        }

        VencimientoService vencimientoService = new VencimientoService();
        LoteProductoRepository loteRepository = new LoteProductoRepository();
        for (DetalleVenta det : venta.getDetalles()) {
            if (!(det.getProducto() instanceof ProductoPerecible)) continue;

            int pendiente = det.getCantidad();
            double subtotalAsignado = 0.0;
            java.util.List<LoteAsignadoVenta> asignaciones = new java.util.ArrayList<>();

            for (LoteProducto lote : loteRepository.listarFefo(det.getProducto().getId())) {
                if (pendiente <= 0) break;
                if (lote.getFechaVencimiento() == null) continue;
                if (lote.getFechaVencimiento().isBefore(java.time.LocalDate.now())) continue;

                int cantidad = Math.min(pendiente, lote.getCantidadDisponible());
                if (cantidad <= 0) continue;

                VencimientoService.ResultadoVencimiento resultado = vencimientoService.calcular(lote, det.getProducto().getPrecioVenta());
                double subtotalLote = Math.round(resultado.precioFinal() * cantidad * 100.0) / 100.0;
                asignaciones.add(new LoteAsignadoVenta(lote.getId(), lote.getCodigoLote(), cantidad,
                        resultado.precioFinal(), resultado.porcentajeDescuento(), subtotalLote));
                subtotalAsignado += subtotalLote;
                pendiente -= cantidad;
            }

            if (pendiente > 0) {
                int disponibleLotes = loteRepository.listarFefo(det.getProducto().getId()).stream()
                        .mapToInt(LoteProducto::getCantidadDisponible).sum();
                throw new StockInsuficienteException(det.getProducto().getCodigo(), disponibleLotes, det.getCantidad());
            }

            det.setLotesAsignados(asignaciones);
            if (!asignaciones.isEmpty()) {
                det.setIdLote(asignaciones.get(0).idLote());
                det.setPrecioUnitario(Math.round((subtotalAsignado / det.getCantidad()) * 100.0) / 100.0);
                det.recalcularSubtotal();
            }
        }

        // Cálculo de montos finales
        calcularTotales(venta);
        venta.setFecha(LocalDateTime.now());
        venta.setIdUsuario(com.nexora.auth.SesionActual.getUsuarioId());

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Iniciar transacción

            // 1. Guardar cabecera y detalles de venta
            ventaRepository.guardarVentaConDetalles(venta, conn);

            // 2. Descontar stock y registrar trazabilidad de cada ítem
            for (DetalleVenta det : venta.getDetalles()) {
                Producto prod = productoRepository.buscarPorId(det.getProducto().getId()).orElseThrow();

                // Asociar observador de alerta de stock bajo
                prod.agregarObservador(AlertaStockBajo.getInstancia());

                // Descontar aplicando la regla encapsulada del dominio (notifica observer si <= stockMinimo)
                prod.descontarStock(det.getCantidad());

                // Actualizar stock en BD
                productoRepository.actualizarStock(prod.getId(), prod.getStock(), conn);

                // Registrar movimiento de salida
                MovimientoStock mov = new MovimientoStock(
                        prod,
                        TipoMovimiento.SALIDA,
                        det.getCantidad(),
                        "Venta #" + venta.getId()
                );
                mov.setFecha(venta.getFecha());
                mov.setIdUsuario(com.nexora.auth.SesionActual.getUsuarioId());
                movimientoRepository.guardarMovimiento(mov, conn);

                // Consumir lotes asignados para productos perecibles (FEFO)
                if (prod instanceof ProductoPerecible && !det.getLotesAsignados().isEmpty()) {
                    for (LoteAsignadoVenta asignacion : det.getLotesAsignados()) {
                        LoteProducto lote = loteRepository.listarPorId(asignacion.idLote());
                        if (lote == null) throw new ValidationException("No existe el lote seleccionado.");
                        if (lote.getFechaVencimiento() != null
                                && lote.getFechaVencimiento().isBefore(java.time.LocalDate.now())) {
                            throw new ValidationException("No puede venderse un lote vencido.");
                        }
                        if (asignacion.cantidad() > lote.getCantidadDisponible()) {
                            throw new StockInsuficienteException(prod.getCodigo(), lote.getCantidadDisponible(), asignacion.cantidad());
                        }
                        loteRepository.actualizarCantidad(asignacion.idLote(),
                                lote.getCantidadDisponible() - asignacion.cantidad(), conn);
                    }
                }
            }

            // Confirmar transacción
            conn.commit();
            return venta;
        } catch (Exception e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("Error en rollback: " + ex.getMessage());
                }
            }
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException("Error al procesar la transacción de venta: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException e) {
                    System.err.println("Error al restaurar autocommit: " + e.getMessage());
                }
            }
        }
    }
}
