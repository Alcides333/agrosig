package com.agrosig.creditos.modelo.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class CreditoRespuestaDto {
    private Long id;
    private String nombreCliente;
    private String telefonoCliente;
    private BigDecimal montoTotal;
    private BigDecimal montoPagado;
    private BigDecimal saldoPendiente;
    private LocalDateTime fechaCredito;
    private LocalDate fechaVencimiento;
    private String descripcion;
    private String estado;
    private Long ventaId;
    private Long clienteId;
}
