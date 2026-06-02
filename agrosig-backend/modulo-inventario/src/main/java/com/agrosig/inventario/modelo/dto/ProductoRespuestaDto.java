package com.agrosig.inventario.modelo.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class ProductoRespuestaDto {
    private Long id;
    private String nombre;
    private String descripcion;
    private BigDecimal precioCompra;
    private BigDecimal precioVenta;
    private Integer stockActual;
    private Integer stockMinimo;
    private String unidadMedida;
    private boolean stockBajo;
    private boolean activo;
}
