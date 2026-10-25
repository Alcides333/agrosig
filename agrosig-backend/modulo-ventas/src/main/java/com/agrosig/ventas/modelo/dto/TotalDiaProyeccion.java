package com.agrosig.ventas.modelo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Total vendido (ventas ACTIVAS) en un día calendario. */
public record TotalDiaProyeccion(LocalDate fecha, BigDecimal total) {
}
