package com.agrosig.usuarios.modelo.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthRespuestaDto {
    private String token;
    private String tipo;
    private Long id;
    private String nombre;
    private String email;
    private String nombreNegocio;
}
