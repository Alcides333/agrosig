package com.agrosig.inventario.mapper;

import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Producto;

public class ProductoMapper {

    public static Producto toEntidad(ProductoRequestDto dto) {
        return Producto.builder()
                .nombre(dto.getNombre())
                .descripcion(dto.getDescripcion())
                .precioCompra(dto.getPrecioCompra())
                .precioVenta(dto.getPrecioVenta())
                .stockActual(dto.getStockActual())
                .stockMinimo(dto.getStockMinimo() != null ? dto.getStockMinimo() : 5)
                .unidadMedida(dto.getUnidadMedida())
                .build();
    }

    public static ProductoRespuestaDto toDto(Producto p) {
        return ProductoRespuestaDto.builder()
                .id(p.getId())
                .nombre(p.getNombre())
                .descripcion(p.getDescripcion())
                .precioCompra(p.getPrecioCompra())
                .precioVenta(p.getPrecioVenta())
                .stockActual(p.getStockActual())
                .stockMinimo(p.getStockMinimo())
                .unidadMedida(p.getUnidadMedida())
                .stockBajo(p.getStockActual() <= p.getStockMinimo())
                .activo(p.isActivo())
                .build();
    }
}
