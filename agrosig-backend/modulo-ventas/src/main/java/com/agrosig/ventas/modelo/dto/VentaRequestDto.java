package com.agrosig.ventas.modelo.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class VentaRequestDto {
    private String nombreCliente;

    private Long clienteId;

    private Integer diasParaPagar;

    @NotNull(message = "El tipo de pago es obligatorio")
    private String tipoPago;

    @NotEmpty(message = "La venta debe tener al menos un producto")
    private List<ItemVentaRequestDto> items;
}
