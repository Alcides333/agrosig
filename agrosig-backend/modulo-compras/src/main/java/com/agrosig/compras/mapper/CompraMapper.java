package com.agrosig.compras.mapper;

import com.agrosig.compras.modelo.dto.CompraRespuestaDto;
import com.agrosig.compras.modelo.entidad.Compra;
import com.agrosig.compras.modelo.entidad.ItemCompra;

import java.util.stream.Collectors;

public class CompraMapper {

    public static CompraRespuestaDto toDto(Compra c) {
        return CompraRespuestaDto.builder()
                .id(c.getId())
                .fechaCompra(c.getFechaCompra())
                .proveedorId(c.getProveedor() != null ? c.getProveedor().getId() : null)
                .proveedorNombre(c.getProveedor() != null ? c.getProveedor().getNombre() : null)
                .total(c.getTotal())
                .observaciones(c.getObservaciones())
                .items(c.getItems().stream().map(CompraMapper::toItemDto).collect(Collectors.toList()))
                .build();
    }

    public static CompraRespuestaDto.ItemCompraRespuestaDto toItemDto(ItemCompra i) {
        return CompraRespuestaDto.ItemCompraRespuestaDto.builder()
                .productoId(i.getProductoId())
                .nombreProducto(i.getNombreProducto())
                .cantidad(i.getCantidad())
                .precioUnitario(i.getPrecioUnitario())
                .subtotal(i.getSubtotal())
                .build();
    }
}
