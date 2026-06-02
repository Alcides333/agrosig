package com.agrosig.creditos.modelo.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreditoRequestDto {
    @NotBlank(message = "El nombre del cliente es obligatorio")
    private String nombreCliente;

    private String telefonoCliente;

    @NotNull(message = "El monto total es obligatorio")
    @DecimalMin(value = "0.0", inclusive = false, message = "El monto debe ser mayor a 0")
    private BigDecimal montoTotal;

    private LocalDate fechaVencimiento;
    private String descripcion;
    private Long ventaId;
}
