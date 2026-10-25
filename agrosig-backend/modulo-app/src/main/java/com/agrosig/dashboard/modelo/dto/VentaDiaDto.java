package com.agrosig.dashboard.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class VentaDiaDto {
    private LocalDate fecha;
    private BigDecimal total;
}
