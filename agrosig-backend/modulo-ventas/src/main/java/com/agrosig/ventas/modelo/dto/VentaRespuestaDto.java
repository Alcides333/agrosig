package com.agrosig.ventas.modelo.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class VentaRespuestaDto {
    private Long id;
    private LocalDateTime fechaVenta;
    private String nombreCliente;
    private Long clienteId;
    private BigDecimal totalVenta;
    private String tipoPago;
    private String estado;
    private List<ItemVentaRespuestaDto> items;

    @Data
    @Builder
    public static class ItemVentaRespuestaDto {
        private Long productoId;
        private String nombreProducto;
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal precioCompra;
        private BigDecimal subtotal;
    }
}
