package com.agrosig.compras.modelo.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CompraRespuestaDto {
    private Long id;
    private LocalDateTime fechaCompra;
    private Long proveedorId;
    private String proveedorNombre;
    private BigDecimal total;
    private String observaciones;
    private List<ItemCompraRespuestaDto> items;

    @Data
    @Builder
    public static class ItemCompraRespuestaDto {
        private Long productoId;
        private String nombreProducto;
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal subtotal;
    }
}
