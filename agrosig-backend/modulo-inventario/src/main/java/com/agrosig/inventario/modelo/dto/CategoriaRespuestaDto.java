package com.agrosig.inventario.modelo.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CategoriaRespuestaDto {
    private Long id;
    private String nombre;
    private String descripcion;
    private boolean activa;
}
