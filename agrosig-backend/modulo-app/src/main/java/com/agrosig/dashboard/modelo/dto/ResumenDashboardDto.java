package com.agrosig.dashboard.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ResumenDashboardDto {
    private BigDecimal ventasHoy;
    private BigDecimal ventasMes;
    /** Regla 12, solo con ítems que tienen costo histórico (precio_compra no nulo). */
    private BigDecimal gananciaEstimadaMes;
    /** Ventas del mes con algún ítem sin costo histórico: esos ítems no entran en la ganancia. */
    private long ventasExcluidasDeGanancia;
    private long productosStockBajo;
    private long productosSinStock;
    private BigDecimal totalCarteraPendiente;
    private List<MovimientoDto> ultimosMovimientos;
    /** Conteo (regla 10): productos con stock bajo + fiados vencidos o que vencen en 3 días o menos. */
    private long alertasActivas;
    /** Hoy y los 6 días anteriores, en orden ascendente; días sin ventas en 0. */
    private List<VentaDiaDto> ventasUltimos7Dias;
}
