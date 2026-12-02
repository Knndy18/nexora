package com.nexora.service;

import com.nexora.model.EstadoVencimiento;
import com.nexora.model.LoteProducto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class VencimientoServiceTest {
    private final VencimientoService service = new VencimientoService();

    @Test
    void vencimientoHoyEsCriticoYBloqueadoSoloDespuesDelDia() {
        VencimientoService.ResultadoVencimiento hoy = service.calcular(LocalDate.now(), 10.0);
        assertEquals(0, hoy.diasRestantes());
        assertEquals(EstadoVencimiento.VENCE_HOY, hoy.estado());

        VencimientoService.ResultadoVencimiento vencido = service.calcular(LocalDate.now().minusDays(1), 10.0);
        assertEquals(EstadoVencimiento.VENCIDO, vencido.estado());
        assertEquals(0.0, vencido.precioFinal());
    }

    @Test
    void rangosDeDescuentoSonNoAcumulativos() {
        assertTrue(service.calcular(LocalDate.now().plusDays(25), 100).porcentajeDescuento() <= 5);
        assertTrue(service.calcular(LocalDate.now().plusDays(10), 100).porcentajeDescuento() <= 10);
        assertTrue(service.calcular(LocalDate.now().plusDays(5), 100).porcentajeDescuento() <= 20);
        assertTrue(service.calcular(LocalDate.now().plusDays(2), 100).porcentajeDescuento() <= 40);
    }

    @Test
    void loteSinExistenciasNoDebeConsiderarse() {
        LoteProducto lote = new LoteProducto(null, 1, "L1", LocalDate.now(), LocalDate.now().plusDays(5), 0, 0, 2.0, "VIGENTE");
        assertEquals(0, lote.getCantidadDisponible());
    }
}
