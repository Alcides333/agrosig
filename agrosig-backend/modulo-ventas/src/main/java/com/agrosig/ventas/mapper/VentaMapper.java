package com.agrosig.ventas.mapper;

import com.agrosig.ventas.modelo.dto.VentaRespuestaDto;
import com.agrosig.ventas.modelo.entidad.ItemVenta;
import com.agrosig.ventas.modelo.entidad.Venta;

import java.util.stream.Collectors;

public class VentaMapper {

    public static VentaRespuestaDto toDto(Venta v) {
        return VentaRespuestaDto.builder()
                .id(v.getId())
                .fechaVenta(v.getFechaVenta())
                .nombreCliente(v.getNombreCliente())
                .totalVenta(v.getTotalVenta())
                .tipoPago(v.getTipoPago().name())
                .items(v.getItems().stream().map(VentaMapper::toItemDto).collect(Collectors.toList()))
                .build();
    }

    public static VentaRespuestaDto.ItemVentaRespuestaDto toItemDto(ItemVenta i) {
        return VentaRespuestaDto.ItemVentaRespuestaDto.builder()
                .productoId(i.getProductoId())
                .nombreProducto(i.getNombreProducto())
                .cantidad(i.getCantidad())
                .precioUnitario(i.getPrecioUnitario())
                .subtotal(i.getSubtotal())
                .build();
    }
}
