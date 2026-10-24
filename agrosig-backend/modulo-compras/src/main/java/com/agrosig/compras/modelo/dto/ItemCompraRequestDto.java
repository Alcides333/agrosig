package com.agrosig.compras.modelo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ItemCompraRequestDto {
    @NotNull(message = "El ID del producto es obligatorio")
    private Long productoId;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    @Max(value = 100000, message = "La cantidad no puede ser mayor a 100.000 unidades")
    private Integer cantidad;

    // productos.precio_compra es DECIMAL(10,2): se limita aquí para responder 400 y no fallar en la base
    @NotNull(message = "El precio de compra es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio de compra debe ser mayor que cero")
    @Digits(integer = 8, fraction = 2, message = "El precio de compra no es válido (máximo 8 cifras y 2 decimales)")
    private BigDecimal precioUnitario;
}
