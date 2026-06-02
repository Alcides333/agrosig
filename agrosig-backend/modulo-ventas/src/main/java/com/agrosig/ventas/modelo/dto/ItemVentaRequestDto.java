package com.agrosig.ventas.modelo.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ItemVentaRequestDto {
    @NotNull(message = "El ID del producto es obligatorio")
    private Long productoId;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    private Integer cantidad;
}
