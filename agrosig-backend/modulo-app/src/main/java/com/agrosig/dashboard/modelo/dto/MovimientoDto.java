package com.agrosig.dashboard.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class MovimientoDto {
    public enum TipoMovimiento { VENTA, COMPRA, ABONO }

    private TipoMovimiento tipo;
    private String descripcion;
    private BigDecimal monto;
    private LocalDateTime fecha;
}
