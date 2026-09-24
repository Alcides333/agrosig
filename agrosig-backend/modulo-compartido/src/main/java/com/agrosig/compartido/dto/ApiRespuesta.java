package com.agrosig.compartido.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiRespuesta<T> {
    private boolean exito;
    private String mensaje;
    private T datos;
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    public static <T> ApiRespuesta<T> exitoso(String mensaje, T datos) {
        return ApiRespuesta.<T>builder().exito(true).mensaje(mensaje).datos(datos).build();
    }

    public static <T> ApiRespuesta<T> error(String mensaje) {
        return ApiRespuesta.<T>builder().exito(false).mensaje(mensaje).datos(null).build();
    }
}
