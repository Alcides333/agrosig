package com.agrosig.compras.modelo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila liviana de una compra para el dashboard: sin ítems. nombreProveedor es null si no tiene proveedor. */
public record CompraResumenProyeccion(Long id, LocalDateTime fecha, BigDecimal total, String nombreProveedor) {
}
