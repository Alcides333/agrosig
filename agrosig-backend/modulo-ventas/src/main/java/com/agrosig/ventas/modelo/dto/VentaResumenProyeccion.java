package com.agrosig.ventas.modelo.dto;

import com.agrosig.ventas.modelo.entidad.Venta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila liviana de una venta para el dashboard: solo columnas de ventas, sin cargar los ítems. */
public record VentaResumenProyeccion(Long id, LocalDateTime fecha, BigDecimal total,
                                     Venta.TipoPago tipoPago, String nombreCliente) {
}
