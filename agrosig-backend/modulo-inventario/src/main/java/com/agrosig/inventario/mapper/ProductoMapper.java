package com.agrosig.inventario.mapper;

import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import com.agrosig.inventario.modelo.entidad.Producto;

import java.util.Collections;
import java.util.Map;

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
                .categoriaId(dto.getCategoriaId())
                .build();
    }

    public static ProductoRespuestaDto toDto(Producto p) {
        return toDto(p, Collections.emptyMap());
    }

    public static ProductoRespuestaDto toDto(Producto p, Map<Long, String> nombresCategorias) {
        return ProductoRespuestaDto.builder()
                .id(p.getId())
                .nombre(p.getNombre())
                .descripcion(p.getDescripcion())
                .precioCompra(p.getPrecioCompra())
                .precioVenta(p.getPrecioVenta())
                .stockActual(p.getStockActual())
                .stockMinimo(p.getStockMinimo())
                .unidadMedida(p.getUnidadMedida())
                .estado(calcularEstado(p))
                .categoriaId(p.getCategoriaId())
                .categoriaNombre(p.getCategoriaId() != null ? nombresCategorias.get(p.getCategoriaId()) : null)
                .activo(p.isActivo())
                .build();
    }

    private static String calcularEstado(Producto p) {
        if (p.getStockActual() == 0) {
            return "SIN_STOCK";
        }
        if (p.getStockMinimo() > 0 && p.getStockActual() <= p.getStockMinimo()) {
            return "STOCK_BAJO";
        }
        return "NORMAL";
    }
}
