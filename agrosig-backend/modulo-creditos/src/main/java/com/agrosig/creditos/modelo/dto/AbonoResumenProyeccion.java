package com.agrosig.creditos.modelo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Fila liviana de un abono para el dashboard, con el nombre del cliente del crédito. */
public record AbonoResumenProyeccion(Long id, LocalDateTime fecha, BigDecimal monto, String nombreCliente) {
}
