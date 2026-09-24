package com.agrosig.creditos.modelo.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ClienteRespuestaDto {
    private Long id;
    private String nombre;
    private String telefono;
    private boolean activo;
}
