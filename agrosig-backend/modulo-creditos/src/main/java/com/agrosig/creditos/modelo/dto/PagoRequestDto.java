package com.agrosig.creditos.modelo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PagoRequestDto {
    @NotNull(message = "El valor del abono es obligatorio")
    @DecimalMin(value = "0.0", inclusive = false, message = "El abono debe ser mayor a 0")
    @Digits(integer = 10, fraction = 2, message = "El valor del abono no es válido")
    private BigDecimal monto;

    @Size(max = 500, message = "Las observaciones no pueden superar 500 caracteres")
    private String observaciones;
}
