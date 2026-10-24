package com.agrosig.compras.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ProveedorRespuestaDto {
    private Long id;
    private String nombre;
    private String telefono;
    private String productosQueSuministra;
    private boolean activo;
    private LocalDateTime fechaCreacion;
}
