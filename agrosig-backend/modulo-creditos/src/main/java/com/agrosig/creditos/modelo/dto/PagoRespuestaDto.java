package com.agrosig.creditos.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PagoRespuestaDto {
    private Long id;
    private Long creditoId;
    private BigDecimal monto;
    private LocalDateTime fechaPago;
    private String observaciones;
}
