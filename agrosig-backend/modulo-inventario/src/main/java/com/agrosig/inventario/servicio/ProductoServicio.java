package com.agrosig.inventario.servicio;

import com.agrosig.inventario.modelo.dto.ProductoRequestDto;
import com.agrosig.inventario.modelo.dto.ProductoRespuestaDto;
import java.util.List;

public interface ProductoServicio {
    ProductoRespuestaDto crear(ProductoRequestDto dto, Long usuarioId);
    List<ProductoRespuestaDto> listarTodos(Long usuarioId, String search, Long categoriaId);
    List<ProductoRespuestaDto> listarConStockBajo(Long usuarioId);
    ProductoRespuestaDto obtenerPorId(Long id, Long usuarioId);
    ProductoRespuestaDto actualizar(Long id, ProductoRequestDto dto, Long usuarioId);
    void eliminar(Long id, Long usuarioId);
}
