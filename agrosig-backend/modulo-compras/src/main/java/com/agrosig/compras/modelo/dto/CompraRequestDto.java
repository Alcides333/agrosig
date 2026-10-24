package com.agrosig.compras.modelo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CompraRequestDto {
    private Long proveedorId;

    @Size(max = 1000, message = "Las observaciones no pueden tener más de 1000 caracteres")
    private String observaciones;

    @NotEmpty(message = "La compra debe tener al menos un producto")
    @Valid
    private List<ItemCompraRequestDto> items;
}
