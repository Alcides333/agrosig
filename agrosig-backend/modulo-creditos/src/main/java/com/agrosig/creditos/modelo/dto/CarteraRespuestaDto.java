package com.agrosig.creditos.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CarteraRespuestaDto {
    private List<CreditoRespuestaDto> creditos;
    /** Suma de saldos pendientes de los créditos activos (PENDIENTE, PAGADO_PARCIAL, VENCIDO). */
    private BigDecimal totalCarteraPendiente;
}
