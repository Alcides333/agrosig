package com.agrosig.inventario.servicio;

import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import java.util.List;

public interface ProductoServicio {
    ProductoRespuestaDto crear(ProductoRequestDto dto);
    List<ProductoRespuestaDto> listarTodos();
    List<ProductoRespuestaDto> listarConStockBajo();
    ProductoRespuestaDto obtenerPorId(Long id);
    ProductoRespuestaDto actualizar(Long id, ProductoRequestDto dto);
    void eliminar(Long id);
}
